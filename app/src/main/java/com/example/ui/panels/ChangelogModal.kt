package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ChangelogDialog(onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("EasyDesign Version Changelog") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        VersionNoteCard(
          version = "v1.3.0 (Current)",
          date = "2026-12-17",
          bullets =
            listOf(
              "Full rebrand from PlanCraft to EasyDesign across app screens, storage, backups, CAD headers, and GitHub releases.",
              "100% Offline-First & Zero Bundled Credentials: removed all developer API keys, Firebase AI/App Check, and google-services config. Add your own OpenRouter (free :free models), Groq, OpenAI, Together, or Ollama key anytime under AI -> Add Provider.",
              "Added About EasyDesign section accessible from Dashboard and Editor Menu with version, MIT license, privacy guarantees, and AI setup shortcuts.",
              "Double-tap any object in 2D or 3D view to open the maximized full-height Edit Sheet (dimensions, color swatch, price, rotation, nudge & 4-way clearance).",
              "Prominent top-of-layout Space View (1 item = 4-way clearance, 2+ items = pairwise gaps) and Overall Space View (room-wide clearance overlay + Free Floor Area % summary).",
              "Locked 2D layout box against single-finger drag while keeping smooth 2-finger pinch-to-zoom and Fit reset.",
              "Price Shortlist & Currency Switcher with exportable and shareable 2D Floor Plan + Full Price Sheet in PNG and PDF.",
            ),
        )
        VersionNoteCard(
          version = "v1.2.0",
          date = "2026-12-15",
          bullets =
            listOf(
              "Welcome Screen onboarding explaining 2D/3D precision, Space View, Optional AI & Encrypted Vault.",
              "Multi-Project Dashboard with Google Photos-style translucent floating bottom navbar and unrestricted project deletion.",
              "AI Space Architect with OpenRouter Free (openrouter/free + live model sync) and Custom OpenAI-compatible Provider support.",
              "Encrypted Backup Center with toggleable AES-256-GCM + PBKDF2 security and CAD Software Export (.dxf, .obj, .svg).",
            ),
        )
        VersionNoteCard(
          version = "v1.1.0",
          date = "2026-12-15",
          bullets =
            listOf(
              "Space View multi-select pairwise gap measurement in 2D and 3D.",
              "Multi-unit switcher (ft/in, in, cm, m) across rulers, objects, clearances, and setup.",
              "3D long-press object relocation with haptic vibration.",
              "Interactive 2D shutter endpoint handle resizing and minimized contextual inspector.",
            ),
        )
        VersionNoteCard(
          version = "v1.0.0",
          date = "2026-12-14",
          bullets =
            listOf(
              "Core 2D floor plan + OpenGL ES 3D cutaway workspace with live clearance laser callouts.",
              "Undo/Redo history, smart magnetic alignment guides, and custom object presets.",
            ),
        )
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
private fun VersionNoteCard(version: String, date: String, bullets: List<String>) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text("$version · $date", style = MaterialTheme.typography.titleSmall)
      bullets.forEach { b ->
        Text(
          "• $b",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
