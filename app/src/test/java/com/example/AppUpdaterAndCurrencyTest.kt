package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppUpdater
import com.example.data.BackupCrypto
import com.example.data.CurrencyDetector
import com.example.data.LayoutStorage
import com.example.model.CurrencyOption
import com.example.model.EasyDesignState
import com.example.model.ThemeMode
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdaterAndCurrencyTest {

  @Test
  fun `app updater compares semver tags accurately`() {
    assertTrue(AppUpdater.isNewerVersion("v1.5.0", "1.4.0"))
    assertTrue(AppUpdater.isNewerVersion("v1.10.0", "1.4.0"))
    assertTrue(AppUpdater.isNewerVersion("2.0", "1.9.9"))
    assertTrue(AppUpdater.isNewerVersion("v1.4.1-beta.1", "1.4.0"))
    assertFalse(AppUpdater.isNewerVersion("v1.4.0", "1.4.0"))
    assertFalse(AppUpdater.isNewerVersion("v1.3.9", "1.4.0"))
    assertFalse(AppUpdater.isNewerVersion("not-a-version", "1.4.0"))
  }

  @Test
  fun `app updater normalizes GitHub repo URLs and parses release APK asset`() {
    assertEquals("owner/EasyDesign", AppUpdater.normalizeRepoSlug("https://github.com/owner/EasyDesign/"))
    assertEquals("owner/EasyDesign", AppUpdater.normalizeRepoSlug("github.com/owner/EasyDesign.git"))
    assertEquals("owner/EasyDesign", AppUpdater.normalizeRepoSlug("owner/EasyDesign"))
    assertEquals("", AppUpdater.normalizeRepoSlug("bad slug"))

    val json =
      """
      {
        "tag_name": "v1.5.0",
        "published_at": "2026-12-20T10:00:00Z",
        "body": "Faster 3D view and auto-updates.",
        "assets": [
          {"name": "checksums.txt", "browser_download_url": "https://example.com/checksums.txt", "size": 100},
          {"name": "EasyDesign-v1.5.0.apk", "browser_download_url": "https://example.com/debug.apk", "size": 12000000},
          {"name": "EasyDesign-v1.5.0-release.apk", "browser_download_url": "https://example.com/release.apk", "size": 9500000}
        ]
      }
      """.trimIndent()

    val parsed = AppUpdater.parseLatestReleaseJson(json).getOrThrow()
    assertEquals("v1.5.0", parsed.tagName)
    assertEquals("1.5.0", parsed.versionName)
    assertEquals("2026-12-20", parsed.publishedAt)
    assertEquals("EasyDesign-v1.5.0-release.apk", parsed.apkFileName)
    assertEquals("https://example.com/release.apk", parsed.apkUrl)
    assertEquals(9500000L, parsed.apkSizeBytes)
  }

  @Test
  fun `app updater parses versionCode, SHA-256 digest, releases list fallback, and trusts only HTTPS GitHub hosts`() {
    val digest = "a".repeat(64)
    val bodySha = "b".repeat(64)
    val listJson =
      """
      [
        {
          "tag_name": "v1.8.0-draft",
          "draft": true,
          "prerelease": false,
          "assets": [
            {"name": "EasyDesign-v1.8.0.apk", "browser_download_url": "https://github.com/o/r/releases/download/v1.8.0/EasyDesign-v1.8.0.apk", "size": 5000000}
          ]
        },
        {
          "tag_name": "v1.7.1-rc1",
          "draft": false,
          "prerelease": true,
          "assets": [
            {"name": "EasyDesign-v1.7.1-rc1.apk", "browser_download_url": "https://github.com/o/r/releases/download/v1.7.1/EasyDesign-v1.7.1.apk", "size": 5000000}
          ]
        },
        {
          "tag_name": "v1.7.0",
          "draft": false,
          "prerelease": false,
          "body": "## EasyDesign v1.7.0 (versionCode `8`)\n- **APK SHA-256:** `$bodySha`",
          "assets": [
            {"name": "EasyDesign-v1.7.0.apk", "browser_download_url": "https://github.com/o/r/releases/download/v1.7.0/EasyDesign-v1.7.0.apk", "size": 8000000, "digest": "sha256:$digest"}
          ]
        }
      ]
      """.trimIndent()

    val chosen = AppUpdater.parseReleasesListJson(listJson, preferReleaseApk = false).getOrThrow()
    assertEquals("v1.7.0", chosen.tagName)
    assertEquals(8, chosen.versionCode)
    assertEquals(digest, chosen.expectedSha256)
    assertTrue(AppUpdater.isNewerRelease(chosen, currentVersion = "1.7.0", currentVersionCode = 7))
    assertFalse(AppUpdater.isNewerRelease(chosen, currentVersion = "1.7.0", currentVersionCode = 8))

    assertEquals(bodySha, AppUpdater.parseSha256FromRelease("", "APK SHA-256: `$bodySha`"))
    assertTrue(AppUpdater.isTrustedGitHubUrl("https://github.com/owner/EasyDesign/releases/download/v1.7.0/app.apk"))
    assertTrue(AppUpdater.isTrustedGitHubUrl("https://objects.githubusercontent.com/github-production-release-asset/123"))
    assertFalse(AppUpdater.isTrustedGitHubUrl("http://github.com/owner/EasyDesign/releases/download/v1.7.0/app.apk"))
    assertFalse(AppUpdater.isTrustedGitHubUrl("https://evil.example.com/app.apk"))
  }

  @Test
  fun `currency detector resolves preset and custom currencies reliably`() {
    val bd = CurrencyDetector.resolveFromCountryIso("BD", "SIM")
    assertNotNull(bd)
    assertEquals(CurrencyOption.BDT, bd!!.option)
    assertEquals("৳", bd.customSymbol)
    assertEquals("BDT", bd.isoCode)

    val india = CurrencyDetector.resolveFromCountryIso("IN", "Network")
    assertEquals(CurrencyOption.INR, india!!.option)
    assertEquals("₹", india.customSymbol)

    val canada = CurrencyDetector.resolveFromCountryIso("CA", "SIM")
    assertEquals(CurrencyOption.CUSTOM, canada!!.option)
    assertEquals("C$", canada.customSymbol)

    val uk = CurrencyDetector.resolveFromLocale(Locale.UK, "Locale")
    assertEquals(CurrencyOption.GBP, uk!!.option)
    assertEquals("£", uk.customSymbol)
  }

  @Test
  fun `themeMode defaults to SYSTEM for new and migrated state and persists explicit choice`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val storage = LayoutStorage(app)

    assertEquals(ThemeMode.SYSTEM, EasyDesignState().themeMode)

    // Legacy JSON without themeMode key migrates cleanly to SYSTEM
    val legacyJson = """{"format":"easydesign-workspace-v2","projects":[],"isDarkTheme":true}"""
    assertEquals(ThemeMode.SYSTEM, storage.parseJson(legacyJson).themeMode)

    val darkJson = storage.serializeToJson(EasyDesignState(themeMode = ThemeMode.DARK), includeUiPrefs = true)
    assertEquals(ThemeMode.DARK, storage.parseJson(darkJson).themeMode)
  }

  @Test
  fun `auto-backup snapshot pruning keeps newest auto backups and never deletes manual snapshots`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    app.getSharedPreferences("easydesign_layout_storage", Context.MODE_PRIVATE).edit().clear().commit()
    val storage = LayoutStorage(app)
    storage.listSnapshots().forEach { storage.deleteSnapshot(it.id) }

    val dummy = BackupCrypto.packBackup("{}", encrypt = false, passphrase = "", projectCount = 0)
    val manual = storage.saveSnapshot("Manual Keep", dummy, isAuto = false)
    repeat(6) { i ->
      storage.saveSnapshot("Auto $i", dummy, isAuto = true)
      Thread.sleep(5)
    }

    storage.pruneAutoSnapshots(keepMax = 3)
    val remaining = storage.listSnapshots()
    assertTrue("Manual snapshot must never be pruned", remaining.any { it.id == manual.id })
    assertEquals(3, remaining.count { it.isAuto })
  }
}
