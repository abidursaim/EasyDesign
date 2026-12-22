package com.example.ui.panels

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BackupInspection
import com.example.model.AutoBackupConfig
import com.example.model.BackupSnapshotMeta
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.ClearanceRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class BackupTab(val label: String) {
  BACKUP("Backup"),
  RESTORE("Restore"),
  AUTO("Auto"),
}

private enum class PendingEncryptAction(val label: String) {
  SAVE_FILE("Encrypt & Save"),
  SHARE_FILE("Encrypt & Share"),
  SAVE_SNAPSHOT("Encrypt & Save"),
}

private data class PendingSnapshotRestore(
  val meta: BackupSnapshotMeta,
  val inspection: BackupInspection,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupCenterSheetContent(
  encryptionEnabled: Boolean,
  autoBackupConfig: AutoBackupConfig,
  snapshots: List<BackupSnapshotMeta>,
  projectCount: Int,
  deviceLockAvailable: Boolean,
  onToggleEncryption: (Boolean) -> Unit,
  onToggleAutoBackup: (Boolean) -> Unit,
  onSetAutoBackupInterval: (Int) -> Unit,
  onSetAutoBackupKeepMax: (Int) -> Unit,
  onPickAutoBackupFolder: () -> Unit,
  onClearAutoBackupFolder: () -> Unit,
  onRunAutoBackupNow: () -> Unit,
  onExportBackupFile: (encrypt: Boolean, passphrase: String, onDone: (Result<Unit>) -> Unit) -> Unit,
  onShareBackupFile: (encrypt: Boolean, passphrase: String, onDone: (Result<Unit>) -> Unit) -> Unit,
  onSaveSnapshot: (label: String, encrypt: Boolean, passphrase: String, onDone: (Result<BackupSnapshotMeta>) -> Unit) -> Unit,
  onImportBackupFile: () -> Unit,
  onInspectSnapshot: (snapshotId: String) -> Result<BackupInspection>,
  onRestoreSnapshot: (snapshotId: String, passphrase: String, onDone: (Result<String>) -> Unit) -> Unit,
  onRequestDeviceAuth: (onAuthenticated: () -> Unit, onError: (String) -> Unit) -> Unit,
  onDeleteSnapshot: (String) -> Unit,
  onClose: () -> Unit,
) {
  var activeTab by remember { mutableStateOf(BackupTab.BACKUP) }
  var snapshotLabel by remember { mutableStateOf("") }
  var feedbackMsg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

  var pendingEncryptAction by remember { mutableStateOf<PendingEncryptAction?>(null) }
  var pendingEncryptLabel by remember { mutableStateOf("") }
  var encryptBusy by remember { mutableStateOf(false) }
  var encryptErr by remember { mutableStateOf<String?>(null) }

  var pendingRestore by remember { mutableStateOf<PendingSnapshotRestore?>(null) }
  var restoreBusy by remember { mutableStateOf(false) }
  var restoreErr by remember { mutableStateOf<String?>(null) }

  fun triggerBackupAction(action: PendingEncryptAction) {
    feedbackMsg = null
    if (encryptionEnabled) {
      pendingEncryptLabel = snapshotLabel
      encryptErr = null
      pendingEncryptAction = action
    } else {
      when (action) {
        PendingEncryptAction.SAVE_FILE -> {
          onExportBackupFile(false, "") { res ->
            res.onFailure { feedbackMsg = false to (it.message ?: "Save failed") }
          }
        }
        PendingEncryptAction.SHARE_FILE -> {
          onShareBackupFile(false, "") { res ->
            res.onFailure { feedbackMsg = false to (it.message ?: "Share failed") }
          }
        }
        PendingEncryptAction.SAVE_SNAPSHOT -> {
          onSaveSnapshot(snapshotLabel, false, "") { res ->
            res.fold(
              onSuccess = { meta ->
                snapshotLabel = ""
                feedbackMsg = true to "Saved snapshot: ${meta.label}"
              },
              onFailure = { feedbackMsg = false to (it.message ?: "Snapshot failed") },
            )
          }
        }
      }
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
  ) {
    // Sticky accessible header
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          Icons.Default.Security,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Backup & Restore",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          modifier = Modifier.semantics { heading() },
        )
        val projLabel = "$projectCount project${if (projectCount == 1) "" else "s"}"
        val modeLabel = if (encryptionEnabled) "AES-256 encrypted" else "Plain JSON"
        Text(
          text = "$projLabel · $modeLabel",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(onClick = onClose, modifier = Modifier.testTag("backup_close_button")) {
        Icon(Icons.Default.Close, contentDescription = "Close Backup and Restore")
      }
    }

    // Accessible segmented 3-tab switcher (48dp touch targets)
    Surface(
      shape = RoundedCornerShape(50),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        BackupTab.entries.forEach { tab ->
          val isSelected = activeTab == tab
          val tabLabel =
            if (tab == BackupTab.RESTORE && snapshots.isNotEmpty()) "${tab.label} (${snapshots.size})"
            else tab.label
          Surface(
            onClick = { activeTab = tab },
            shape = RoundedCornerShape(50),
            color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
            shadowElevation = if (isSelected) 1.dp else 0.dp,
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 48.dp)
                .semantics {
                  role = Role.Tab
                  selected = isSelected
                }
                .testTag("backup_tab_${tab.name.lowercase()}"),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
              Text(
                text = tabLabel,
                style =
                  MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                  ),
                color =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    Spacer(Modifier.height(10.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

    // Scrollable tab content
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 280.dp, max = 520.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Live inline status banner (success / error)
      AnimatedVisibility(visible = feedbackMsg != null) {
        feedbackMsg?.let { (ok, text) ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = (if (ok) ClearanceGreen else ClearanceRed).copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = if (ok) ClearanceGreen else ClearanceRed,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (ok) ClearanceGreen else ClearanceRed,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = { feedbackMsg = null }) {
                Icon(
                  Icons.Default.Close,
                  contentDescription = "Dismiss message",
                  modifier = Modifier.size(16.dp),
                  tint = if (ok) ClearanceGreen else ClearanceRed,
                )
              }
            }
          }
        }
      }

      AnimatedContent(
        targetState = activeTab,
        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
        label = "backup_tab_transition",
      ) { tab ->
        when (tab) {
          BackupTab.BACKUP -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              // Compact status pills row
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                StatusBadgePill(
                  icon = if (encryptionEnabled) Icons.Default.Lock else Icons.Default.LockOpen,
                  label = if (encryptionEnabled) "Encrypted" else "Plain JSON",
                  tint = if (encryptionEnabled) ClearanceGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.weight(1f),
                )
                StatusBadgePill(
                  icon = Icons.Default.AutoMode,
                  label = if (autoBackupConfig.enabled) "Auto On" else "Auto Off",
                  tint =
                    if (autoBackupConfig.enabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.weight(1f),
                )
              }

              // Primary Save File action card
              BackupActionCard(
                icon = Icons.Default.UploadFile,
                title = "Save Backup File",
                subtitle =
                  if (encryptionEnabled) "Save a password-locked .edbak file to your device"
                  else "Save a plain .json backup file to your device",
                emphasized = true,
                enabled = projectCount > 0,
                testTag = "backup_save_file_button",
                onClick = { triggerBackupAction(PendingEncryptAction.SAVE_FILE) },
              )

              // Secondary Share File action card
              BackupActionCard(
                icon = Icons.Default.Share,
                title = "Share Backup File",
                subtitle = "Send your backup to cloud drive, email, or another app",
                emphasized = false,
                enabled = projectCount > 0,
                testTag = "backup_share_button",
                onClick = { triggerBackupAction(PendingEncryptAction.SHARE_FILE) },
              )

              // Quick Local Snapshot card
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      Icons.Default.BookmarkAdd,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                    Text("Save Quick Snapshot", style = MaterialTheme.typography.titleSmall)
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    OutlinedTextField(
                      value = snapshotLabel,
                      onValueChange = { snapshotLabel = it },
                      placeholder = { Text("Label (optional)") },
                      singleLine = true,
                      modifier = Modifier.weight(1f).testTag("snapshot_label_input"),
                    )
                    Button(
                      onClick = { triggerBackupAction(PendingEncryptAction.SAVE_SNAPSHOT) },
                      enabled = projectCount > 0,
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.heightIn(min = 52.dp).testTag("save_snapshot_button"),
                    ) {
                      Text("Save")
                    }
                  }
                }
              }

              // Encryption protection toggle
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                border =
                  BorderStroke(
                    1.dp,
                    if (encryptionEnabled) ClearanceGreen.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outline,
                  ),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(36.dp)
                        .clip(CircleShape)
                        .background(
                          (if (encryptionEnabled) ClearanceGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                            .copy(alpha = 0.14f),
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      if (encryptionEnabled) Icons.Default.Lock else Icons.Default.LockOpen,
                      contentDescription = null,
                      tint =
                        if (encryptionEnabled) ClearanceGreen
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Encrypt Backups (AES-256)", style = MaterialTheme.typography.titleSmall)
                    Text(
                      if (encryptionEnabled) {
                        "Set a passphrase on each save (one-time view only)"
                      } else {
                        "Off — saves unencrypted JSON files"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
              }
            }
          }

          BackupTab.RESTORE -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              // Hero Import File card
              BackupActionCard(
                icon = Icons.Default.Download,
                title = "Import Backup File",
                subtitle = "Restore from an .edbak encrypted or .json backup file",
                emphasized = true,
                enabled = true,
                testTag = "backup_import_file_button",
                onClick = onImportBackupFile,
              )

              // Safety guarantee caption
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  Icons.Default.Security,
                  contentDescription = null,
                  tint = ClearanceGreen,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  "Every restore requires authentication and saves a safety snapshot of your current work first.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

              Text(
                text = "Saved Snapshots",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
              )

              if (snapshots.isEmpty()) {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      Icons.Default.History,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                      modifier = Modifier.size(32.dp),
                    )
                    Text(
                      "No snapshots saved yet",
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      "Save a quick restore point from the Backup tab or enable Auto-Backup.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  snapshots.forEach { snap ->
                    val timeStr = remember(snap.timestampMillis) {
                      SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(snap.timestampMillis))
                    }
                    Surface(
                      shape = RoundedCornerShape(14.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Row(
                        modifier =
                          Modifier.fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                      ) {
                        Box(
                          modifier =
                            Modifier.size(36.dp)
                              .clip(CircleShape)
                              .background(
                                (if (snap.encrypted) ClearanceGreen else MaterialTheme.colorScheme.primary)
                                  .copy(alpha = 0.14f),
                              ),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(
                            if (snap.encrypted) Icons.Default.Lock else Icons.Default.History,
                            contentDescription = null,
                            tint = if (snap.encrypted) ClearanceGreen else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                          )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = snap.label,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          val kindTag = if (snap.isAuto) "Auto · " else ""
                          val encTag = if (snap.encrypted) "AES-256" else "Plain"
                          Text(
                            text = "$kindTag$encTag · ${snap.projectCount} proj · $timeStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                        IconButton(
                          onClick = {
                            onInspectSnapshot(snap.id).fold(
                              onSuccess = { inspection ->
                                restoreErr = null
                                pendingRestore = PendingSnapshotRestore(snap, inspection)
                              },
                              onFailure = { e ->
                                feedbackMsg = false to (e.message ?: "Snapshot missing or corrupted")
                              },
                            )
                          },
                          modifier = Modifier.testTag("restore_snapshot_${snap.id}"),
                        ) {
                          Icon(
                            Icons.Default.Restore,
                            contentDescription = "Restore ${snap.label}",
                            tint = MaterialTheme.colorScheme.primary,
                          )
                        }
                        IconButton(
                          onClick = { onDeleteSnapshot(snap.id) },
                          modifier = Modifier.testTag("delete_snapshot_${snap.id}"),
                        ) {
                          Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Delete ${snap.label}",
                            tint = ClearanceRed,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          BackupTab.AUTO -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              // Enable Auto-Backup toggle card
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                border =
                  BorderStroke(
                    1.dp,
                    if (autoBackupConfig.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outline,
                  ),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(36.dp)
                        .clip(CircleShape)
                        .background(
                          (if (autoBackupConfig.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            .copy(alpha = 0.14f),
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      Icons.Default.AutoMode,
                      contentDescription = null,
                      tint =
                        if (autoBackupConfig.enabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Automatic Backups", style = MaterialTheme.typography.titleSmall)
                    val lastRunText =
                      if (autoBackupConfig.lastBackupMillis > 0L) {
                        val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                        "Last saved ${fmt.format(Date(autoBackupConfig.lastBackupMillis))}"
                      } else {
                        "Saves restore points in the background"
                      }
                    Text(
                      lastRunText,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Switch(
                    checked = autoBackupConfig.enabled,
                    onCheckedChange = onToggleAutoBackup,
                    modifier = Modifier.testTag("auto_backup_toggle"),
                  )
                }
              }

              // Backup folder picker card
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint =
                      if (autoBackupConfig.folderUri.isNotBlank()) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Destination Folder",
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
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (autoBackupConfig.folderUri.isNotBlank()) {
                    IconButton(
                      onClick = onClearAutoBackupFolder,
                      modifier = Modifier.testTag("auto_backup_clear_folder_button"),
                    ) {
                      Icon(
                        Icons.Default.Close,
                        contentDescription = "Reset to app storage",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                  OutlinedButton(
                    onClick = onPickAutoBackupFolder,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("auto_backup_pick_folder_button"),
                  ) {
                    Text(if (autoBackupConfig.folderUri.isNotBlank()) "Change" else "Choose")
                  }
                }
              }

              AnimatedVisibility(visible = autoBackupConfig.enabled) {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Text("Backup Frequency", style = MaterialTheme.typography.labelMedium)
                    val intervalOptions = listOf(0 to "Every change", 5 to "5 min", 15 to "15 min", 60 to "1 hour")
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      intervalOptions.forEach { (mins, label) ->
                        FilterChip(
                          selected = autoBackupConfig.intervalMinutes == mins,
                          onClick = { onSetAutoBackupInterval(mins) },
                          label = { Text(label) },
                          modifier = Modifier.heightIn(min = 48.dp).testTag("auto_backup_interval_$mins"),
                        )
                      }
                    }

                    Text("Keep Last Snapshots", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      listOf(5, 10, 20).forEach { count ->
                        FilterChip(
                          selected = autoBackupConfig.keepMaxCount == count,
                          onClick = { onSetAutoBackupKeepMax(count) },
                          label = { Text("$count backups") },
                          modifier = Modifier.heightIn(min = 48.dp),
                        )
                      }
                    }
                  }
                }
              }

              OutlinedButton(
                onClick = onRunAutoBackupNow,
                enabled = projectCount > 0,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("auto_backup_now_button"),
              ) {
                Icon(Icons.Default.AutoMode, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Run Auto-Backup Now")
              }
            }
          }
        }
      }
    }
  }

  // Dedicated Encryption Setup Dialog (strict one-time passphrase view)
  pendingEncryptAction?.let { action ->
    EncryptBackupDialog(
      actionLabel = action.label,
      projectCount = projectCount,
      isBusy = encryptBusy,
      errorMessage = encryptErr,
      onDismiss = {
        if (!encryptBusy) {
          pendingEncryptAction = null
          encryptErr = null
        }
      },
      onConfirm = { pass ->
        encryptBusy = true
        encryptErr = null
        when (action) {
          PendingEncryptAction.SAVE_FILE -> {
            onExportBackupFile(true, pass) { res ->
              encryptBusy = false
              res.fold(
                onSuccess = {
                  pendingEncryptAction = null
                  feedbackMsg = true to "Encrypted backup ready — choose where to save"
                },
                onFailure = { encryptErr = it.message ?: "Encryption failed" },
              )
            }
          }
          PendingEncryptAction.SHARE_FILE -> {
            onShareBackupFile(true, pass) { res ->
              encryptBusy = false
              res.fold(
                onSuccess = {
                  pendingEncryptAction = null
                  feedbackMsg = true to "Encrypted backup ready to share"
                },
                onFailure = { encryptErr = it.message ?: "Encryption failed" },
              )
            }
          }
          PendingEncryptAction.SAVE_SNAPSHOT -> {
            onSaveSnapshot(pendingEncryptLabel, true, pass) { res ->
              encryptBusy = false
              res.fold(
                onSuccess = { meta ->
                  pendingEncryptAction = null
                  snapshotLabel = ""
                  feedbackMsg = true to "Saved encrypted snapshot: ${meta.label}"
                },
                onFailure = { encryptErr = it.message ?: "Snapshot failed" },
              )
            }
          }
        }
      },
    )
  }

  // Unified Restore Authentication Dialog for Snapshots
  pendingRestore?.let { target ->
    fun executeRestore(pass: String) {
      restoreBusy = true
      restoreErr = null
      onRestoreSnapshot(target.meta.id, pass) { res ->
        restoreBusy = false
        res.fold(
          onSuccess = { msg ->
            pendingRestore = null
            feedbackMsg = true to msg
          },
          onFailure = { e -> restoreErr = e.message ?: "Restore failed" },
        )
      }
    }

    RestoreAuthDialog(
      title = target.meta.label,
      inspection = target.inspection,
      deviceLockAvailable = deviceLockAvailable,
      isBusy = restoreBusy,
      errorMessage = restoreErr,
      onAuthenticateWithDeviceLock = {
        onRequestDeviceAuth(
          { executeRestore("") },
          { err -> restoreErr = err },
        )
      },
      onConfirmRestore = { pass -> executeRestore(pass) },
      onDismiss = {
        if (!restoreBusy) {
          pendingRestore = null
          restoreErr = null
        }
      },
    )
  }
}

@Composable
private fun BackupActionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  emphasized: Boolean,
  enabled: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val bg =
    if (emphasized) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
  val content =
    if (emphasized) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurface
  val subContent =
    if (emphasized) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
    else MaterialTheme.colorScheme.onSurfaceVariant
  val iconBg =
    if (emphasized) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
    else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
  val iconTint =
    if (emphasized) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.primary

  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(14.dp),
    color = if (enabled) bg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    border =
      if (emphasized) null
      else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (enabled) iconTint else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(22.dp),
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = if (enabled) content else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = if (enabled) subContent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = if (enabled) subContent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
      )
    }
  }
}

@Composable
private fun StatusBadgePill(
  icon: ImageVector,
  label: String,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = tint.copy(alpha = 0.1f),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
        color = tint,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
