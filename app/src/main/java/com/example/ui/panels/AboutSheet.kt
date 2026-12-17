package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.VermilionAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutSheetContent(
  aiProviderLabel: String,
  isAiConfigured: Boolean,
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
        shape = RoundedCornerShape(18.dp),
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
              shape = CircleShape,
              color = VermilionAccent.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, VermilionAccent.copy(alpha = 0.4f)),
              modifier = Modifier.size(48.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Default.Architecture,
                  contentDescription = null,
                  tint = VermilionAccent,
                  modifier = Modifier.size(26.dp),
                )
              }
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
            AboutBadge("100% Offline Ready", MaterialTheme.colorScheme.primary)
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
        title = "Offline-First & Zero Bundled Credentials",
        body =
          "EasyDesign ships with no developer API keys, no Firebase or cloud analytics, and no mandatory sign-in. Every project, preset, 2D/3D viewport, Space View calculation, Price Shortlist, and export works completely offline on your device.",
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
        title = "Local AES-256 Encrypted Vault & Open CAD",
        body =
          "Backups remain local or in files you explicitly share, optionally secured with AES-256-GCM + PBKDF2WithHmacSHA256. Export floor plans directly to 2D DXF (AC1015), 3D OBJ, SVG, PNG, and A4 PDF.",
      )

      AboutSectionCard(
        icon = Icons.Default.Code,
        accent = ClearanceAmber,
        title = "Open-Source License (MIT)",
        body =
          "EasyDesign is free, open-source software licensed under the MIT License. Contributions, architectural improvements, and security reviews are welcome on GitHub.",
      )

      // Quick Actions
      Button(
        onClick = onOpenAiSetup,
        shape = RoundedCornerShape(50),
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
          shape = RoundedCornerShape(50),
          modifier = Modifier.weight(1f).height(48.dp).testTag("about_open_welcome"),
        ) {
          Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Welcome Guide")
        }
        OutlinedButton(
          onClick = onOpenChangelog,
          shape = RoundedCornerShape(50),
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
    shape = RoundedCornerShape(50),
    color = color.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
  ) {
    Text(
      label,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
      color = color,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
    shape = RoundedCornerShape(14.dp),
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
