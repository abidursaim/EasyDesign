package com.example.ui.panels

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.BackupCrypto
import com.example.data.BackupInspection
import com.example.data.PassphraseStrength
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.ClearanceRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Encryption passphrase setup dialog shown every time a backup is saved/shared/copied/snapshotted
 * with encryption enabled. Allows revealing or viewing a generated passphrase STRICTLY ONCE before
 * locking visibility forever.
 */
@Composable
fun EncryptBackupDialog(
  actionLabel: String,
  projectCount: Int,
  isBusy: Boolean = false,
  errorMessage: String? = null,
  onConfirm: (passphrase: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var passphrase by remember { mutableStateOf("") }
  var confirmPass by remember { mutableStateOf("") }
  var hasRevealedOnce by remember { mutableStateOf(false) }
  var isCurrentlyRevealed by remember { mutableStateOf(false) }
  var savedAck by remember { mutableStateOf(false) }
  var copiedNotice by remember { mutableStateOf(false) }

  val strength = remember(passphrase) { BackupCrypto.evaluatePassphraseStrength(passphrase) }
  val meetsMinLen = passphrase.length >= BackupCrypto.MIN_PASSPHRASE_LENGTH
  val matchesConfirm = passphrase.isNotEmpty() && passphrase == confirmPass
  val canConfirm = meetsMinLen && matchesConfirm && savedAck && !isBusy

  val strengthColor =
    when (strength) {
      PassphraseStrength.TOO_SHORT -> MaterialTheme.colorScheme.onSurfaceVariant
      PassphraseStrength.WEAK -> ClearanceRed
      PassphraseStrength.FAIR -> ClearanceAmber
      PassphraseStrength.GOOD -> MaterialTheme.colorScheme.primary
      PassphraseStrength.STRONG -> ClearanceGreen
    }

  AlertDialog(
    onDismissRequest = {
      if (!isBusy) {
        passphrase = ""
        confirmPass = ""
        onDismiss()
      }
    },
    icon = {
      Icon(
        Icons.Default.Lock,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = { Text("Encrypt Backup") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          "Set a passphrase to lock $projectCount project${if (projectCount == 1) "" else "s"} with AES-256-GCM (210k PBKDF2). You can view the passphrase only once.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // One-time reveal banner / box when currently revealed
        if (isCurrentlyRevealed && passphrase.isNotEmpty()) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = ClearanceAmber.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, ClearanceAmber.copy(alpha = 0.6f)),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                "ONE-TIME VIEW — SAVE NOW",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = ClearanceAmber,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = passphrase,
                  style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("EasyDesign Backup Passphrase", passphrase))
                    copiedNotice = true
                  },
                  modifier = Modifier.testTag("encrypt_dialog_copy_pass"),
                ) {
                  Icon(
                    Icons.Default.ContentCopy,
                    contentDescription = "Copy passphrase",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  if (copiedNotice) "Copied! Hide when saved." else "Once hidden, it cannot be viewed again.",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (copiedNotice) ClearanceGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                  onClick = {
                    isCurrentlyRevealed = false
                    copiedNotice = false
                  },
                  modifier = Modifier.testTag("encrypt_dialog_hide_pass"),
                ) {
                  Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Hide Now", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        }

        // Passphrase input (always masked once locked after one-time view)
        OutlinedTextField(
          value = passphrase,
          onValueChange = { next ->
            if (isCurrentlyRevealed && next != passphrase) {
              // Keep editing clean without re-locking unexpectedly while still typing
            }
            passphrase = next
            copiedNotice = false
          },
          label = { Text("Passphrase (min ${BackupCrypto.MIN_PASSPHRASE_LENGTH} chars)") },
          singleLine = true,
          enabled = !isBusy,
          visualTransformation = PasswordVisualTransformation(),
          modifier = Modifier.fillMaxWidth().testTag("encrypt_dialog_passphrase_input"),
        )

        // Strength meter
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
          LinearProgressIndicator(
            progress = { strength.score / 4f },
            color = strengthColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(5.dp),
          )
          Text(
            text = "Strength: ${strength.label}",
            style = MaterialTheme.typography.labelSmall,
            color = strengthColor,
          )
        }

        OutlinedTextField(
          value = confirmPass,
          onValueChange = { confirmPass = it },
          label = { Text("Confirm Passphrase") },
          singleLine = true,
          enabled = !isBusy,
          isError = confirmPass.isNotEmpty() && !matchesConfirm,
          supportingText =
            if (confirmPass.isNotEmpty() && !matchesConfirm) {
              { Text("Passphrases do not match") }
            } else {
              null
            },
          visualTransformation = PasswordVisualTransformation(),
          modifier = Modifier.fillMaxWidth().testTag("encrypt_dialog_confirm_input"),
        )

        // Generate strong passphrase OR strictly one-time Show Once button
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              val generated = BackupCrypto.generateStrongPassphrase()
              passphrase = generated
              confirmPass = generated
              hasRevealedOnce = true
              isCurrentlyRevealed = true
              savedAck = false
              copiedNotice = false
            },
            enabled = !isBusy,
            modifier = Modifier.weight(1f).testTag("encrypt_dialog_generate_button"),
          ) {
            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Generate", maxLines = 1)
          }

          OutlinedButton(
            onClick = {
              if (!hasRevealedOnce && passphrase.isNotEmpty()) {
                hasRevealedOnce = true
                isCurrentlyRevealed = true
              } else if (isCurrentlyRevealed) {
                isCurrentlyRevealed = false
                copiedNotice = false
              }
            },
            enabled = !isBusy && passphrase.isNotEmpty() && (!hasRevealedOnce || isCurrentlyRevealed),
            modifier = Modifier.weight(1f).testTag("encrypt_dialog_reveal_once_button"),
          ) {
            Icon(
              if (isCurrentlyRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text =
                when {
                  isCurrentlyRevealed -> "Hide"
                  hasRevealedOnce -> "Viewed"
                  else -> "Show Once"
                },
              maxLines = 1,
            )
          }
        }

        // Required lockout prevention checkbox
        Surface(
          onClick = { if (!isBusy) savedAck = !savedAck },
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth().testTag("encrypt_dialog_ack_checkbox"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = savedAck,
              onCheckedChange = { if (!isBusy) savedAck = it },
              enabled = !isBusy,
            )
            Text(
              "I saved this passphrase safely. Lost passphrases cannot be recovered.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        errorMessage?.let { err ->
          Text(err, style = MaterialTheme.typography.bodySmall, color = ClearanceRed)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          // Immediately hide before running encryption
          isCurrentlyRevealed = false
          val secret = passphrase
          onConfirm(secret)
        },
        enabled = canConfirm,
        modifier = Modifier.testTag("encrypt_dialog_confirm_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(Modifier.width(6.dp))
        }
        Text(if (isBusy) "Encrypting..." else actionLabel)
      }
    },
    dismissButton = {
      TextButton(
        onClick = {
          passphrase = ""
          confirmPass = ""
          onDismiss()
        },
        enabled = !isBusy,
      ) {
        Text("Cancel")
      }
    },
  )
}

