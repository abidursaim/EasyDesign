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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.UpdateState
import com.example.model.AppScreen
import com.example.model.CameraPreset
import com.example.model.ClearanceMode
import com.example.model.DefaultData
import com.example.model.EasyDesignState
import com.example.model.MeasurementUnit
import com.example.model.ObjectClearances
import com.example.model.ObjectPreset
import com.example.model.PairwiseGap
import com.example.model.ThemeMode
import com.example.model.UnitFormat
import com.example.model.ViewMode
import com.example.ui.canvas2d.FloorPlan2DView
import com.example.ui.components.FloatingAiOverlay
import com.example.ui.components.TopRightHamburgerDrawer
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.panels.AboutSheetContent
import com.example.ui.panels.AiAssistantSheetContent
import com.example.ui.panels.BackupCenterSheetContent
import com.example.ui.panels.CadExportSheetContent
import com.example.ui.panels.ChangelogDialog
import com.example.ui.panels.ContextualInspectorCard
import com.example.ui.panels.GuidesSheetContent
import com.example.ui.panels.MaximizedObjectEditSheetContent
import com.example.ui.panels.PresetsAndCustomPanel
import com.example.ui.panels.PriceShortlistSheetContent
import com.example.ui.panels.RoomSetupPanel
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.ClearanceRed
import com.example.ui.theme.EasyDesignTheme
import com.example.ui.theme.VermilionAccent
import com.example.ui.view3d.Room3DView
import com.example.ui.welcome.WelcomeScreen
import com.example.viewmodel.EasyDesignViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EasyDesignApp(viewModel: EasyDesignViewModel = viewModel()) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val clearancesMap by viewModel.clearancesMap.collectAsStateWithLifecycle()
  val wallEndingsMap by viewModel.wallEndingsMap.collectAsStateWithLifecycle()
  val pairwiseGaps by viewModel.pairwiseGaps.collectAsStateWithLifecycle()
  val objectToOthersGaps by viewModel.objectToOthersGaps.collectAsStateWithLifecycle()
  val aiConfig by viewModel.aiConfig.collectAsStateWithLifecycle()
  val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
  val isAiLoading by viewModel.isAiLoading.collectAsStateWithLifecycle()
  val aiLiveStatus by viewModel.aiLiveStatus.collectAsStateWithLifecycle()
  val aiLiveElapsedSec by viewModel.aiLiveElapsedSec.collectAsStateWithLifecycle()
  val shouldShowAiSuggestion by viewModel.shouldShowAiSuggestion.collectAsStateWithLifecycle()
  val aiTestStatus by viewModel.aiTestStatus.collectAsStateWithLifecycle()
  val openRouterFreeModels by viewModel.openRouterFreeModels.collectAsStateWithLifecycle()
  val encryptionEnabled by viewModel.encryptionEnabled.collectAsStateWithLifecycle()
  val autoBackupConfig by viewModel.autoBackupConfig.collectAsStateWithLifecycle()
  val updateConfig by viewModel.updateConfig.collectAsStateWithLifecycle()
  val updateState by viewModel.updateState.collectAsStateWithLifecycle()
  val snapshots by viewModel.snapshots.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  var showHamburgerMenu by remember { mutableStateOf(false) }
  var showRoomModal by remember { mutableStateOf(false) }
  var showCustomModal by remember { mutableStateOf(false) }
  var showAiModal by remember { mutableStateOf(false) }
  var aiModalInitialTab by remember { mutableIntStateOf(0) }
  var showBackupModal by remember { mutableStateOf(false) }
  var cadTargetProjectId by remember { mutableStateOf<String?>(null) }
  var showCadModal by remember { mutableStateOf(false) }
  var priceTargetProjectId by remember { mutableStateOf<String?>(null) }
  var showPriceShortlistModal by remember { mutableStateOf(false) }
  var showChangelogDialog by remember { mutableStateOf(false) }
  var showAboutModal by remember { mutableStateOf(false) }
  var showGuidesModal by remember { mutableStateOf(false) }
  var showUnitMenu by remember { mutableStateOf(false) }
  var showQuickAddBar by remember { mutableStateOf(false) }
  var openCreateProjectTrigger by remember { mutableIntStateOf(0) }

  // Double-tap / Tune button maximized Edit Modal Sheet
  var maximizedEditObjectId by remember { mutableStateOf<String?>(null) }
  var isDraggingObject by remember { mutableStateOf(false) }

  // Pending payloads for SAF CreateDocument launchers & encrypted restore prompt
  var pendingSaveContent by remember { mutableStateOf<String?>(null) }
  var pendingSaveBytes by remember { mutableStateOf<ByteArray?>(null) }
  var pendingEncryptedRestoreText by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(isDraggingObject) {
    if (isDraggingObject) maximizedEditObjectId = null
  }
  LaunchedEffect(state.objects) {
    val editId = maximizedEditObjectId
    if (editId != null && state.objects.none { it.id == editId }) {
      maximizedEditObjectId = null
    }
  }

  val saveFileLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri: Uri? ->
      val textPayload = pendingSaveContent
      val bytePayload = pendingSaveBytes
      pendingSaveContent = null
      pendingSaveBytes = null
      if (uri != null && (textPayload != null || bytePayload != null)) {
        runCatching {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytePayload ?: textPayload!!.toByteArray(Charsets.UTF_8))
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

  fun shareCachedBytes(
    filename: String,
    mimeType: String,
    bytes: ByteArray,
    chooserTitle: String,
  ) {
    runCatching {
      val dir = File(context.cacheDir, "backups").apply { mkdirs() }
      val file = File(dir, filename)
      file.writeBytes(bytes)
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

  fun shareCachedFile(filename: String, mimeType: String, content: String, chooserTitle: String) {
    shareCachedBytes(filename, mimeType, content.toByteArray(Charsets.UTF_8), chooserTitle)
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
      !showPriceShortlistModal &&
      maximizedEditObjectId == null &&
      !showChangelogDialog &&
      !showAboutModal &&
      !showGuidesModal
  ) {
    BackHandler {
      if (showQuickAddBar) showQuickAddBar = false
      else viewModel.navigateToDashboard()
    }
  }

  val selectedObject =
    remember(state.objects, state.selectedObjectId) {
      state.objects.find { it.id == state.selectedObjectId }
    }

  val quickDockPresets = remember {
    listOf(
      "Desk" to DefaultData.builtInPresets.first { it.id == "preset_desk" },
      "Table" to DefaultData.builtInPresets.first { it.id == "preset_table" },
      "Chair" to DefaultData.builtInPresets.first { it.id == "preset_chair" },
      "Stool" to DefaultData.builtInPresets.first { it.id == "preset_stool" },
      "Computer" to DefaultData.builtInPresets.first { it.id == "preset_computer" },
      "Almirah" to DefaultData.builtInPresets.first { it.id == "preset_almirah" },
      "Shelf Almirah" to DefaultData.builtInPresets.first { it.id == "preset_shelfed_almirah" },
      "Counter" to DefaultData.builtInPresets.first { it.id == "preset_glass_counter" },
      "Cashier" to DefaultData.builtInPresets.first { it.id == "preset_cashier_counter" },
      "Rack" to DefaultData.builtInPresets.first { it.id == "preset_wall_rack" },
      "Showcase" to DefaultData.builtInPresets.first { it.id == "preset_display_showcase" },
    )
  }

  val systemDark = isSystemInDarkTheme()
  val effectiveDarkTheme =
    when (state.themeMode) {
      ThemeMode.SYSTEM -> systemDark
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }
  val themedState = remember(state, effectiveDarkTheme) {
    if (state.isDarkTheme == effectiveDarkTheme) state else state.copy(isDarkTheme = effectiveDarkTheme)
  }

  EasyDesignTheme(darkTheme = effectiveDarkTheme) {
    Box(modifier = Modifier.fillMaxSize()) {
      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
          SnackbarHost(
            hostState = snackbarHostState,
            modifier =
              Modifier.navigationBarsPadding()
                .padding(bottom = if (state.currentScreen == AppScreen.EDITOR) 84.dp else 16.dp),
          )
        },
        topBar = {},
      ) { innerPadding ->
        when (state.currentScreen) {
          AppScreen.WELCOME -> {
            WelcomeScreen(
              hasExistingProjects = state.projects.isNotEmpty(),
              measurementUnit = state.measurementUnit,
              currency = state.currency,
              customCurrencySymbol = state.customCurrencySymbol,
              detectedCurrencyInfo = state.detectedCurrencyInfo,
              themeMode = state.themeMode,
              autoBackupEnabled = autoBackupConfig.enabled,
              isAiConfigured = aiConfig.isProviderSelected(),
              aiProviderLabel = aiConfig.providerType.label,
              onSelectUnit = viewModel::setMeasurementUnit,
              onSelectCurrency = viewModel::setCurrency,
              onDetectCurrency = viewModel::detectAndApplyDeviceCurrency,
              onSelectThemeMode = viewModel::setThemeMode,
              onToggleAutoBackup = viewModel::setAutoBackupEnabled,
              onOpenAiSetup = {
                aiModalInitialTab = 1
                showAiModal = true
              },
              onGoToDashboard = { viewModel.completeWelcome(withStarters = false) },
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
              activeCurrencySymbol = state.activeCurrencySymbol,
              themeMode = state.themeMode,
              isDarkTheme = effectiveDarkTheme,
              encryptionEnabled = encryptionEnabled,
              autoBackupEnabled = autoBackupConfig.enabled,
              dismissedGuideBanner = state.dismissedGuideBanner,
              isAiConfigured = aiConfig.isProviderSelected(),
              shouldShowAiSuggestion = shouldShowAiSuggestion,
              openCreateDialogTrigger = openCreateProjectTrigger,
              onDismissAiSuggestion = viewModel::dismissAiSuggestion,
              onOpenAiProviderSetup = {
                aiModalInitialTab = 1
                showAiModal = true
              },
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
              onOpenPriceShortlistProject = { id ->
                priceTargetProjectId = id
                showPriceShortlistModal = true
              },
              onOpenAiAssistant = {
                aiModalInitialTab = 0
                showAiModal = true
              },
              onOpenBackupCenter = { showBackupModal = true },
              onSelectUnit = viewModel::setMeasurementUnit,
              onSelectThemeMode = viewModel::setThemeMode,
              onToggleTheme = viewModel::toggleTheme,
              onOpenGuides = { showGuidesModal = true },
              onDismissGuideBanner = viewModel::dismissGuideBanner,
              onCheckForUpdate = {
                if (updateConfig.repoSlug.isBlank()) {
                  showAboutModal = true
                  viewModel.showMessage("Set your GitHub repo (owner/repo) to enable auto-updates")
                } else {
                  viewModel.checkForAppUpdate(silent = false)
                }
              },
              onOpenWelcomeGuide = viewModel::openWelcomeGuide,
              onOpenChangelog = { showChangelogDialog = true },
              onOpenAbout = { showAboutModal = true },
              modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
          }
          AppScreen.EDITOR -> {
            val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val topHeaderClearance = statusTop + 148.dp
            BoxWithConstraints(
              modifier = Modifier.fillMaxSize(),
            ) {
              val isWide = maxWidth >= 720.dp
              val isSplitSideBySide = maxWidth >= 660.dp

              // Full-bleed edge-to-edge 2D / 3D / Split studio canvas
              WorkspaceViewports(
                viewMode = state.viewMode,
                isSplitSideBySide = isSplitSideBySide,
                state = themedState,
                clearancesMap = clearancesMap,
                wallEndingsMap = wallEndingsMap,
                pairwiseGaps = pairwiseGaps,
                objectToOthersGaps = objectToOthersGaps,
                topOverlayPadding2d = topHeaderClearance,
                viewModel = viewModel,
                onDoubleTapObject = { id ->
                  viewModel.toggleRevealSpacesForObject(id)
                },
                onDraggingChanged = { dragging -> isDraggingObject = dragging },
              )

              // Floating frosted 3-row top pill header stack
              EditorFloatingTopHeader(
                projectName = state.activeProject?.name ?: "Workspace",
                roomWidthIn = state.room.widthIn,
                roomLengthIn = state.room.lengthIn,
                measurementUnit = state.measurementUnit,
                viewMode = state.viewMode,
                clearanceMode = state.clearanceMode,
                cameraPreset = state.cameraPreset,
                isSpaceViewActive = state.isSpaceViewActive,
                isOverallSpaceActive = state.isOverallSpaceActive,
                isDarkTheme = effectiveDarkTheme,
                showUnitMenu = showUnitMenu,
                onBackToDashboard = viewModel::navigateToDashboard,
                onOpenRoomModal = { showRoomModal = true },
                onSetViewMode = viewModel::setViewMode,
                onSelectClearanceMode = viewModel::setClearanceMode,
                onSelectCameraPreset = viewModel::triggerCameraPreset,
                onToggleSpaceView = viewModel::toggleSpaceView,
                onToggleOverallSpace = viewModel::toggleOverallSpace,
                onToggleUnitMenu = { showUnitMenu = !showUnitMenu },
                onDismissUnitMenu = { showUnitMenu = false },
                onSelectUnit = { unit ->
                  viewModel.setMeasurementUnit(unit)
                  showUnitMenu = false
                },
                onOpenHamburger = { showHamburgerMenu = true },
                modifier = Modifier.align(Alignment.TopCenter),
              )

              if (isWide) {
                AnimatedVisibility(
                  visible =
                    selectedObject != null &&
                      !state.isSpaceViewActive &&
                      !state.isOverallSpaceActive &&
                      maximizedEditObjectId == null,
                  enter = fadeIn(tween(150)) + slideInVertically(tween(150)) { -it / 6 },
                  exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 6 },
                  modifier =
                    Modifier.align(Alignment.TopEnd)
                      .padding(top = topHeaderClearance + 4.dp, end = 12.dp)
                      .width(360.dp),
                ) {
                  if (selectedObject != null) {
                    ContextualInspectorCard(
                      obj = selectedObject,
                      measurementUnit = state.measurementUnit,
                      currencySymbol = state.activeCurrencySymbol,
                      isDragging = isDraggingObject,
                      onOpenMaximizedEdit = { maximizedEditObjectId = selectedObject.id },
                      onClose = { viewModel.selectObject(null) },
                      onRotate90 = viewModel::rotateObject90,
                      onDelete = viewModel::deleteObject,
                      modifier = Modifier.fillMaxWidth().testTag("contextual_inspector"),
                    )
                  }
                }
              }

              // Moveable, removable realtime Floating AI button strictly inside safe viewport area
              FloatingAiOverlay(
                visible = aiConfig.isProviderSelected() && state.showFloatingAiButton,
                providerLabel = aiConfig.providerType.label,
                isAiLoading = isAiLoading,
                aiLiveStatus = aiLiveStatus,
                aiLiveElapsedSec = aiLiveElapsedSec,
                onOpenAi = {
                  aiModalInitialTab = 0
                  showAiModal = true
                },
                onRemove = { viewModel.setShowFloatingAiButton(false) },
                modifier =
                  Modifier.fillMaxSize()
                    .navigationBarsPadding()
                    .padding(top = topHeaderClearance, bottom = 78.dp),
              )

              // Floating Bottom Stack: Contextual banners / inspector / quick-add strip + 5-icon studio pill bar
              Column(
                modifier =
                  Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp, start = 10.dp, end = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                // Select 2+ multi-object space measurement live banner
                AnimatedVisibility(
                  visible = state.isSpaceViewActive,
                  enter = fadeIn(tween(140)),
                  exit = fadeOut(tween(140)),
                ) {
                  val selectedCount = state.spaceSelectedIds.size
                  val singleObj =
                    if (selectedCount == 1) state.objects.find { it.id == state.spaceSelectedIds.first() }
                    else null
                  val bannerText =
                    when {
                      selectedCount == 0 -> "Select 2+ objects to see spaces between them"
                      selectedCount == 1 -> "${singleObj?.name ?: "1 object"} selected · Tap another object"
                      pairwiseGaps.size == 1 -> {
                        val g = pairwiseGaps.first()
                        val dist =
                          if (g.isOverlapping) "Overlap"
                          else UnitFormat.formatClearanceCompact(g.gapIn, state.measurementUnit)
                        "${g.nameA} ↔ ${g.nameB}: $dist"
                      }
                      else -> "$selectedCount objects · ${pairwiseGaps.size} spaces shown"
                    }
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = floatingPillBg(effectiveDarkTheme),
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, VermilionAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("select_multi_banner"),
                  ) {
                    Row(
                      modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Text(
                        text = bannerText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                      )
                      if (selectedCount > 0) {
                        TextButton(
                          onClick = viewModel::clearSpaceSelection,
                          modifier = Modifier.testTag("clear_multi_select_button"),
                        ) {
                          Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                      }
                      TextButton(
                        onClick = viewModel::toggleSpaceView,
                        modifier = Modifier.testTag("done_multi_select_button"),
                      ) {
                        Text("Done", style = MaterialTheme.typography.labelSmall, color = VermilionAccent)
                      }
                    }
                  }
                }

                // Onboarding Hint pill when empty / not interacted
                AnimatedVisibility(
                  visible =
                    (state.objects.isEmpty() || !state.hasInteracted) &&
                      selectedObject == null &&
                      !state.isSpaceViewActive &&
                      !state.isOverallSpaceActive &&
                      !showQuickAddBar,
                  enter = fadeIn(tween(150)),
                  exit = fadeOut(tween(150)),
                ) {
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = floatingPillBg(effectiveDarkTheme),
                    shadowElevation = 5.dp,
                    border = BorderStroke(1.dp, floatingPillBorder(effectiveDarkTheme)),
                  ) {
                    Row(
                      modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        if (state.objects.isEmpty()) {
                          "Tap + below to add your first shop item."
                        } else {
                          "Double-tap an item to show spaces · Tap + to add more"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false),
                      )
                      if (state.objects.isNotEmpty()) {
                        IconButton(onClick = viewModel::dismissOnboardingHint) {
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
                }

                if (!isWide) {
                  AnimatedVisibility(
                    visible =
                      selectedObject != null &&
                        !state.isSpaceViewActive &&
                        !state.isOverallSpaceActive &&
                        maximizedEditObjectId == null &&
                        !showQuickAddBar,
                    enter = fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 4 },
                    exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 4 },
                    modifier = Modifier.widthIn(max = 520.dp),
                  ) {
                    if (selectedObject != null) {
                      ContextualInspectorCard(
                        obj = selectedObject,
                        measurementUnit = state.measurementUnit,
                        currencySymbol = state.activeCurrencySymbol,
                        isDragging = isDraggingObject,
                        onOpenMaximizedEdit = { maximizedEditObjectId = selectedObject.id },
                        onClose = { viewModel.selectObject(null) },
                        onRotate90 = viewModel::rotateObject90,
                        onDelete = viewModel::deleteObject,
                        modifier = Modifier.fillMaxWidth().testTag("contextual_inspector"),
                      )
                    }
                  }
                }

                // Expandable floating shop quick-add strip (toggled by + in the bottom pill)
                AnimatedVisibility(
                  visible = showQuickAddBar,
                  enter = fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 3 },
                  exit = fadeOut(tween(140)) + slideOutVertically(tween(140)) { it / 3 },
                ) {
                  Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = floatingPillBg(effectiveDarkTheme),
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, floatingPillBorder(effectiveDarkTheme)),
                    modifier = Modifier.widthIn(max = 600.dp),
                  ) {
                    FloatingActionDock(
                      presets = quickDockPresets,
                      onQuickAdd = viewModel::addObjectFromPreset,
                      onOpenCustom = {
                        showQuickAddBar = false
                        showCustomModal = true
                      },
                    )
                  }
                }

                // Centered Floating 5-Icon Studio Pill Bar
                FloatingStudioBottomBar(
                  isDarkTheme = effectiveDarkTheme,
                  isQuickAddOpen = showQuickAddBar,
                  isSpaceViewActive = state.isSpaceViewActive,
                  isOverallSpaceActive = state.isOverallSpaceActive,
                  totalPrice = state.objects.sumOf { it.price },
                  currencySymbol = state.activeCurrencySymbol,
                  onToggleQuickAdd = { showQuickAddBar = !showQuickAddBar },
                  onToggleSpaceView = {
                    showQuickAddBar = false
                    viewModel.toggleSpaceView()
                  },
                  onToggleOverallSpace = {
                    showQuickAddBar = false
                    viewModel.toggleOverallSpace()
                  },
                  onOpenExportShare = {
                    showQuickAddBar = false
                    priceTargetProjectId = state.activeProjectId
                    showPriceShortlistModal = true
                  },
                  onOpenRoomSetup = {
                    showQuickAddBar = false
                    showRoomModal = true
                  },
                )
              }
            }
          }
        }
      }

      // Top-Right Hamburger Navigation Drawer (streamlined while working in the Editor)
      TopRightHamburgerDrawer(
        visible = showHamburgerMenu,
        currentScreen = state.currentScreen,
        activeProjectName = state.activeProject?.name ?: "EasyDesign",
        measurementUnit = state.measurementUnit,
        themeMode = state.themeMode,
        isDarkTheme = effectiveDarkTheme,
        encryptionEnabled = encryptionEnabled,
        canUndo = state.canUndo,
        canRedo = state.canRedo,
        onDismiss = { showHamburgerMenu = false },
        onOpenDashboard = viewModel::navigateToDashboard,
        onOpenEditor = viewModel::navigateToEditor,
        onOpenRoomSetup = { showRoomModal = true },
        onOpenAiAssistant = {
          aiModalInitialTab = 0
          showAiModal = true
        },
        onOpenBackupCenter = { showBackupModal = true },
        onOpenCadExport = {
          cadTargetProjectId = state.activeProjectId
          showCadModal = true
        },
        onOpenPriceShortlist = {
          priceTargetProjectId = state.activeProjectId
          showPriceShortlistModal = true
        },
        onOpenGuides = { showGuidesModal = true },
        onCheckForUpdate = {
          if (updateConfig.repoSlug.isBlank()) {
            showAboutModal = true
            viewModel.showMessage("Set your GitHub repo (owner/repo) to enable auto-updates")
          } else {
            viewModel.checkForAppUpdate(silent = false)
          }
        },
        onOpenWelcomeGuide = viewModel::openWelcomeGuide,
        onOpenChangelog = { showChangelogDialog = true },
        onOpenAbout = { showAboutModal = true },
        onSelectUnit = viewModel::setMeasurementUnit,
        onSelectThemeMode = viewModel::setThemeMode,
        onUndo = viewModel::undo,
        onRedo = viewModel::redo,
        onTidyGrid = viewModel::tidySnapAllToGrid,
      )
    }

    // Maximized Object Edit Modal Sheet (Double-Tap in 2D/3D or Tap Tune)
    val editObj = maximizedEditObjectId?.let { id -> state.objects.find { it.id == id } }
    if (editObj != null) {
      BackHandler { maximizedEditObjectId = null }
      ModalBottomSheet(
        onDismissRequest = { maximizedEditObjectId = null },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        MaximizedObjectEditSheetContent(
          obj = editObj,
          room = state.room,
          clearances = clearancesMap[editObj.id],
          measurementUnit = state.measurementUnit,
          currencySymbol = state.activeCurrencySymbol,
          onUpdateObject = viewModel::updateObject,
          onUpdatePrice = viewModel::updateObjectPrice,
          onRotate90 = viewModel::rotateObject90,
          onDuplicate = viewModel::duplicateObject,
          onDelete = viewModel::deleteObject,
          onNudge = viewModel::nudgeSelected,
          onClose = { maximizedEditObjectId = null },
        )
      }
    }

    // Export or Share (Photo PNG / PDF with object spaces & optional Price Shortlist) Modal
    if (showPriceShortlistModal) {
      val targetProject =
        state.projects.find { it.id == priceTargetProjectId } ?: state.activeProject
      if (targetProject != null) {
        BackHandler { showPriceShortlistModal = false }
        ModalBottomSheet(
          onDismissRequest = { showPriceShortlistModal = false },
          sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
          containerColor = MaterialTheme.colorScheme.surface,
        ) {
          PriceShortlistSheetContent(
            project = targetProject,
            currency = state.currency,
            customCurrencySymbol = state.customCurrencySymbol,
            activeCurrencySymbol = state.activeCurrencySymbol,
            detectedCurrencyInfo = state.detectedCurrencyInfo,
            unit = state.measurementUnit,
            onSelectCurrency = viewModel::setCurrency,
            onDetectDeviceCurrency = viewModel::detectAndApplyDeviceCurrency,
            onUpdateObjectPrice = { objId, price ->
              viewModel.updateObjectPrice(objId, price, targetProject.id)
            },
            onSavePricedPng = { includeSpaces, includePriceShortlist ->
              val (filename, bytes) =
                viewModel.exportPricedLayoutPng(
                  projectId = targetProject.id,
                  includeSpaces = includeSpaces,
                  includePriceShortlist = includePriceShortlist,
                )
              pendingSaveBytes = bytes
              saveFileLauncher.launch(filename)
            },
            onSharePricedPng = { includeSpaces, includePriceShortlist ->
              val (filename, bytes) =
                viewModel.exportPricedLayoutPng(
                  projectId = targetProject.id,
                  includeSpaces = includeSpaces,
                  includePriceShortlist = includePriceShortlist,
                )
              shareCachedBytes(filename, "image/png", bytes, "Share 2D Layout (PNG)")
            },
            onSavePricedPdf = { includeSpaces, includePriceShortlist ->
              val (filename, bytes) =
                viewModel.exportPricedLayoutPdf(
                  projectId = targetProject.id,
                  includeSpaces = includeSpaces,
                  includePriceShortlist = includePriceShortlist,
                )
              pendingSaveBytes = bytes
              saveFileLauncher.launch(filename)
            },
            onSharePricedPdf = { includeSpaces, includePriceShortlist ->
              val (filename, bytes) =
                viewModel.exportPricedLayoutPdf(
                  projectId = targetProject.id,
                  includeSpaces = includeSpaces,
                  includePriceShortlist = includePriceShortlist,
                )
              shareCachedBytes(filename, "application/pdf", bytes, "Share 2D Layout (PDF)")
            },
            onClose = { showPriceShortlistModal = false },
          )
        }
      }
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
            IconButton(onClick = { showRoomModal = false }) {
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
            IconButton(onClick = { showCustomModal = false }) {
              Icon(Icons.Default.Close, contentDescription = "Close")
            }
          }
          HorizontalDivider()
          PresetsAndCustomPanel(
            customPresets = state.customPresets,
            currencySymbol = state.activeCurrencySymbol,
            onAddPreset = { preset ->
              viewModel.addObjectFromPreset(preset)
              showCustomModal = false
            },
            onDeleteCustomPreset = viewModel::deleteCustomPreset,
            onCreateCustomObject = { name, w, d, h, elev, color, cat, save, price ->
              viewModel.createCustomObject(name, w, d, h, elev, color, cat, save, price)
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
          onRemoveProvider = viewModel::removeAiProvider,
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
          initialTab = aiModalInitialTab,
          aiLiveStatus = aiLiveStatus,
          aiLiveElapsedSec = aiLiveElapsedSec,
          showFloatingAiButton = state.showFloatingAiButton,
          onToggleFloatingAiButton = viewModel::setShowFloatingAiButton,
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
          autoBackupConfig = autoBackupConfig,
          snapshots = snapshots,
          projectCount = state.projects.size,
          onToggleEncryption = viewModel::setEncryptionEnabled,
          onToggleAutoBackup = viewModel::setAutoBackupEnabled,
          onSetAutoBackupInterval = viewModel::setAutoBackupInterval,
          onSetAutoBackupKeepMax = viewModel::setAutoBackupKeepMax,
          onRunAutoBackupNow = { viewModel.runAutoBackupNow(silent = false) },
          onExportBackupFile = { encrypt, pass ->
            viewModel.buildBackupPayload(encrypt, pass).fold(
              onSuccess = { payload ->
                pendingSaveContent = payload
                val ext = if (encrypt) "easydesign_encrypted.edbak" else "easydesign_backup.json"
                saveFileLauncher.launch(ext)
              },
              onFailure = { viewModel.showMessage(it.message ?: "Backup error") },
            )
          },
          onShareBackupFile = { encrypt, pass ->
            viewModel.buildBackupPayload(encrypt, pass).fold(
              onSuccess = { payload ->
                val name = if (encrypt) "easydesign_encrypted.edbak" else "easydesign_backup.json"
                shareCachedFile(name, "application/json", payload, "Share EasyDesign Backup")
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
                cm.setPrimaryClip(ClipData.newPlainText("EasyDesign Backup", payload))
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
            Text("Enter the passphrase used to encrypt this EasyDesign backup file:")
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

    if (showGuidesModal) {
      BackHandler { showGuidesModal = false }
      ModalBottomSheet(
        onDismissRequest = { showGuidesModal = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        GuidesSheetContent(onClose = { showGuidesModal = false })
      }
    }

    if (showAboutModal) {
      BackHandler { showAboutModal = false }
      ModalBottomSheet(
        onDismissRequest = { showAboutModal = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        AboutSheetContent(
          aiProviderLabel = aiConfig.providerType.label,
          isAiConfigured = aiConfig.isProviderSelected(),
          updateConfig = updateConfig,
          updateState = updateState,
          onToggleAutoCheckUpdates = viewModel::setAutoCheckUpdates,
          onSaveUpdateRepo = viewModel::setUpdateRepoSlug,
          onCheckForUpdate = { viewModel.checkForAppUpdate(silent = false) },
          onDownloadAndInstall = viewModel::downloadAndInstallUpdate,
          onRetryInstall = viewModel::retryInstallApk,
          onOpenAiSetup = {
            showAboutModal = false
            aiModalInitialTab = 1
            showAiModal = true
          },
          onOpenWelcomeGuide = {
            showAboutModal = false
            viewModel.openWelcomeGuide()
          },
          onOpenChangelog = {
            showAboutModal = false
            showChangelogDialog = true
          },
          onClose = { showAboutModal = false },
        )
      }
    }

    // Global Update Dialog (appears automatically when a new release is found outside About sheet)
    if (!showAboutModal && updateState !is UpdateState.Idle) {
      when (val us = updateState) {
        is UpdateState.Checking -> {
          AlertDialog(
            onDismissRequest = viewModel::dismissUpdateState,
            title = { Text("Checking for Updates") },
            text = { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
              TextButton(onClick = viewModel::dismissUpdateState) { Text("Close") }
            },
          )
        }
        is UpdateState.UpToDate -> {
          AlertDialog(
            onDismissRequest = viewModel::dismissUpdateState,
            title = { Text("Up to Date") },
            text = { Text("You are running the latest EasyDesign version (v${us.currentVersion}).") },
            confirmButton = {
              TextButton(onClick = viewModel::dismissUpdateState) { Text("OK") }
            },
          )
        }
        is UpdateState.UpdateAvailable -> {
          AlertDialog(
            onDismissRequest = viewModel::dismissUpdateState,
            title = { Text("Update Available · ${us.release.tagName}") },
            text = {
              Text(us.release.notes.take(400))
            },
            confirmButton = {
              Button(onClick = { viewModel.downloadAndInstallUpdate(us.release) }) {
                Text("Download & Install")
              }
            },
            dismissButton = {
              TextButton(onClick = viewModel::dismissUpdateState) { Text("Later") }
            },
          )
        }
        is UpdateState.Downloading -> {
          val frac =
            if (us.totalBytes > 0L) (us.downloadedBytes.toFloat() / us.totalBytes.toFloat()).coerceIn(0f, 1f)
            else -1f
          AlertDialog(
            onDismissRequest = {},
            title = { Text("Downloading ${us.release.tagName}") },
            text = {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (frac >= 0f) LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                  String.format("%.1f MB downloaded", us.downloadedBytes / (1024f * 1024f)),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            },
            confirmButton = {},
          )
        }
        is UpdateState.ReadyToInstall -> {
          AlertDialog(
            onDismissRequest = viewModel::dismissUpdateState,
            title = { Text("Ready to Install ${us.release.tagName}") },
            text = { Text("The update APK is ready. Tap Install to launch Android's package installer.") },
            confirmButton = {
              Button(onClick = { viewModel.retryInstallApk(us.release, us.apkPath) }) {
                Text("Install Now")
              }
            },
            dismissButton = {
              TextButton(onClick = viewModel::dismissUpdateState) { Text("Later") }
            },
          )
        }
        is UpdateState.NeedsInstallPermission -> {
          AlertDialog(
            onDismissRequest = viewModel::dismissUpdateState,
            title = { Text("Allow App Installs") },
            text = { Text("Enable 'Install unknown apps' for EasyDesign so it can install ${us.release.tagName}.") },
            confirmButton = {
              Button(onClick = { viewModel.retryInstallApk(us.release, us.apkPath) }) {
                Text("Open Settings")
              }
            },
            dismissButton = {
              TextButton(onClick = viewModel::dismissUpdateState) { Text("Cancel") }
            },
          )
        }
        is UpdateState.Error -> {
          AlertDialog(
            onDismissRequest = viewModel::dismissUpdateState,
            title = { Text("Update Check") },
            text = { Text(us.message) },
            confirmButton = {
              TextButton(onClick = viewModel::dismissUpdateState) { Text("OK") }
            },
          )
        }
        is UpdateState.Idle -> Unit
      }
    }
  }
}

private fun floatingPillBg(isDarkTheme: Boolean): Color =
  if (isDarkTheme) Color(0xF024282F) else Color(0xF2F8F9FB)

private fun floatingPillBorder(isDarkTheme: Boolean): Color =
  if (isDarkTheme) Color(0xFF3A4049) else Color(0xFFD0D5DC)

private fun floatingActiveBg(isDarkTheme: Boolean): Color =
  if (isDarkTheme) Color(0xFF2C4369) else Color(0xFFD3E3FD)

private fun floatingActiveContent(isDarkTheme: Boolean): Color =
  if (isDarkTheme) Color(0xFFD8E6FF) else Color(0xFF1A2B48)

private fun floatingDockTileBg(isDarkTheme: Boolean, active: Boolean): Color =
  when {
    active && isDarkTheme -> Color(0xFF2C4D7E)
    active -> Color(0xFFC9DFFB)
    isDarkTheme -> Color(0xFF2B3544)
    else -> Color(0xFFE9F0FB)
  }

@Composable
private fun EditorFloatingTopHeader(
  projectName: String,
  roomWidthIn: Int,
  roomLengthIn: Int,
  measurementUnit: MeasurementUnit,
  viewMode: ViewMode,
  clearanceMode: ClearanceMode,
  cameraPreset: CameraPreset,
  isSpaceViewActive: Boolean,
  isOverallSpaceActive: Boolean,
  isDarkTheme: Boolean,
  showUnitMenu: Boolean,
  onBackToDashboard: () -> Unit,
  onOpenRoomModal: () -> Unit,
  onSetViewMode: (ViewMode) -> Unit,
  onSelectClearanceMode: (ClearanceMode) -> Unit,
  onSelectCameraPreset: (CameraPreset) -> Unit,
  onToggleSpaceView: () -> Unit,
  onToggleOverallSpace: () -> Unit,
  onToggleUnitMenu: () -> Unit,
  onDismissUnitMenu: () -> Unit,
  onSelectUnit: (MeasurementUnit) -> Unit,
  onOpenHamburger: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val pillBg = floatingPillBg(isDarkTheme)
  val pillBorder = floatingPillBorder(isDarkTheme)
  val activeBg = floatingActiveBg(isDarkTheme)
  val activeFg = floatingActiveContent(isDarkTheme)
  val dividerColor = if (isDarkTheme) Color(0xFF424852) else Color(0xFFC9CFD8)

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(top = 6.dp, start = 8.dp, end = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    // Row 1: Dashboard (left) · Centered Room Name & Size Pill · Unit + Menu (right)
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        shape = CircleShape,
        color = pillBg,
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, pillBorder),
      ) {
        IconButton(
          onClick = onBackToDashboard,
          modifier = Modifier.testTag("back_to_dashboard_button"),
        ) {
          Icon(
            Icons.Default.Dashboard,
            contentDescription = "Projects Dashboard",
            modifier = Modifier.size(19.dp),
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Surface(
        onClick = onOpenRoomModal,
        shape = RoundedCornerShape(50),
        color = pillBg,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, pillBorder),
        modifier =
          Modifier.weight(1f, fill = false)
            .padding(horizontal = 6.dp)
            .testTag("room_size_pill"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Text(
            text = projectName,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Text(
            text = " · ${UnitFormat.formatRoomSizeBadge(roomWidthIn, roomLengthIn, measurementUnit)}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Box {
          Surface(
            onClick = onToggleUnitMenu,
            shape = RoundedCornerShape(50),
            color = pillBg,
            shadowElevation = 5.dp,
            border = BorderStroke(1.dp, pillBorder),
            modifier = Modifier.testTag("unit_selector_pill"),
          ) {
            Text(
              measurementUnit.shortLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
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

        Surface(
          shape = CircleShape,
          color = pillBg,
          shadowElevation = 5.dp,
          border = BorderStroke(1.dp, pillBorder),
        ) {
          IconButton(
            onClick = onOpenHamburger,
            modifier = Modifier.testTag("hamburger_menu_button"),
          ) {
            Icon(
              Icons.Default.Menu,
              contentDescription = "Open navigation menu",
              modifier = Modifier.size(20.dp),
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }

    // Row 2: Centered Floating Segmented Pill — 2D | 3D | Split
    Surface(
      shape = RoundedCornerShape(50),
      color = pillBg,
      shadowElevation = 6.dp,
      border = BorderStroke(1.dp, pillBorder),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val modes = ViewMode.entries
        modes.forEachIndexed { idx, mode ->
          val active = viewMode == mode
          Surface(
            onClick = { onSetViewMode(mode) },
            shape = RoundedCornerShape(50),
            color = if (active) activeBg else Color.Transparent,
            modifier = Modifier.testTag("view_mode_${mode.name.lowercase()}"),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = mode.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) activeFg else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
              )
            }
          }
          if (idx < modes.lastIndex) {
            VerticalDivider(
              modifier = Modifier.height(16.dp).padding(horizontal = 2.dp),
              color = dividerColor,
            )
          }
        }
      }
    }

    // Row 3: Centered Floating Viewing Pill (Select 2+ · Overall · Off | Nearest | Endings | All · Camera Presets in 3D/Split)
    Surface(
      shape = RoundedCornerShape(50),
      color = pillBg,
      shadowElevation = 6.dp,
      border = BorderStroke(1.dp, pillBorder),
    ) {
      Row(
        modifier =
          Modifier.horizontalScroll(rememberScrollState())
            .padding(horizontal = 5.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Surface(
          onClick = onToggleSpaceView,
          shape = RoundedCornerShape(50),
          color = if (isSpaceViewActive) activeBg else Color.Transparent,
          modifier = Modifier.testTag("space_view_toggle_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              Icons.Default.CompareArrows,
              contentDescription = "Select 2 or more objects",
              modifier = Modifier.size(13.dp),
              tint = if (isSpaceViewActive) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              "Select 2+",
              style = MaterialTheme.typography.labelSmall,
              color = if (isSpaceViewActive) activeFg else MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
          }
        }

        Surface(
          onClick = onToggleOverallSpace,
          shape = RoundedCornerShape(50),
          color = if (isOverallSpaceActive) activeBg else Color.Transparent,
          modifier = Modifier.testTag("overall_space_toggle_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              Icons.Default.SpaceDashboard,
              contentDescription = "Overall Space View",
              modifier = Modifier.size(13.dp),
              tint = if (isOverallSpaceActive) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              "Overall",
              style = MaterialTheme.typography.labelSmall,
              color = if (isOverallSpaceActive) activeFg else MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
          }
        }

        VerticalDivider(
          modifier = Modifier.height(14.dp).padding(horizontal = 3.dp),
          color = dividerColor,
        )

        ClearanceMode.entries.forEach { mode ->
          val active = !isSpaceViewActive && !isOverallSpaceActive && clearanceMode == mode
          val shortLabel = if (mode == ClearanceMode.TO_WALLS) "Endings" else mode.label
          Surface(
            onClick = { onSelectClearanceMode(mode) },
            shape = RoundedCornerShape(50),
            color = if (active) activeBg else Color.Transparent,
            modifier = Modifier.testTag("space_mode_${mode.name.lowercase()}"),
          ) {
            Text(
              text = shortLabel,
              style = MaterialTheme.typography.labelSmall,
              color = if (active) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }

        if (viewMode != ViewMode.PLAN_2D) {
          VerticalDivider(
            modifier = Modifier.height(14.dp).padding(horizontal = 3.dp),
            color = dividerColor,
          )
          val presets = CameraPreset.entries
          presets.forEachIndexed { idx, preset ->
            val active = cameraPreset == preset
            val label = if (preset == CameraPreset.FRONT_ENTRANCE) "Front" else preset.label
            Surface(
              onClick = { onSelectCameraPreset(preset) },
              shape = RoundedCornerShape(50),
              color = if (active) activeBg else Color.Transparent,
              modifier = Modifier.testTag("camera_preset_${preset.name.lowercase()}"),
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) activeFg else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
              )
            }
            if (idx < presets.lastIndex && !active && cameraPreset != presets[idx + 1]) {
              Text(
                text = "|",
                style = MaterialTheme.typography.labelSmall,
                color = dividerColor,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FloatingStudioBottomBar(
  isDarkTheme: Boolean,
  isQuickAddOpen: Boolean,
  isSpaceViewActive: Boolean,
  isOverallSpaceActive: Boolean,
  totalPrice: Double,
  currencySymbol: String,
  onToggleQuickAdd: () -> Unit,
  onToggleSpaceView: () -> Unit,
  onToggleOverallSpace: () -> Unit,
  onOpenExportShare: () -> Unit,
  onOpenRoomSetup: () -> Unit,
) {
  val iconTint = if (isDarkTheme) Color(0xFFE4E9F1) else Color(0xFF1F2630)
  val activeTint = floatingActiveContent(isDarkTheme)

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = floatingPillBg(isDarkTheme),
    shadowElevation = 8.dp,
    border = BorderStroke(1.dp, floatingPillBorder(isDarkTheme)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      StudioDockButton(
        icon = if (isQuickAddOpen) Icons.Default.Close else Icons.Default.Add,
        contentDescription = if (isQuickAddOpen) "Close quick add" else "Add object",
        isDarkTheme = isDarkTheme,
        active = isQuickAddOpen,
        iconTint = if (isQuickAddOpen) activeTint else iconTint,
        onClick = onToggleQuickAdd,
        testTag = "dock_toggle_add_button",
      )
      StudioDockButton(
        icon = Icons.Default.PanTool,
        contentDescription = "Select 2+ objects",
        isDarkTheme = isDarkTheme,
        active = isSpaceViewActive,
        iconTint = if (isSpaceViewActive) activeTint else iconTint,
        onClick = onToggleSpaceView,
        testTag = "dock_select_multi_button",
      )
      StudioDockButton(
        icon = Icons.Default.OpenWith,
        contentDescription = "Overall space view",
        isDarkTheme = isDarkTheme,
        active = isOverallSpaceActive,
        iconTint = if (isOverallSpaceActive) activeTint else iconTint,
        onClick = onToggleOverallSpace,
        testTag = "dock_overall_button",
      )
      StudioDockButton(
        icon = Icons.Default.Layers,
        contentDescription =
          if (totalPrice > 0.0) "Export or Share (${UnitFormat.formatPrice(totalPrice, currencySymbol)})"
          else "Export or Share",
        isDarkTheme = isDarkTheme,
        active = false,
        iconTint = iconTint,
        onClick = onOpenExportShare,
        testTag = "price_shortlist_button",
      )
      StudioDockButton(
        icon = Icons.Default.Settings,
        contentDescription = "Room setup",
        isDarkTheme = isDarkTheme,
        active = false,
        iconTint = iconTint,
        onClick = onOpenRoomSetup,
        testTag = "room_setup_dock_button",
      )
    }
  }
}

@Composable
private fun StudioDockButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  isDarkTheme: Boolean,
  active: Boolean,
  iconTint: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = floatingDockTileBg(isDarkTheme, active),
    border =
      if (active) BorderStroke(1.2.dp, if (isDarkTheme) Color(0xFF5D8BD4) else Color(0xFF7CA7EC))
      else null,
    modifier = Modifier.size(48.dp).testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        modifier = Modifier.size(22.dp),
        tint = iconTint,
      )
    }
  }
}

@Composable
private fun FloatingActionDock(
  presets: List<Pair<String, ObjectPreset>>,
  onQuickAdd: (ObjectPreset) -> Unit,
  onOpenCustom: () -> Unit,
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
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.testTag("dock_add_${shortLabel.lowercase()}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Icon(
            Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            shortLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )
        }
      }
    }

    Surface(
      onClick = onOpenCustom,
      shape = RoundedCornerShape(10.dp),
      color = VermilionAccent,
      modifier = Modifier.testTag("dock_add_custom"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          Icons.Default.Add,
          contentDescription = null,
          modifier = Modifier.size(14.dp),
          tint = Color.White,
        )
        Text(
          "Custom",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun WorkspaceViewports(
  viewMode: ViewMode,
  isSplitSideBySide: Boolean,
  state: EasyDesignState,
  clearancesMap: Map<String, ObjectClearances>,
  wallEndingsMap: Map<String, ObjectClearances>,
  pairwiseGaps: List<PairwiseGap>,
  objectToOthersGaps: List<PairwiseGap>,
  topOverlayPadding2d: androidx.compose.ui.unit.Dp,
  viewModel: EasyDesignViewModel,
  onDoubleTapObject: (String) -> Unit,
  onDraggingChanged: (Boolean) -> Unit,
) {
  when (viewMode) {
    ViewMode.PLAN_2D -> {
      FloorPlan2DView(
        state = state,
        clearancesMap = clearancesMap,
        wallEndingsMap = wallEndingsMap,
        pairwiseGaps = pairwiseGaps,
        objectToOthersGaps = objectToOthersGaps,
        onSelectObject = viewModel::selectObject,
        onDoubleTapObject = onDoubleTapObject,
        onBeginDrag = viewModel::beginDragTransaction,
        onMoveObject = viewModel::moveObject,
        onUpdateShutter = viewModel::updateShutter,
        onDraggingChanged = onDraggingChanged,
        onNudgeSelected = viewModel::nudgeSelected,
        onRotateSelected = viewModel::rotateObject90,
        onToggleSnap = viewModel::toggleSnap,
        topOverlayPadding = topOverlayPadding2d,
        modifier = Modifier.fillMaxSize(),
      )
    }
    ViewMode.VIEW_3D -> {
      Room3DView(
        state = state,
        clearancesMap = clearancesMap,
        wallEndingsMap = wallEndingsMap,
        pairwiseGaps = pairwiseGaps,
        objectToOthersGaps = objectToOthersGaps,
        onSelectObject = viewModel::selectObject,
        onDoubleTapObject = onDoubleTapObject,
        onCameraPreset = viewModel::triggerCameraPreset,
        showCameraPresetsOverlay = false,
        modifier = Modifier.fillMaxSize(),
      )
    }
    ViewMode.SPLIT -> {
      if (isSplitSideBySide) {
        Row(modifier = Modifier.fillMaxSize()) {
          FloorPlan2DView(
            state = state,
            clearancesMap = clearancesMap,
            wallEndingsMap = wallEndingsMap,
            pairwiseGaps = pairwiseGaps,
            objectToOthersGaps = objectToOthersGaps,
            onSelectObject = viewModel::selectObject,
            onDoubleTapObject = onDoubleTapObject,
            onBeginDrag = viewModel::beginDragTransaction,
            onMoveObject = viewModel::moveObject,
            onUpdateShutter = viewModel::updateShutter,
            onDraggingChanged = onDraggingChanged,
            onNudgeSelected = viewModel::nudgeSelected,
            onRotateSelected = viewModel::rotateObject90,
            onToggleSnap = viewModel::toggleSnap,
            topOverlayPadding = topOverlayPadding2d,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          )
          VerticalDivider(color = MaterialTheme.colorScheme.outline)
          Room3DView(
            state = state,
            clearancesMap = clearancesMap,
            wallEndingsMap = wallEndingsMap,
            pairwiseGaps = pairwiseGaps,
            objectToOthersGaps = objectToOthersGaps,
            onSelectObject = viewModel::selectObject,
            onDoubleTapObject = onDoubleTapObject,
            onCameraPreset = viewModel::triggerCameraPreset,
            showCameraPresetsOverlay = false,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          )
        }
      } else {
        Column(modifier = Modifier.fillMaxSize()) {
          FloorPlan2DView(
            state = state,
            clearancesMap = clearancesMap,
            wallEndingsMap = wallEndingsMap,
            pairwiseGaps = pairwiseGaps,
            objectToOthersGaps = objectToOthersGaps,
            onSelectObject = viewModel::selectObject,
            onDoubleTapObject = onDoubleTapObject,
            onBeginDrag = viewModel::beginDragTransaction,
            onMoveObject = viewModel::moveObject,
            onUpdateShutter = viewModel::updateShutter,
            onDraggingChanged = onDraggingChanged,
            onNudgeSelected = viewModel::nudgeSelected,
            onRotateSelected = viewModel::rotateObject90,
            onToggleSnap = viewModel::toggleSnap,
            topOverlayPadding = topOverlayPadding2d,
            modifier = Modifier.weight(1f).fillMaxWidth(),
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline)
          Room3DView(
            state = state,
            clearancesMap = clearancesMap,
            wallEndingsMap = wallEndingsMap,
            pairwiseGaps = pairwiseGaps,
            objectToOthersGaps = objectToOthersGaps,
            onSelectObject = viewModel::selectObject,
            onDoubleTapObject = onDoubleTapObject,
            onCameraPreset = viewModel::triggerCameraPreset,
            showCameraPresetsOverlay = false,
            modifier = Modifier.weight(1f).fillMaxWidth(),
          )
        }
      }
    }
  }
}
