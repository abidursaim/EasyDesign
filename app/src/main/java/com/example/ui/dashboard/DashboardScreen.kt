package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LayoutProject
import com.example.model.MeasurementUnit
import com.example.model.ProjectCategory
import com.example.model.UnitFormat
import com.example.model.WallSide
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.VermilionAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
  projects: List<LayoutProject>,
  activeProjectId: String,
  measurementUnit: MeasurementUnit,
  isDarkTheme: Boolean,
  encryptionEnabled: Boolean,
  openCreateDialogTrigger: Int,
  onOpenProject: (String) -> Unit,
  onCreateProject: (
    name: String,
    category: ProjectCategory,
    widthIn: Int,
    lengthIn: Int,
    wallHeightIn: Int,
    includeStarterItems: Boolean,
  ) -> Unit,
  onLoadStarterProjects: () -> Unit,
  onRenameProject: (String, String) -> Unit,
  onDuplicateProject: (String) -> Unit,
  onDeleteProject: (String) -> Unit,
  onExportCadProject: (String) -> Unit,
  onOpenAiAssistant: () -> Unit,
  onOpenBackupCenter: () -> Unit,
  onSelectUnit: (MeasurementUnit) -> Unit,
  onToggleTheme: () -> Unit,
  onOpenWelcomeGuide: () -> Unit,
  onOpenChangelog: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf<ProjectCategory?>(null) }
  var showCreateDialog by remember { mutableStateOf(false) }
  var showMoreSheet by remember { mutableStateOf(false) }
  var renamingProject by remember { mutableStateOf<LayoutProject?>(null) }

  LaunchedEffect(openCreateDialogTrigger) {
    if (openCreateDialogTrigger > 0) {
      showCreateDialog = true
    }
  }

  val filteredProjects =
    remember(projects, searchQuery, selectedCategory) {
      projects.filter { proj ->
        val matchesCategory = selectedCategory == null || proj.category == selectedCategory
        val matchesSearch =
          searchQuery.isBlank() ||
            proj.name.contains(searchQuery, ignoreCase = true) ||
            proj.category.label.contains(searchQuery, ignoreCase = true)
        matchesCategory && matchesSearch
      }
    }

  Box(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Clean Minimal Header (Navigation lives in the Google Photos-style floating bottom bar on Dashboard)
      Surface(color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.statusBarsPadding()) {
          Row(
            modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text("PlanCraft", style = MaterialTheme.typography.titleLarge)
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Text(
                  "v1.2.0",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              IconButton(
                onClick = onOpenWelcomeGuide,
                modifier = Modifier.size(40.dp).testTag("dashboard_welcome_button"),
              ) {
                Icon(
                  Icons.Default.Info,
                  contentDescription = "App Welcome Guide",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.size(40.dp).testTag("dashboard_theme_button"),
              ) {
                Icon(
                  if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                  contentDescription = "Toggle Light/Dark theme",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
      }

      // Main Dashboard Content
      Column(modifier = Modifier.fillMaxSize()) {
        // Hero / Actions Strip
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Projects Dashboard", style = MaterialTheme.typography.headlineSmall)
              Text(
                if (projects.isEmpty()) "No projects yet · Start with a template or create one"
                else "${projects.size} spaces · Shops, Rooms, Houses & CAD plans",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Button(
              onClick = { showCreateDialog = true },
              shape = RoundedCornerShape(50),
              colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              modifier = Modifier.testTag("new_project_button"),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("New Project", color = Color.White)
            }
          }

          if (projects.isNotEmpty()) {
            // Search input
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              placeholder = { Text("Search shop, room, house...") },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
              singleLine = true,
              shape = RoundedCornerShape(50),
              modifier = Modifier.fillMaxWidth().testTag("dashboard_search_input"),
            )

            // Category filter chips
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("All (${projects.size})") },
                modifier = Modifier.testTag("filter_all"),
              )
              ProjectCategory.entries.forEach { cat ->
                val count = projects.count { it.category == cat }
                FilterChip(
                  selected = selectedCategory == cat,
                  onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                  label = { Text("${cat.label} ($count)") },
                  modifier = Modifier.testTag("filter_${cat.name.lowercase()}"),
                )
              }
            }
          }
        }

        if (projects.isEmpty()) {
          // Empty Workspace State: Start with Starter Projects or Create New One
          Box(
            modifier = Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, bottom = 100.dp),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  color = VermilionAccent.copy(alpha = 0.12f),
                  modifier = Modifier.size(56.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      Icons.Default.Architecture,
                      contentDescription = null,
                      tint = VermilionAccent,
                      modifier = Modifier.size(28.dp),
                    )
                  }
                }
                Text("No Projects Yet", style = MaterialTheme.typography.titleMedium)
                Text(
                  "Start immediately with ready-to-edit Shop, Room, House & Office starter layouts or create a custom space from scratch.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                  onClick = onLoadStarterProjects,
                  shape = RoundedCornerShape(50),
                  colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("empty_start_with_starter_button"),
                ) {
                  Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Start with Starter Projects", color = Color.White)
                }
                OutlinedButton(
                  onClick = { showCreateDialog = true },
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("empty_create_project_button"),
                ) {
                  Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Create New Project")
                }
              }
            }
          }
        } else if (filteredProjects.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = 100.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                Icons.Default.FolderOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp),
              )
              Text("No matching projects", style = MaterialTheme.typography.titleMedium)
              OutlinedButton(
                onClick = {
                  searchQuery = ""
                  selectedCategory = null
                },
                shape = RoundedCornerShape(50),
              ) {
                Text("Show All Projects")
              }
            }
          }
        } else {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 270.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(filteredProjects, key = { it.id }) { proj ->
              ProjectDashboardCard(
                project = proj,
                isActive = proj.id == activeProjectId,
                unit = measurementUnit,
                onOpen = { onOpenProject(proj.id) },
                onRename = { renamingProject = proj },
                onDuplicate = { onDuplicateProject(proj.id) },
                onDelete = { onDeleteProject(proj.id) },
                onExportCad = { onExportCadProject(proj.id) },
              )
            }
          }
        }
      }
    }

    // Google Photos-style Floating Translucent Pill Bottom Navigation Bar
    GooglePhotosFloatingNavBar(
      activeProjectExists = projects.isNotEmpty(),
      encryptionEnabled = encryptionEnabled,
      isDarkTheme = isDarkTheme,
      onProjectsClick = {
        searchQuery = ""
        selectedCategory = null
      },
      onAiClick = onOpenAiAssistant,
      onVaultClick = onOpenBackupCenter,
      onMoreClick = { showMoreSheet = true },
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 14.dp),
    )
  }

  // Dashboard "More" Drawer Sheet (CAD Export, Units, Open Active Studio, Welcome, Changelog)
  if (showMoreSheet) {
    ModalBottomSheet(
      onDismissRequest = { showMoreSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("PlanCraft Tools & Settings", style = MaterialTheme.typography.titleMedium)

        val activeProj = projects.find { it.id == activeProjectId } ?: projects.firstOrNull()
        if (activeProj != null) {
          DashboardMoreRow(
            icon = Icons.Default.EditLocationAlt,
            title = "Open 2D / 3D Workspace",
            subtitle = "Continue editing ${activeProj.name}",
            onClick = {
              showMoreSheet = false
              onOpenProject(activeProj.id)
            },
          )
          DashboardMoreRow(
            icon = Icons.Default.Architecture,
            title = "Export CAD (.DXF / .OBJ / .SVG)",
            subtitle = "AutoCAD, LibreCAD, SketchUp & Blender",
            onClick = {
              showMoreSheet = false
              onExportCadProject(activeProj.id)
            },
          )
        } else {
          DashboardMoreRow(
            icon = Icons.Default.FolderOpen,
            title = "Load Starter Projects",
            subtitle = "Shop, Room, House & Office templates",
            onClick = {
              showMoreSheet = false
              onLoadStarterProjects()
            },
          )
        }

        HorizontalDivider()
        Text("Measurement Unit", style = MaterialTheme.typography.labelMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          MeasurementUnit.entries.forEach { unit ->
            FilterChip(
              selected = measurementUnit == unit,
              onClick = { onSelectUnit(unit) },
              label = { Text(unit.shortLabel) },
            )
          }
        }

        HorizontalDivider()
        DashboardMoreRow(
          icon = Icons.Default.Info,
          title = "Welcome Guide",
          subtitle = "Overview of 2D/3D, Space View, AI & Vault",
          onClick = {
            showMoreSheet = false
            onOpenWelcomeGuide()
          },
        )
        DashboardMoreRow(
          icon = Icons.Default.History,
          title = "Version Changelog (v1.2.0)",
          subtitle = "Release notes & updates",
          onClick = {
            showMoreSheet = false
            onOpenChangelog()
          },
        )
        Spacer(Modifier.height(12.dp))
      }
    }
  }

  if (showCreateDialog) {
    CreateProjectDialog(
      onDismiss = { showCreateDialog = false },
      onCreate = { name, cat, wIn, lIn, hIn, starter ->
        showCreateDialog = false
        onCreateProject(name, cat, wIn, lIn, hIn, starter)
      },
    )
  }

  renamingProject?.let { target ->
    var draft by remember(target.id) { mutableStateOf(target.name) }
    AlertDialog(
      onDismissRequest = { renamingProject = null },
      title = { Text("Rename Project") },
      text = {
        OutlinedTextField(
          value = draft,
          onValueChange = { draft = it },
          singleLine = true,
          label = { Text("Project Name") },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onRenameProject(target.id, draft)
            renamingProject = null
          }
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { renamingProject = null }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun GooglePhotosFloatingNavBar(
  activeProjectExists: Boolean,
  encryptionEnabled: Boolean,
  isDarkTheme: Boolean,
  onProjectsClick: () -> Unit,
  onAiClick: () -> Unit,
  onVaultClick: () -> Unit,
  onMoreClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val translucentSurface =
    MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.78f else 0.82f)
  val borderStroke = MaterialTheme.colorScheme.outline.copy(alpha = if (isDarkTheme) 0.55f else 0.7f)

  Surface(
    shape = RoundedCornerShape(36.dp),
    color = translucentSurface,
    shadowElevation = 10.dp,
    border = BorderStroke(1.dp, borderStroke),
    modifier = modifier.fillMaxWidth().testTag("dashboard_floating_navbar"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FloatingNavPillItem(
        icon = Icons.Default.Dashboard,
        label = "Projects",
        selected = true,
        accentTint = VermilionAccent,
        testTag = "nav_projects",
        onClick = onProjectsClick,
        modifier = Modifier.weight(1f),
      )
      FloatingNavPillItem(
        icon = Icons.Default.AutoAwesome,
        label = "AI",
        selected = false,
        accentTint = VermilionAccent,
        testTag = "nav_ai",
        onClick = onAiClick,
        modifier = Modifier.weight(1f),
      )
      FloatingNavPillItem(
        icon = Icons.Default.Lock,
        label = if (encryptionEnabled) "Vault" else "Backup",
        selected = false,
        accentTint = if (encryptionEnabled) ClearanceGreen else MaterialTheme.colorScheme.onSurfaceVariant,
        testTag = "nav_vault",
        onClick = onVaultClick,
        modifier = Modifier.weight(1f),
      )
      FloatingNavPillItem(
        icon = Icons.Default.MoreHoriz,
        label = if (activeProjectExists) "More" else "Tools",
        selected = false,
        accentTint = MaterialTheme.colorScheme.onSurfaceVariant,
        testTag = "nav_more",
        onClick = onMoreClick,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun FloatingNavPillItem(
  icon: ImageVector,
  label: String,
  selected: Boolean,
  accentTint: Color,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = if (selected) VermilionAccent.copy(alpha = 0.14f) else Color.Transparent
  val fg = if (selected) VermilionAccent else MaterialTheme.colorScheme.onSurface

  Box(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(28.dp))
        .background(bg)
        .clickable(onClick = onClick)
        .padding(vertical = 6.dp, horizontal = 4.dp)
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected) VermilionAccent else accentTint,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        ),
        color = fg,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun DashboardMoreRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(icon, contentDescription = null, tint = VermilionAccent, modifier = Modifier.size(20.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
private fun ProjectDashboardCard(
  project: LayoutProject,
  isActive: Boolean,
  unit: MeasurementUnit,
  onOpen: () -> Unit,
  onRename: () -> Unit,
  onDuplicate: () -> Unit,
  onDelete: () -> Unit,
  onExportCad: () -> Unit,
) {
  var showCardMenu by remember { mutableStateOf(false) }
  val dateStr = remember(project.updatedAtMillis) {
    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(project.updatedAtMillis))
  }

  Surface(
    onClick = onOpen,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = if (isActive) 1.5.dp else 1.dp,
        color = if (isActive) VermilionAccent else MaterialTheme.colorScheme.outline,
      ),
    modifier = Modifier.fillMaxWidth().testTag("project_card_${project.id}"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Mini Architectural Blueprint Canvas
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(126.dp)
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp))
            .padding(10.dp),
      ) {
        MiniBlueprintPreview(project = project, modifier = Modifier.fillMaxSize())

        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.align(Alignment.TopStart),
        ) {
          Text(
            project.category.label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }

        if (isActive) {
          Surface(
            shape = RoundedCornerShape(50),
            color = VermilionAccent,
            modifier = Modifier.align(Alignment.TopEnd),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
              Text("Active", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            project.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            "${UnitFormat.formatRoomSizeBadge(project.room.widthIn, project.room.lengthIn, unit)} · ${project.objects.size} items",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            "Updated $dateStr",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Box {
          IconButton(
            onClick = { showCardMenu = true },
            modifier = Modifier.size(40.dp).testTag("project_menu_${project.id}"),
          ) {
            Icon(Icons.Default.MoreVert, contentDescription = "Project options")
          }
          DropdownMenu(expanded = showCardMenu, onDismissRequest = { showCardMenu = false }) {
            DropdownMenuItem(
              text = { Text("Open in 2D / 3D") },
              leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
              onClick = {
                showCardMenu = false
                onOpen()
              },
            )
            DropdownMenuItem(
              text = { Text("Export CAD (.DXF / .OBJ)") },
              leadingIcon = { Icon(Icons.Default.Architecture, contentDescription = null) },
              onClick = {
                showCardMenu = false
                onExportCad()
              },
            )
            DropdownMenuItem(
              text = { Text("Rename") },
              leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
              onClick = {
                showCardMenu = false
                onRename()
              },
            )
            DropdownMenuItem(
              text = { Text("Duplicate") },
              leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
              onClick = {
                showCardMenu = false
                onDuplicate()
              },
            )
            HorizontalDivider()
            DropdownMenuItem(
              text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
              leadingIcon = {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
              },
              onClick = {
                showCardMenu = false
                onDelete()
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MiniBlueprintPreview(
  project: LayoutProject,
  modifier: Modifier = Modifier,
) {
  val wallColor = MaterialTheme.colorScheme.onBackground
  val surfaceColor = MaterialTheme.colorScheme.surface
  Canvas(modifier = modifier) {
    val rw = project.room.widthIn.toFloat().coerceAtLeast(1f)
    val rl = project.room.lengthIn.toFloat().coerceAtLeast(1f)
    val s = min(size.width / rw, size.height / rl) * 0.88f
    val drawW = rw * s
    val drawH = rl * s
    val ox = (size.width - drawW) / 2f
    val oy = (size.height - drawH) / 2f

    drawRect(color = surfaceColor, topLeft = Offset(ox, oy), size = Size(drawW, drawH))
    drawRect(color = wallColor, topLeft = Offset(ox, oy), size = Size(drawW, drawH), style = Stroke(width = 2.5f))

    for (obj in project.objects) {
      val c = UnitFormat.parseHexColor(obj.color)
      val x = ox + obj.xIn * s
      val y = oy + obj.yIn * s
      val w = obj.effectiveWidthIn * s
      val h = obj.effectiveDepthIn * s
      drawRect(color = c.copy(alpha = 0.28f), topLeft = Offset(x, y), size = Size(w, h))
      drawRect(color = c, topLeft = Offset(x, y), size = Size(w, h), style = Stroke(width = 1.4f))
    }

    val sh = project.shutter
    val off = sh.offsetIn * s
    val sw = sh.widthIn * s
    when (sh.wall) {
      WallSide.FRONT ->
        drawLine(ClearanceAmber, Offset(ox + off, oy + drawH), Offset(ox + off + sw, oy + drawH), strokeWidth = 4f)
      WallSide.BACK ->
        drawLine(ClearanceAmber, Offset(ox + off, oy), Offset(ox + off + sw, oy), strokeWidth = 4f)
      WallSide.LEFT ->
        drawLine(ClearanceAmber, Offset(ox, oy + off), Offset(ox, oy + off + sw), strokeWidth = 4f)
      WallSide.RIGHT ->
        drawLine(ClearanceAmber, Offset(ox + drawW, oy + off), Offset(ox + drawW, oy + off + sw), strokeWidth = 4f)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateProjectDialog(
  onDismiss: () -> Unit,
  onCreate: (String, ProjectCategory, Int, Int, Int, Boolean) -> Unit,
) {
  var category by remember { mutableStateOf(ProjectCategory.SHOP) }
  var name by remember { mutableStateOf("") }
  var widthIn by remember { mutableStateOf(category.defaultRoom.widthIn.toString()) }
  var lengthIn by remember { mutableStateOf(category.defaultRoom.lengthIn.toString()) }
  var wallHIn by remember { mutableStateOf(category.defaultRoom.wallHeightIn.toString()) }
  var includeStarter by remember { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create New Project") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Project Name (e.g. Boutique Shop)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_project_name_input"),
        )
        Text("Space Type", style = MaterialTheme.typography.labelMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          ProjectCategory.entries.forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = {
                category = cat
                widthIn = cat.defaultRoom.widthIn.toString()
                lengthIn = cat.defaultRoom.lengthIn.toString()
                wallHIn = cat.defaultRoom.wallHeightIn.toString()
              },
              label = { Text(cat.label) },
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = widthIn,
            onValueChange = { widthIn = it.filter(Char::isDigit).take(4) },
            label = { Text("Width (in)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = lengthIn,
            onValueChange = { lengthIn = it.filter(Char::isDigit).take(4) },
            label = { Text("Length (in)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().clickable { includeStarter = !includeStarter },
        ) {
          Checkbox(checked = includeStarter, onCheckedChange = { includeStarter = it })
          Text("Include starter furniture for ${category.label}", style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onCreate(
            name.ifBlank { "${category.label} Layout" },
            category,
            (widthIn.toIntOrNull() ?: category.defaultRoom.widthIn).coerceIn(24, 1200),
            (lengthIn.toIntOrNull() ?: category.defaultRoom.lengthIn).coerceIn(24, 1200),
            (wallHIn.toIntOrNull() ?: category.defaultRoom.wallHeightIn).coerceIn(48, 240),
            includeStarter,
          )
        },
        modifier = Modifier.testTag("confirm_create_project_button"),
      ) {
        Text("Create")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
