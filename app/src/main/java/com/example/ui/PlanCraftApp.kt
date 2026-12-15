package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CadFormat
import com.example.data.CadScaleUnit
import com.example.model.AppScreen
import com.example.model.DefaultData
import com.example.model.MeasurementUnit
import com.example.model.ObjectClearances
import com.example.model.ObjectPreset
import com.example.model.PairwiseGap
import com.example.model.PlanCraftState
import com.example.model.UnitFormat
import com.example.model.ViewMode
import com.example.ui.canvas2d.FloorPlan2DView
import com.example.ui.components.TopRightHamburgerDrawer
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.panels.AiAssistantSheetContent
import com.example.ui.panels.BackupCenterSheetContent
import com.example.ui.panels.CadExportSheetContent
import com.example.ui.panels.ChangelogDialog
import com.example.ui.panels.ContextualInspectorCard
import com.example.ui.panels.PresetsAndCustomPanel
import com.example.ui.panels.RoomSetupPanel
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.ClearanceRed
import com.example.ui.theme.PlanCraftTheme
import com.example.ui.theme.VermilionAccent
import com.example.ui.view3d.Room3DView
import com.example.ui.welcome.WelcomeScreen
import com.example.viewmodel.PlanCraftViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanCraftApp(viewModel: PlanCraftViewModel = viewModel()) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val clearancesMap by viewModel.clearancesMap.collectAsStateWithLifecycle()
  val pairwiseGaps by viewModel.pairwiseGaps.collectAsStateWithLifecycle()
  val aiConfig by viewModel.aiConfig.collectAsStateWithLifecycle()
  val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
  val isAiLoading by viewModel.isAiLoading.collectAsStateWithLifecycle()
  val aiTestStatus by viewModel.aiTestStatus.collectAsStateWithLifecycle()
  val openRouterFreeModels by viewModel.openRouterFreeModels.collectAsStateWithLifecycle()
  val encryptionEnabled by viewModel.encryptionEnabled.collectAsStateWithLifecycle()
  val snapshots by viewModel.snapshots.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  var showHamburgerMenu by remember { mutableStateOf(false) }
  var showRoomModal by remember { mutableStateOf(false) }
  var showCustomModal by remember { mutableStateOf(false) }
  var showAiModal by remember { mutableStateOf(false) }
  var showBackupModal by remember { mutableStateOf(false) }
  var cadTargetProjectId by remember { mutableStateOf<String?>(null) }
  var showCadModal by remember { mutableStateOf(false) }
  var showChangelogDialog by remember { mutableStateOf(false) }
  var showUnitMenu by remember { mutableStateOf(false) }
  var openCreateProjectTrigger by remember { mutableStateOf(0) }

  var isInspectorExpanded by remember { mutableStateOf(false) }
  var isDraggingObject by remember { mutableStateOf(false) }

  // Pending payloads for SAF CreateDocument launchers & encrypted restore prompt
  var pendingSaveContent by remember { mutableStateOf<String?>(null) }
  var pendingEncryptedRestoreText by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(state.selectedObjectId) {
    isInspectorExpanded = false
  }
  LaunchedEffect(isDraggingObject) {
    if (isDraggingObject) isInspectorExpanded = false
  }

  val saveFileLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri: Uri? ->
      val content = pendingSaveContent
      pendingSaveContent = null
      if (uri != null && content != null) {
        runCatching {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
          }
        }.onSuccess {
          viewModel.showMessage("Saved file successfully")
        }.onFailure { err ->
          viewModel.showMessage("Save failed: ${err.message}")
        }
      }
    }

  val importBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      if (uri != null) {
        val rawText =
          runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
          }.getOrNull()
        if (rawText != null) {
          val inspected = viewModel.inspectBackup(rawText).getOrNull()
          if (inspected?.isEncrypted == true) {
            pendingEncryptedRestoreText = rawText
          } else {
            viewModel.restoreFromBackupText(rawText, passphrase = "").onFailure { err ->
              viewModel.showMessage(err.message ?: "Import failed")
            }
          }
        }
      }
    }

  fun shareCachedFile(filename: String, mimeType: String, content: String, chooserTitle: String) {
    runCatching {
      val dir = File(context.cacheDir, "backups").apply { mkdirs() }
      val file = File(dir, filename)
      file.writeText(content)
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val intent =
        Intent(Intent.ACTION_SEND).apply {
          type = mimeType
          putExtra(Intent.EXTRA_STREAM, uri)
          putExtra(Intent.EXTRA_SUBJECT, filename)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      context.startActivity(Intent.createChooser(intent, chooserTitle))
    }.onFailure {
      viewModel.showMessage("Share failed: ${it.message}")
    }
  }

  LaunchedEffect(state.statusMessage) {
    val msg = state.statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  // Back in Editor returns to Dashboard when no overlay sheet is open
  if (
    state.currentScreen == AppScreen.EDITOR &&
      !showHamburgerMenu &&
      !showRoomModal &&
      !showCustomModal &&
      !showAiModal &&
      !showBackupModal &&
      !showCadModal &&
      !showChangelogDialog
  ) {
    BackHandler { viewModel.navigateToDashboard() }
  }

  val selectedObject =
    remember(state.objects, state.selectedObjectId) {
      state.objects.find { it.id == state.selectedObjectId }
    }

  val quickDockPresets = remember {
    listOf(
      "Desk" to DefaultData.builtInPresets.first { it.id == "preset_desk" },
      "Table" to DefaultData.builtInPresets.first { it.id == "preset_table" },
      "Almirah" to DefaultData.builtInPresets.first { it.id == "preset_almirah" },
      "Rack" to DefaultData.builtInPresets.first { it.id == "preset_wall_rack" },
      "Counter" to DefaultData.builtInPresets.first { it.id == "preset_glass_counter" },
    )
  }

  PlanCraftTheme(darkTheme = state.isDarkTheme) {
    Box(modifier = Modifier.fillMaxSize()) {
      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
          SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.navigationBarsPadding().padding(bottom = 80.dp),
          )
        },
        topBar = {
          if (state.currentScreen == AppScreen.EDITOR) {
            EditorTopHeader(
              projectName = state.activeProject?.name ?: "Workspace",
              roomWidthIn = state.room.widthIn,
              roomLengthIn = state.room.lengthIn,
              measurementUnit = state.measurementUnit,
              viewMode = state.viewMode,
              isSpaceViewActive = state.isSpaceViewActive,
              showUnitMenu = showUnitMenu,
              onBackToDashboard = viewModel::navigateToDashboard,
              onOpenRoomModal = { showRoomModal = true },
              onSetViewMode = viewModel::setViewMode,
              onToggleSpaceView = viewModel::toggleSpaceView,
              onToggleUnitMenu = { showUnitMenu = !showUnitMenu },
              onDismissUnitMenu = { showUnitMenu = false },
              onSelectUnit = { unit ->
                viewModel.setMeasurementUnit(unit)
                showUnitMenu = false
              },
              onOpenHamburger = { showHamburgerMenu = true },
            )
          }
        },
      ) { innerPadding ->
        when (state.currentScreen) {
          AppScreen.WELCOME -> {
            WelcomeScreen(
              hasExistingProjects = state.projects.isNotEmpty(),
              onStartWithProjects = { viewModel.completeWelcome(withStarters = true) },
              onCreateFirstProject = {
                viewModel.completeWelcome(withStarters = false)
                openCreateProjectTrigger++
              },
              modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
          }
          AppScreen.DASHBOARD -> {
            DashboardScreen(
              projects = state.projects,
              activeProjectId = state.activeProjectId,
              measurementUnit = state.measurementUnit,
              isDarkTheme = state.isDarkTheme,
              encryptionEnabled = encryptionEnabled,
              openCreateDialogTrigger = openCreateProjectTrigger,
              onOpenProject = viewModel::openProject,
              onCreateProject = { name, cat, wIn, lIn, hIn, starter ->
                viewModel.createProject(name, cat, wIn, lIn, hIn, starter, openImmediately = true)
              },
              onLoadStarterProjects = viewModel::loadStarterProjects,
              onRenameProject = viewModel::renameProject,
              onDuplicateProject = viewModel::duplicateProject,
              onDeleteProject = viewModel::deleteProject,
              onExportCadProject = { id ->
                cadTargetProjectId = id
                showCadModal = true
              },
              onOpenAiAssistant = { showAiModal = true },
              onOpenBackupCenter = { showBackupModal = true },
              onSelectUnit = viewModel::setMeasurementUnit,
              onToggleTheme = viewModel::toggleTheme,
              onOpenWelcomeGuide = viewModel::openWelcomeGuide,
              onOpenChangelog = { showChangelogDialog = true },
              modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
          }
          AppScreen.EDITOR -> {
          BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
          ) {
            val isWide = maxWidth >= 720.dp
            val isSplitSideBySide = maxWidth >= 660.dp

            WorkspaceViewports(
              viewMode = state.viewMode,
              isSplitSideBySide = isSplitSideBySide,
              state = state,
              clearancesMap = clearancesMap,
              pairwiseGaps = pairwiseGaps,
              viewModel = viewModel,
              onDraggingChanged = { dragging -> isDraggingObject = dragging },
            )

            // Minimized Contextual Inspector (hidden in Space View or when nothing selected)
            AnimatedVisibility(
              visible = selectedObject != null && !state.isSpaceViewActive,
              enter = fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 6 },
              exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 6 },
              modifier =
                if (isWide) {
                  Modifier.align(Alignment.TopEnd).padding(12.dp).width(320.dp)
                } else {
                  Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = 78.dp)
                    .widthIn(max = 520.dp)
                },
            ) {
              if (selectedObject != null) {
                ContextualInspectorCard(
                  obj = selectedObject,
                  room = state.room,
                  clearances = clearancesMap[selectedObject.id],
                  measurementUnit = state.measurementUnit,
                  isCompactPhone = !isWide,
                  isExpanded = isInspectorExpanded,
                  isDragging = isDraggingObject,
                  onToggleExpanded = { isInspectorExpanded = !isInspectorExpanded },
                  onClose = { viewModel.selectObject(null) },
                  onUpdateObject = viewModel::updateObject,
                  onRotate90 = viewModel::rotateObject90,
                  onDuplicate = viewModel::duplicateObject,
                  onDelete = viewModel::deleteObject,
                  onNudge = viewModel::nudgeSelected,
                  modifier = Modifier.fillMaxWidth().testTag("contextual_inspector"),
                )
              }
            }

            // Space View Floating Multi-Select Readout Card
            AnimatedVisibility(
              visible = state.isSpaceViewActive,
              enter = fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 6 },
              exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 6 },
              modifier =
                Modifier.align(Alignment.BottomCenter)
                  .navigationBarsPadding()
                  .padding(start = 12.dp, end = 12.dp, bottom = 78.dp)
                  .widthIn(max = 540.dp),
            ) {
              SpaceViewReadoutBar(
                selectedCount = state.spaceSelectedIds.size,
                pairwiseGaps = pairwiseGaps,
                unit = state.measurementUnit,
                onClearSelection = viewModel::clearSpaceSelection,
                onExitSpaceView = viewModel::toggleSpaceView,
              )
            }

            // Bottom Quick-Add Dock + Onboarding Hint
            Column(
              modifier =
                Modifier.align(Alignment.BottomCenter)
                  .navigationBarsPadding()
                  .padding(horizontal = 12.dp, vertical = 12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AnimatedVisibility(
                visible = !state.hasInteracted && selectedObject == null && !state.isSpaceViewActive,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
              ) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                  Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      "Tap + below to add items, drag shutter handles, or open ≡ menu for AI & CAD",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IconButton(
                      onClick = viewModel::dismissOnboardingHint,
                      modifier = Modifier.size(32.dp),
                    ) {
                      Icon(
                        Icons.Default.Close,
                        contentDescription = "Dismiss hint",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }

              FloatingActionDock(
                presets = quickDockPresets,
                onQuickAdd = viewModel::addObjectFromPreset,
                onOpenCustom = { showCustomModal = true },
              )
            }
          }
          }
        }
      }

      // Top-Right Hamburger Navigation Drawer (used while working in the Editor)
      TopRightHamburgerDrawer(
        visible = showHamburgerMenu,
        currentScreen = state.currentScreen,
        activeProjectName = state.activeProject?.name ?: "PlanCraft",
        measurementUnit = state.measurementUnit,
        clearanceMode = state.clearanceMode,
        isSpaceViewActive = state.isSpaceViewActive,
        isDarkTheme = state.isDarkTheme,
        encryptionEnabled = encryptionEnabled,
        canUndo = state.canUndo,
        canRedo = state.canRedo,
        onDismiss = { showHamburgerMenu = false },
        onOpenDashboard = viewModel::navigateToDashboard,
        onOpenEditor = viewModel::navigateToEditor,
        onOpenRoomSetup = { showRoomModal = true },
        onOpenAiAssistant = { showAiModal = true },
        onOpenBackupCenter = { showBackupModal = true },
        onOpenCadExport = {
          cadTargetProjectId = state.activeProjectId
          showCadModal = true
        },
        onOpenWelcomeGuide = viewModel::openWelcomeGuide,
        onOpenChangelog = { showChangelogDialog = true },
        onToggleSpaceView = viewModel::toggleSpaceView,
        onSelectClearanceMode = viewModel::setClearanceMode,
        onSelectUnit = viewModel::setMeasurementUnit,
        onToggleTheme = viewModel::toggleTheme,
        onUndo = viewModel::undo,
        onRedo = viewModel::redo,
        onTidyGrid = viewModel::tidySnapAllToGrid,
        onClearRoom = viewModel::clearRoomObjects,
        onResetStarter = viewModel::resetToStarterRoom,
      )
    }

    // Room Setup Modal
    if (showRoomModal) {
      BackHandler { showRoomModal = false }
      ModalBottomSheet(
        onDismissRequest = { showRoomModal = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        Column(modifier = Modifier.fillMaxWidth().heightIn(max = 580.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Room & Shutter Setup", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { showRoomModal = false }, modifier = Modifier.size(40.dp)) {
              Icon(Icons.Default.Close, contentDescription = "Close")
            }
          }
          HorizontalDivider()
          RoomSetupPanel(
            room = state.room,
            shutter = state.shutter,
            measurementUnit = state.measurementUnit,
            onSelectUnit = viewModel::setMeasurementUnit,
            onUpdateRoom = viewModel::updateRoom,
            onUpdateShutter = viewModel::updateShutter,
            onExportJson = {
              showRoomModal = false
              showBackupModal = true
            },
            onImportJson = {
              showRoomModal = false
              importBackupLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
            },
            onClearObjects = {
              viewModel.clearRoomObjects()
              showRoomModal = false
            },
            onResetDefault = {
              viewModel.resetToStarterRoom()
              showRoomModal = false
            },
          )
        }
      }
    }

    // Presets & Custom Object Modal
    if (showCustomModal) {
      BackHandler { showCustomModal = false }
      ModalBottomSheet(
        onDismissRequest = { showCustomModal = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        Column(modifier = Modifier.fillMaxWidth().heightIn(max = 600.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Presets & Custom Object", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { showCustomModal = false }, modifier = Modifier.size(40.dp)) {
              Icon(Icons.Default.Close, contentDescription = "Close")
            }
          }
          HorizontalDivider()
          PresetsAndCustomPanel(
            customPresets = state.customPresets,
            onAddPreset = { preset ->
              viewModel.addObjectFromPreset(preset)
              showCustomModal = false
            },
            onDeleteCustomPreset = viewModel::deleteCustomPreset,
            onCreateCustomObject = { name, w, d, h, elev, color, cat, save ->
              viewModel.createCustomObject(name, w, d, h, elev, color, cat, save)
              showCustomModal = false
            },
          )
        }
      }
    }

    // AI Space Architect + OpenRouter Free + Custom Provider Manual Modal
    if (showAiModal) {
      BackHandler { showAiModal = false }
      ModalBottomSheet(
        onDismissRequest = { showAiModal = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        AiAssistantSheetContent(
          activeProject = state.activeProject,
          aiConfig = aiConfig,
          freeModels = openRouterFreeModels,
          messages = aiMessages,
          isLoading = isAiLoading,
          testStatus = aiTestStatus,
          onUpdateConfig = viewModel::updateAiConfig,
          onTestConnection = viewModel::testAiConnection,
          onRefreshFreeModels = viewModel::refreshOpenRouterFreeModels,
          onSendPrompt = { prompt -> viewModel.sendAiPrompt(prompt, state.activeProjectId) },
          onClearChat = viewModel::clearAiChat,
          onApplyToActive = { objs, room ->
            viewModel.applyAiLayoutToActiveProject(objs, room)
            showAiModal = false
          },
          onCreateNewProject = { title, cat, objs, room ->
            viewModel.createProjectFromAi(title, cat, objs, room)
            showAiModal = false
          },
          onClose = { showAiModal = false },
        )
      }
    }

    // Toggleable Encrypted Backup & Multiple Backup Ways Modal
    if (showBackupModal) {
      BackHandler { showBackupModal = false }
      ModalBottomSheet(
        onDismissRequest = { showBackupModal = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        BackupCenterSheetContent(
          encryptionEnabled = encryptionEnabled,
          snapshots = snapshots,
          projectCount = state.projects.size,
          onToggleEncryption = viewModel::setEncryptionEnabled,
          onExportBackupFile = { encrypt, pass ->
            viewModel.buildBackupPayload(encrypt, pass).fold(
              onSuccess = { payload ->
                pendingSaveContent = payload
                val ext = if (encrypt) "plancraft_encrypted.pcbak" else "plancraft_backup.json"
                saveFileLauncher.launch(ext)
              },
              onFailure = { viewModel.showMessage(it.message ?: "Backup error") },
            )
          },
          onShareBackupFile = { encrypt, pass ->
            viewModel.buildBackupPayload(encrypt, pass).fold(
              onSuccess = { payload ->
                val name = if (encrypt) "plancraft_encrypted.pcbak" else "plancraft_backup.json"
                shareCachedFile(name, "application/json", payload, "Share PlanCraft Backup")
              },
              onFailure = { viewModel.showMessage(it.message ?: "Backup error") },
            )
          },
          onSaveSnapshot = { label, encrypt, pass ->
            viewModel.saveBackupSnapshot(label, encrypt, pass).onFailure {
              viewModel.showMessage(it.message ?: "Snapshot failed")
            }
          },
          onCopyBackupText = { encrypt, pass ->
            viewModel.buildBackupPayload(encrypt, pass).fold(
              onSuccess = { payload ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("PlanCraft Backup", payload))
              },
              onFailure = { viewModel.showMessage(it.message ?: "Copy failed") },
            )
          },
          onImportBackupFile = {
            importBackupLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/*", "*/*"))
          },
          onRestorePastedText = { raw, pass -> viewModel.restoreFromBackupText(raw, pass) },
          onRestoreSnapshot = { id, pass -> viewModel.restoreSnapshot(id, pass) },
          onDeleteSnapshot = viewModel::deleteSnapshot,
          onClose = { showBackupModal = false },
        )
      }
    }

    // CAD Export Modal (.DXF / .OBJ / .SVG)
    if (showCadModal) {
      BackHandler { showCadModal = false }
      ModalBottomSheet(
        onDismissRequest = { showCadModal = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        CadExportSheetContent(
          projects = state.projects,
          initialProjectId = cadTargetProjectId ?: state.activeProjectId,
          onSaveCadFile = { projId, fmt, scale ->
            val (filename, content) = viewModel.exportProjectToCad(projId, fmt, scale)
            pendingSaveContent = content
            saveFileLauncher.launch(filename)
          },
          onShareCadFile = { projId, fmt, scale ->
            val (filename, content) = viewModel.exportProjectToCad(projId, fmt, scale)
            shareCachedFile(filename, fmt.mimeType, content, "Share CAD Export ($filename)")
          },
          onClose = { showCadModal = false },
        )
      }
    }

    // Encrypted File Import Passphrase Prompt
    pendingEncryptedRestoreText?.let { encryptedRaw ->
      var passInput by remember { mutableStateOf("") }
      var decryptErr by remember { mutableStateOf<String?>(null) }
      AlertDialog(
        onDismissRequest = { pendingEncryptedRestoreText = null },
        title = { Text("Encrypted Backup File") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Enter the passphrase used to encrypt this PlanCraft backup file:")
            OutlinedTextField(
              value = passInput,
              onValueChange = {
                passInput = it
                decryptErr = null
              },
              label = { Text("Passphrase") },
              singleLine = true,
              visualTransformation = PasswordVisualTransformation(),
              modifier = Modifier.fillMaxWidth(),
            )
            decryptErr?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ClearanceRed) }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              viewModel.restoreFromBackupText(encryptedRaw, passInput).fold(
                onSuccess = {
                  pendingEncryptedRestoreText = null
                  showBackupModal = false
                },
                onFailure = { decryptErr = it.message ?: "Incorrect passphrase" },
              )
            }
          ) {
            Text("Decrypt & Restore")
          }
        },
        dismissButton = {
          TextButton(onClick = { pendingEncryptedRestoreText = null }) { Text("Cancel") }
        },
      )
    }

    if (showChangelogDialog) {
      ChangelogDialog(onDismiss = { showChangelogDialog = false })
    }
  }
}