/**
 * Unified authentication & confirmation dialog required before ANY backup restore
 * (encrypted file/paste/snapshot OR plain JSON file/paste/snapshot).
 */
@Composable
fun RestoreAuthDialog(
  title: String,
  inspection: BackupInspection,
  deviceLockAvailable: Boolean,
  isBusy: Boolean = false,
  errorMessage: String? = null,
  onAuthenticateWithDeviceLock: () -> Unit,
  onConfirmRestore: (passphrase: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var passphrase by remember { mutableStateOf("") }
  var showPass by remember { mutableStateOf(false) }
  var confirmOverwrite by remember { mutableStateOf(false) }
  var failedAttempts by remember { mutableIntStateOf(0) }
  var cooldownSec by remember { mutableIntStateOf(0) }

  // Increment failed attempts counter when a new decryption error arrives
  LaunchedEffect(errorMessage) {
    if (errorMessage != null && inspection.isEncrypted) {
      failedAttempts++
      if (failedAttempts >= 5) {
        cooldownSec = 5
        failedAttempts = 0
      }
    }
  }

  LaunchedEffect(cooldownSec) {
    if (cooldownSec > 0) {
      delay(1_000L)
      cooldownSec--
    }
  }

  val formattedDate =
    remember(inspection.createdAtMillis) {
      SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()).format(Date(inspection.createdAtMillis))
    }

  val canRestore =
    if (inspection.isEncrypted) {
      passphrase.isNotEmpty() && !isBusy && cooldownSec == 0
    } else {
      confirmOverwrite && !isBusy
    }

  AlertDialog(
    onDismissRequest = {
      if (!isBusy) {
        passphrase = ""
        onDismiss()
      }
    },
    icon = {
      Icon(
        if (inspection.isEncrypted) Icons.Default.Lock else Icons.Default.Security,
        contentDescription = null,
        tint = if (inspection.isEncrypted) ClearanceGreen else MaterialTheme.colorScheme.primary,
      )
    },
    title = { Text(if (inspection.isEncrypted) "Authenticate & Decrypt" else "Confirm Restore") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Backup Summary Card
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          border =
            BorderStroke(
              1.dp,
              if (inspection.isEncrypted) ClearanceGreen.copy(alpha = 0.5f)
              else MaterialTheme.colorScheme.outline,
            ),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
              "${inspection.projectCount} project${if (inspection.projectCount == 1) "" else "s"} · $formattedDate",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                if (inspection.isEncrypted) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = if (inspection.isEncrypted) ClearanceGreen else ClearanceAmber,
              )
              Text(
                if (inspection.isEncrypted) {
                  "${inspection.cipher ?: "AES-256-GCM"} Encrypted (v${inspection.version})"
                } else {
                  "Unencrypted Plain Backup"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (inspection.isEncrypted) ClearanceGreen else ClearanceAmber,
              )
            }
          }
        }

        if (inspection.isEncrypted) {
          Text(
            "Enter the passphrase used when creating this backup. A safety snapshot of your current workspace will be saved first.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = passphrase,
            onValueChange = { passphrase = it },
            label = { Text("Backup Passphrase") },
            singleLine = true,
            enabled = !isBusy && cooldownSec == 0,
            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showPass = !showPass }) {
                Icon(
                  if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (showPass) "Hide passphrase" else "Show passphrase",
                )
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("restore_auth_passphrase_input"),
          )
          if (cooldownSec > 0) {
            Text(
              "Too many wrong attempts. Try again in ${cooldownSec}s.",
              style = MaterialTheme.typography.bodySmall,
              color = ClearanceAmber,
            )
          }
        } else {
          Text(
            if (deviceLockAvailable) {
              "This will replace your current workspace. A safety snapshot is saved automatically first. Verify with your device lock to continue."
            } else {
              "This will replace your current workspace. A safety snapshot of your existing projects will be saved automatically first."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (!deviceLockAvailable) {
            Surface(
              onClick = { if (!isBusy) confirmOverwrite = !confirmOverwrite },
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth().testTag("restore_plain_confirm_checkbox"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Checkbox(
                  checked = confirmOverwrite,
                  onCheckedChange = { if (!isBusy) confirmOverwrite = it },
                  enabled = !isBusy,
                )
                Text(
                  "I confirm replacing the current workspace with this backup.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }

        errorMessage?.let { err ->
          Text(err, style = MaterialTheme.typography.bodySmall, color = ClearanceRed)
        }
      }
    },
    confirmButton = {
      if (!inspection.isEncrypted && deviceLockAvailable) {
        Button(
          onClick = onAuthenticateWithDeviceLock,
          enabled = !isBusy,
          modifier = Modifier.testTag("restore_auth_device_lock_button"),
        ) {
          Text(if (isBusy) "Restoring..." else "Verify & Restore")
        }
      } else {
        Button(
          onClick = { onConfirmRestore(passphrase) },
          enabled = canRestore,
          modifier = Modifier.testTag("restore_auth_confirm_button"),
        ) {
          if (isBusy) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.width(6.dp))
          }
          Text(if (isBusy) "Decrypting..." else if (inspection.isEncrypted) "Unlock & Restore" else "Restore Backup")
        }
      }
    },
    dismissButton = {
      TextButton(
        onClick = {
          passphrase = ""
          onDismiss()
        },
        enabled = !isBusy,
      ) {
        Text("Cancel")
      }
    },
  )
}

