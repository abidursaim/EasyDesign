package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class AppReleaseInfo(
  val tagName: String,
  val versionName: String,
  val notes: String,
  val publishedAt: String,
  val apkUrl: String,
  val apkFileName: String,
  val apkSizeBytes: Long,
)

data class UpdateConfig(
  val autoCheckEnabled: Boolean = false,
  val repoSlug: String = "",
)

sealed interface UpdateState {
  data object Idle : UpdateState
  data object Checking : UpdateState
  data class UpToDate(val currentVersion: String) : UpdateState
  data class UpdateAvailable(val release: AppReleaseInfo) : UpdateState
  data class Downloading(
    val release: AppReleaseInfo,
    val downloadedBytes: Long,
    val totalBytes: Long,
  ) : UpdateState
  data class ReadyToInstall(val release: AppReleaseInfo, val apkPath: String) : UpdateState
  data class NeedsInstallPermission(val release: AppReleaseInfo, val apkPath: String) : UpdateState
  data class Error(val message: String) : UpdateState
}

object AppUpdater {

  private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")

  private val defaultClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  fun normalizeRepoSlug(raw: String): String {
    val trimmed = raw.trim().removeSuffix("/")
    val stripped =
      trimmed
        .removePrefix("https://github.com/")
        .removePrefix("http://github.com/")
        .removePrefix("github.com/")
        .removeSuffix(".git")
        .trim('/')
    return if (REPO_SLUG_REGEX.matches(stripped)) stripped else ""
  }

  fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
    val remoteParts = parseSemverParts(remoteTag) ?: return false
    val currentParts = parseSemverParts(currentVersion) ?: return false
    val maxLen = maxOf(remoteParts.size, currentParts.size)
    for (i in 0 until maxLen) {
      val r = remoteParts.getOrElse(i) { 0 }
      val c = currentParts.getOrElse(i) { 0 }
      if (r != c) return r > c
    }
    return false
  }

  private fun parseSemverParts(raw: String): List<Int>? {
    val cleaned =
      raw.trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore('-')
        .substringBefore('+')
        .trim()
    if (cleaned.isEmpty()) return null
    val segments = cleaned.split(".")
    val parsed = segments.map { it.toIntOrNull() ?: return null }
    return parsed.takeIf { it.isNotEmpty() }
  }

  internal fun parseLatestReleaseJson(bodyStr: String): Result<AppReleaseInfo> {
    return runCatching {
      val root = JSONObject(bodyStr)
      val tag = root.optString("tag_name").trim()
      if (tag.isEmpty()) error("Release tag missing in GitHub response")
      val version = tag.removePrefix("v").removePrefix("V").trim()
      val notes = root.optString("body").trim()
      val publishedAt = root.optString("published_at").trim().take(10)
      val assets = root.optJSONArray("assets") ?: error("No release assets published yet")

      var chosenUrl = ""
      var chosenName = ""
      var chosenSize = 0L

      for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        val name = asset.optString("name").trim()
        val url = asset.optString("browser_download_url").trim()
        if (!name.endsWith(".apk", ignoreCase = true) || url.isEmpty()) continue
        val isReleaseApk = name.contains("release", ignoreCase = true)
        if (chosenUrl.isEmpty() || (isReleaseApk && !chosenName.contains("release", ignoreCase = true))) {
          chosenUrl = url
          chosenName = name
          chosenSize = asset.optLong("size", 0L)
        }
      }

      if (chosenUrl.isEmpty()) {
        error("Latest release ($tag) does not include an .apk download asset")
      }

      AppReleaseInfo(
        tagName = tag,
        versionName = version,
        notes = notes.ifBlank { "Bug fixes and improvements." },
        publishedAt = publishedAt,
        apkUrl = chosenUrl,
        apkFileName = chosenName,
        apkSizeBytes = chosenSize,
      )
    }
  }

  suspend fun checkLatestRelease(
    repoSlug: String,
    currentVersion: String,
    httpClient: OkHttpClient = defaultClient,
  ): Result<AppReleaseInfo?> =
    withContext(Dispatchers.IO) {
      val normalized = normalizeRepoSlug(repoSlug)
      if (normalized.isEmpty()) {
        return@withContext Result.failure(
          IllegalArgumentException("Enter a valid GitHub repo (e.g. owner/EasyDesign)")
        )
      }
      val url = "https://api.github.com/repos/$normalized/releases/latest"
      return@withContext try {
        val request =
          Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "EasyDesign-Android-Updater/$currentVersion")
            .build()
        httpClient.newCall(request).execute().use { resp ->
          val body = resp.body?.string().orEmpty()
          if (resp.code == 404) {
            return@use Result.failure(
              IllegalStateException("No GitHub release found for $normalized")
            )
          }
          if (!resp.isSuccessful) {
            return@use Result.failure(
              IllegalStateException("Update check failed (HTTP ${resp.code})")
            )
          }
          val release = parseLatestReleaseJson(body).getOrElse { return@use Result.failure(it) }
          if (isNewerVersion(release.tagName, currentVersion)) {
            Result.success(release)
          } else {
            Result.success(null)
          }
        }
      } catch (e: Exception) {
        Result.failure(IllegalStateException(e.message ?: "Network error while checking updates"))
      }
    }

  suspend fun downloadApk(
    context: Context,
    release: AppReleaseInfo,
    onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    httpClient: OkHttpClient = defaultClient,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      return@withContext try {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean older cached APKs to keep storage lean
        updatesDir.listFiles()?.forEach { f ->
          if (f.isFile && f.name != release.apkFileName) f.delete()
        }
        val safeFileName =
          release.apkFileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "easydesign_update.apk" }
        val targetFile = File(updatesDir, safeFileName)
        val tmpFile = File(updatesDir, "$safeFileName.tmp")

        val request =
          Request.Builder()
            .url(release.apkUrl)
            .get()
            .header("Accept", "application/octet-stream")
            .header("User-Agent", "EasyDesign-Android-Updater")
            .build()

        httpClient.newCall(request).execute().use { resp ->
          if (!resp.isSuccessful) {
            return@use Result.failure(
              IllegalStateException("APK download failed (HTTP ${resp.code})")
            )
          }
          val body = resp.body ?: return@use Result.failure(IllegalStateException("Empty APK download"))
          val expectedTotal =
            body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes

          var downloaded = 0L
          var lastReported = 0L
          val buf = ByteArray(16 * 1024)
          body.byteStream().use { input ->
            FileOutputStream(tmpFile).use { output ->
              while (true) {
                val read = input.read(buf)
                if (read == -1) break
                output.write(buf, 0, read)
                downloaded += read
                if (downloaded - lastReported >= 64 * 1024 || downloaded == expectedTotal) {
                  lastReported = downloaded
                  onProgress(downloaded, expectedTotal)
                }
              }
              output.flush()
            }
          }
          onProgress(downloaded, expectedTotal.coerceAtLeast(downloaded))
          if (targetFile.exists()) targetFile.delete()
          if (!tmpFile.renameTo(targetFile)) {
            tmpFile.copyTo(targetFile, overwrite = true)
            tmpFile.delete()
          }
          if (targetFile.length() < 100_000L) {
            targetFile.delete()
            return@use Result.failure(
              IllegalStateException("Downloaded APK appears incomplete or invalid. Please retry.")
            )
          }
          Result.success(targetFile)
        }
      } catch (e: Exception) {
        Result.failure(IllegalStateException(e.message ?: "Failed to download APK"))
      }
    }

  fun canInstallPackages(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  fun openInstallPermissionSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      runCatching {
        val intent =
          Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        context.startActivity(intent)
      }
    }
  }

  fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> {
    return runCatching {
      if (!apkFile.exists()) {
        error("Downloaded APK file not found")
      }
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
      val intent =
        Intent(Intent.ACTION_VIEW).apply {
          setDataAndType(uri, "application/vnd.android.package-archive")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(intent)
    }
  }
}