@Composable
private fun EditorTopHeader(
  projectName: String,
  roomWidthIn: Int,
  roomLengthIn: Int,
  measurementUnit: MeasurementUnit,
  viewMode: ViewMode,
  isSpaceViewActive: Boolean,
  showUnitMenu: Boolean,
  onBackToDashboard: () -> Unit,
  onOpenRoomModal: () -> Unit,
  onSetViewMode: (ViewMode) -> Unit,
  onToggleSpaceView: () -> Unit,
  onToggleUnitMenu: () -> Unit,
  onDismissUnitMenu: () -> Unit,
  onSelectUnit: (MeasurementUnit) -> Unit,
  onOpenHamburger: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.statusBarsPadding()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Left: Back to Dashboard + Room Size pill
        Row(
          modifier = Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState()),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          IconButton(
            onClick = onBackToDashboard,
            modifier = Modifier.size(40.dp).testTag("back_to_dashboard_button"),
          ) {
            Icon(
              Icons.Default.Dashboard,
              contentDescription = "Projects Dashboard",
              modifier = Modifier.size(20.dp),
            )
          }

          Surface(
            onClick = onOpenRoomModal,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.testTag("room_size_pill"),
          ) {
            Text(
              "${projectName.take(12)} · ${UnitFormat.formatRoomSizeBadge(roomWidthIn, roomLengthIn, measurementUnit)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }

          // Center Segmented Pill (2D | 3D | Split)
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Row(
              modifier = Modifier.padding(3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              ViewMode.entries.forEach { mode ->
                val active = viewMode == mode
                Surface(
                  onClick = { onSetViewMode(mode) },
                  shape = RoundedCornerShape(50),
                  color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                  border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                  modifier = Modifier.testTag("view_mode_${mode.name.lowercase()}"),
                ) {
                  Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelMedium,
                    color =
                      if (active) MaterialTheme.colorScheme.onSurface
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }

          // Space View toggle pill
          Surface(
            onClick = onToggleSpaceView,
            shape = RoundedCornerShape(50),
            color = if (isSpaceViewActive) VermilionAccent else MaterialTheme.colorScheme.surfaceVariant,
            border =
              BorderStroke(
                1.dp,
                if (isSpaceViewActive) VermilionAccent else MaterialTheme.colorScheme.outline,
              ),
            modifier = Modifier.testTag("space_view_toggle_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                Icons.Default.CompareArrows,
                contentDescription = "Space View",
                modifier = Modifier.size(14.dp),
                tint = if (isSpaceViewActive) Color.White else MaterialTheme.colorScheme.onSurface,
              )
              Text(
                "Space",
                style = MaterialTheme.typography.labelSmall,
                color = if (isSpaceViewActive) Color.White else MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          // Unit selector pill
          Box {
            Surface(
              onClick = onToggleUnitMenu,
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.testTag("unit_selector_pill"),
            ) {
              Text(
                measurementUnit.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
              )
            }
            DropdownMenu(expanded = showUnitMenu, onDismissRequest = onDismissUnitMenu) {
              MeasurementUnit.entries.forEach { unit ->
                DropdownMenuItem(
                  text = { Text(unit.fullLabel) },
                  trailingIcon = {
                    if (measurementUnit == unit) {
                      Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                  },
                  onClick = { onSelectUnit(unit) },
                )
              }
            }
          }
        }

        // Far Top-Right Corner: Hamburger Menu Button
        IconButton(
          onClick = onOpenHamburger,
          modifier = Modifier.size(44.dp).testTag("hamburger_menu_button"),
        ) {
          Icon(
            Icons.Default.Menu,
            contentDescription = "Open navigation menu",
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
  }
}

@Composable
private fun SpaceViewReadoutBar(
  selectedCount: Int,
  pairwiseGaps: List<PairwiseGap>,
  unit: MeasurementUnit,
  onClearSelection: () -> Unit,
  onExitSpaceView: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, VermilionAccent.copy(alpha = 0.6f)),
    modifier = Modifier.fillMaxWidth().testTag("space_view_readout_bar"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text =
            when (selectedCount) {
              0 -> "Space View: Tap 1 or more objects"
              1 -> "1 selected · 4-way clearances shown (tap another to compare)"
              else -> "$selectedCount objects selected · ${pairwiseGaps.size} spacing gaps"
            },
          style = MaterialTheme.typography.labelMedium,
          modifier = Modifier.weight(1f),
        )
        if (selectedCount > 0) {
          TextButton(onClick = onClearSelection) { Text("Clear") }
        }
        OutlinedButton(onClick = onExitSpaceView, shape = RoundedCornerShape(50)) {
          Text("Done", style = MaterialTheme.typography.labelSmall)
        }
      }

      if (pairwiseGaps.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          pairwiseGaps.forEach { gap ->
            val chipColor =
              when {
                gap.isOverlapping -> ClearanceRed
                gap.gapIn >= 30f -> ClearanceGreen
                gap.gapIn >= 24f -> ClearanceAmber
                else -> ClearanceRed
              }
            val valText =
              if (gap.isOverlapping) "Overlap"
              else UnitFormat.formatClearanceCompact(gap.gapIn, unit)
            Surface(
              shape = RoundedCornerShape(50),
              color = chipColor.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, chipColor.copy(alpha = 0.45f)),
            ) {
              Text(
                "${gap.nameA} ↔ ${gap.nameB}: $valText",
                style = MaterialTheme.typography.labelSmall,
                color = chipColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FloatingActionDock(
  presets: List<Pair<String, ObjectPreset>>,
  onQuickAdd: (ObjectPreset) -> Unit,
  onOpenCustom: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      modifier =
        Modifier.horizontalScroll(rememberScrollState())
          .padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      presets.forEach { (shortLabel, preset) ->
        Surface(
          onClick = { onQuickAdd(preset) },
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.heightIn(min = 40.dp).testTag("dock_add_${shortLabel.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              Icons.Default.Add,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              shortLabel,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      Surface(
        onClick = onOpenCustom,
        shape = RoundedCornerShape(50),
        color = VermilionAccent,
        modifier = Modifier.heightIn(min = 40.dp).testTag("dock_add_custom"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = Color.White,
          )
          Text(
            "Custom",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
          )
        }
      }
    }
  }
}

@Composable
private fun WorkspaceViewports(
  viewMode: ViewMode,
  isSplitSideBySide: Boolean,
  state: PlanCraftState,
  clearancesMap: Map<String, ObjectClearances>,
  pairwiseGaps: List<PairwiseGap>,
  viewModel: PlanCraftViewModel,
  onDraggingChanged: (Boolean) -> Unit,
) {
  when (viewMode) {
    ViewMode.PLAN_2D -> {
      FloorPlan2DView(
        state = state,
        clearancesMap = clearancesMap,
        pairwiseGaps = pairwiseGaps,
        onSelectObject = viewModel::selectObject,
        onBeginDrag = viewModel::beginDragTransaction,
        onMoveObject = viewModel::moveObject,
        onUpdateShutter = viewModel::updateShutter,
        onDraggingChanged = onDraggingChanged,
        onNudgeSelected = viewModel::nudgeSelected,
        onRotateSelected = viewModel::rotateObject90,
        onToggleSnap = viewModel::toggleSnap,
        modifier = Modifier.fillMaxSize(),
      )
    }
    ViewMode.VIEW_3D -> {
      Room3DView(
        state = state,
        clearancesMap = clearancesMap,
        pairwiseGaps = pairwiseGaps,
        onSelectObject = viewModel::selectObject,
        onBeginDrag = viewModel::beginDragTransaction,
        onMoveObject = viewModel::moveObject,
        onDraggingChanged = onDraggingChanged,
        onCameraPreset = viewModel::triggerCameraPreset,
        modifier = Modifier.fillMaxSize(),
      )
    }
    ViewMode.SPLIT -> {
      if (isSplitSideBySide) {
        Row(modifier = Modifier.fillMaxSize()) {
          FloorPlan2DView(
            state = state,
            clearancesMap = clearancesMap,
            pairwiseGaps = pairwiseGaps,
            onSelectObject = viewModel::selectObject,
            onBeginDrag = viewModel::beginDragTransaction,
            onMoveObject = viewModel::moveObject,
            onUpdateShutter = viewModel::updateShutter,
            onDraggingChanged = onDraggingChanged,
            onNudgeSelected = viewModel::nudgeSelected,
            onRotateSelected = viewModel::rotateObject90,
            onToggleSnap = viewModel::toggleSnap,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          )
          VerticalDivider(color = MaterialTheme.colorScheme.outline)
          Room3DView(
            state = state,
            clearancesMap = clearancesMap,
            pairwiseGaps = pairwiseGaps,
            onSelectObject = viewModel::selectObject,
            onBeginDrag = viewModel::beginDragTransaction,
            onMoveObject = viewModel::moveObject,
            onDraggingChanged = onDraggingChanged,
            onCameraPreset = viewModel::triggerCameraPreset,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          )
        }
      } else {
        Column(modifier = Modifier.fillMaxSize()) {
          FloorPlan2DView(
            state = state,
            clearancesMap = clearancesMap,
            pairwiseGaps = pairwiseGaps,
            onSelectObject = viewModel::selectObject,
            onBeginDrag = viewModel::beginDragTransaction,
            onMoveObject = viewModel::moveObject,
            onUpdateShutter = viewModel::updateShutter,
            onDraggingChanged = onDraggingChanged,
            onNudgeSelected = viewModel::nudgeSelected,
            onRotateSelected = viewModel::rotateObject90,
            onToggleSnap = viewModel::toggleSnap,
            modifier = Modifier.weight(1f).fillMaxWidth(),
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline)
          Room3DView(
            state = state,
            clearancesMap = clearancesMap,
            pairwiseGaps = pairwiseGaps,
            onSelectObject = viewModel::selectObject,
            onBeginDrag = viewModel::beginDragTransaction,
            onMoveObject = viewModel::moveObject,
            onDraggingChanged = onDraggingChanged,
            onCameraPreset = viewModel::triggerCameraPreset,
            modifier = Modifier.weight(1f).fillMaxWidth(),
          )
        }
      }
    }
  }
}
