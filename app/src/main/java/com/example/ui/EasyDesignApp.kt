package com.example.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Menu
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.example.ui.panels.RestoreAuthDialog
import com.example.ui.panels.RoomSetupPanel
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.ClearanceRed
import com.example.ui.theme.EasyDesignTheme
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
  val aiProfiles by viewModel.aiProfiles.collectAsStateWithLifecycle()
  val activeAiProfileId by viewModel.activeAiProfileId.collectAsStateWithLifecycle()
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
  var showAddObjectsMenu by remember { mutableStateOf(false) }
  var openCreateProjectTrigger by remember { mutableIntStateOf(0) }

  // Double-tap / Tune button maximized Edit Modal Sheet
  var maximizedEditObjectId by remember { mutableStateOf<String?>(null) }
  var isDraggingObject by remember { mutableStateOf(false) }

  // Pending payloads for SAF ACTION_CREATE_DOCUMENT, device auth & unified restore dialog
  var pendingSaveContent by remember { mutableStateOf<String?>(null) }
  var pendingSaveBytes by remember { mutableStateOf<ByteArray?>(null) }
  var pendingRestoreFile by remember { mutableStateOf<Triple<String, String, com.example.data.BackupInspection>?>(null) }
  var pendingRestoreBusy by remember { mutableStateOf(false) }
  var pendingRestoreErr by remember { mutableStateOf<String?>(null) }
  var pendingDeviceAuthSuccess by remember { mutableStateOf<(() -> Unit)?>(null) }
  var pendingDeviceAuthError by remember { mutableStateOf<((String) -> Unit)?>(null) }

  val keyguardManager = remember(context) { context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager }
  val deviceLockAvailable = remember(keyguardManager) { keyguardManager?.isDeviceSecure == true }

  LaunchedEffect(isDraggingObject) {
    if (isDraggingObject) {
      maximizedEditObjectId = null
      showAddObjectsMenu = false
    }
  }
  LaunchedEffect(state.currentScreen) {
    if (state.currentScreen != AppScreen.EDITOR) {
      showAddObjectsMenu = false
    }
  }
  LaunchedEffect(state.objects) {
    val editId = maximizedEditObjectId
    if (editId != null && state.objects.none { it.id == editId }) {
      maximizedEditObjectId = null
    }
  }

  val saveFileLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val uri = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
      val textPayload = pendingSaveContent
      val bytePayload = pendingSaveBytes
      pendingSaveContent = null
      pendingSaveBytes = null
      if (uri != null && (textPayload != null || bytePayload != null)) {
        runCatching {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytePayload ?: textPayload!!.toByteArray(Charsets.UTF_8))
          } ?: error("Could not open destination file")
        }.onSuccess {
          viewModel.showMessage("Saved file successfully")
        }.onFailure { err ->
          viewModel.showMessage("Save failed: ${err.message}")
        }
      }
    }

  fun launchSaveDocument(filename: String, mimeType: String) {
    val intent =
      Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = mimeType
        putExtra(Intent.EXTRA_TITLE, filename)
      }
    runCatching { saveFileLauncher.launch(intent) }
      .onFailure { viewModel.showMessage("Could not open file picker: ${it.message}") }
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.onAppResumedForPendingUpdate()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val deviceCredentialLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val onSuccess = pendingDeviceAuthSuccess
      val onError = pendingDeviceAuthError
      pendingDeviceAuthSuccess = null
      pendingDeviceAuthError = null
      if (result.resultCode == Activity.RESULT_OK) {
        onSuccess?.invoke()
      } else {
        onError?.invoke("Authentication cancelled")
      }
    }

  fun requestDeviceAuth(onSuccess: () -> Unit, onError: (String) -> Unit) {
    val km = keyguardManager
    if (km == null || !km.isDeviceSecure) {
      onSuccess()
      return
    }
    @Suppress("DEPRECATION")
    val intent = km.createConfirmDeviceCredentialIntent("Authenticate Restore", "Verify your identity to restore this EasyDesign backup")
    if (intent == null) {
      onSuccess()
      return
    }
    pendingDeviceAuthSuccess = onSuccess
    pendingDeviceAuthError = onError
    runCatching { deviceCredentialLauncher.launch(intent) }
      .onFailure {
        pendingDeviceAuthSuccess = null
        pendingDeviceAuthError = null
        onError("Device authentication unavailable")
      }
  }

  val importBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      if (uri != null) {
        val rawText =
          runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
          }.getOrNull()
        if (rawText.isNullOrBlank()) {
          viewModel.showMessage("Selected file is empty or unreadable")
        } else {
          viewModel.inspectBackup(rawText).fold(
            onSuccess = { inspection ->
              val name =
                runCatching {
                  context.contentResolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                  }
                }.getOrNull() ?: "Imported Backup File"
              pendingRestoreErr = null
              pendingRestoreFile = Triple(name, rawText, inspection)
            },
            onFailure = { err ->
              viewModel.showMessage(err.message ?: "Invalid backup file")
            },
          )
        }
      }
    }

  val autoBackupFolderLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
      if (uri != null) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
          context.contentResolver.takePersistableUriPermission(uri, flags)
        }
        val label =
          runCatching {
            val docId = DocumentsContract.getTreeDocumentId(uri)
            val cleaned = docId.substringAfter(':', docId).trim('/')
            cleaned.ifBlank { "Internal Storage" }
          }.getOrElse {
            uri.lastPathSegment?.substringAfter(':')?.ifBlank { "Selected Folder" } ?: "Selected Folder"
          }
        viewModel.setAutoBackupFolder(uri.toString(), label)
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

  if (state.currentScreen == AppScreen.EDITOR && showAddObjectsMenu) {
    BackHandler { showAddObjectsMenu = false }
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
      !showAddObjectsMenu &&
      maximizedEditObjectId == null &&
      !showChangelogDialog &&
      !showAboutModal &&
      !showGuidesModal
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
            modifier = Modifier.navigationBarsPadding().padding(bottom = 76.dp, end = 8.dp),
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
              clearanceMode = state.clearanceMode,
              cameraPreset = state.cameraPreset,
              isSpaceViewActive = state.isSpaceViewActive,
              isOverallSpaceActive = state.isOverallSpaceActive,
              totalPrice = state.objects.sumOf { it.price },
              currencySymbol = state.activeCurrencySymbol,
              showUnitMenu = showUnitMenu,
              onBackToDashboard = viewModel::navigateToDashboard,
              onOpenRoomModal = { showRoomModal = true },
              onSetViewMode = viewModel::setViewMode,
              onSelectClearanceMode = viewModel::setClearanceMode,
              onSelectCameraPreset = viewModel::triggerCameraPreset,
              onToggleSpaceView = viewModel::toggleSpaceView,
              onToggleOverallSpace = viewModel::toggleOverallSpace,
              onOpenPriceShortlist = {
                priceTargetProjectId = state.activeProjectId
                showPriceShortlistModal = true
              },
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
            BoxWithConstraints(
              modifier = Modifier.fillMaxSize().padding(innerPadding),
            ) {
              val isWide = maxWidth >= 720.dp
              val isSplitSideBySide = maxWidth >= 660.dp

              val showCompactInspector =
                !isWide &&
                  selectedObject != null &&
                  !state.isSpaceViewActive &&
                  !state.isOverallSpaceActive &&
                  maximizedEditObjectId == null

              Box(modifier = Modifier.fillMaxSize()) {
                // Full-bleed workspace viewport down to bottom edge (no gesture-blocking bottom slider!)
                WorkspaceViewports(
                  viewMode = state.viewMode,
                  isSplitSideBySide = isSplitSideBySide,
                  state = themedState,
                  clearancesMap = clearancesMap,
                  wallEndingsMap = wallEndingsMap,
                  pairwiseGaps = pairwiseGaps,
                  objectToOthersGaps = objectToOthersGaps,
                  viewModel = viewModel,
                  onDoubleTapObject = { id ->
                    showAddObjectsMenu = false
                    viewModel.selectObject(id)
                    maximizedEditObjectId = id
                  },
                  onDraggingChanged = { dragging -> isDraggingObject = dragging },
                )

                if (isWide) {
                  androidx.compose.animation.AnimatedVisibility(
                    visible =
                      selectedObject != null &&
                        !state.isSpaceViewActive &&
                        !state.isOverallSpaceActive &&
                        maximizedEditObjectId == null,
                    enter = fadeIn(tween(150)) + slideInVertically(tween(150)) { -it / 6 },
                    exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 6 },
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).width(360.dp),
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

                // Select 2+ multi-object space measurement live banner
                androidx.compose.animation.AnimatedVisibility(
                  visible = state.isSpaceViewActive,
                  enter = fadeIn(tween(140)),
                  exit = fadeOut(tween(140)),
                  modifier =
                    Modifier.align(Alignment.BottomStart)
                      .navigationBarsPadding()
                      .padding(start = 10.dp, end = 104.dp, bottom = 14.dp),
                ) {
                  val selectedCount = state.spaceSelectedIds.size
                  val singleObj =
                    if (selectedCount == 1) state.objects.find { it.id == state.spaceSelectedIds.first() }
                    else null
                  val bannerText =
                    when {
                      selectedCount == 0 -> "Select 2+ objects to measure gaps"
                      selectedCount == 1 -> "${singleObj?.name ?: "1 object"} · Tap another"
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
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("select_multi_banner"),
                  ) {
                    Row(
                      modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(2.dp),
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
                        Text(
                          "Done",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                    }
                  }
                }

                // Onboarding Hint anchored cleanly clear of the bottom-right Add pill and gesture bar
                androidx.compose.animation.AnimatedVisibility(
                  visible =
                    (state.objects.isEmpty() || !state.hasInteracted) &&
                      selectedObject == null &&
                      !state.isSpaceViewActive &&
                      !state.isOverallSpaceActive &&
                      !showAddObjectsMenu,
                  enter = fadeIn(tween(150)),
                  exit = fadeOut(tween(150)),
                  modifier =
                    Modifier.align(Alignment.BottomStart)
                      .navigationBarsPadding()
                      .padding(start = 12.dp, end = 108.dp, bottom = 14.dp),
                ) {
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  ) {
                    Row(
                      modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Text(
                        if (state.objects.isEmpty()) {
                          "Room is ready! Tap '+ Add' to place your first item."
                        } else {
                          "Double-tap an item to edit · Tap '+ Add' for objects"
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

                // Moveable, removable realtime Floating AI button resting cleanly above the Add pill
                FloatingAiOverlay(
                  visible = aiConfig.isProviderSelected() && state.showFloatingAiButton && !showAddObjectsMenu,
                  providerLabel = aiConfig.providerType.label,
                  isAiLoading = isAiLoading,
                  aiLiveStatus = aiLiveStatus,
                  aiLiveElapsedSec = aiLiveElapsedSec,
                  onOpenAi = {
                    aiModalInitialTab = 0
                    showAiModal = true
                  },
                  onRemove = { viewModel.setShowFloatingAiButton(false) },
                  bottomClearance = if (showCompactInspector) 184.dp else 78.dp,
                  modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                )

                // Transparent outside-tap scrim when Add Objects popover menu is open
                if (showAddObjectsMenu) {
                  Box(
                    modifier =
                      Modifier.fillMaxSize().clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showAddObjectsMenu = false },
                      ),
                  )
                }

                // Gesture-safe bottom-right Add Objects pill + compact inspector stacked neatly above gesture nav
                Column(
                  modifier =
                    Modifier.align(Alignment.BottomCenter)
                      .fillMaxWidth()
                      .navigationBarsPadding()
                      .padding(start = 10.dp, end = 14.dp, bottom = 14.dp),
                  horizontalAlignment = Alignment.End,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  CornerAddObjectsPill(
                    expanded = showAddObjectsMenu,
                    presets = quickDockPresets,
                    onToggleExpanded = { showAddObjectsMenu = !showAddObjectsMenu },
                    onQuickAdd = { preset ->
                      showAddObjectsMenu = false
                      viewModel.addObjectFromPreset(preset)
                    },
                    onOpenCustom = {
                      showAddObjectsMenu = false
                      showCustomModal = true
                    },
                  )

                  if (!isWide) {
                    AnimatedVisibility(
                      visible = showCompactInspector,
                      enter = fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 4 },
                      exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 4 },
                      modifier = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 520.dp),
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
                }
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
              launchSaveDocument(filename, "image/png")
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
              launchSaveDocument(filename, "application/pdf")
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
          savedProfiles = aiProfiles,
          activeProfileId = activeAiProfileId,
          freeModels = openRouterFreeModels,
          messages = aiMessages,
          isLoading = isAiLoading,
          testStatus = aiTestStatus,
          onSwitchProfile = viewModel::switchAiProfile,
          onSwitchOffline = viewModel::switchToOfflineMode,
          onSaveProfile = viewModel::saveAiProfile,
          onDeleteProfile = viewModel::deleteAiProfile,
          onTestProfile = viewModel::testAiProfile,
          onUpdateConfig = viewModel::updateAiConfig,
          onRemoveProvider = viewModel::removeAiProvider,
          onTestConnection = viewModel::testAiConnection,
          onRefreshFreeModels = viewModel::refreshOpenRouterFreeModels,
          onSendPrompt = { prompt -> viewModel.sendAiPrompt(prompt, state.activeProjectId) },
          onClearChat = viewModel::clearAiChat,
          onApplyToActive = { objs, room, applyMode ->
            viewModel.applyAiLayoutToActiveProject(objs, room, applyMode)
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
          deviceLockAvailable = deviceLockAvailable,
          onToggleEncryption = viewModel::setEncryptionEnabled,
          onToggleAutoBackup = viewModel::setAutoBackupEnabled,
          onSetAutoBackupInterval = viewModel::setAutoBackupInterval,
          onSetAutoBackupKeepMax = viewModel::setAutoBackupKeepMax,
          onPickAutoBackupFolder = {
            val initial = autoBackupConfig.folderUri.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
            autoBackupFolderLauncher.launch(initial)
          },
          onClearAutoBackupFolder = {
            val prev = autoBackupConfig.folderUri
            if (prev.isNotBlank()) {
              runCatching {
                context.contentResolver.releasePersistableUriPermission(
                  Uri.parse(prev),
                  Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
              }
            }
            viewModel.clearAutoBackupFolder()
          },
          onRunAutoBackupNow = { viewModel.runAutoBackupNow(silent = false) },
          onExportBackupFile = { encrypt, pass, onDone ->
            viewModel.buildBackupPayloadAsync(encrypt, pass) { res ->
              res.fold(
                onSuccess = { payload ->
                  pendingSaveContent = payload
                  val ext = if (encrypt) "easydesign_encrypted.edbak" else "easydesign_backup.json"
                  val mime = if (encrypt) "application/octet-stream" else "application/json"
                  launchSaveDocument(ext, mime)
                  onDone(Result.success(Unit))
                },
                onFailure = { onDone(Result.failure(it)) },
              )
            }
          },
          onShareBackupFile = { encrypt, pass, onDone ->
            viewModel.buildBackupPayloadAsync(encrypt, pass) { res ->
              res.fold(
                onSuccess = { payload ->
                  val name = if (encrypt) "easydesign_encrypted.edbak" else "easydesign_backup.json"
                  val mime = if (encrypt) "application/octet-stream" else "application/json"
                  shareCachedFile(name, mime, payload, "Share EasyDesign Backup")
                  onDone(Result.success(Unit))
                },
                onFailure = { onDone(Result.failure(it)) },
              )
            }
          },
          onSaveSnapshot = { label, encrypt, pass, onDone ->
            viewModel.saveBackupSnapshotAsync(label, encrypt, pass, onDone)
          },
          onImportBackupFile = {
            importBackupLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/*", "*/*"))
          },
          onInspectSnapshot = viewModel::inspectSnapshot,
          onRestoreSnapshot = viewModel::restoreSnapshotAsync,
          onRequestDeviceAuth = ::requestDeviceAuth,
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
            launchSaveDocument(filename, fmt.mimeType)
          },
          onShareCadFile = { projId, fmt, scale ->
            val (filename, content) = viewModel.exportProjectToCad(projId, fmt, scale)
            shareCachedFile(filename, fmt.mimeType, content, "Share CAD Export ($filename)")
          },
          onClose = { showCadModal = false },
        )
      }
    }

    // Unified File Import Restore Authentication Dialog (encrypted OR plain backups)
    pendingRestoreFile?.let { (fileLabel, rawPayload, inspection) ->
      fun executeFileRestore(pass: String) {
        pendingRestoreBusy = true
        pendingRestoreErr = null
        viewModel.restoreFromBackupTextAsync(rawPayload, pass) { res ->
          pendingRestoreBusy = false
          res.fold(
            onSuccess = {
              pendingRestoreFile = null
              showBackupModal = false
            },
            onFailure = { err -> pendingRestoreErr = err.message ?: "Restore failed" },
          )
        }
      }

      RestoreAuthDialog(
        title = fileLabel,
        inspection = inspection,
        deviceLockAvailable = deviceLockAvailable,
        isBusy = pendingRestoreBusy,
        errorMessage = pendingRestoreErr,
        onAuthenticateWithDeviceLock = {
          requestDeviceAuth(
            onSuccess = { executeFileRestore("") },
            onError = { err -> pendingRestoreErr = err },
          )
        },
        onConfirmRestore = { pass -> executeFileRestore(pass) },
        onDismiss = {
          if (!pendingRestoreBusy) {
            pendingRestoreFile = null
            pendingRestoreErr = null
          }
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
          onResetUpdateRepo = viewModel::resetUpdateRepoToDefault,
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
                val mbDown = us.downloadedBytes / (1024f * 1024f)
                val progressText =
                  if (us.totalBytes > 0L) {
                    val mbTotal = us.totalBytes / (1024f * 1024f)
                    String.format("%.1f / %.1f MB downloaded", mbDown, mbTotal)
                  } else {
                    String.format("%.1f MB downloaded", mbDown)
                  }
                Text(
                  progressText,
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

@Composable
private fun EditorTopHeader(
  projectName: String,
  roomWidthIn: Int,
  roomLengthIn: Int,
  measurementUnit: MeasurementUnit,
  viewMode: ViewMode,
  clearanceMode: ClearanceMode,
  cameraPreset: CameraPreset,
  isSpaceViewActive: Boolean,
  isOverallSpaceActive: Boolean,
  totalPrice: Double,
  currencySymbol: String,
  showUnitMenu: Boolean,
  onBackToDashboard: () -> Unit,
  onOpenRoomModal: () -> Unit,
  onSetViewMode: (ViewMode) -> Unit,
  onSelectClearanceMode: (ClearanceMode) -> Unit,
  onSelectCameraPreset: (CameraPreset) -> Unit,
  onToggleSpaceView: () -> Unit,
  onToggleOverallSpace: () -> Unit,
  onOpenPriceShortlist: () -> Unit,
  onToggleUnitMenu: () -> Unit,
  onDismissUnitMenu: () -> Unit,
  onSelectUnit: (MeasurementUnit) -> Unit,
  onOpenHamburger: () -> Unit,
) {
  val pillBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
  val pillBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.78f))
  val activeTint = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .statusBarsPadding()
        .padding(top = 2.dp, bottom = 0.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy((-14).dp),
  ) {
    // Row 1: Ultra-slim centered floating pill with project title, size, and existing actions
    Box(
      modifier = Modifier.padding(horizontal = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(50),
        color = pillBg,
        border = pillBorder,
        shadowElevation = 2.dp,
        modifier = Modifier.matchParentSize().padding(vertical = 7.dp),
      ) {
        Spacer(Modifier.width(0.dp))
      }
      Row(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBackToDashboard,
          modifier = Modifier.testTag("back_to_dashboard_button"),
        ) {
          Icon(
            Icons.Default.Dashboard,
            contentDescription = "Projects Dashboard",
            modifier = Modifier.size(17.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Surface(
          onClick = onOpenRoomModal,
          shape = RoundedCornerShape(50),
          color = Color.Transparent,
          modifier = Modifier.weight(1f, fill = false).testTag("room_size_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = projectName,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            Text(
              text = " · ${UnitFormat.formatRoomSizeBadge(roomWidthIn, roomLengthIn, measurementUnit)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }
        }

        Box {
          Surface(
            onClick = onToggleUnitMenu,
            shape = RoundedCornerShape(50),
            color = Color.Transparent,
            modifier = Modifier.testTag("unit_selector_pill"),
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            ) {
              Text(
                measurementUnit.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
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

        IconButton(
          onClick = onOpenPriceShortlist,
          modifier = Modifier.testTag("price_shortlist_button"),
        ) {
          Icon(
            Icons.Default.IosShare,
            contentDescription =
              if (totalPrice > 0.0) "Export or Share (${UnitFormat.formatPrice(totalPrice, currencySymbol)})"
              else "Export or Share",
            modifier = Modifier.size(17.dp),
            tint = MaterialTheme.colorScheme.primary,
          )
        }

        IconButton(
          onClick = onOpenHamburger,
          modifier = Modifier.testTag("hamburger_menu_button"),
        ) {
          Icon(
            Icons.Default.Menu,
            contentDescription = "Open navigation menu",
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    // Row 2: Slim centered segmented pill — 2D | 3D | Split
    Box(contentAlignment = Alignment.Center) {
      Surface(
        shape = RoundedCornerShape(50),
        color = pillBg,
        border = pillBorder,
        shadowElevation = 2.dp,
        modifier = Modifier.matchParentSize().padding(vertical = 10.dp),
      ) {
        Spacer(Modifier.width(0.dp))
      }
      Row(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ViewMode.entries.forEachIndexed { index, mode ->
          val active = viewMode == mode
          if (index > 0) {
            VerticalDivider(
              modifier = Modifier.height(14.dp),
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
            )
          }
          Surface(
            onClick = { onSetViewMode(mode) },
            shape = RoundedCornerShape(50),
            color = Color.Transparent,
            modifier = Modifier.testTag("view_mode_${mode.name.lowercase()}"),
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = if (active) activeTint else Color.Transparent,
            ) {
              Text(
                text = mode.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }

    // Row 3: Ultra-slim centered scrollable options bar (existing space modes + 3D camera presets)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Pill group 1: existing space / clearance options
      Box(contentAlignment = Alignment.Center) {
        Surface(
          shape = RoundedCornerShape(50),
          color = pillBg,
          border = pillBorder,
          shadowElevation = 2.dp,
          modifier = Modifier.matchParentSize().padding(vertical = 10.dp),
        ) {
          Spacer(Modifier.width(0.dp))
        }
        Row(
          modifier = Modifier.padding(horizontal = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          SlimPillChip(
            label = "Select 2+",
            icon = {
              Icon(
                Icons.Default.CompareArrows,
                contentDescription = "Select 2 or more objects",
                modifier = Modifier.size(12.dp),
                tint = if (isSpaceViewActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            active = isSpaceViewActive,
            activeBg = MaterialTheme.colorScheme.primary,
            activeContent = MaterialTheme.colorScheme.onPrimary,
            tag = "space_view_toggle_button",
            onClick = onToggleSpaceView,
          )
          SlimPillChip(
            label = "Overall",
            icon = {
              Icon(
                Icons.Default.SpaceDashboard,
                contentDescription = "Overall Space View",
                modifier = Modifier.size(12.dp),
                tint = if (isOverallSpaceActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            active = isOverallSpaceActive,
            activeBg = ClearanceGreen,
            activeContent = Color.White,
            tag = "overall_space_toggle_button",
            onClick = onToggleOverallSpace,
          )
          VerticalDivider(
            modifier = Modifier.height(12.dp).padding(horizontal = 1.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
          )
          ClearanceMode.entries.forEach { mode ->
            val active = !isSpaceViewActive && !isOverallSpaceActive && clearanceMode == mode
            val shortLabel = if (mode == ClearanceMode.TO_WALLS) "Endings" else mode.label
            SlimPillChip(
              label = shortLabel,
              active = active,
              activeBg = if (mode == ClearanceMode.OFF) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f) else activeTint,
              activeContent = if (mode == ClearanceMode.OFF) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
              tag = "space_mode_${mode.name.lowercase()}",
              onClick = { onSelectClearanceMode(mode) },
            )
          }
        }
      }

      // Pill group 2: camera presets (visible in 3D and Split modes, matching reference layout)
      if (viewMode == ViewMode.VIEW_3D || viewMode == ViewMode.SPLIT) {
        Box(contentAlignment = Alignment.Center) {
          Surface(
            shape = RoundedCornerShape(50),
            color = pillBg,
            border = pillBorder,
            shadowElevation = 2.dp,
            modifier = Modifier.matchParentSize().padding(vertical = 10.dp),
          ) {
            Spacer(Modifier.width(0.dp))
          }
          Row(
            modifier = Modifier.padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CameraPreset.entries.forEachIndexed { idx, preset ->
              if (idx > 0) {
                VerticalDivider(
                  modifier = Modifier.height(12.dp),
                  color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                )
              }
              val active = cameraPreset == preset
              SlimPillChip(
                label = preset.label,
                active = active,
                activeBg = activeTint,
                activeContent = MaterialTheme.colorScheme.primary,
                tag = "camera_preset_${preset.name.lowercase()}",
                onClick = { onSelectCameraPreset(preset) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SlimPillChip(
  label: String,
  active: Boolean,
  activeBg: Color,
  activeContent: Color,
  tag: String,
  onClick: () -> Unit,
  icon: (@Composable () -> Unit)? = null,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = Color.Transparent,
    modifier = Modifier.testTag(tag),
  ) {
    Surface(
      shape = RoundedCornerShape(50),
      color = if (active) activeBg else Color.Transparent,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        if (icon != null) icon()
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = if (active) activeContent else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun CornerAddObjectsPill(
  expanded: Boolean,
  presets: List<Pair<String, ObjectPreset>>,
  onToggleExpanded: () -> Unit,
  onQuickAdd: (ObjectPreset) -> Unit,
  onOpenCustom: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.End,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    AnimatedVisibility(
      visible = expanded,
      enter = fadeIn(tween(140)) + slideInVertically(tween(160)) { it / 5 },
      exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { it / 5 },
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
        shadowElevation = 10.dp,
        modifier = Modifier.width(268.dp).testTag("add_objects_popover"),
      ) {
        Column(
          modifier =
            Modifier.padding(10.dp)
              .heightIn(max = 360.dp)
              .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Add Object",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(start = 4.dp),
            )
            Surface(
              onClick = onOpenCustom,
              shape = RoundedCornerShape(50),
              color = Color.Transparent,
              modifier = Modifier.heightIn(min = 48.dp).testTag("dock_add_custom"),
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 6.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    Icons.Default.Add,
                    contentDescription = "Add custom object",
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onPrimary,
                  )
                  Text(
                    "Custom",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

          presets.chunked(2).forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              rowItems.forEach { (shortLabel, preset) ->
                Surface(
                  onClick = { onQuickAdd(preset) },
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                  modifier =
                    Modifier.weight(1f)
                      .heightIn(min = 48.dp)
                      .testTag("dock_add_${shortLabel.lowercase()}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Icon(
                      Icons.Default.Add,
                      contentDescription = "Add $shortLabel",
                      modifier = Modifier.size(14.dp),
                      tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = shortLabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
              if (rowItems.size == 1) {
                Spacer(Modifier.weight(1f))
              }
            }
          }
        }
      }
    }

    // Gesture-safe compact floating corner pill
    Surface(
      onClick = onToggleExpanded,
      shape = RoundedCornerShape(50),
      color = if (expanded) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary,
      border =
        if (expanded) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        else BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
      shadowElevation = 6.dp,
      modifier = Modifier.heightIn(min = 48.dp).testTag("add_objects_pill"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          if (expanded) Icons.Default.Close else Icons.Default.Add,
          contentDescription = if (expanded) "Close add object menu" else "Add objects to workspace",
          modifier = Modifier.size(18.dp),
          tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
        )
        Text(
          text = if (expanded) "Close" else "Add",
          style = MaterialTheme.typography.labelMedium,
          color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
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
