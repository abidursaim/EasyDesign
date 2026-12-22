package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppReleaseInfo
import com.example.data.UpdateConfig
import com.example.data.UpdateState
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.ClearanceRed
import com.example.ui.theme.VermilionAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutSheetContent(
  aiProviderLabel: String,
  isAiConfigured: Boolean,
  updateConfig: UpdateConfig,
  updateState: UpdateState,
  onToggleAutoCheckUpdates: (Boolean) -> Unit,
  onSaveUpdateRepo: (String) -> Unit,
  onResetUpdateRepo: () -> Unit = {},
  onCheckForUpdate: () -> Unit,
  onDownloadAndInstall: (AppReleaseInfo) -> Unit,
  onRetryInstall: (AppReleaseInfo, String) -> Unit,
  onOpenAiSetup: () -> Unit,
  onOpenWelcomeGuide: () -> Unit,
  onOpenChangelog: () -> Unit,
  onClose: () -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .heightIn(max = 650.dp)
        .navigationBarsPadding()
        .padding(bottom = 12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          Icons.Default.Info,
          contentDescription = null,
          tint = VermilionAccent,
          modifier = Modifier.size(20.dp),
        )
        Text("About EasyDesign", style = MaterialTheme.typography.titleMedium)
      }
      IconButton(
        onClick = onClose,
        modifier = Modifier.testTag("about_close_button"),
      ) {
        Icon(Icons.Default.Close, contentDescription = "Close About")
      }
    }

    HorizontalDivider()

    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Hero App Identity Card
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color.White,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.size(54.dp),
            ) {
              Image(
                painter = painterResource(R.drawable.app_logo),
                contentDescription = "EasyDesign Logo",
                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)),
              )
            }
            Column {
              Text(
                "EasyDesign Studio",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
              )
              Text(
                "2D Floor Plan, 3D Cutaway & CAD Cost Studio",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            AboutBadge("v${BuildConfig.VERSION_NAME}", VermilionAccent)
            AboutBadge("MIT Open Source", ClearanceGreen)
            AboutBadge("Privacy-First", MaterialTheme.colorScheme.primary)
            AboutBadge(
              if (isAiConfigured) "AI: $aiProviderLabel" else "Zero Bundled Keys",
              ClearanceAmber,
            )
          }
        }
      }

      // Privacy & Offline Architecture
      AboutSectionCard(
        icon = Icons.Default.CloudOff,
        accent = ClearanceGreen,
        title = "Privacy-First & Zero Cloud Backups",
        body =
          "EasyDesign ships with zero trackers, zero analytics, zero developer API keys, and android:allowBackup=\"false\" so Android cloud/device transfers never copy your workspace or keys. Network calls are strictly opt-in (AI provider you add or GitHub update check).",
      )

      AboutSectionCard(
        icon = Icons.Default.AutoAwesome,
        accent = VermilionAccent,
        title = "Optional User-Owned AI (OpenRouter & Custom)",
        body =
          "AI Space Architect stays disabled until you choose to connect your own key. OpenRouter (supporting free :free models), Groq, OpenAI, Together AI, and local Ollama endpoints are supported—and you can clear your key anytime to return to offline mode.",
      )

      AboutSectionCard(
        icon = Icons.Default.Lock,
        accent = MaterialTheme.colorScheme.primary,
        title = "Local AES-256-GCM v3 Vault & Open CAD",
        body =
          "Backups remain local or in files you explicitly share, optionally secured with AES-256-GCM v3 (210k PBKDF2-HMAC-SHA256 iterations, AAD integrity binding, one-time passphrase reveal, and authenticated restore with automatic safety snapshots). Export directly to 2D DXF (AC1015), 3D OBJ, SVG, PNG, and A4 PDF.",
      )

      AboutSectionCard(
        icon = Icons.Default.Code,
        accent = ClearanceAmber,
        title = "Open-Source License (MIT)",
        body =
          "EasyDesign is free, open-source software licensed under the MIT License. Contributions, architectural improvements, and security reviews are welcome on GitHub.",
      )

      AppUpdatesCard(
        updateConfig = updateConfig,
        updateState = updateState,
        onToggleAutoCheckUpdates = onToggleAutoCheckUpdates,
        onSaveUpdateRepo = onSaveUpdateRepo,
        onResetUpdateRepo = onResetUpdateRepo,
        onCheckForUpdate = onCheckForUpdate,
        onDownloadAndInstall = onDownloadAndInstall,
        onRetryInstall = onRetryInstall,
      )

      // Quick Actions
      Button(
        onClick = onOpenAiSetup,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("about_ai_setup_button"),
      ) {
        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          if (isAiConfigured) "Manage AI Provider ($aiProviderLabel)" else "Optional: Add AI Provider (OpenRouter)",
          color = Color.White,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onOpenWelcomeGuide,
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("about_open_welcome"),
        ) {
          Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Welcome Guide")
        }
        OutlinedButton(
          onClick = onOpenChangelog,
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("about_open_changelog"),
        ) {
          Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Changelog")
        }
      }
    }
  }
}

