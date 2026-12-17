package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RoomPreferences
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AppScreen
import com.example.model.ClearanceMode
import com.example.model.MeasurementUnit
import com.example.ui.theme.VermilionAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopRightHamburgerDrawer(
  visible: Boolean,
  currentScreen: AppScreen,
  activeProjectName: String,
  measurementUnit: MeasurementUnit,
  clearanceMode: ClearanceMode,
  isSpaceViewActive: Boolean,
  isOverallSpaceActive: Boolean,
  isDarkTheme: Boolean,
  encryptionEnabled: Boolean,
  canUndo: Boolean,
  canRedo: Boolean,
  onDismiss: () -> Unit,
  onOpenDashboard: () -> Unit,
  onOpenEditor: () -> Unit,
  onOpenRoomSetup: () -> Unit,
  onOpenAiAssistant: () -> Unit,
  onOpenBackupCenter: () -> Unit,
  onOpenCadExport: () -> Unit,
  onOpenPriceShortlist: () -> Unit,
  onOpenWelcomeGuide: () -> Unit,
  onOpenChangelog: () -> Unit,
  onOpenAbout: () -> Unit,
  onToggleSpaceView: () -> Unit,
  onToggleOverallSpace: () -> Unit,
  onSelectClearanceMode: (ClearanceMode) -> Unit,
  onSelectUnit: (MeasurementUnit) -> Unit,
  onToggleTheme: () -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onTidyGrid: () -> Unit,
  onClearRoom: () -> Unit,
  onResetStarter: () -> Unit,
) {
  if (visible) {
    BackHandler(onBack = onDismiss)
  }

  Box(modifier = Modifier.fillMaxSize()) {
    AnimatedVisibility(
      visible = visible,
      enter = fadeIn(tween(180)),
      exit = fadeOut(tween(180)),
    ) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = onDismiss,
            ),
      )
    }

    AnimatedVisibility(
      visible = visible,
      enter = slideInHorizontally(tween(220)) { it },
      exit = slideOutHorizontally(tween(200)) { it },
      modifier = Modifier.align(Alignment.CenterEnd),
    ) {
      Surface(
        modifier = Modifier.width(316.dp).fillMaxHeight(),
        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(
          modifier =
            Modifier.fillMaxSize()
              .statusBarsPadding()
              .navigationBarsPadding()
              .verticalScroll(rememberScrollState())
              .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text("EasyDesign Menu", style = MaterialTheme.typography.titleMedium)
              Text(
                activeProjectName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.size(40.dp).testTag("hamburger_close_button"),
            ) {
              Icon(Icons.Default.Close, contentDescription = "Close menu")
            }
          }

          HorizontalDivider()

          DrawerSectionTitle("Navigation")
          DrawerMenuItem(
            icon = Icons.Default.Dashboard,
            title = "Projects Dashboard",
            subtitle = "Shop, Room, House & all layouts",
            selected = currentScreen == AppScreen.DASHBOARD,
            testTag = "drawer_dashboard",
            onClick = {
              onDismiss()
              onOpenDashboard()
            },
          )
          DrawerMenuItem(
            icon = Icons.Default.EditLocationAlt,
            title = "2D / 3D Workspace",
            subtitle = "Edit $activeProjectName",
            selected = currentScreen == AppScreen.EDITOR,
            testTag = "drawer_editor",
            onClick = {
              onDismiss()
              onOpenEditor()
            },
          )

          HorizontalDivider()

          DrawerSectionTitle("Estimate, AI, Backup & CAD")
          DrawerMenuItem(
            icon = Icons.Default.ReceiptLong,
            title = "Price Shortlist & 2D Estimate",
            subtitle = "Edit prices, pick currency & export PNG/PDF",
            accent = VermilionAccent,
            testTag = "drawer_price_shortlist",
            onClick = {
              onDismiss()
              onOpenPriceShortlist()
            },
          )
          DrawerMenuItem(
            icon = Icons.Default.AutoAwesome,
            title = "AI Space Architect",
            subtitle = "Offline default · Optional OpenRouter / Custom Key",
            accent = VermilionAccent,
            testTag = "drawer_ai",
            onClick = {
              onDismiss()
              onOpenAiAssistant()
            },
          )
          DrawerMenuItem(
            icon = Icons.Default.Lock,
            title = "Backup & Encryption",
            subtitle = if (encryptionEnabled) "AES-256 ON · 4 backup ways" else "Plain JSON · 4 backup ways",
            testTag = "drawer_backup",
            onClick = {
              onDismiss()
              onOpenBackupCenter()
            },
          )
          DrawerMenuItem(
            icon = Icons.Default.Architecture,
            title = "Export CAD (.DXF / .OBJ / .SVG)",
            subtitle = "AutoCAD, LibreCAD, SketchUp, Blender",
            testTag = "drawer_cad_export",
            onClick = {
              onDismiss()
              onOpenCadExport()
            },
          )

          if (currentScreen == AppScreen.EDITOR) {
            HorizontalDivider()
            DrawerSectionTitle("Workspace Tools")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              FilterChip(
                selected = false,
                enabled = canUndo,
                onClick = onUndo,
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Undo") },
              )
              FilterChip(
                selected = false,
                enabled = canRedo,
                onClick = onRedo,
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Redo") },
              )
              FilterChip(
                selected = false,
                onClick = {
                  onTidyGrid()
                  onDismiss()
                },
                leadingIcon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Tidy") },
              )
            }

            DrawerMenuItem(
              icon = Icons.Default.CompareArrows,
              title = if (isSpaceViewActive) "Exit Space View" else "Space View (1 or Multi-Select)",
              subtitle = "1 item = 4-way clearance · 2+ = between items",
              selected = isSpaceViewActive,
              testTag = "drawer_space_view",
              onClick = {
                onToggleSpaceView()
                onDismiss()
              },
            )
            DrawerMenuItem(
              icon = Icons.Default.SpaceDashboard,
              title = if (isOverallSpaceActive) "Exit Overall Space" else "Overall Space View",
              subtitle = "Show all room clearances & free floor %",
              selected = isOverallSpaceActive,
              testTag = "drawer_overall_space",
              onClick = {
                onToggleOverallSpace()
                onDismiss()
              },
            )

            DrawerMenuItem(
              icon = Icons.Default.RoomPreferences,
              title = "Room & Shutter Setup",
              subtitle = "Dimensions, wall side, swing type",
              testTag = "drawer_room_setup",
              onClick = {
                onDismiss()
                onOpenRoomSetup()
              },
            )

            Text("Clearance Overlay", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              ClearanceMode.entries.forEach { mode ->
                FilterChip(
                  selected = clearanceMode == mode,
                  onClick = { onSelectClearanceMode(mode) },
                  label = { Text(mode.label) },
                )
              }
            }
          }

          HorizontalDivider()
          DrawerSectionTitle("Units & Appearance")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            MeasurementUnit.entries.forEach { unit ->
              FilterChip(
                selected = measurementUnit == unit,
                onClick = { onSelectUnit(unit) },
                label = { Text(unit.shortLabel) },
                modifier = Modifier.testTag("drawer_unit_${unit.name.lowercase()}"),
              )
            }
          }

          DrawerMenuItem(
            icon = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
            title = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
            subtitle = if (isDarkTheme) "Deep matte charcoal" else "Architectural paper white",
            testTag = "drawer_theme_toggle",
            onClick = onToggleTheme,
          )

          if (currentScreen == AppScreen.EDITOR) {
            HorizontalDivider()
            DrawerSectionTitle("Room Reset")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = false,
                onClick = {
                  onClearRoom()
                  onDismiss()
                },
                leadingIcon = { Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Clear") },
              )
              FilterChip(
                selected = false,
                onClick = {
                  onResetStarter()
                  onDismiss()
                },
                leadingIcon = { Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Reset") },
              )
            }
          }

          HorizontalDivider()
          DrawerMenuItem(
            icon = Icons.Default.Info,
            title = "Welcome Guide",
            subtitle = "App overview & drafting tips",
            testTag = "drawer_welcome",
            onClick = {
              onDismiss()
              onOpenWelcomeGuide()
            },
          )
          DrawerMenuItem(
            icon = Icons.Default.History,
            title = "Version Changelog (v1.3.0)",
            subtitle = "View release notes & updates",
            testTag = "drawer_changelog",
            onClick = {
              onDismiss()
              onOpenChangelog()
            },
          )
          DrawerMenuItem(
            icon = Icons.Default.Info,
            title = "About EasyDesign",
            subtitle = "Offline privacy, MIT license & AI setup",
            testTag = "drawer_about",
            onClick = {
              onDismiss()
              onOpenAbout()
            },
          )
        }
      }
    }
  }
}

@Composable
private fun DrawerSectionTitle(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

@Composable
private fun DrawerMenuItem(
  icon: ImageVector,
  title: String,
  subtitle: String,
  selected: Boolean = false,
  accent: Color? = null,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color =
      if (selected) VermilionAccent.copy(alpha = 0.10f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border =
      BorderStroke(
        width = 1.dp,
        color = if (selected) VermilionAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
      ),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        icon,
        contentDescription = null,
        tint = accent ?: if (selected) VermilionAccent else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(20.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(
          subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
