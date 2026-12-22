package com.example.data

import android.util.Base64
import java.security.SecureRandom
import java.util.Arrays
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONObject

data class BackupInspection(
  val format: String,
  val isEncrypted: Boolean,
  val projectCount: Int,
  val createdAtMillis: Long,
  val cipher: String?,
  val version: Int = 1,
)

enum class PassphraseStrength(val label: String, val score: Int) {
  TOO_SHORT("Min 8 characters", 0),
  WEAK("Weak", 1),
  FAIR("Fair", 2),
  GOOD("Good", 3),
  STRONG("Strong", 4),
}

object BackupCrypto {
  const val BACKUP_FORMAT_V3 = "easydesign-backup-v3"
  private const val BACKUP_FORMAT_V2 = "easydesign-backup-v2"
  private const val LEGACY_BACKUP_FORMAT_V2 = "plancraft-backup-v2"

  const val MIN_PASSPHRASE_LENGTH = 8
  private const val MAX_BACKUP_BYTES = 25 * 1024 * 1024 // 25 MB safety cap

  private const val CIPHER_NAME = "AES-256-GCM"
  private const val KDF_NAME = "PBKDF2WithHmacSHA256"
  private const val ITERATIONS_V3 = 210_000
  private const val KEY_LENGTH_BITS = 256
  private const val SALT_BYTES_V3 = 32
  private const val IV_BYTES = 12
  private const val GCM_TAG_BITS = 128

  // Unambiguous alphabet for readable high-entropy generated passphrases
  private const val GENERATED_ALPHABET =
    "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789"

  fun evaluatePassphraseStrength(passphrase: String): PassphraseStrength {
    if (passphrase.length < MIN_PASSPHRASE_LENGTH) return PassphraseStrength.TOO_SHORT
    var points = 0
    if (passphrase.length >= 12) points++
    if (passphrase.length >= 16) points++
    if (passphrase.any { it.isLowerCase() } && passphrase.any { it.isUpperCase() }) points++
    if (passphrase.any { it.isDigit() }) points++
    if (passphrase.any { !it.isLetterOrDigit() }) points++
    return when {
      points >= 4 -> PassphraseStrength.STRONG
      points == 3 -> PassphraseStrength.GOOD
      points == 2 -> PassphraseStrength.FAIR
      else -> PassphraseStrength.WEAK
    }
  }

