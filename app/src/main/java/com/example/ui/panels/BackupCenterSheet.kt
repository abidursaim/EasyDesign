package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.BackupCrypto
import com.example.model.AutoBackupConfig
import com.example.model.BackupSnapshotMeta
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.ClearanceRed
import com.example.ui.theme.VermilionAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupCenterSheetContent(
  encryptionEnabled: Boolean,
  autoBackupConfig: AutoBackupConfig,
  snapshots: List<BackupSnapshotMeta>,
  projectCount: Int,
  onToggleEncryption: (Boolean) -> Unit,
  onToggleAutoBackup: (Boolean) -> Unit,
  onSetAutoBackupInterval: (Int) -> Unit,
  onSetAutoBackupKeepMax: (Int) -> Unit,
  onPickAutoBackupFolder: () -> Unit,
  onClearAutoBackupFolder: () -> Unit,
  onRunAutoBackupNow: () -> Unit,
  onExportBackupFile: (encrypt: Boolean, passphrase: String) -> Unit,
  onShareBackupFile: (encrypt: Boolean, passphrase: String) -> Unit,
  onSaveSnapshot: (label: String, encrypt: Boolean, passphrase: String) -> Unit,
  onCopyBackupText: (encrypt: Boolean, passphrase: String) -> Unit,
  onImportBackupFile: () -> Unit,
  onRestorePastedText: (rawText: String, passphrase: String) -> Result<String>,
  onRestoreSnapshot: (snapshotId: String, passphrase: String) -> Result<String>,
  onDeleteSnapshot: (String) -> Unit,
  onClose: () -> Unit,
) {
  var passphrase by remember { mutableStateOf("") }
  var showPassphrase by remember { mutableStateOf(false) }
  var snapshotLabel by remember { mutableStateOf("") }
  var feedbackMsg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

  var showPasteDialog by remember { mutableStateOf(false) }
  var decryptPromptSnapshot by remember { mutableStateOf<BackupSnapshotMeta?>(null) }

  val canProceedWithKey = !encryptionEnabled || passphrase.length >= 4

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(max = 640.dp)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text("Backup & Encryption Center", style = MaterialTheme.typography.titleMedium)
        Text(
          "Backs up all $projectCount projects & presets",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
        Icon(Icons.Default.Close, contentDescription = "Close Backup Center")
      }
    }

    // Encryption Toggle Card
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
      border =
        BorderStroke(
          1.dp,
          if (encryptionEnabled) ClearanceGreen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline,
        ),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              if (encryptionEnabled) Icons.Default.Lock else Icons.Default.LockOpen,
              contentDescription = null,
              tint = if (encryptionEnabled) ClearanceGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column {
              Text("AES-256-GCM Encryption", style = MaterialTheme.typography.titleSmall)
              Text(
                if (encryptionEnabled) "PBKDF2-HMAC-SHA256 locked backup"
                else "Unencrypted plain JSON backup",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Switch(
            checked = encryptionEnabled,
            onCheckedChange = {
              onToggleEncryption(it)
              feedbackMsg = null
            },
            modifier = Modifier.testTag("backup_encryption_toggle"),
          )
        }

        if (encryptionEnabled) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OutlinedTextField(
              value = passphrase,
              onValueChange = {
                passphrase = it
                feedbackMsg = null
              },
              label = { Text("Backup Passphrase (min 4 chars)") },
              singleLine = true,
              visualTransformation = if (showPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(onClick = { showPassphrase = !showPassphrase }) {
                  Icon(
                    if (showPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = "Toggle passphrase",
                  )
                }
              },
              modifier = Modifier.weight(1f).testTag("backup_passphrase_input"),
            )
            OutlinedButton(
              onClick = { passphrase = BackupCrypto.generateStrongPassphrase() },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.height(54.dp),
            ) {
              Text("Generate")
            }
          }
        }
      }
    }

    // Auto-Backup Card
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
      border =
        BorderStroke(
          1.dp,
          if (autoBackupConfig.enabled) VermilionAccent.copy(alpha = 0.5f)
          else MaterialTheme.colorScheme.outline,
        ),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              Icons.Default.AutoMode,
              contentDescription = null,
              tint = if (autoBackupConfig.enabled) VermilionAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column {
              val destLabel =
                if (autoBackupConfig.folderUri.isNotBlank()) autoBackupConfig.folderLabel.ifBlank { "Custom Folder" }
                else "Local Vault"
              Text("Auto-Backup ($destLabel)", style = MaterialTheme.typography.titleSmall)
              val lastRunText =
                if (autoBackupConfig.lastBackupMillis > 0L) {
                  val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                  "Last saved ${fmt.format(Date(autoBackupConfig.lastBackupMillis))}"
                } else {
                  "Saves plain JSON restore points automatically"
                }
              Text(
                lastRunText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Switch(
            checked = autoBackupConfig.enabled,
            onCheckedChange = onToggleAutoBackup,
            modifier = Modifier.testTag("auto_backup_toggle"),
          )
        }

        // Folder destination selector (always accessible so user can choose before enabling)
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Default.FolderOpen,
              contentDescription = null,
              tint = if (autoBackupConfig.folderUri.isNotBlank()) VermilionAccent else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Backup Folder",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text =
                  if (autoBackupConfig.folderUri.isNotBlank()) {
                    autoBackupConfig.folderLabel.ifBlank { "Selected Folder" }
                  } else {
                    "App Storage (Local Vault)"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
              )
            }
            if (autoBackupConfig.folderUri.isNotBlank()) {
              IconButton(
                onClick = onClearAutoBackupFolder,
                modifier = Modifier.testTag("auto_backup_clear_folder_button"),
              ) {
                Icon(
                  Icons.Default.Close,
                  contentDescription = "Use app storage instead",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            OutlinedButton(
              onClick = onPickAutoBackupFolder,
              shape = RoundedCornerShape(50),
              modifier = Modifier.testTag("auto_backup_pick_folder_button"),
            ) {
              Text(
                if (autoBackupConfig.folderUri.isNotBlank()) "Change" else "Choose",
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }

        if (autoBackupConfig.enabled) {
          Text("Frequency", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          val intervalOptions = listOf(0 to "Every change", 5 to "5 min", 15 to "15 min", 60 to "1 hour")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            intervalOptions.forEach { (mins, label) ->
              FilterChip(
                selected = autoBackupConfig.intervalMinutes == mins,
                onClick = { onSetAutoBackupInterval(mins) },
                label = { Text(label) },
                modifier = Modifier.testTag("auto_backup_interval_$mins"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text("Keep last", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              listOf(5, 10, 20).forEach { count ->
                FilterChip(
                  selected = autoBackupConfig.keepMaxCount == count,
                  onClick = { onSetAutoBackupKeepMax(count) },
                  label = { Text("$count") },
                )
              }
            }
            OutlinedButton(
              onClick = onRunAutoBackupNow,
              shape = RoundedCornerShape(50),
              modifier = Modifier.testTag("auto_backup_now_button"),
            ) {
              Text("Run Now", style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }

    feedbackMsg?.let { (ok, text) ->
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = (if (ok) ClearanceGreen else ClearanceRed).copy(alpha = 0.12f),
      ) {
        Text(
          text,
          style = MaterialTheme.typography.bodySmall,
          color = if (ok) ClearanceGreen else ClearanceRed,
          modifier = Modifier.fillMaxWidth().padding(10.dp),
        )
      }
    }

    // Multiple Ways of Backup
    Text("Backup Methods", style = MaterialTheme.typography.titleSmall)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Button(
        onClick = {
          if (!canProceedWithKey) {
            feedbackMsg = false to "Enter at least 4 characters for encryption passphrase"
          } else {
            onExportBackupFile(encryptionEnabled, passphrase)
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
        modifier = Modifier.weight(1f).testTag("backup_save_file_button"),
      ) {
        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
        Spacer(Modifier.width(6.dp))
        Text("Save File", color = Color.White)
      }

      OutlinedButton(
        onClick = {
          if (!canProceedWithKey) {
            feedbackMsg = false to "Enter at least 4 characters for encryption passphrase"
          } else {
            onShareBackupFile(encryptionEnabled, passphrase)
          }
        },
        modifier = Modifier.weight(1f).testTag("backup_share_button"),
      ) {
        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Share File")
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = {
          if (!canProceedWithKey) {
            feedbackMsg = false to "Enter at least 4 characters for encryption passphrase"
          } else {
            onCopyBackupText(encryptionEnabled, passphrase)
            feedbackMsg = true to "Copied ${if (encryptionEnabled) "encrypted" else "plain"} backup to clipboard"
          }
        },
        modifier = Modifier.weight(1f).testTag("backup_copy_button"),
      ) {
        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Copy Code")
      }

      OutlinedButton(
        onClick = onImportBackupFile,
        modifier = Modifier.weight(1f).testTag("backup_import_file_button"),
      ) {
        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Import File")
      }
    }

    OutlinedButton(
      onClick = { showPasteDialog = true },
      modifier = Modifier.fillMaxWidth().testTag("backup_paste_button"),
    ) {
      Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("Restore from Pasted Backup Code")
    }

    HorizontalDivider()

    // Device Snapshot Vault (Way 3)
    Text("Device Snapshot Vault", style = MaterialTheme.typography.titleSmall)
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = snapshotLabel,
        onValueChange = { snapshotLabel = it },
        placeholder = { Text("Snapshot label (e.g. Before remodel)") },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("snapshot_label_input"),
      )
      Button(
        onClick = {
          if (!canProceedWithKey) {
            feedbackMsg = false to "Enter at least 4 characters for encryption passphrase"
          } else {
            onSaveSnapshot(snapshotLabel, encryptionEnabled, passphrase)
            snapshotLabel = ""
            feedbackMsg = true to "Saved snapshot to device vault"
          }
        },
        modifier = Modifier.height(52.dp).testTag("save_snapshot_button"),
      ) {
        Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Save")
      }
    }

    if (snapshots.isEmpty()) {
      Text(
        "No local snapshots saved yet. Tap Save to store a quick restore point on this device.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        snapshots.forEach { snap ->
          val timeStr = remember(snap.timestampMillis) {
            SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(snap.timestampMillis))
          }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                if (snap.encrypted) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = null,
                tint = if (snap.encrypted) ClearanceGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(snap.label, style = MaterialTheme.typography.titleSmall)
                val kindTag = if (snap.isAuto) "Auto · " else ""
                Text(
                  "$kindTag${if (snap.encrypted) "AES-256" else "Plain"} · ${snap.projectCount} projects · $timeStr",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = {
                  if (snap.encrypted) {
                    decryptPromptSnapshot = snap
                  } else {
                    onRestoreSnapshot(snap.id, "").fold(
                      onSuccess = { feedbackMsg = true to it },
                      onFailure = { feedbackMsg = false to (it.message ?: "Restore failed") },
                    )
                  }
                },
                modifier = Modifier.size(40.dp).testTag("restore_snapshot_${snap.id}"),
              ) {
                Icon(Icons.Default.Restore, contentDescription = "Restore snapshot")
              }
              IconButton(
                onClick = { onDeleteSnapshot(snap.id) },
                modifier = Modifier.size(36.dp),
              ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete snapshot", tint = ClearanceRed)
              }
            }
          }
        }
      }
    }
  }

  decryptPromptSnapshot?.let { snap ->
    var keyInput by remember(snap.id) { mutableStateOf("") }
    var err by remember(snap.id) { mutableStateOf<String?>(null) }
    AlertDialog(
      onDismissRequest = { decryptPromptSnapshot = null },
      title = { Text("Decrypt Snapshot") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Enter the passphrase used to encrypt \"${snap.label}\":")
          OutlinedTextField(
            value = keyInput,
            onValueChange = {
              keyInput = it
              err = null
            },
            label = { Text("Passphrase") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
          )
          err?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ClearanceRed) }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onRestoreSnapshot(snap.id, keyInput).fold(
              onSuccess = { msg ->
                feedbackMsg = true to msg
                decryptPromptSnapshot = null
              },
              onFailure = { e -> err = e.message ?: "Decryption failed" },
            )
          }
        ) {
          Text("Decrypt & Restore")
        }
      },
      dismissButton = {
        TextButton(onClick = { decryptPromptSnapshot = null }) { Text("Cancel") }
      },
    )
  }

  if (showPasteDialog) {
    var pastedText by remember { mutableStateOf("") }
    var pastePassphrase by remember { mutableStateOf("") }
    var pasteErr by remember { mutableStateOf<String?>(null) }
    val needsPassphrase =
      remember(pastedText) {
        runCatching { BackupCrypto.inspectBackup(pastedText).isEncrypted }.getOrDefault(false)
      }
    AlertDialog(
      onDismissRequest = { showPasteDialog = false },
      title = { Text("Restore from Backup Code") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = pastedText,
            onValueChange = {
              pastedText = it
              pasteErr = null
            },
            label = { Text("Paste JSON / Encrypted Backup") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth(),
          )
          if (needsPassphrase) {
            OutlinedTextField(
              value = pastePassphrase,
              onValueChange = {
                pastePassphrase = it
                pasteErr = null
              },
              label = { Text("Decryption Passphrase") },
              singleLine = true,
              visualTransformation = PasswordVisualTransformation(),
              modifier = Modifier.fillMaxWidth(),
            )
          }
          pasteErr?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ClearanceRed) }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onRestorePastedText(pastedText, pastePassphrase).fold(
              onSuccess = { msg ->
                feedbackMsg = true to msg
                showPasteDialog = false
              },
              onFailure = { e -> pasteErr = e.message ?: "Invalid backup code" },
            )
          },
          enabled = pastedText.isNotBlank(),
        ) {
          Text("Restore")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") }
      },
    )
  }
}
