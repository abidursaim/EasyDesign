package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URI
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class AppReleaseInfo(
  val tagName: String,
  val versionName: String,
  val notes: String,
  val publishedAt: String,
  val apkUrl: String,
  val apkFileName: String,
  val apkSizeBytes: Long,
  val versionCode: Int? = null,
  val expectedSha256: String? = null,
)

data class UpdateConfig(
  val autoCheckEnabled: Boolean = false,
  val repoSlug: String = "",
  val isBuiltInSource: Boolean = false,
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
  private val SHA256_HEX_REGEX = Regex("^[0-9a-fA-F]{64}$")
  private val VERSION_CODE_REGEX = Regex("versionCode\\s*[:=]?\\s*`?(\\d+)`?", RegexOption.IGNORE_CASE)
  private val BODY_SHA256_REGEX =
    Regex("APK\\s+SHA-256\\s*[:=]\\s*`?([0-9a-fA-F]{64})`?", RegexOption.IGNORE_CASE)

  private val defaultClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(false)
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

  fun isTrustedGitHubUrl(rawUrl: String): Boolean {
    return try {
      val uri = URI(rawUrl.trim())
      val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
      val host = uri.host?.lowercase(Locale.US) ?: return false
      if (scheme != "https") return false
      host == "github.com" ||
        host == "api.github.com" ||
        host.endsWith(".github.com") ||
        host.endsWith(".githubusercontent.com")
    } catch (_: Exception) {
      false
    }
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

  fun isNewerRelease(
    release: AppReleaseInfo,
    currentVersion: String,
    currentVersionCode: Int,
  ): Boolean {
    if (isNewerVersion(release.tagName, currentVersion)) return true
    val remoteParts = parseSemverParts(release.tagName)
    val currentParts = parseSemverParts(currentVersion)
    if (remoteParts != null && currentParts != null) {
      val maxLen = maxOf(remoteParts.size, currentParts.size)
      val sameSemver =
        (0 until maxLen).all { i ->
          remoteParts.getOrElse(i) { 0 } == currentParts.getOrElse(i) { 0 }
        }
      if (sameSemver && release.versionCode != null && release.versionCode > currentVersionCode) {
        return true
      }
    }
    return false
  }

  private fun parseSemverParts(raw: String): List<Int>? {
    val trimmed = raw.trim()
    val match = Regex("(\\d+(?:\\.\\d+)*)").find(trimmed) ?: return null
    val cleaned = match.groupValues[1]
    val segments = cleaned.split(".")
    val parsed = segments.map { it.toIntOrNull() ?: return null }
    return parsed.takeIf { it.isNotEmpty() }
  }

  internal fun parseVersionCodeFromNotes(notes: String): Int? =
    VERSION_CODE_REGEX.find(notes)?.groupValues?.getOrNull(1)?.toIntOrNull()

  internal fun parseSha256FromRelease(assetDigest: String, notes: String): String? {
    val cleanDigest =
      assetDigest.trim().removePrefix("sha256:").removePrefix("SHA256:").trim()
    if (SHA256_HEX_REGEX.matches(cleanDigest)) return cleanDigest.lowercase(Locale.US)
    val fromBody = BODY_SHA256_REGEX.find(notes)?.groupValues?.getOrNull(1)?.trim()
    return if (fromBody != null && SHA256_HEX_REGEX.matches(fromBody)) {
      fromBody.lowercase(Locale.US)
    } else {
      null
    }
  }

  internal fun parseLatestReleaseJson(
    bodyStr: String,
    preferReleaseApk: Boolean = true,
  ): Result<AppReleaseInfo> = runCatching {
    parseReleaseObject(JSONObject(bodyStr), preferReleaseApk)
      ?: error("Latest release does not include an .apk download asset")
  }

  internal fun parseReleasesListJson(
    bodyStr: String,
    preferReleaseApk: Boolean = true,
  ): Result<AppReleaseInfo> = runCatching {
    val arr = JSONArray(bodyStr)
    var bestPreRelease: AppReleaseInfo? = null
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      if (obj.optBoolean("draft", false)) continue
      val info = parseReleaseObject(obj, preferReleaseApk) ?: continue
      val isPre = obj.optBoolean("prerelease", false)
      if (!isPre) return@runCatching info
      if (bestPreRelease == null) bestPreRelease = info
    }
    bestPreRelease ?: error("No published GitHub release contains an .apk download asset")
  }

  private fun parseReleaseObject(
    root: JSONObject,
    preferReleaseApk: Boolean,
  ): AppReleaseInfo? {
    val tag = root.optString("tag_name").trim()
    if (tag.isEmpty()) return null
    val version = tag.removePrefix("v").removePrefix("V").trim()
    val notes = root.optString("body").trim()
    val publishedAt = root.optString("published_at").trim().take(10)
    val assets = root.optJSONArray("assets") ?: return null

    var chosenUrl = ""
    var chosenName = ""
    var chosenSize = 0L
    var chosenDigest = ""

    for (i in 0 until assets.length()) {
      val asset = assets.optJSONObject(i) ?: continue
      val name = asset.optString("name").trim()
      val url = asset.optString("browser_download_url").trim()
      if (!name.endsWith(".apk", ignoreCase = true) || url.isEmpty()) continue
      val isReleaseApk = name.contains("release", ignoreCase = true)
      val chosenIsRelease = chosenName.contains("release", ignoreCase = true)
      val isBetterMatch =
        chosenUrl.isEmpty() ||
          (preferReleaseApk && isReleaseApk && !chosenIsRelease) ||
          (!preferReleaseApk && !isReleaseApk && chosenIsRelease)
      if (isBetterMatch) {
        chosenUrl = url
        chosenName = name
        chosenSize = asset.optLong("size", 0L)
        chosenDigest = asset.optString("digest", "")
      }
    }

    if (chosenUrl.isEmpty()) return null

    return AppReleaseInfo(
      tagName = tag,
      versionName = version,
      notes = notes.ifBlank { "Bug fixes and improvements." },
      publishedAt = publishedAt,
      apkUrl = chosenUrl,
      apkFileName = chosenName,
      apkSizeBytes = chosenSize,
      versionCode = parseVersionCodeFromNotes(notes),
      expectedSha256 = parseSha256FromRelease(chosenDigest, notes),
    )
  }

  suspend fun checkLatestRelease(
    repoSlug: String,
    currentVersion: String,
    currentVersionCode: Int = 0,
    preferReleaseApk: Boolean = true,
    httpClient: OkHttpClient = defaultClient,
  ): Result<AppReleaseInfo?> =
    withContext(Dispatchers.IO) {
      val normalized = normalizeRepoSlug(repoSlug)
      if (normalized.isEmpty()) {
        return@withContext Result.failure(
          IllegalArgumentException("Enter a valid GitHub repo (e.g. owner/EasyDesign)")
        )
      }
      val latestUrl = "https://api.github.com/repos/$normalized/releases/latest"
      return@withContext try {
        val latestReq = buildGitHubRequest(latestUrl, currentVersion)
        val latestReleaseResult: Result<AppReleaseInfo> =
          httpClient.newCall(latestReq).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            when {
              resp.code == 404 -> {
                // Fall back to releases list (handles prereleases or unset "latest" flag).
                fetchFromReleasesList(normalized, currentVersion, preferReleaseApk, httpClient)
              }
              resp.code == 403 || resp.code == 429 -> {
                Result.failure(
                  IllegalStateException("GitHub rate limit reached. Please try again in a few minutes.")
                )
              }
              !resp.isSuccessful -> {
                Result.failure(IllegalStateException("Update check failed (HTTP ${resp.code})"))
              }
              else -> {
                val parsed = parseLatestReleaseJson(body, preferReleaseApk)
                if (parsed.isSuccess) {
                  parsed
                } else {
                  // If the latest release lacks an APK asset, try recent published releases.
                  fetchFromReleasesList(normalized, currentVersion, preferReleaseApk, httpClient)
                }
              }
            }
          }

        val release = latestReleaseResult.getOrElse { return@withContext Result.failure(it) }
        if (isNewerRelease(release, currentVersion, currentVersionCode)) {
          Result.success(release)
        } else {
          Result.success(null)
        }
      } catch (e: Exception) {
        Result.failure(IllegalStateException(e.message ?: "Network error while checking updates"))
      }
    }

  private fun fetchFromReleasesList(
    normalizedRepo: String,
    currentVersion: String,
    preferReleaseApk: Boolean,
    httpClient: OkHttpClient,
  ): Result<AppReleaseInfo> {
    val listUrl = "https://api.github.com/repos/$normalizedRepo/releases?per_page=10"
    val req = buildGitHubRequest(listUrl, currentVersion)
    return httpClient.newCall(req).execute().use { resp ->
      val body = resp.body?.string().orEmpty()
      when {
        resp.code == 404 ->
          Result.failure(IllegalStateException("Repository or releases not found for $normalizedRepo"))
        resp.code == 403 || resp.code == 429 ->
          Result.failure(
            IllegalStateException("GitHub rate limit reached. Please try again in a few minutes.")
          )
        !resp.isSuccessful ->
          Result.failure(IllegalStateException("Update check failed (HTTP ${resp.code})"))
        else -> parseReleasesListJson(body, preferReleaseApk)
      }
    }
  }

  private fun buildGitHubRequest(url: String, currentVersion: String): Request =
    Request.Builder()
      .url(url)
      .get()
      .header("Accept", "application/vnd.github+json")
      .header("X-GitHub-Api-Version", "2022-11-28")
      .header("User-Agent", "EasyDesign-Android-Updater/$currentVersion")
      .build()

  internal fun hasApkZipHeader(file: File): Boolean {
    if (!file.exists() || file.length() < 4L) return false
    return try {
      FileInputStream(file).use { input ->
        val header = ByteArray(4)
        if (input.read(header) != 4) return false
        header[0] == 0x50.toByte() &&
          header[1] == 0x4B.toByte() &&
          header[2] == 0x03.toByte() &&
          header[3] == 0x04.toByte()
      }
    } catch (_: Exception) {
      false
    }
  }

  internal fun computeFileSha256Hex(file: File): String {
    val md = MessageDigest.getInstance("SHA-256")
    val buf = ByteArray(16 * 1024)
    FileInputStream(file).use { input ->
      while (true) {
        val read = input.read(buf)
        if (read == -1) break
        md.update(buf, 0, read)
      }
    }
    return md.digest().joinToString("") { "%02x".format(it) }
  }

  suspend fun downloadApk(
    context: Context,
    release: AppReleaseInfo,
    onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    httpClient: OkHttpClient = defaultClient,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      if (!isTrustedGitHubUrl(release.apkUrl)) {
        return@withContext Result.failure(
          IllegalStateException("Blocked untrusted download URL. Only HTTPS GitHub links are allowed.")
        )
      }
      val safeFileName =
        release.apkFileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "easydesign_update.apk" }
      val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
      val targetFile = File(updatesDir, safeFileName)
      val tmpFile = File(updatesDir, "$safeFileName.tmp")
      return@withContext try {
        // Clean older cached APKs and stale .tmp files using the sanitized filename
        updatesDir.listFiles()?.forEach { f ->
          if (f.isFile && (f.name != safeFileName || f.name.endsWith(".tmp"))) {
            f.delete()
          }
        }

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
          val finalUrl = resp.request.url.toString()
          if (!isTrustedGitHubUrl(finalUrl)) {
            return@use Result.failure(
              IllegalStateException("Download redirected to an untrusted host and was blocked.")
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

          if (expectedTotal > 0L && downloaded < expectedTotal) {
            tmpFile.delete()
            return@use Result.failure(
              IllegalStateException("Download ended early (${downloaded / 1024} / ${expectedTotal / 1024} KB). Please retry.")
            )
          }
          if (tmpFile.length() < 100_000L || !hasApkZipHeader(tmpFile)) {
            tmpFile.delete()
            return@use Result.failure(
              IllegalStateException("Downloaded APK appears incomplete or invalid. Please retry.")
            )
          }
          val expectedHash = release.expectedSha256
          if (!expectedHash.isNullOrBlank()) {
            val actualHash = computeFileSha256Hex(tmpFile)
            if (!actualHash.equals(expectedHash, ignoreCase = true)) {
              tmpFile.delete()
              return@use Result.failure(
                IllegalStateException("Security check failed: APK SHA-256 mismatch. Download discarded.")
              )
            }
          }

          if (targetFile.exists()) targetFile.delete()
          if (!tmpFile.renameTo(targetFile)) {
            tmpFile.copyTo(targetFile, overwrite = true)
            tmpFile.delete()
          }
          Result.success(targetFile)
        }
      } catch (e: Exception) {
        tmpFile.delete()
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
