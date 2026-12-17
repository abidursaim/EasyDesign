package com.example.data

import android.util.Base64
import java.security.SecureRandom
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
)

object BackupCrypto {
  private const val BACKUP_FORMAT_V2 = "easydesign-backup-v2"
  private const val LEGACY_BACKUP_FORMAT_V2 = "plancraft-backup-v2"
  private const val CIPHER_NAME = "AES-256-GCM"
  private const val KDF_NAME = "PBKDF2WithHmacSHA256"
  private const val ITERATIONS = 120_000
  private const val KEY_LENGTH_BITS = 256
  private const val SALT_BYTES = 16
  private const val IV_BYTES = 12
  private const val GCM_TAG_BITS = 128

  fun packBackup(
    plainPayloadJson: String,
    encrypt: Boolean,
    passphrase: String,
    projectCount: Int,
    timestampMillis: Long = System.currentTimeMillis(),
  ): String {
    val envelope = JSONObject()
    envelope.put("format", BACKUP_FORMAT_V2)
    envelope.put("createdAtMillis", timestampMillis)
    envelope.put("projectCount", projectCount)

    if (!encrypt) {
      envelope.put("encrypted", false)
      envelope.put("payload", JSONObject(plainPayloadJson))
      return envelope.toString(2)
    }

    require(passphrase.length >= 4) { "Passphrase must be at least 4 characters" }

    val random = SecureRandom()
    val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
    val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
    val key = deriveAesKey(passphrase, salt, ITERATIONS)

    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
    val ciphertext = cipher.doFinal(plainPayloadJson.toByteArray(Charsets.UTF_8))

    envelope.put("encrypted", true)
    envelope.put("cipher", CIPHER_NAME)
    envelope.put("kdf", KDF_NAME)
    envelope.put("iterations", ITERATIONS)
    envelope.put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
    envelope.put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
    envelope.put("payload", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
    return envelope.toString(2)
  }

  fun inspectBackup(rawText: String): BackupInspection {
    val root = JSONObject(rawText.trim())
    val format = root.optString("format", "")
    val isV2Format = format == BACKUP_FORMAT_V2 || format == LEGACY_BACKUP_FORMAT_V2
    return if (isV2Format) {
      BackupInspection(
        format = format,
        isEncrypted = root.optBoolean("encrypted", false),
        projectCount = root.optInt("projectCount", 1),
        createdAtMillis = root.optLong("createdAtMillis", System.currentTimeMillis()),
        cipher = root.optString("cipher").ifBlank { null },
      )
    } else {
      val projectsArr = root.optJSONArray("projects")
      BackupInspection(
        format = format.ifBlank { "easydesign-layout-v1" },
        isEncrypted = false,
        projectCount = projectsArr?.length() ?: 1,
        createdAtMillis = System.currentTimeMillis(),
        cipher = null,
      )
    }
  }

  fun unpackBackup(rawText: String, passphrase: String): String {
    val root = JSONObject(rawText.trim())
    val format = root.optString("format", "")
    if (format != BACKUP_FORMAT_V2 && format != LEGACY_BACKUP_FORMAT_V2) {
      // Plain workspace or legacy v1 layout JSON
      return root.toString()
    }

    val isEncrypted = root.optBoolean("encrypted", false)
    if (!isEncrypted) {
      val payloadObj = root.optJSONObject("payload")
        ?: throw IllegalArgumentException("Backup payload is missing")
      return payloadObj.toString()
    }

    require(passphrase.isNotEmpty()) { "Passphrase is required to decrypt this backup" }

    val iterations = root.optInt("iterations", ITERATIONS).coerceIn(10_000, 500_000)
    val salt = Base64.decode(root.getString("salt"), Base64.DEFAULT)
    val iv = Base64.decode(root.getString("iv"), Base64.DEFAULT)
    val ciphertext = Base64.decode(root.getString("payload"), Base64.DEFAULT)
    val key = deriveAesKey(passphrase, salt, iterations)

    return try {
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
      val plainBytes = cipher.doFinal(ciphertext)
      String(plainBytes, Charsets.UTF_8)
    } catch (_: Exception) {
      throw IllegalArgumentException("Incorrect passphrase or corrupted encrypted backup")
    }
  }

  fun generateStrongPassphrase(): String {
    val words = listOf("arch", "plan", "beam", "grid", "loft", "studio", "oak", "door", "axis", "scale")
    val rng = SecureRandom()
    val w1 = words[rng.nextInt(words.size)]
    val w2 = words[rng.nextInt(words.size)]
    val num = 100 + rng.nextInt(900)
    return "$w1-$w2-$num"
  }

  private fun deriveAesKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
    val factory = SecretKeyFactory.getInstance(KDF_NAME)
    val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
    val secret = factory.generateSecret(spec)
    return SecretKeySpec(secret.encoded, "AES")
  }
}
