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
          version = "v1.8.0 (Current)",
          date = "2026-12-23",
          bullets =
            listOf(
              "Native Google Gemini & Anthropic Claude APIs: added direct Gemini (x-goog-api-key header, thought-part filtering) and Claude (x-api-key & anthropic-version headers, thinking-block filtering) support with recommended model presets and setup guides.",
              "Saved AIs Manager & Quick Switcher: save multiple named AI profiles, test each connection, edit or delete profiles, switch instantly from the Architect tab, or pause to Offline Mode without losing saved keys.",
              "Layout-Aware AI Architect & Multi-Turn Context: sends wall coordinates, door keep-clear zone, rotated object sizes, existing prices/colors, live overlap/walkway warnings, and recent conversation history.",
              "Automatic Overlap & Doorway Resolution: parsed AI plans auto-resolve overlapping floor items and doorway intrusions, preserve existing prices/colors on matching items, support Add vs Replace modes, and display a layout health badge.",
            ),
        )
        VersionNoteCard(
          version = "v1.7.0",
          date = "2026-12-22",
          bullets =
            listOf(
              "New Isometric Store Logo & Small Launcher Icon: crisp isometric cutaway icon centered inside the 66dp adaptive safe zone and circular legacy mipmaps so it looks balanced on every system launcher.",
              "Logo-Derived Color Palette: full light and borderless dark themes sampled from the logo—warm coral, sage teal, drafting arrow blue, glass ice, and deep navy ink across UI, 2D canvas, and 3D cutaway.",
              "Redesigned 3-Tab Backup & Restore Menu: removed Paste/Copy Code options and reorganized into accessible Backup, Restore, and Auto tabs with large touch-friendly cards and 48dp controls.",
              "Upgraded Backup Encryption v3: AES-256-GCM with 210,000 PBKDF2-HMAC-SHA256 iterations, 32-byte salt, AAD integrity binding, strict one-time passphrase view on save, and authenticated restore with cooldown protection.",
              "Automatic Pre-Restore Safety Snapshot & SAF Folder Picker: saves a local safety snapshot before restoring and lets you pick a custom folder for automatic backups.",
              "Gesture-Safe Bottom-Right + Add Pill: replaced the bottom horizontal dock with a corner floating pill and vertical preset popover so Android gesture navigation never interferes.",
              "Expanded Door & Shutter Library: now supports 16 door, roll-up shutter, glass, and security gate types.",
              "Auto-Update from Main Source: CI builds now embed the main GitHub source automatically with versionCode checks, releases fallback, HTTPS + SHA-256 verification, and auto-resume install after granting permission.",
            ),
        )
        VersionNoteCard(
          version = "v1.6.0",
          date = "2026-12-20",
          bullets =
            listOf(
              "Maximized Canvas & Slim Toolbars: slimmer top viewing bar and bottom objects dock, plus a full-width non-sliding 2D | 3D | Split bar where every option stays visible.",
              "Renamed Price Shortlist to Export or Share: export or share a high-res Photo (PNG) or A4 PDF of the layout with spaces between objects, then choose whether to include the Price Shortlist.",
              "Select 2+ Object Spacing: new Select 2+ mode with a live bottom readout banner lets you pick two or more objects and inspect exact distances between them in 2D and 3D.",
              "Non-Movable Objects in 3D View: 3D view keeps orbit, zoom, pan, tap selection, and double-tap gap reveal while locking objects against accidental dragging.",
              "Vertical Labels for Vertical Objects: tall vertical objects automatically rotate their name and size labels vertically in both the 2D canvas and PNG/PDF exports.",
              "Floating Bar Delete Action: added a direct Delete icon button to the selected object's floating inspector bar.",
              "Tighter Editor Spacing & Light-Theme Icon: reduced vertical gaps between top and bottom editor sections, polished card/touch targets, and refreshed the app icon to a light-theme architectural studio design.",
              "New Shop & Studio Presets: added Chair, Small Sitting Stool, Customer Bench, Computer / POS, Printer / Billing Stand, Shelfed Almirah, Cashier Counter, and Display Showcase.",
              "No Default Size in Create Project: room width and length now start empty and validate (24–1200 in) before enabling creation.",
              "OpenRouter Auto-Model Reliability: expanded reasoning token budgets with automatic retry on budget exhaustion, HTTP-400 reasoning fallback, HTTP-200 error detection, unclosed <think> handling, non-text model filtering, and efficient layout instructions.",
            ),
        )
        VersionNoteCard(
          version = "v1.5.0",
          date = "2026-12-19",
          bullets =
            listOf(
              "Privacy-First Hardening: disabled Android cloud/device backups (allowBackup=\"false\" with backup_rules.xml & data_extraction_rules.xml exclusions), zero trackers, and opt-in network calls only.",
              "5-Page Interactive Welcome Onboarding explaining privacy, core tools, live preference setup (Unit, Currency + Auto-Detect, Theme, Auto-Backup), and optional AI setup.",
              "Unified compact swipeable Viewing Options stack (Space View | Overall | Off | Nearest | To Endings | All) and removed the redundant To Others mode (double-tap gap reveal remains).",
              "Compact swipeable 2D | 3D | Split switcher paired with Price Shortlist in a single row.",
              "Streamlined Editor Menu: removed Navigation, Backup & Encryption, Space View/Overall/Mode controls, Room Reset, and bottom utility buttons except Quick Guides & Tips while editing.",
              "Moveable, removable realtime Floating AI Button in the working area showing live progress and elapsed time when an AI provider is configured (restore anytime inside AI sheet).",
              "Fresh-install optional AI suggestion card shown up to 2 times until dismissed or configured.",
              "Crisper studio UI with reduced corner radii (6.dp-12.dp) via centralized Material 3 AppShapes.",
            ),
        )
        VersionNoteCard(
          version = "v1.4.0",
          date = "2026-12-19",
          bullets =
            listOf(
              "Follows System Theme automatically (System / Light / Dark switcher in menus).",
              "Reliable Device Currency Auto-Detection via Network ISO, SIM ISO & Locale (plus manual Auto-Detect button in Price Shortlist).",
              "In-App Auto-Updater: check GitHub Releases automatically, download APK with progress, and self-install inside EasyDesign.",
              "Vertical Editor Header (2D | 3D | Split directly beneath room measurements) & non-overlapping viewport that shrinks above the bottom bar.",
              "Removed floating Space View / Overall Space bars for a cleaner canvas; double-tap any object to reveal/hide spaces to other items.",
              "New Space Viewing Modes: Off, Nearest, To Others, To Endings, and All.",
              "11 Customizable Door & Shop Opening Types (normal sideways In/Out, double swing, slider, double glass slider, roll-up shutter, glass door, bi-fold, open archway).",
              "Moved Backup & Vault into the three-dot Options menu with new Local Auto-Backup (interval & retention controls).",
              "AI Provider Privacy UX: clears pasted API key immediately after saving/testing and redirects straight to the Prompt tab with a compact, low-token app-aware system prompt.",
              "Quick Guides & Drafting Tips sheet plus dismissible contextual guide banner on the Dashboard.",
            ),
        )
        VersionNoteCard(
          version = "v1.3.0",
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
    shape = RoundedCornerShape(8.dp),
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