  fun packBackup(
    plainPayloadJson: String,
    encrypt: Boolean,
    passphrase: String,
    projectCount: Int,
    timestampMillis: Long = System.currentTimeMillis(),
  ): String {
    require(plainPayloadJson.isNotBlank()) { "Backup data is empty" }
    val validatedPayload = JSONObject(plainPayloadJson)
    val safeProjectCount = projectCount.coerceAtLeast(0)

    val envelope = JSONObject()
    envelope.put("format", BACKUP_FORMAT_V3)
    envelope.put("createdAtMillis", timestampMillis)
    envelope.put("projectCount", safeProjectCount)

    if (!encrypt) {
      envelope.put("encrypted", false)
      envelope.put("payload", validatedPayload)
      return envelope.toString(2)
    }

    require(passphrase.length >= MIN_PASSPHRASE_LENGTH) {
      "Passphrase must be at least $MIN_PASSPHRASE_LENGTH characters"
    }

    val random = SecureRandom()
    val salt = ByteArray(SALT_BYTES_V3).also { random.nextBytes(it) }
    val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
    val keyBytes = deriveAesKeyBytes(passphrase, salt, ITERATIONS_V3)

    val ciphertext =
      try {
        val key = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(buildAad(BACKUP_FORMAT_V3, timestampMillis, safeProjectCount))
        cipher.doFinal(plainPayloadJson.toByteArray(Charsets.UTF_8))
      } finally {
        Arrays.fill(keyBytes, 0.toByte())
      }

    envelope.put("encrypted", true)
    envelope.put("cipher", CIPHER_NAME)
    envelope.put("kdf", KDF_NAME)
    envelope.put("iterations", ITERATIONS_V3)
    envelope.put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
    envelope.put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
    envelope.put("payload", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
    return envelope.toString(2)
  }

  fun inspectBackup(rawText: String): BackupInspection {
    val trimmed = rawText.trim()
    require(trimmed.isNotEmpty()) { "Backup text is empty" }
    require(trimmed.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) {
      "Backup file exceeds maximum allowed size (25 MB)"
    }
    val root =
      runCatching { JSONObject(trimmed) }
        .getOrElse { throw IllegalArgumentException("Not a valid EasyDesign backup format") }
    val format = root.optString("format", "")
    return when {
      format == BACKUP_FORMAT_V3 -> {
        val isEncrypted = root.optBoolean("encrypted", false)
        if (isEncrypted) {
          require(
            root.has("salt") && root.has("iv") && root.has("payload"),
          ) { "Encrypted backup is missing required fields" }
        } else {
          require(root.optJSONObject("payload") != null) { "Backup payload is missing" }
        }
        BackupInspection(
          format = format,
          isEncrypted = isEncrypted,
          projectCount = root.optInt("projectCount", 0).coerceAtLeast(0),
          createdAtMillis = root.optLong("createdAtMillis", System.currentTimeMillis()),
          cipher = root.optString("cipher").ifBlank { null },
          version = 3,
        )
      }
      format == BACKUP_FORMAT_V2 || format == LEGACY_BACKUP_FORMAT_V2 -> {
        val isEncrypted = root.optBoolean("encrypted", false)
        if (isEncrypted) {
          require(
            root.has("salt") && root.has("iv") && root.has("payload"),
          ) { "Encrypted backup is missing required fields" }
        } else {
          require(root.optJSONObject("payload") != null) { "Backup payload is missing" }
        }
        BackupInspection(
          format = format,
          isEncrypted = isEncrypted,
          projectCount = root.optInt("projectCount", 1).coerceAtLeast(0),
          createdAtMillis = root.optLong("createdAtMillis", System.currentTimeMillis()),
          cipher = root.optString("cipher").ifBlank { null },
          version = 2,
        )
      }
      root.has("projects") || root.has("room") -> {
        val projectsArr = root.optJSONArray("projects")
        BackupInspection(
          format = format.ifBlank { "easydesign-layout-v1" },
          isEncrypted = false,
          projectCount = projectsArr?.length() ?: 1,
          createdAtMillis = System.currentTimeMillis(),
          cipher = null,
          version = 1,
        )
      }
      else -> throw IllegalArgumentException("Unrecognized backup file structure")
    }
  }

  fun unpackBackup(rawText: String, passphrase: String): String {
    val inspection = inspectBackup(rawText)
    val root = JSONObject(rawText.trim())

    if (inspection.version == 1) {
      return root.toString()
    }

    if (!inspection.isEncrypted) {
      val payloadObj = root.optJSONObject("payload")
        ?: throw IllegalArgumentException("Backup payload is missing")
      return payloadObj.toString()
    }

    require(passphrase.isNotEmpty()) { "Passphrase is required to decrypt this backup" }

    val cipherName = root.optString("cipher", CIPHER_NAME)
    require(cipherName == CIPHER_NAME) { "Unsupported backup cipher: $cipherName" }
    val kdfName = root.optString("kdf", KDF_NAME)
    require(kdfName == KDF_NAME) { "Unsupported backup key derivation: $kdfName" }

    val iterations = root.optInt("iterations", ITERATIONS_V3).coerceIn(10_000, 1_000_000)
    val salt =
      runCatching { Base64.decode(root.getString("salt"), Base64.DEFAULT) }
        .getOrElse { throw IllegalArgumentException("Encrypted backup salt is corrupted") }
    val iv =
      runCatching { Base64.decode(root.getString("iv"), Base64.DEFAULT) }
        .getOrElse { throw IllegalArgumentException("Encrypted backup IV is corrupted") }
    val ciphertext =
      runCatching { Base64.decode(root.getString("payload"), Base64.DEFAULT) }
        .getOrElse { throw IllegalArgumentException("Encrypted backup payload is corrupted") }

    require(salt.size >= 16) { "Encrypted backup salt is invalid" }
    require(iv.size == IV_BYTES) { "Encrypted backup IV is invalid" }
    require(ciphertext.size >= GCM_TAG_BITS / 8) { "Encrypted backup payload is truncated" }

    val keyBytes = deriveAesKeyBytes(passphrase, salt, iterations)
    val plainJson =
      try {
        val key = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        if (inspection.version >= 3) {
          val createdAt = root.optLong("createdAtMillis", 0L)
          val count = root.optInt("projectCount", 0)
          cipher.updateAAD(buildAad(inspection.format, createdAt, count))
        }
        val plainBytes = cipher.doFinal(ciphertext)
        String(plainBytes, Charsets.UTF_8)
      } catch (_: Exception) {
        throw IllegalArgumentException("Incorrect passphrase or tampered backup file")
      } finally {
        Arrays.fill(keyBytes, 0.toByte())
      }

    // Confirm decrypted payload is valid JSON before handing back to storage layer
    runCatching { JSONObject(plainJson) }
      .getOrElse { throw IllegalArgumentException("Decrypted backup data is corrupted") }

    return plainJson
  }

  /**
   * Generates a 19-character high-entropy passphrase (4 groups of 4 random characters,
   * ~92 bits of entropy) using SecureRandom and an unambiguous character set.
   */
  fun generateStrongPassphrase(): String {
    val rng = SecureRandom()
    return (0 until 4).joinToString("-") {
      buildString(4) {
        repeat(4) {
          append(GENERATED_ALPHABET[rng.nextInt(GENERATED_ALPHABET.length)])
        }
      }
    }
  }

  private fun buildAad(format: String, createdAtMillis: Long, projectCount: Int): ByteArray =
    "$format|$createdAtMillis|$projectCount".toByteArray(Charsets.UTF_8)

  private fun deriveAesKeyBytes(passphrase: String, salt: ByteArray, iterations: Int): ByteArray {
    val chars = passphrase.toCharArray()
    val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
    return try {
      val factory = SecretKeyFactory.getInstance(KDF_NAME)
      factory.generateSecret(spec).encoded
    } finally {
      spec.clearPassword()
      Arrays.fill(chars, '\u0000')
    }
  }
}
