package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RoomPreferences
import androidx.compose.material.icons.filled.SystemUpdate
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.AppScreen
import com.example.model.MeasurementUnit
import com.example.model.ThemeMode
import com.example.ui.theme.VermilionAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopRightHamburgerDrawer(
  visible: Boolean,
  currentScreen: AppScreen,
  activeProjectName: String,
  measurementUnit: MeasurementUnit,
  themeMode: ThemeMode,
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
  onOpenGuides: () -> Unit,
  onCheckForUpdate: () -> Unit,
  onOpenWelcomeGuide: () -> Unit,
  onOpenChangelog: () -> Unit,
  onOpenAbout: () -> Unit,
  onSelectUnit: (MeasurementUnit) -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onTidyGrid: () -> Unit,
) {
  if (visible) {
    BackHandler(onBack = onDismiss)
  }

  val isEditingProject = currentScreen == AppScreen.EDITOR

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
        shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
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
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Image(
                painter = painterResource(R.drawable.app_logo),
                contentDescription = "EasyDesign Logo",
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)),
              )
              Column {
                Text("EasyDesign Menu", style = MaterialTheme.typography.titleMedium)
                Text(
                  activeProjectName,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("hamburger_close_button"),
            ) {
              Icon(Icons.Default.Close, contentDescription = "Close menu")
            }
          }

          // While working on a project, Navigation is removed from this menu (use Dashboard icon in top bar).
          if (!isEditingProject) {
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
              selected = false,
              testTag = "drawer_editor",
              onClick = {
                onDismiss()
                onOpenEditor()
              },
            )
          }

          HorizontalDivider()

          DrawerSectionTitle(if (isEditingProject) "Export, AI & CAD" else "Export, AI, Backup & CAD")
          DrawerMenuItem(
            icon = Icons.Default.IosShare,
            title = "Export or Share",
            subtitle = "Photo (PNG) or PDF with object spaces & price shortlist",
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
            subtitle = "Privacy-first · Optional OpenRouter / Custom Key",
            accent = VermilionAccent,
            testTag = "drawer_ai",
            onClick = {
              onDismiss()
              onOpenAiAssistant()
            },
          )
          if (!isEditingProject) {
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
          }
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

          if (isEditingProject) {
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
              icon = Icons.Default.RoomPreferences,
              title = "Room & Shutter Setup",
              subtitle = "Dimensions, wall side, door/shutter type",
              testTag = "drawer_room_setup",
              onClick = {
                onDismiss()
                onOpenRoomSetup()
              },
            )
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

          Text("Theme (${if (isDarkTheme) "Dark" else "Light"})", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            ThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = themeMode == mode,
                onClick = { onSelectThemeMode(mode) },
                label = { Text(mode.label) },
                modifier = Modifier.testTag("drawer_theme_${mode.name.lowercase()}"),
              )
            }
          }

          // Bottom section: while editing a project, keep ONLY Quick Guides & Tips (remove Reset, Updates, Welcome, Changelog, About)
          HorizontalDivider()
          DrawerMenuItem(
            icon = Icons.Default.Lightbulb,
            title = "Quick Guides & Tips",
            subtitle = "Double-tap edit, doors, currency & CAD",
            testTag = "drawer_guides",
            onClick = {
              onDismiss()
              onOpenGuides()
            },
          )
          if (!isEditingProject) {
            DrawerMenuItem(
              icon = Icons.Default.SystemUpdate,
              title = "Check for App Updates",
              subtitle = "Auto-download & install release APKs",
              testTag = "drawer_check_updates",
              onClick = {
                onDismiss()
                onCheckForUpdate()
              },
            )
            DrawerMenuItem(
              icon = Icons.Default.Info,
              title = "Welcome Guide",
              subtitle = "App overview & setup",
              testTag = "drawer_welcome",
              onClick = {
                onDismiss()
                onOpenWelcomeGuide()
              },
            )
            DrawerMenuItem(
              icon = Icons.Default.History,
              title = "Version Changelog (v${BuildConfig.VERSION_NAME})",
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
              subtitle = "Privacy-first, MIT license & auto-updates",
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
    shape = RoundedCornerShape(8.dp),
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
