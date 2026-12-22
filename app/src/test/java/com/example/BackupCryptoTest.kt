package com.example

import com.example.data.BackupCrypto
import com.example.data.PassphraseStrength
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackupCryptoTest {

  private val sampleWorkspace =
    """{"format":"easydesign-workspace-v2","activeProjectId":"p1","projects":[{"id":"p1","name":"Shop"}]}"""

  @Test
  fun `v3 encrypted backup round-trips and binds metadata via AAD`() {
    val pass = BackupCrypto.generateStrongPassphrase()
    assertEquals(19, pass.length)
    assertEquals(PassphraseStrength.STRONG, BackupCrypto.evaluatePassphraseStrength(pass))

    val packed =
      BackupCrypto.packBackup(
        plainPayloadJson = sampleWorkspace,
        encrypt = true,
        passphrase = pass,
        projectCount = 1,
        timestampMillis = 1700000000000L,
      )

    val info = BackupCrypto.inspectBackup(packed)
    assertTrue(info.isEncrypted)
    assertEquals(3, info.version)
    assertEquals(BackupCrypto.BACKUP_FORMAT_V3, info.format)
    assertEquals(1, info.projectCount)

    val unpacked = BackupCrypto.unpackBackup(packed, pass)
    assertEquals(JSONObject(sampleWorkspace).getString("activeProjectId"), JSONObject(unpacked).getString("activeProjectId"))
  }

  @Test(expected = IllegalArgumentException::class)
  fun `rejects passphrase shorter than 8 characters`() {
    BackupCrypto.packBackup(
      plainPayloadJson = sampleWorkspace,
      encrypt = true,
      passphrase = "short",
      projectCount = 1,
    )
  }

  @Test(expected = IllegalArgumentException::class)
  fun `wrong passphrase fails decryption`() {
    val packed =
      BackupCrypto.packBackup(
        plainPayloadJson = sampleWorkspace,
        encrypt = true,
        passphrase = "CorrectHorse!99",
        projectCount = 1,
      )
    BackupCrypto.unpackBackup(packed, "WrongHorse!99")
  }

  @Test(expected = IllegalArgumentException::class)
  fun `tampered envelope metadata breaks GCM AAD authentication`() {
    val pass = "BlueprintSafe!2026"
    val packed =
      BackupCrypto.packBackup(
        plainPayloadJson = sampleWorkspace,
        encrypt = true,
        passphrase = pass,
        projectCount = 1,
      )
    val tampered = JSONObject(packed).put("projectCount", 99).toString()
    BackupCrypto.unpackBackup(tampered, pass)
  }

  @Test
  fun `plain v3 backup inspects and unpacks without passphrase`() {
    val packed =
      BackupCrypto.packBackup(
        plainPayloadJson = sampleWorkspace,
        encrypt = false,
        passphrase = "",
        projectCount = 1,
      )
    val info = BackupCrypto.inspectBackup(packed)
    assertFalse(info.isEncrypted)
    assertEquals(3, info.version)
    val unpacked = BackupCrypto.unpackBackup(packed, "")
    assertEquals(JSONObject(sampleWorkspace).getString("activeProjectId"), JSONObject(unpacked).getString("activeProjectId"))
  }

  @Test
  fun `legacy v1 plain room layout inspects cleanly`() {
    val legacy = """{"room":{"widthIn":144,"lengthIn":180},"objects":[]}"""
    val info = BackupCrypto.inspectBackup(legacy)
    assertFalse(info.isEncrypted)
    assertEquals(1, info.version)
    assertEquals(1, info.projectCount)
    val unpacked = BackupCrypto.unpackBackup(legacy, "")
    assertTrue(unpacked.contains("widthIn"))
  }

  @Test(expected = IllegalArgumentException::class)
  fun `unrecognized JSON fails inspection`() {
    BackupCrypto.inspectBackup("""{"hello":"world"}""")
  }

  @Test
  fun `passphrase strength classifies weak to strong accurately`() {
    assertEquals(PassphraseStrength.TOO_SHORT, BackupCrypto.evaluatePassphraseStrength("abc123"))
    assertEquals(PassphraseStrength.WEAK, BackupCrypto.evaluatePassphraseStrength("aaaaaaaa"))
    assertEquals(PassphraseStrength.FAIR, BackupCrypto.evaluatePassphraseStrength("abcdefgh1234"))
    assertEquals(PassphraseStrength.GOOD, BackupCrypto.evaluatePassphraseStrength("Abcdefgh1234"))
    assertEquals(PassphraseStrength.STRONG, BackupCrypto.evaluatePassphraseStrength("Abcd!234Efgh#5678"))
  }
}