@Composable
private fun AboutBadge(label: String, color: Color) {
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = color.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
  ) {
    Text(
      label,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
      color = color,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
private fun AboutSectionCard(
  icon: ImageVector,
  accent: Color,
  title: String,
  body: String,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(20.dp),
      )
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(
          body,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun AppUpdatesCard(
  updateConfig: UpdateConfig,
  updateState: UpdateState,
  onToggleAutoCheckUpdates: (Boolean) -> Unit,
  onSaveUpdateRepo: (String) -> Unit,
  onResetUpdateRepo: () -> Unit,
  onCheckForUpdate: () -> Unit,
  onDownloadAndInstall: (AppReleaseInfo) -> Unit,
  onRetryInstall: (AppReleaseInfo, String) -> Unit,
) {
  var repoInput by remember(updateConfig.repoSlug) { mutableStateOf(updateConfig.repoSlug) }
  val hasBuiltInDefault = BuildConfig.DEFAULT_UPDATE_REPO.isNotBlank()

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().testTag("about_updates_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            Icons.Default.SystemUpdate,
            contentDescription = null,
            tint = VermilionAccent,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text("App Updates (Auto-Download & Install)", style = MaterialTheme.typography.titleSmall)
            Text(
              "Current: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Switch(
          checked = updateConfig.autoCheckEnabled,
          onCheckedChange = onToggleAutoCheckUpdates,
          modifier = Modifier.testTag("update_auto_check_switch"),
        )
      }

      if (updateConfig.isBuiltInSource && updateConfig.repoSlug.isNotBlank()) {
        Text(
          "Connected to built-in main source: ${updateConfig.repoSlug}",
          style = MaterialTheme.typography.bodySmall,
          color = ClearanceGreen,
        )
      } else if (updateConfig.repoSlug.isBlank()) {
        Text(
          "Enter the GitHub repository (owner/repo) publishing EasyDesign releases. Builds from GitHub Actions automatically include their main source.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = repoInput,
          onValueChange = { repoInput = it },
          label = { Text("GitHub Repo (owner/repo)") },
          placeholder = { Text("e.g. username/EasyDesign") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("update_repo_input"),
        )
        OutlinedButton(
          onClick = { onSaveUpdateRepo(repoInput) },
          modifier = Modifier.height(48.dp).testTag("update_repo_save_button"),
        ) {
          Text("Save")
        }
      }

      if (hasBuiltInDefault && !updateConfig.isBuiltInSource) {
        OutlinedButton(
          onClick = {
            repoInput = BuildConfig.DEFAULT_UPDATE_REPO
            onResetUpdateRepo()
          },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_repo_reset_button"),
        ) {
          Text("Reset to Main Source (${BuildConfig.DEFAULT_UPDATE_REPO})")
        }
      }

      when (updateState) {
        is UpdateState.Idle -> Unit
        is UpdateState.Checking -> {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
          Text("Checking GitHub Releases...", style = MaterialTheme.typography.bodySmall)
        }
        is UpdateState.UpToDate -> {
          Text(
            "You're up to date on v${updateState.currentVersion}.",
            style = MaterialTheme.typography.bodySmall,
            color = ClearanceGreen,
          )
        }
        is UpdateState.UpdateAvailable -> {
          val rel = updateState.release
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = VermilionAccent.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, VermilionAccent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                "Update available: ${rel.tagName}",
                style = MaterialTheme.typography.labelLarge,
                color = VermilionAccent,
              )
              if (!rel.expectedSha256.isNullOrBlank()) {
                Text(
                  "SHA-256 integrity verification enabled",
                  style = MaterialTheme.typography.labelSmall,
                  color = ClearanceGreen,
                )
              }
              Text(rel.notes.take(240), style = MaterialTheme.typography.bodySmall)
              Button(
                onClick = { onDownloadAndInstall(rel) },
                colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_download_button"),
              ) {
                Text("Download & Install ${rel.tagName}", color = Color.White)
              }
            }
          }
        }
        is UpdateState.Downloading -> {
          val frac =
            if (updateState.totalBytes > 0L) {
              (updateState.downloadedBytes.toFloat() / updateState.totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
              -1f
            }
          if (frac >= 0f) {
            LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
          } else {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
          }
          val mbDown = updateState.downloadedBytes / (1024f * 1024f)
          val label =
            if (updateState.totalBytes > 0L) {
              val mbTot = updateState.totalBytes / (1024f * 1024f)
              String.format("Downloading APK: %.1f / %.1f MB", mbDown, mbTot)
            } else {
              String.format("Downloading APK: %.1f MB", mbDown)
            }
          Text(label, style = MaterialTheme.typography.bodySmall)
        }
        is UpdateState.ReadyToInstall -> {
          Button(
            onClick = { onRetryInstall(updateState.release, updateState.apkPath) },
            colors = ButtonDefaults.buttonColors(containerColor = ClearanceGreen),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_install_now_button"),
          ) {
            Text("Install ${updateState.release.tagName}", color = Color.White)
          }
        }
        is UpdateState.NeedsInstallPermission -> {
          Text(
            "Allow 'Install unknown apps' for EasyDesign, then tap Install below.",
            style = MaterialTheme.typography.bodySmall,
            color = ClearanceAmber,
          )
          Button(
            onClick = { onRetryInstall(updateState.release, updateState.apkPath) },
            colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_grant_install_button"),
          ) {
            Text("Allow & Install ${updateState.release.tagName}", color = Color.White)
          }
        }
        is UpdateState.Error -> {
          Text(
            updateState.message,
            style = MaterialTheme.typography.bodySmall,
            color = ClearanceRed,
          )
        }
      }

      OutlinedButton(
        onClick = {
          if (repoInput.trim() != updateConfig.repoSlug.trim()) {
            onSaveUpdateRepo(repoInput)
          }
          onCheckForUpdate()
        },
        enabled = updateState !is UpdateState.Checking && updateState !is UpdateState.Downloading,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_check_now_button"),
      ) {
        Text("Check for Updates Now")
      }
    }
  }
}
