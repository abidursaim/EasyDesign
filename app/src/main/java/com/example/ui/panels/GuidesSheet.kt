package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.VermilionAccent

@Composable
fun GuidesSheetContent(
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
          Icons.Default.Lightbulb,
          contentDescription = null,
          tint = VermilionAccent,
          modifier = Modifier.size(20.dp),
        )
        Text("Quick Guides & Drafting Tips", style = MaterialTheme.typography.titleMedium)
      }
      IconButton(
        onClick = onClose,
        modifier = Modifier.testTag("guides_close_button"),
      ) {
        Icon(Icons.Default.Close, contentDescription = "Close Guides")
      }
    }

    HorizontalDivider()

    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      GuideItemCard(
        icon = Icons.Default.TouchApp,
        accent = VermilionAccent,
        title = "Double-Tap Objects to Reveal Spaces",
        body =
          "Double-tap any item in 2D or 3D to toggle spacing lines from that item to every other object. Single-tap selects it and reveals a compact bar—tap Tune to open full editing without blocking your floor plan.",
      )
      GuideItemCard(
        icon = Icons.Default.CompareArrows,
        accent = ClearanceGreen,
        title = "Select 2+ Objects & Slim Viewing Bar",
        body =
          "Tap Select 2+ in the viewing bar to pick two or more objects and measure live spaces between them in 2D and 3D. You can also switch to Overall, Off, Nearest, Endings (distances to all 4 walls), or All. Objects stay locked in 3D view for clean inspection without accidental moves.",
      )
      GuideItemCard(
        icon = Icons.Default.DoorFront,
        accent = ClearanceAmber,
        title = "Customize Doors, Sliders & Shutters",
        body =
          "Tap the room measurement pill at the top of the editor to pick from 11 opening types: inward/outward normal doors, double swing, slider, double glass slider, roll-up shutter, glass shop door, bi-fold, or open archway.",
      )
      GuideItemCard(
        icon = Icons.Default.ReceiptLong,
        accent = MaterialTheme.colorScheme.primary,
        title = "Export or Share (PNG/PDF + Price Shortlist)",
        body =
          "Open Export or Share from the top bar or menu to save or share a high-res Photo (PNG) or A4 PDF of your layout with object spacing callouts, then choose whether to include your itemized Price Shortlist.",
      )
      GuideItemCard(
        icon = Icons.Default.Backup,
        accent = ClearanceGreen,
        title = "Local Vault & Auto-Backup",
        body =
          "Open the three-dot menu on the Dashboard and select Backup & Vault. Enable Auto-Backup to save local recovery snapshots automatically (on every change, 5 min, 15 min, or hourly) without overwriting manual backups.",
      )
      GuideItemCard(
        icon = Icons.Default.Architecture,
        accent = ClearanceAmber,
        title = "CAD Export & 2-Finger Zoom",
        body =
          "Pinch with two fingers to zoom in 2D (single-finger drag moves selected objects cleanly). Export any project to 2D DXF (AC1015), 3D OBJ, or Vector SVG with your chosen unit scale.",
      )
      GuideItemCard(
        icon = Icons.Default.AutoAwesome,
        accent = VermilionAccent,
        title = "Optional Low-Token AI Space Architect",
        body =
          "Connect your own OpenRouter free key or custom endpoint under AI -> Add Provider. Once saved, the key clears from the input box for privacy and jumps straight to the Architect prompt tab.",
      )
      GuideItemCard(
        icon = Icons.Default.SystemUpdate,
        accent = MaterialTheme.colorScheme.primary,
        title = "In-App Auto-Updates",
        body =
          "Set your GitHub repository in About -> App Updates to check for newer releases automatically, download the latest APK with progress, and install updates right from inside EasyDesign.",
      )
    }
  }
}

@Composable
private fun GuideItemCard(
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
