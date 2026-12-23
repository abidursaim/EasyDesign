package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AiClient
import com.example.data.AppReleaseInfo
import com.example.data.AppUpdater
import com.example.data.BackupCrypto
import com.example.data.BackupInspection
import com.example.data.CadExporter
import com.example.data.CadFormat
import com.example.data.CadScaleUnit
import com.example.data.CurrencyDetector
import com.example.data.LayoutStorage
import com.example.data.PricedLayoutExporter
import com.example.data.UpdateConfig
import com.example.data.UpdateState
import com.example.domain.GeometryEngine
import com.example.model.AiApplyMode
import com.example.model.AiChatMessage
import com.example.model.AiConfig
import com.example.model.AiProfile
import com.example.model.AppScreen
import com.example.model.AutoBackupConfig
import com.example.model.BackupSnapshotMeta
import com.example.model.CameraPreset
import com.example.model.ClearanceMode
import com.example.model.CurrencyOption
import com.example.model.DefaultData
import com.example.model.EasyDesignState
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.MeasurementUnit
import com.example.model.ObjectClearances
import com.example.model.ObjectPreset
import com.example.model.OpenRouterFreeCatalog
import com.example.model.OverallSpaceMetrics
import com.example.model.PairwiseGap
import com.example.model.ProjectCategory
import com.example.model.RoomConfig
import com.example.model.ShutterConfig
import com.example.model.ThemeMode
import com.example.model.ViewMode
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EasyDesignViewModel(application: Application) : AndroidViewModel(application) {

  private data class LayoutSnapshot(
    val room: RoomConfig,
    val shutter: ShutterConfig,
    val objects: List<LayoutObject>,
    val customPresets: List<ObjectPreset>,
    val selectedObjectId: String?,
  )

  private val storage = LayoutStorage(application.applicationContext)

  private val _state = MutableStateFlow(storage.loadState())
  val state: StateFlow<EasyDesignState> = _state.asStateFlow()

  private val _aiProfiles = MutableStateFlow(storage.loadAiProfiles())
  val aiProfiles: StateFlow<List<AiProfile>> = _aiProfiles.asStateFlow()

  private val _activeAiProfileId =
    MutableStateFlow(
      storage.loadActiveAiProfileId()?.takeIf { id -> _aiProfiles.value.any { it.id == id } }
    )
  val activeAiProfileId: StateFlow<String?> = _activeAiProfileId.asStateFlow()

  private val _aiConfig = MutableStateFlow(storage.loadAiConfig())
  val aiConfig: StateFlow<AiConfig> = _aiConfig.asStateFlow()

  private val _aiMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
  val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

  private val _isAiLoading = MutableStateFlow(false)
  val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

  private val _aiLiveStatus = MutableStateFlow<String?>(null)
  val aiLiveStatus: StateFlow<String?> = _aiLiveStatus.asStateFlow()

  private val _aiLiveElapsedSec = MutableStateFlow(0)
  val aiLiveElapsedSec: StateFlow<Int> = _aiLiveElapsedSec.asStateFlow()

  private val _shouldShowAiSuggestion = MutableStateFlow(false)
  val shouldShowAiSuggestion: StateFlow<Boolean> = _shouldShowAiSuggestion.asStateFlow()

  private val _aiTestStatus = MutableStateFlow<String?>(null)
  val aiTestStatus: StateFlow<String?> = _aiTestStatus.asStateFlow()

  private val _openRouterFreeModels = MutableStateFlow(OpenRouterFreeCatalog.freeModels)
  val openRouterFreeModels: StateFlow<List<Pair<String, String>>> = _openRouterFreeModels.asStateFlow()

  private val _encryptionEnabled = MutableStateFlow(storage.loadEncryptionDefault())
  val encryptionEnabled: StateFlow<Boolean> = _encryptionEnabled.asStateFlow()

  private val _snapshots = MutableStateFlow(storage.listSnapshots())
  val snapshots: StateFlow<List<BackupSnapshotMeta>> = _snapshots.asStateFlow()

  private val _autoBackupConfig = MutableStateFlow(storage.loadAutoBackupConfig())
  val autoBackupConfig: StateFlow<AutoBackupConfig> = _autoBackupConfig.asStateFlow()

  private val _updateConfig = MutableStateFlow(storage.loadUpdateConfig())
  val updateConfig: StateFlow<UpdateConfig> = _updateConfig.asStateFlow()

  private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
  val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

  private var autoBackupJob: Job? = null
  private var checkUpdateJob: Job? = null
  private var aiTimerJob: Job? = null

  private val undoStack = ArrayDeque<LayoutSnapshot>()
  private val redoStack = ArrayDeque<LayoutSnapshot>()

  init {
    val detected = CurrencyDetector.detectDeviceCurrency(application.applicationContext)
    val detectedLabel = "${detected.isoCode} (${detected.customSymbol}) · ${detected.source}"
    if (!storage.hasUserSelectedCurrency()) {
      _state.update { current ->
        current.copy(
          currency = detected.option,
          customCurrencySymbol = detected.customSymbol,
          detectedCurrencyInfo = detectedLabel,
        )
      }
    } else {
      _state.update { it.copy(detectedCurrencyInfo = detectedLabel) }
    }
    val upd = _updateConfig.value
    if (upd.autoCheckEnabled && upd.repoSlug.isNotBlank()) {
      checkForAppUpdate(silent = true)
    }
    evaluateAiSuggestionForLaunch()
  }

  private fun evaluateAiSuggestionForLaunch() {
    if (_aiConfig.value.isProviderSelected()) {
      _shouldShowAiSuggestion.value = false
      return
    }
    val shownCount = storage.getAiSuggestShownCount()
    if (shownCount < 2) {
      _shouldShowAiSuggestion.value = true
    }
  }

  fun dismissAiSuggestion() {
    _shouldShowAiSuggestion.value = false
    storage.incrementAiSuggestShownCount()
  }

  fun markAiSuggestionShownOnce() {
    if (_shouldShowAiSuggestion.value && !_aiConfig.value.isProviderSelected()) {
      storage.incrementAiSuggestShownCount()
      _shouldShowAiSuggestion.value = false
    }
  }

  fun setShowFloatingAiButton(show: Boolean) {
    mutateAndPersist(syncProjectTimestamp = false) {
      it.copy(
        showFloatingAiButton = show,
        statusMessage = if (show) "Floating AI button restored" else "Floating AI button hidden (re-enable inside AI)",
      )
    }
  }

  val clearancesMap: StateFlow<Map<String, ObjectClearances>> =
    _state
      .map { s -> GeometryEngine.computeAllClearances(s.objects, s.room) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GeometryEngine.computeAllClearances(_state.value.objects, _state.value.room),
      )

  val wallEndingsMap: StateFlow<Map<String, ObjectClearances>> =
    _state
      .map { s -> s.objects.associate { it.id to GeometryEngine.computeWallEndings(it, s.room) } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = _state.value.objects.associate { it.id to GeometryEngine.computeWallEndings(it, _state.value.room) },
      )

  val pairwiseGaps: StateFlow<List<PairwiseGap>> =
    _state
      .map { s ->
        val selected = s.objects.filter { it.id in s.spaceSelectedIds }
        GeometryEngine.computePairwiseGaps(selected)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
      )

  val objectToOthersGaps: StateFlow<List<PairwiseGap>> =
    _state
      .map { s ->
        val targetIds = s.revealedSpaceObjectIds
        if (targetIds.isEmpty()) {
          emptyList()
        } else {
          val seenPairs = mutableSetOf<Pair<String, String>>()
          val out = mutableListOf<PairwiseGap>()
          for (id in targetIds) {
            val target = s.objects.find { it.id == id } ?: continue
            for (gap in GeometryEngine.computeGapsToOthers(target, s.objects)) {
              val key = if (gap.idA <= gap.idB) gap.idA to gap.idB else gap.idB to gap.idA
              if (seenPairs.add(key)) {
                out.add(gap)
              }
            }
          }
          out
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
      )

  val overallSpaceMetrics: StateFlow<OverallSpaceMetrics> =
    combine(_state, clearancesMap) { s, cmap ->
      GeometryEngine.computeOverallSpaceMetrics(s.objects, s.room, cmap)
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue =
        GeometryEngine.computeOverallSpaceMetrics(
          _state.value.objects,
          _state.value.room,
          clearancesMap.value,
        ),
    )

  private fun snapshotOf(s: EasyDesignState): LayoutSnapshot =
    LayoutSnapshot(
      room = s.room,
      shutter = s.shutter,
      objects = s.objects,
      customPresets = s.customPresets,
      selectedObjectId = s.selectedObjectId,
    )

  private fun pushUndoSnapshot(s: EasyDesignState) {
    if (undoStack.size >= 40) undoStack.removeFirst()
    undoStack.addLast(snapshotOf(s))
    redoStack.clear()
  }

  private fun syncActiveProjectInList(s: EasyDesignState): EasyDesignState {
    val now = System.currentTimeMillis()
    val updatedProjects =
      s.projects.map { proj ->
        if (proj.id == s.activeProjectId) {
          proj.copy(
            room = s.room,
            shutter = s.shutter,
            objects = s.objects,
            updatedAtMillis = now,
          )
        } else {
          proj
        }
      }
    return s.copy(projects = updatedProjects)
  }

  private fun mutateAndPersist(
    recordUndo: Boolean = false,
    syncProjectTimestamp: Boolean = true,
    transform: (EasyDesignState) -> EasyDesignState,
  ) {
    _state.update { current ->
      if (recordUndo) {
        pushUndoSnapshot(current)
      }
      val raw = transform(current)
      val synced = if (syncProjectTimestamp) syncActiveProjectInList(raw) else raw
      val next =
        synced.copy(
          canUndo = undoStack.isNotEmpty(),
          canRedo = redoStack.isNotEmpty(),
        )
      viewModelScope.launch(Dispatchers.IO) { storage.saveState(next) }
      if (syncProjectTimestamp && next.projects.isNotEmpty()) {
        maybeScheduleAutoBackup(next)
      }
      next
    }
  }

  // --- Multi-Project Dashboard Actions ---

  fun completeWelcome(withStarters: Boolean = false) {
    mutateAndPersist(syncProjectTimestamp = false) { current ->
      val nextProjects =
        if (withStarters && current.projects.isEmpty()) DefaultData.starterProjects()
        else current.projects
      val first = nextProjects.firstOrNull()
      current.copy(
        hasCompletedWelcome = true,
        currentScreen = AppScreen.DASHBOARD,
        projects = nextProjects,
        activeProjectId = first?.id ?: "",
        room = first?.room ?: RoomConfig(),
        shutter = first?.shutter ?: ShutterConfig(),
        objects = first?.objects ?: emptyList(),
      )
    }
  }

  fun openWelcomeGuide() {
    mutateAndPersist(syncProjectTimestamp = false) { it.copy(currentScreen = AppScreen.WELCOME) }
  }

  fun navigateToDashboard() {
    mutateAndPersist(syncProjectTimestamp = false) { it.copy(currentScreen = AppScreen.DASHBOARD) }
  }

  fun navigateToEditor() {
    val active = _state.value.activeProject ?: return
    mutateAndPersist(syncProjectTimestamp = false) {
      it.copy(
        currentScreen = AppScreen.EDITOR,
        activeProjectId = active.id,
        room = active.room,
        shutter = active.shutter,
        objects = active.objects,
      )
    }
  }

  fun openProject(projectId: String) {
    val proj = _state.value.projects.find { it.id == projectId } ?: return
    undoStack.clear()
    redoStack.clear()
    mutateAndPersist(syncProjectTimestamp = false) { current ->
      val syncedList = syncActiveProjectInList(current).projects
      current.copy(
        currentScreen = AppScreen.EDITOR,
        projects = syncedList,
        activeProjectId = proj.id,
        room = proj.room,
        shutter = proj.shutter,
        objects = proj.objects,
        selectedObjectId = null,
        isSpaceViewActive = false,
        isOverallSpaceActive = false,
        spaceSelectedIds = emptySet(),
      )
    }
  }

  fun createProject(
    name: String,
    category: ProjectCategory,
    widthIn: Int,
    lengthIn: Int,
    wallHeightIn: Int,
    includeStarterItems: Boolean,
    openImmediately: Boolean = true,
  ) {
    val cleanName = name.trim().ifBlank { "${category.label} Layout" }
    val room =
      RoomConfig(
        widthIn = widthIn.coerceIn(24, 1200),
        lengthIn = lengthIn.coerceIn(24, 1200),
        wallHeightIn = wallHeightIn.coerceIn(48, 240),
      )
    val shutter = GeometryEngine.clampShutterToRoom(category.defaultShutter, room)
    val starterItems =
      if (includeStarterItems) {
        starterItemsForCategory(category, room)
      } else {
        emptyList()
      }
    val newProject =
      LayoutProject(
        id = "proj_${UUID.randomUUID().toString().take(8)}",
        name = cleanName,
        category = category,
        room = room,
        shutter = shutter,
        objects = starterItems,
        updatedAtMillis = System.currentTimeMillis(),
      )
    undoStack.clear()
    redoStack.clear()
    mutateAndPersist(syncProjectTimestamp = false) { current ->
      val baseList = syncActiveProjectInList(current).projects
      val updatedList = listOf(newProject) + baseList
      if (openImmediately) {
        current.copy(
          currentScreen = AppScreen.EDITOR,
          projects = updatedList,
          activeProjectId = newProject.id,
          room = newProject.room,
          shutter = newProject.shutter,
          objects = newProject.objects,
          selectedObjectId = null,
          isSpaceViewActive = false,
          isOverallSpaceActive = false,
          spaceSelectedIds = emptySet(),
          statusMessage = "Created ${newProject.name}",
        )
      } else {
        current.copy(
          projects = updatedList,
          statusMessage = "Created ${newProject.name}",
        )
      }
    }
  }

  fun renameProject(projectId: String, newName: String) {
    val clean = newName.trim()
    if (clean.isEmpty()) return
    mutateAndPersist(syncProjectTimestamp = false) { current ->
      current.copy(
        projects =
          current.projects.map {
            if (it.id == projectId) it.copy(name = clean, updatedAtMillis = System.currentTimeMillis())
            else it
          },
        statusMessage = "Renamed to $clean",
      )
    }
  }

  fun duplicateProject(projectId: String) {
    mutateAndPersist(syncProjectTimestamp = false) { current ->
      val synced = syncActiveProjectInList(current)
      val source = synced.projects.find { it.id == projectId } ?: return@mutateAndPersist current
      val copy =
        source.copy(
          id = "proj_${UUID.randomUUID().toString().take(8)}",
          name = "${source.name} Copy",
          objects = source.objects.map { it.copy(id = UUID.randomUUID().toString()) },
          updatedAtMillis = System.currentTimeMillis(),
        )
      synced.copy(
        projects = listOf(copy) + synced.projects,
        statusMessage = "Duplicated ${source.name}",
      )
    }
  }

  fun deleteProject(projectId: String) {
    undoStack.clear()
    redoStack.clear()
    mutateAndPersist(syncProjectTimestamp = false) { current ->
      val remaining = current.projects.filterNot { it.id == projectId }
      val nextActive =
        if (current.activeProjectId == projectId) remaining.firstOrNull()
        else remaining.find { it.id == current.activeProjectId } ?: remaining.firstOrNull()
      current.copy(
        currentScreen = if (remaining.isEmpty()) AppScreen.DASHBOARD else current.currentScreen,
        projects = remaining,
        activeProjectId = nextActive?.id ?: "",
        room = nextActive?.room ?: RoomConfig(),
        shutter = nextActive?.shutter ?: ShutterConfig(),
        objects = nextActive?.objects ?: emptyList(),
        selectedObjectId = null,
        isSpaceViewActive = false,
        isOverallSpaceActive = false,
        spaceSelectedIds = emptySet(),
        statusMessage = if (remaining.isEmpty()) "All projects deleted" else "Deleted project",
      )
    }
  }

  fun loadStarterProjects() {
    undoStack.clear()
    redoStack.clear()
    mutateAndPersist(syncProjectTimestamp = false) { current ->
      val starters = DefaultData.starterProjects()
      val existingIds = current.projects.map { it.id }.toSet()
      val merged = current.projects + starters.filterNot { it.id in existingIds }
      val nextActive = current.activeProject ?: merged.first()
      current.copy(
        hasCompletedWelcome = true,
        currentScreen = AppScreen.DASHBOARD,
        projects = merged,
        activeProjectId = nextActive.id,
        room = nextActive.room,
        shutter = nextActive.shutter,
        objects = nextActive.objects,
        selectedObjectId = null,
        spaceSelectedIds = emptySet(),
        statusMessage = "Starter projects ready (Shop, Room, House, Office)",
      )
    }
  }

  private fun starterItemsForCategory(category: ProjectCategory, room: RoomConfig): List<LayoutObject> {
    val raw =
      when (category) {
        ProjectCategory.SHOP -> DefaultData.starterObjects()
        ProjectCategory.ROOM ->
          listOf(
            LayoutObject(name = "Bed / Daybed", widthIn = 74, depthIn = 38, heightIn = 22, elevationIn = 0, xIn = 6, yIn = 6, color = "#10A37F", category = "Seating"),
            LayoutObject(name = "Study Desk", widthIn = 48, depthIn = 24, heightIn = 30, elevationIn = 0, xIn = 66, yIn = 84, color = "#2563EB", category = "Work"),
            LayoutObject(name = "Almirah", widthIn = 36, depthIn = 18, heightIn = 72, elevationIn = 0, xIn = 78, yIn = 6, color = "#92400E", category = "Storage"),
          )
        ProjectCategory.HOUSE ->
          listOf(
            LayoutObject(name = "Lounge Sofa", widthIn = 84, depthIn = 34, heightIn = 32, elevationIn = 0, xIn = 14, yIn = 160, color = "#2563EB", category = "Seating"),
            LayoutObject(name = "Dining Table", widthIn = 72, depthIn = 36, heightIn = 30, elevationIn = 0, xIn = 140, yIn = 110, color = "#10A37F", category = "Work"),
            LayoutObject(name = "Kitchen Counter", widthIn = 84, depthIn = 24, heightIn = 36, elevationIn = 0, xIn = 96, yIn = 8, color = "#0284C7", category = "Display"),
          )
        ProjectCategory.OFFICE ->
          listOf(
            LayoutObject(name = "Workstation Desk", widthIn = 60, depthIn = 26, heightIn = 30, elevationIn = 0, xIn = 42, yIn = 20, color = "#2563EB", category = "Work"),
            LayoutObject(name = "Task Chair", widthIn = 20, depthIn = 20, heightIn = 34, elevationIn = 0, xIn = 62, yIn = 52, color = "#475569", category = "Seating"),
            LayoutObject(name = "Storage Rack", widthIn = 42, depthIn = 16, heightIn = 66, elevationIn = 0, xIn = 8, yIn = 90, color = "#7C3AED", category = "Display"),
          )
        ProjectCategory.KITCHEN ->
          listOf(
            LayoutObject(name = "Prep Counter", widthIn = 72, depthIn = 24, heightIn = 36, elevationIn = 0, xIn = 8, yIn = 8, color = "#0284C7", category = "Display"),
            LayoutObject(name = "Fridge", widthIn = 28, depthIn = 28, heightIn = 68, elevationIn = 0, xIn = 80, yIn = 8, color = "#059669", category = "Appliance"),
            LayoutObject(name = "Service Table", widthIn = 42, depthIn = 24, heightIn = 30, elevationIn = 0, xIn = 32, yIn = 62, color = "#10A37F", category = "Work"),
          )
      }
    return raw.map { GeometryEngine.clampObjectToRoom(it, room) }
  }

  // --- Editor Undo/Redo & Object Operations ---

  fun beginDragTransaction() {
    _state.update { current ->
      pushUndoSnapshot(current)
      current.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
    }
  }

  fun undo() {
    if (undoStack.isEmpty()) return
    _state.update { current ->
      val prev = undoStack.removeLast()
      redoStack.addLast(snapshotOf(current))
      val nextRaw =
        current.copy(
          room = prev.room,
          shutter = prev.shutter,
          objects = prev.objects,
          customPresets = prev.customPresets,
          selectedObjectId = prev.selectedObjectId,
          canUndo = undoStack.isNotEmpty(),
          canRedo = redoStack.isNotEmpty(),
          statusMessage = "Undone",
        )
      val next = syncActiveProjectInList(nextRaw)
      viewModelScope.launch(Dispatchers.IO) { storage.saveState(next) }
      next
    }
  }

  fun redo() {
    if (redoStack.isEmpty()) return
    _state.update { current ->
      val forward = redoStack.removeLast()
      undoStack.addLast(snapshotOf(current))
      val nextRaw =
        current.copy(
          room = forward.room,
          shutter = forward.shutter,
          objects = forward.objects,
          customPresets = forward.customPresets,
          selectedObjectId = forward.selectedObjectId,
          canUndo = undoStack.isNotEmpty(),
          canRedo = redoStack.isNotEmpty(),
          statusMessage = "Redone",
        )
      val next = syncActiveProjectInList(nextRaw)
      viewModelScope.launch(Dispatchers.IO) { storage.saveState(next) }
      next
    }
  }

  fun tidySnapAllToGrid() {
    mutateAndPersist(recordUndo = true) { current ->
      val snapped =
        current.objects.map { obj ->
          val gx = ((obj.xIn / 6f).roundToInt() * 6)
          val gy = ((obj.yIn / 6f).roundToInt() * 6)
          GeometryEngine.clampObjectToRoom(obj.copy(xIn = gx, yIn = gy), current.room)
        }
      current.copy(
        objects = snapped,
        hasInteracted = true,
        statusMessage = "Snapped all objects to 6\" grid",
      )
    }
  }

  fun toggleSpaceView() {
    _state.update { current ->
      val nextActive = !current.isSpaceViewActive
      val seeded =
        if (nextActive && current.selectedObjectId != null) setOf(current.selectedObjectId)
        else emptySet()
      current.copy(
        isSpaceViewActive = nextActive,
        isOverallSpaceActive = if (nextActive) false else current.isOverallSpaceActive,
        spaceSelectedIds = seeded,
        hasInteracted = true,
      )
    }
  }

  fun toggleOverallSpace() {
    _state.update { current ->
      val nextActive = !current.isOverallSpaceActive
      current.copy(
        isOverallSpaceActive = nextActive,
        isSpaceViewActive = if (nextActive) false else current.isSpaceViewActive,
        spaceSelectedIds = if (nextActive) emptySet() else current.spaceSelectedIds,
        hasInteracted = true,
      )
    }
  }

  fun clearSpaceSelection() {
    _state.update { it.copy(spaceSelectedIds = emptySet()) }
  }

  fun setMeasurementUnit(unit: MeasurementUnit) {
    mutateAndPersist(syncProjectTimestamp = false) {
      it.copy(measurementUnit = unit, statusMessage = "Unit: ${unit.fullLabel}")
    }
  }

  fun setCurrency(currency: CurrencyOption, customSymbol: String? = null) {
    storage.markUserSelectedCurrency()
    mutateAndPersist(syncProjectTimestamp = false) { current ->
      val nextSymbol =
        if (customSymbol != null) customSymbol.take(4)
        else current.customCurrencySymbol
      current.copy(
        currency = currency,
        customCurrencySymbol = nextSymbol,
      )
    }
  }

  fun detectAndApplyDeviceCurrency() {
    val detected = CurrencyDetector.detectDeviceCurrency(getApplication())
    val detectedLabel = "${detected.isoCode} (${detected.customSymbol}) · ${detected.source}"
    storage.markUserSelectedCurrency()
    mutateAndPersist(syncProjectTimestamp = false) { current ->
      current.copy(
        currency = detected.option,
        customCurrencySymbol = detected.customSymbol,
        detectedCurrencyInfo = detectedLabel,
        statusMessage = "Currency set to ${detected.isoCode} (${detected.customSymbol}) via ${detected.source}",
      )
    }
  }

  fun selectObject(id: String?) {
    _state.update { current ->
      if (current.isSpaceViewActive) {
        val nextIds =
          when {
            id == null -> emptySet()
            id in current.spaceSelectedIds -> current.spaceSelectedIds - id
            else -> current.spaceSelectedIds + id
          }
        current.copy(
          spaceSelectedIds = nextIds,
          hasInteracted = true,
        )
      } else {
        current.copy(
          selectedObjectId = id,
          hasInteracted = current.hasInteracted || id != null,
        )
      }
    }
  }

  fun toggleRevealSpacesForObject(id: String) {
    _state.update { current ->
      if (current.objects.none { it.id == id }) return@update current
      val nextRevealed =
        if (id in current.revealedSpaceObjectIds) current.revealedSpaceObjectIds - id
        else current.revealedSpaceObjectIds + id
      current.copy(
        selectedObjectId = id,
        revealedSpaceObjectIds = nextRevealed,
        hasInteracted = true,
      )
    }
  }

  fun clearRevealedSpaces() {
    _state.update { it.copy(revealedSpaceObjectIds = emptySet()) }
  }

  fun setViewMode(mode: ViewMode) {
    mutateAndPersist(syncProjectTimestamp = false) { it.copy(viewMode = mode, hasInteracted = true) }
  }

  fun setClearanceMode(mode: ClearanceMode) {
    mutateAndPersist(syncProjectTimestamp = false) { current ->
      current.copy(
        clearanceMode = mode,
        isSpaceViewActive = if (mode != ClearanceMode.OFF) false else current.isSpaceViewActive,
        isOverallSpaceActive = if (mode != ClearanceMode.OFF) false else current.isOverallSpaceActive,
        revealedSpaceObjectIds = if (mode == ClearanceMode.OFF) emptySet() else current.revealedSpaceObjectIds,
      )
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    mutateAndPersist(syncProjectTimestamp = false) {
      it.copy(
        themeMode = mode,
        isDarkTheme = mode == ThemeMode.DARK,
        statusMessage = "Theme: ${mode.label}",
      )
    }
  }

  fun toggleTheme() {
    val nextMode =
      when (_state.value.themeMode) {
        ThemeMode.SYSTEM -> ThemeMode.LIGHT
        ThemeMode.LIGHT -> ThemeMode.DARK
        ThemeMode.DARK -> ThemeMode.SYSTEM
      }
    setThemeMode(nextMode)
  }

  fun dismissGuideBanner() {
    mutateAndPersist(syncProjectTimestamp = false) { it.copy(dismissedGuideBanner = true) }
  }

  fun dismissOnboardingHint() {
    mutateAndPersist(syncProjectTimestamp = false) { it.copy(hasInteracted = true) }
  }

  fun toggleSnap() {
    mutateAndPersist(syncProjectTimestamp = false) { it.copy(snap1Inch = !it.snap1Inch) }
  }

  fun triggerCameraPreset(preset: CameraPreset) {
    _state.update {
      it.copy(
        cameraPreset = preset,
        cameraPresetTrigger = it.cameraPresetTrigger + 1,
        hasInteracted = true,
      )
    }
  }

  fun clearStatusMessage() {
    _state.update { it.copy(statusMessage = null) }
  }

  fun showMessage(msg: String) {
    _state.update { it.copy(statusMessage = msg) }
  }

  fun updateRoom(widthIn: Int, lengthIn: Int, wallHeightIn: Int) {
    mutateAndPersist(recordUndo = true) { current ->
      val newRoom =
        RoomConfig(
          widthIn = widthIn.coerceIn(24, 1200),
          lengthIn = lengthIn.coerceIn(24, 1200),
          wallHeightIn = wallHeightIn.coerceIn(48, 240),
        )
      val clampedShutter = GeometryEngine.clampShutterToRoom(current.shutter, newRoom)
      val clampedObjects = current.objects.map { GeometryEngine.clampObjectToRoom(it, newRoom) }
      current.copy(room = newRoom, shutter = clampedShutter, objects = clampedObjects)
    }
  }

  fun updateShutter(transform: (ShutterConfig) -> ShutterConfig) {
    mutateAndPersist(recordUndo = true) { current ->
      val raw = transform(current.shutter)
      val clamped = GeometryEngine.clampShutterToRoom(raw, current.room)
      current.copy(shutter = clamped)
    }
  }

  fun addObjectFromPreset(preset: ObjectPreset) {
    mutateAndPersist(recordUndo = true) { current ->
      val centerX = ((current.room.widthIn - preset.widthIn) / 2).coerceAtLeast(0)
      val centerY = ((current.room.lengthIn - preset.depthIn) / 2).coerceAtLeast(0)
      val rawObj =
        LayoutObject(
          id = UUID.randomUUID().toString(),
          name = preset.name,
          widthIn = preset.widthIn.coerceAtMost(current.room.widthIn),
          depthIn = preset.depthIn.coerceAtMost(current.room.lengthIn),
          heightIn = preset.heightIn,
          elevationIn = preset.elevationIn,
          xIn = centerX,
          yIn = centerY,
          rotation = 0,
          color = preset.color,
          category = preset.category,
          price = preset.defaultPrice,
        )
      val placed = GeometryEngine.clampObjectToRoom(rawObj, current.room)
      current.copy(
        objects = current.objects + placed,
        selectedObjectId = placed.id,
        hasInteracted = true,
        statusMessage = "Added ${placed.name}",
      )
    }
  }

  fun createCustomObject(
    name: String,
    widthIn: Int,
    depthIn: Int,
    heightIn: Int,
    elevationIn: Int,
    color: String,
    category: String,
    saveAsPreset: Boolean,
    price: Double = 0.0,
  ) {
    val cleanName = name.trim().ifBlank { "Custom Item" }
    val w = widthIn.coerceIn(2, 600)
    val d = depthIn.coerceIn(2, 600)
    val h = heightIn.coerceIn(2, 240)
    val elev = elevationIn.coerceIn(0, 200)
    val cat = category.trim().ifBlank { "Custom" }
    val safePrice = price.coerceAtLeast(0.0)

    mutateAndPersist(recordUndo = true) { current ->
      val centerX = ((current.room.widthIn - w) / 2).coerceAtLeast(0)
      val centerY = ((current.room.lengthIn - d) / 2).coerceAtLeast(0)
      val rawObj =
        LayoutObject(
          id = UUID.randomUUID().toString(),
          name = cleanName,
          widthIn = w,
          depthIn = d,
          heightIn = h,
          elevationIn = elev,
          xIn = centerX,
          yIn = centerY,
          rotation = 0,
          color = color,
          category = cat,
          price = safePrice,
        )
      val placed = GeometryEngine.clampObjectToRoom(rawObj, current.room)
      val updatedPresets =
        if (saveAsPreset) {
          current.customPresets +
            ObjectPreset(
              id = UUID.randomUUID().toString(),
              name = cleanName,
              widthIn = w,
              depthIn = d,
              heightIn = h,
              elevationIn = elev,
              color = color,
              category = cat,
              isCustom = true,
              defaultPrice = safePrice,
            )
        } else {
          current.customPresets
        }
      current.copy(
        objects = current.objects + placed,
        customPresets = updatedPresets,
        selectedObjectId = placed.id,
        hasInteracted = true,
        statusMessage =
          if (saveAsPreset) "Created & saved preset: $cleanName" else "Created $cleanName",
      )
    }
  }

  fun deleteCustomPreset(presetId: String) {
    mutateAndPersist(recordUndo = true, syncProjectTimestamp = false) { current ->
      current.copy(
        customPresets = current.customPresets.filterNot { it.id == presetId },
        statusMessage = "Removed custom preset",
      )
    }
  }

  fun updateObject(id: String, transform: (LayoutObject) -> LayoutObject) {
    mutateAndPersist(recordUndo = true) { current ->
      val updated =
        current.objects.map { obj ->
          if (obj.id == id) {
            GeometryEngine.clampObjectToRoom(transform(obj), current.room)
          } else {
            obj
          }
        }
      current.copy(objects = updated)
    }
  }

  fun updateObjectPrice(id: String, price: Double, projectId: String? = null) {
    val cleanPrice = price.coerceAtLeast(0.0)
    mutateAndPersist(recordUndo = false, syncProjectTimestamp = false) { current ->
      val targetId = projectId ?: current.activeProjectId
      val now = System.currentTimeMillis()
      val updatedObjects =
        if (targetId == current.activeProjectId) {
          current.objects.map { obj -> if (obj.id == id) obj.copy(price = cleanPrice) else obj }
        } else {
          current.objects
        }
      val updatedProjects =
        current.projects.map { proj ->
          if (proj.id == targetId) {
            proj.copy(
              objects =
                proj.objects.map { obj -> if (obj.id == id) obj.copy(price = cleanPrice) else obj },
              updatedAtMillis = now,
            )
          } else {
            proj
          }
        }
      current.copy(objects = updatedObjects, projects = updatedProjects)
    }
  }

  fun moveObject(id: String, newXIn: Int, newYIn: Int) {
    mutateAndPersist(recordUndo = false) { current ->
      val updated =
        current.objects.map { obj ->
          if (obj.id == id) {
            GeometryEngine.clampObjectToRoom(obj.copy(xIn = newXIn, yIn = newYIn), current.room)
          } else {
            obj
          }
        }
      current.copy(objects = updated, hasInteracted = true)
    }
  }

  fun nudgeSelected(dxIn: Int, dyIn: Int) {
    val selectedId = _state.value.selectedObjectId ?: return
    updateObject(selectedId) { obj -> obj.copy(xIn = obj.xIn + dxIn, yIn = obj.yIn + dyIn) }
  }

  fun rotateObject90(id: String) {
    updateObject(id) { obj -> obj.copy(rotation = (obj.rotation + 90) % 360) }
  }

  fun duplicateObject(id: String) {
    mutateAndPersist(recordUndo = true) { current ->
      val source = current.objects.find { it.id == id } ?: return@mutateAndPersist current
      val copy =
        GeometryEngine.clampObjectToRoom(
          source.copy(
            id = UUID.randomUUID().toString(),
            name = "${source.name} Copy",
            xIn = source.xIn + 6,
            yIn = source.yIn + 6,
          ),
          current.room,
        )
      current.copy(
        objects = current.objects + copy,
        selectedObjectId = copy.id,
        statusMessage = "Duplicated ${source.name}",
      )
    }
  }

  fun deleteObject(id: String) {
    mutateAndPersist(recordUndo = true) { current ->
      val remaining = current.objects.filterNot { it.id == id }
      val nextSelected =
        if (current.selectedObjectId == id) remaining.lastOrNull()?.id else current.selectedObjectId
      current.copy(
        objects = remaining,
        selectedObjectId = nextSelected,
        spaceSelectedIds = current.spaceSelectedIds - id,
        statusMessage = "Deleted object",
      )
    }
  }

  fun clearRoomObjects() {
    mutateAndPersist(recordUndo = true) { current ->
      current.copy(
        objects = emptyList(),
        selectedObjectId = null,
        spaceSelectedIds = emptySet(),
        statusMessage = "Cleared all objects",
      )
    }
  }

  fun resetToStarterRoom() {
    mutateAndPersist(recordUndo = true) { current ->
      val activeProj = current.activeProject
      val cat = activeProj?.category ?: ProjectCategory.SHOP
      val defaultRoom = cat.defaultRoom
      val defaultShutter = cat.defaultShutter
      val starter = starterItemsForCategory(cat, defaultRoom)
      current.copy(
        room = defaultRoom,
        shutter = defaultShutter,
        objects = starter,
        selectedObjectId = null,
        spaceSelectedIds = emptySet(),
        statusMessage = "Reset layout to starter template",
      )
    }
  }

  // --- CAD & Priced 2D Layout Exports ---

  private fun resolveProjectForExport(projectId: String?): LayoutProject {
    val current = syncActiveProjectInList(_state.value)
    return current.projects.find { it.id == projectId }
      ?: current.activeProject
      ?: LayoutProject(
        id = current.activeProjectId,
        name = "EasyDesign Layout",
        room = current.room,
        shutter = current.shutter,
        objects = current.objects,
      )
  }

  private fun projectSlug(proj: LayoutProject): String =
    proj.name
      .lowercase()
      .replace(Regex("[^a-z0-9]+"), "_")
      .trim('_')
      .ifBlank { "easydesign_plan" }

  fun exportProjectToCad(
    projectId: String?,
    format: CadFormat,
    scaleUnit: CadScaleUnit,
  ): Pair<String, String> {
    val proj = resolveProjectForExport(projectId)
    val filename = "${projectSlug(proj)}.${format.extension}"
    val content = CadExporter.export(proj, format, scaleUnit)
    return filename to content
  }

  fun exportPricedLayoutPng(
    projectId: String? = null,
    includeSpaces: Boolean = true,
    includePriceShortlist: Boolean = true,
  ): Pair<String, ByteArray> {
    val current = syncActiveProjectInList(_state.value)
    val proj = resolveProjectForExport(projectId)
    val suffix = if (includePriceShortlist) "priced_2d" else "layout_spaces"
    val filename = "${projectSlug(proj)}_$suffix.png"
    val bytes =
      PricedLayoutExporter.renderLayoutPng(
        project = proj,
        currencySymbol = current.activeCurrencySymbol,
        unit = current.measurementUnit,
        includeSpaces = includeSpaces,
        includePriceShortlist = includePriceShortlist,
      )
    return filename to bytes
  }

  fun exportPricedLayoutPdf(
    projectId: String? = null,
    includeSpaces: Boolean = true,
    includePriceShortlist: Boolean = true,
  ): Pair<String, ByteArray> {
    val current = syncActiveProjectInList(_state.value)
    val proj = resolveProjectForExport(projectId)
    val suffix = if (includePriceShortlist) "priced_2d" else "layout_spaces"
    val filename = "${projectSlug(proj)}_$suffix.pdf"
    val bytes =
      PricedLayoutExporter.renderLayoutPdf(
        project = proj,
        currencySymbol = current.activeCurrencySymbol,
        unit = current.measurementUnit,
        includeSpaces = includeSpaces,
        includePriceShortlist = includePriceShortlist,
      )
    return filename to bytes
  }

  // --- Encrypted / Plain Backup & Restore (Multiple Ways) ---

  fun setEncryptionEnabled(enabled: Boolean) {
    _encryptionEnabled.value = enabled
    storage.saveEncryptionDefault(enabled)
  }

  fun setAutoBackupEnabled(enabled: Boolean) {
    val updated = _autoBackupConfig.value.copy(enabled = enabled)
    _autoBackupConfig.value = updated
    storage.saveAutoBackupConfig(updated)
    if (enabled && _state.value.projects.isNotEmpty()) {
      runAutoBackupNow(silent = true)
    }
    showMessage(if (enabled) "Auto-backup enabled" else "Auto-backup paused")
  }

  fun setAutoBackupInterval(minutes: Int) {
    val updated = _autoBackupConfig.value.copy(intervalMinutes = minutes)
    _autoBackupConfig.value = updated
    storage.saveAutoBackupConfig(updated)
  }

  fun setAutoBackupKeepMax(count: Int) {
    val safeCount = count.coerceIn(3, 50)
    val updated = _autoBackupConfig.value.copy(keepMaxCount = safeCount)
    _autoBackupConfig.value = updated
    storage.saveAutoBackupConfig(updated)
    viewModelScope.launch(Dispatchers.IO) {
      storage.pruneAutoSnapshots(safeCount)
      _snapshots.value = storage.listSnapshots()
    }
  }

  fun setAutoBackupFolder(uriString: String, label: String) {
    val cleanLabel = label.ifBlank { "Selected Folder" }
    val updated = _autoBackupConfig.value.copy(folderUri = uriString, folderLabel = cleanLabel)
    _autoBackupConfig.value = updated
    storage.saveAutoBackupConfig(updated)
    if (updated.enabled && _state.value.projects.isNotEmpty()) {
      runAutoBackupNow(silent = false)
    } else {
      showMessage("Auto-backup folder set to $cleanLabel")
    }
  }

  fun clearAutoBackupFolder() {
    val updated = _autoBackupConfig.value.copy(folderUri = "", folderLabel = "")
    _autoBackupConfig.value = updated
    storage.saveAutoBackupConfig(updated)
    showMessage("Auto-backup switched to Local Vault")
  }

  fun runAutoBackupNow(silent: Boolean = false) {
    val snapshotState = syncActiveProjectInList(_state.value)
    if (snapshotState.projects.isEmpty()) {
      if (!silent) showMessage("Create a project first to run auto-backup")
      return
    }
    val cfg = _autoBackupConfig.value
    viewModelScope.launch(Dispatchers.IO) {
      persistAutoBackup(snapshotState, cfg).fold(
        onSuccess = { folderErr ->
          if (!silent) {
            when {
              folderErr != null -> showMessage("Saved locally · folder error: $folderErr")
              cfg.folderUri.isNotBlank() ->
                showMessage("Auto-backup saved to ${cfg.folderLabel.ifBlank { "folder" }}")
              else -> showMessage("Auto-backup saved locally")
            }
          }
        },
        onFailure = { err ->
          if (!silent) showMessage("Auto-backup failed: ${err.message}")
        },
      )
    }
  }

  private fun maybeScheduleAutoBackup(latestState: EasyDesignState) {
    val cfg = _autoBackupConfig.value
    if (!cfg.enabled || latestState.projects.isEmpty()) return
    val now = System.currentTimeMillis()
    val minIntervalMs = cfg.intervalMinutes.coerceAtLeast(0) * 60_000L
    if (minIntervalMs > 0L && (now - cfg.lastBackupMillis) < minIntervalMs) {
      return
    }
    autoBackupJob?.cancel()
    autoBackupJob =
      viewModelScope.launch(Dispatchers.IO) {
        // Debounce rapid edits (e.g., typing dimensions or nudging objects)
        delay(2_500L)
        val curCfg = _autoBackupConfig.value
        if (!curCfg.enabled) return@launch
        val freshState = syncActiveProjectInList(_state.value)
        if (freshState.projects.isEmpty()) return@launch
        persistAutoBackup(freshState, curCfg)
      }
  }

  private fun persistAutoBackup(
    snapshotState: EasyDesignState,
    cfg: AutoBackupConfig,
  ): Result<String?> {
    return runCatching {
      val plainJson = storage.serializeToJson(snapshotState, includeUiPrefs = false)
      val packed =
        BackupCrypto.packBackup(
          plainPayloadJson = plainJson,
          encrypt = false,
          passphrase = "",
          projectCount = snapshotState.projects.size,
        )
      val label = "Auto-Backup (${snapshotState.projects.size} projects)"
      storage.saveSnapshot(label = label, packedBackupText = packed, isAuto = true)
      storage.pruneAutoSnapshots(cfg.keepMaxCount)
      val folderErr =
        if (cfg.folderUri.isNotBlank()) {
          storage
            .writeAutoBackupToFolder(
              folderUriString = cfg.folderUri,
              packedBackupText = packed,
              keepMaxCount = cfg.keepMaxCount,
            )
            .exceptionOrNull()
            ?.message
        } else {
          null
        }
      val nextCfg = _autoBackupConfig.value.copy(lastBackupMillis = System.currentTimeMillis())
      _autoBackupConfig.value = nextCfg
      storage.saveAutoBackupConfig(nextCfg)
      _snapshots.value = storage.listSnapshots()
      folderErr
    }
  }

  fun buildBackupPayload(
    encrypt: Boolean,
    passphrase: String,
  ): Result<String> {
    return runCatching {
      val current = syncActiveProjectInList(_state.value)
      val plainJson = storage.serializeToJson(current, includeUiPrefs = false)
      BackupCrypto.packBackup(
        plainPayloadJson = plainJson,
        encrypt = encrypt,
        passphrase = passphrase,
        projectCount = current.projects.size,
      )
    }
  }

  fun buildBackupPayloadAsync(
    encrypt: Boolean,
    passphrase: String,
    onResult: (Result<String>) -> Unit,
  ) {
    val snapshot = syncActiveProjectInList(_state.value)
    viewModelScope.launch(Dispatchers.Default) {
      val res =
        runCatching {
          val plainJson = storage.serializeToJson(snapshot, includeUiPrefs = false)
          BackupCrypto.packBackup(
            plainPayloadJson = plainJson,
            encrypt = encrypt,
            passphrase = passphrase,
            projectCount = snapshot.projects.size,
          )
        }
      withContext(Dispatchers.Main) { onResult(res) }
    }
  }

  fun saveBackupSnapshot(
    label: String,
    encrypt: Boolean,
    passphrase: String,
  ): Result<BackupSnapshotMeta> {
    return buildBackupPayload(encrypt, passphrase).map { packed ->
      val cleanLabel =
        label.trim().ifBlank {
          val modeTag = if (encrypt) "Encrypted" else "Plain"
          "Workspace ($modeTag)"
        }
      val meta = storage.saveSnapshot(cleanLabel, packed)
      _snapshots.value = storage.listSnapshots()
      showMessage("Saved backup snapshot: $cleanLabel")
      meta
    }
  }

  fun saveBackupSnapshotAsync(
    label: String,
    encrypt: Boolean,
    passphrase: String,
    onResult: (Result<BackupSnapshotMeta>) -> Unit,
  ) {
    buildBackupPayloadAsync(encrypt, passphrase) { payloadRes ->
      payloadRes.fold(
        onSuccess = { packed ->
          viewModelScope.launch(Dispatchers.IO) {
            val saveRes =
              runCatching {
                val cleanLabel =
                  label.trim().ifBlank {
                    val modeTag = if (encrypt) "Encrypted" else "Plain"
                    "Workspace ($modeTag)"
                  }
                val meta = storage.saveSnapshot(cleanLabel, packed)
                _snapshots.value = storage.listSnapshots()
                meta
              }
            withContext(Dispatchers.Main) {
              saveRes.onSuccess { showMessage("Saved backup snapshot: ${it.label}") }
              onResult(saveRes)
            }
          }
        },
        onFailure = { onResult(Result.failure(it)) },
      )
    }
  }

  fun inspectBackup(rawText: String): Result<BackupInspection> {
    return runCatching { BackupCrypto.inspectBackup(rawText) }
  }

  fun inspectSnapshot(snapshotId: String): Result<BackupInspection> {
    val content =
      storage.readSnapshotContent(snapshotId)
        ?: return Result.failure(IllegalStateException("Snapshot file missing"))
    return inspectBackup(content)
  }

  private fun savePreRestoreSafetySnapshotIfNeeded(current: EasyDesignState) {
    if (current.projects.isEmpty()) return
    runCatching {
      val synced = syncActiveProjectInList(current)
      val plainJson = storage.serializeToJson(synced, includeUiPrefs = false)
      val packed =
        BackupCrypto.packBackup(
          plainPayloadJson = plainJson,
          encrypt = false,
          passphrase = "",
          projectCount = synced.projects.size,
        )
      storage.saveSnapshot(
        label = "Before Restore (Safety)",
        packedBackupText = packed,
        isAuto = true,
      )
      storage.pruneAutoSnapshots(_autoBackupConfig.value.keepMaxCount.coerceAtLeast(3))
    }
  }

  private fun applyRestoredState(parsed: EasyDesignState): String {
    savePreRestoreSafetySnapshotIfNeeded(_state.value)
    undoStack.clear()
    redoStack.clear()
    mutateAndPersist(syncProjectTimestamp = false) { current ->
      parsed.copy(
        currentScreen = current.currentScreen,
        viewMode = current.viewMode,
        themeMode = current.themeMode,
        isDarkTheme = current.isDarkTheme,
        hasInteracted = true,
        statusMessage = "Restored ${parsed.projects.size} projects",
      )
    }
    _snapshots.value = storage.listSnapshots()
    return "Restored ${parsed.projects.size} projects (${parsed.objects.size} items in active project)"
  }

  fun restoreFromBackupText(
    rawText: String,
    passphrase: String,
  ): Result<String> {
    return runCatching {
      val decryptedJson = BackupCrypto.unpackBackup(rawText, passphrase)
      val parsed = storage.parseJson(decryptedJson)
      applyRestoredState(parsed)
    }
  }

  fun restoreFromBackupTextAsync(
    rawText: String,
    passphrase: String,
    onResult: (Result<String>) -> Unit,
  ) {
    viewModelScope.launch(Dispatchers.Default) {
      val parsedRes =
        runCatching {
          val decryptedJson = BackupCrypto.unpackBackup(rawText, passphrase)
          storage.parseJson(decryptedJson)
        }
      withContext(Dispatchers.Main) {
        val finalRes = parsedRes.map { applyRestoredState(it) }
        onResult(finalRes)
      }
    }
  }

  fun restoreSnapshot(
    snapshotId: String,
    passphrase: String,
  ): Result<String> {
    val content =
      storage.readSnapshotContent(snapshotId)
        ?: return Result.failure(IllegalStateException("Snapshot file missing"))
    return restoreFromBackupText(content, passphrase)
  }

  fun restoreSnapshotAsync(
    snapshotId: String,
    passphrase: String,
    onResult: (Result<String>) -> Unit,
  ) {
    val content = storage.readSnapshotContent(snapshotId)
    if (content == null) {
      onResult(Result.failure(IllegalStateException("Snapshot file missing")))
      return
    }
    restoreFromBackupTextAsync(content, passphrase, onResult)
  }

  fun deleteSnapshot(snapshotId: String) {
    storage.deleteSnapshot(snapshotId)
    _snapshots.value = storage.listSnapshots()
    showMessage("Deleted snapshot")
  }

  fun exportJsonString(): String {
    return storage.serializeToJson(syncActiveProjectInList(_state.value), includeUiPrefs = false)
  }

  fun importJsonString(rawJson: String): Boolean {
    return restoreFromBackupText(rawJson, passphrase = "").fold(
      onSuccess = { true },
      onFailure = {
        showMessage(it.message ?: "Invalid backup JSON file")
        false
      },
    )
  }

  // --- AI Feature (Offline-First + Multi-Profile Gemini / Claude / OpenRouter / Custom) ---

  fun saveAiProfile(profile: AiProfile, setActive: Boolean = true) {
    if (profile.providerType == com.example.model.AiProviderType.NONE) {
      switchToOfflineMode()
      return
    }
    val existing = _aiProfiles.value.firstOrNull { it.id == profile.id }
    val resolvedKey = profile.customApiKey.trim().ifEmpty { existing?.customApiKey.orEmpty() }
    val normalized =
      profile.copy(
        displayName = profile.displayName.trim(),
        baseUrl = profile.baseUrl.trim().ifBlank { profile.providerType.defaultBaseUrl },
        modelId = profile.modelId.trim().ifBlank { profile.providerType.defaultModel },
        customApiKey = resolvedKey,
      )
    val nextList =
      if (existing != null) {
        _aiProfiles.value.map { if (it.id == normalized.id) normalized else it }
      } else {
        _aiProfiles.value + normalized
      }
    val nextActiveId =
      if (setActive || _activeAiProfileId.value == normalized.id) normalized.id else _activeAiProfileId.value
    _aiProfiles.value = nextList
    _activeAiProfileId.value = nextActiveId
    val activeProfile = nextList.firstOrNull { it.id == nextActiveId }
    _aiConfig.value = activeProfile?.toAiConfig() ?: AiConfig()
    storage.saveAiProfiles(nextList, nextActiveId)
    _shouldShowAiSuggestion.value = false
    _aiTestStatus.value = "OK: Saved ${normalized.effectiveLabel()}"
    mutateAndPersist(syncProjectTimestamp = false) { it.copy(showFloatingAiButton = true) }
  }

  fun switchAiProfile(profileId: String) {
    val target = _aiProfiles.value.firstOrNull { it.id == profileId } ?: return
    _activeAiProfileId.value = target.id
    _aiConfig.value = target.toAiConfig()
    storage.saveAiProfiles(_aiProfiles.value, target.id)
    _shouldShowAiSuggestion.value = false
    _aiTestStatus.value = "OK: Switched to ${target.effectiveLabel()}"
    mutateAndPersist(syncProjectTimestamp = false) { it.copy(showFloatingAiButton = true) }
  }

  fun switchToOfflineMode() {
    _activeAiProfileId.value = null
    _aiConfig.value = AiConfig()
    storage.saveAiProfiles(_aiProfiles.value, null)
    _aiTestStatus.value = "OK: Offline Mode active · Saved AIs kept safely on device"
  }

  fun deleteAiProfile(profileId: String) {
    val target = _aiProfiles.value.firstOrNull { it.id == profileId } ?: return
    val nextList = _aiProfiles.value.filterNot { it.id == profileId }
    val nextActiveId =
      if (_activeAiProfileId.value == profileId) nextList.firstOrNull()?.id else _activeAiProfileId.value
    _aiProfiles.value = nextList
    _activeAiProfileId.value = nextActiveId
    _aiConfig.value = nextList.firstOrNull { it.id == nextActiveId }?.toAiConfig() ?: AiConfig()
    storage.saveAiProfiles(nextList, nextActiveId)
    _aiTestStatus.value = "OK: Removed ${target.effectiveLabel()}"
  }

  fun testAiProfile(profile: AiProfile) {
    val existing = _aiProfiles.value.firstOrNull { it.id == profile.id }
    val resolvedKey = profile.customApiKey.trim().ifEmpty { existing?.customApiKey.orEmpty() }
    val toTest =
      profile.copy(
        baseUrl = profile.baseUrl.trim().ifBlank { profile.providerType.defaultBaseUrl },
        modelId = profile.modelId.trim().ifBlank { profile.providerType.defaultModel },
        customApiKey = resolvedKey,
      )
    val cfg = toTest.toAiConfig()
    if (!cfg.isProviderSelected()) {
      _aiTestStatus.value = "Error: Add an AI provider (Gemini, Claude, or OpenRouter) first."
      return
    }
    _isAiLoading.value = true
    _aiTestStatus.value = "Testing ${toTest.effectiveLabel()}..."
    viewModelScope.launch {
      val res = AiClient.testConnection(cfg)
      _isAiLoading.value = false
      val isOk = res.isSuccess
      val note = res.fold(onSuccess = { it }, onFailure = { it.message ?: "Connection failed" })
      _aiTestStatus.value = if (isOk) "OK: $note" else "Error: $note"
      val updatedList =
        _aiProfiles.value.map { p ->
          if (p.id == toTest.id) p.copy(lastTestOk = isOk, lastTestNote = note.take(90)) else p
        }
      if (updatedList != _aiProfiles.value) {
        _aiProfiles.value = updatedList
        storage.saveAiProfiles(updatedList, _activeAiProfileId.value)
      }
    }
  }

  fun updateAiConfig(config: AiConfig) {
    if (!config.isProviderSelected()) {
      removeAiProvider()
      return
    }
    val existingMatch =
      _aiProfiles.value.firstOrNull {
        it.id == _activeAiProfileId.value && it.providerType == config.providerType
      }
        ?: _aiProfiles.value.firstOrNull {
          it.providerType == config.providerType && it.modelId == config.modelId
        }
    val profile =
      if (existingMatch != null) {
        existingMatch.copy(
          baseUrl = config.baseUrl,
          modelId = config.modelId,
          customApiKey = config.customApiKey,
        )
      } else {
        AiProfile.fromAiConfig(config)
      }
    saveAiProfile(profile, setActive = true)
  }

  fun removeAiProvider() {
    storage.clearAiConfig()
    _aiProfiles.value = emptyList()
    _activeAiProfileId.value = null
    _aiConfig.value = AiConfig()
    _aiTestStatus.value = "OK: Switched to Offline Mode · Local API keys cleared"
  }

  fun testAiConnection() {
    val active = _aiProfiles.value.firstOrNull { it.id == _activeAiProfileId.value }
    if (active != null) {
      testAiProfile(active)
      return
    }
    val cfg = _aiConfig.value
    if (!cfg.isProviderSelected()) {
      _aiTestStatus.value = "Error: Add an AI provider (Gemini, Claude, or OpenRouter) first."
      return
    }
    testAiProfile(AiProfile.fromAiConfig(cfg))
  }

  fun refreshOpenRouterFreeModels() {
    _isAiLoading.value = true
    _aiTestStatus.value = "Syncing live free models from OpenRouter..."
    viewModelScope.launch {
      val res = AiClient.fetchOpenRouterFreeModels()
      _isAiLoading.value = false
      res.fold(
        onSuccess = { models ->
          _openRouterFreeModels.value = models
          _aiTestStatus.value = "OK: Synced ${models.size} live free models from OpenRouter"
        },
        onFailure = { err ->
          _aiTestStatus.value = "Error: ${err.message}"
        },
      )
    }
  }

  fun clearAiChat() {
    _aiMessages.value = emptyList()
  }

  fun sendAiPrompt(prompt: String, targetProjectId: String? = null) {
    val clean = prompt.trim()
    if (clean.isEmpty() || _isAiLoading.value) return
    val currentCfg = _aiConfig.value
    if (!currentCfg.isProviderSelected()) {
      _aiMessages.value =
        _aiMessages.value +
          AiChatMessage(
            isUser = false,
            text = "EasyDesign is running in Offline Mode. Tap \"Add AI Provider\" to connect Gemini, Claude, OpenRouter, or your own key.",
            isError = true,
          )
      return
    }

    val activeProfile = _aiProfiles.value.firstOrNull { it.id == _activeAiProfileId.value }
    val activeLabel = activeProfile?.effectiveLabel() ?: currentCfg.providerType.shortLabel

    val current = syncActiveProjectInList(_state.value)
    val proj =
      current.projects.find { it.id == targetProjectId }
        ?: current.activeProject
        ?: LayoutProject(
          id = "draft_new_space",
          name = "New Space",
          category = ProjectCategory.ROOM,
          room = current.room,
          shutter = current.shutter,
          objects = emptyList(),
        )

    val priorHistory = _aiMessages.value
    val userMsg = AiChatMessage(isUser = true, text = clean)
    _aiMessages.value = priorHistory + userMsg
    _isAiLoading.value = true
    _aiLiveElapsedSec.value = 0
    _aiLiveStatus.value = "Starting $activeLabel..."
    aiTimerJob?.cancel()
    aiTimerJob =
      viewModelScope.launch {
        while (_isAiLoading.value) {
          delay(1_000L)
          if (_isAiLoading.value) _aiLiveElapsedSec.value += 1
        }
      }

    viewModelScope.launch {
      val res =
        AiClient.generateLayoutAdvice(
          config = currentCfg,
          userPrompt = clean,
          project = proj,
          unit = current.measurementUnit,
          onProgress = { stage -> _aiLiveStatus.value = stage },
          history = priorHistory,
        )
      _isAiLoading.value = false
      aiTimerJob?.cancel()
      _aiLiveStatus.value =
        res.fold(
          onSuccess = {
            if (it.suggestedObjects.isNullOrEmpty()) "Done"
            else "Done · ${it.suggestedObjects.size} items"
          },
          onFailure = { "Error · Tap to view" },
        )
      val replyMsg =
        res.fold(
          onSuccess = { layoutResp ->
            AiChatMessage(
              isUser = false,
              text = layoutResp.explanation,
              suggestedObjects = layoutResp.suggestedObjects,
              suggestedRoom = layoutResp.suggestedRoom,
              suggestedTitle = layoutResp.suggestedTitle,
              providerLabel = activeLabel,
              applyMode = layoutResp.applyMode,
              layoutHealthNote = layoutResp.layoutHealthNote,
            )
          },
          onFailure = { err ->
            AiChatMessage(
              isUser = false,
              text = err.message ?: "Could not reach AI provider.",
              isError = true,
              providerLabel = activeLabel,
            )
          },
        )
      _aiMessages.value = _aiMessages.value + replyMsg
    }
  }

  fun applyAiLayoutToActiveProject(
    suggestedObjects: List<LayoutObject>,
    suggestedRoom: RoomConfig?,
    applyMode: AiApplyMode = AiApplyMode.REPLACE,
  ) {
    val active = _state.value.activeProject
    if (active == null) {
      createProjectFromAi(
        title = null,
        category = ProjectCategory.ROOM,
        suggestedObjects = suggestedObjects,
        suggestedRoom = suggestedRoom,
      )
      return
    }
    mutateAndPersist(recordUndo = true) { current ->
      val nextRoom = suggestedRoom ?: current.room
      val nextShutter = GeometryEngine.clampShutterToRoom(current.shutter, nextRoom)
      val clampedObjs = suggestedObjects.map { GeometryEngine.clampObjectToRoom(it, nextRoom) }
      val finalObjs =
        if (applyMode == AiApplyMode.ADD) {
          val existingIds = current.objects.map { it.id }.toSet()
          val existingKeys = current.objects.map { "${it.name.lowercase()}_${it.xIn}_${it.yIn}" }.toSet()
          val additions =
            clampedObjs.filter {
              it.id !in existingIds && "${it.name.lowercase()}_${it.xIn}_${it.yIn}" !in existingKeys
            }
          current.objects.map { GeometryEngine.clampObjectToRoom(it, nextRoom) } + additions
        } else {
          clampedObjs
        }
      current.copy(
        currentScreen = AppScreen.EDITOR,
        room = nextRoom,
        shutter = nextShutter,
        objects = finalObjs,
        selectedObjectId = null,
        spaceSelectedIds = emptySet(),
        hasInteracted = true,
        statusMessage =
          if (applyMode == AiApplyMode.ADD) "Updated room with AI additions (${finalObjs.size} total)"
          else "Applied AI layout (${finalObjs.size} items)",
      )
    }
  }

  fun createProjectFromAi(
    title: String?,
    category: ProjectCategory,
    suggestedObjects: List<LayoutObject>,
    suggestedRoom: RoomConfig?,
  ) {
    val room = suggestedRoom ?: category.defaultRoom
    val shutter = GeometryEngine.clampShutterToRoom(category.defaultShutter, room)
    val clampedObjs = suggestedObjects.map { GeometryEngine.clampObjectToRoom(it, room) }
    val newProj =
      LayoutProject(
        id = "proj_ai_${UUID.randomUUID().toString().take(6)}",
        name = title?.takeIf { it.isNotBlank() } ?: "AI ${category.label} Plan",
        category = category,
        room = room,
        shutter = shutter,
        objects = clampedObjs,
        updatedAtMillis = System.currentTimeMillis(),
      )
    undoStack.clear()
    redoStack.clear()
    mutateAndPersist(syncProjectTimestamp = false) { current ->
      val syncedList = syncActiveProjectInList(current).projects
      current.copy(
        currentScreen = AppScreen.EDITOR,
        projects = listOf(newProj) + syncedList,
        activeProjectId = newProj.id,
        room = newProj.room,
        shutter = newProj.shutter,
        objects = newProj.objects,
        selectedObjectId = null,
        isSpaceViewActive = false,
        isOverallSpaceActive = false,
        statusMessage = "Created AI project: ${newProj.name}",
      )
    }
  }

  // --- In-App Auto-Update (GitHub Releases APK Download & Self-Install) ---

  fun setAutoCheckUpdates(enabled: Boolean) {
    val updated = _updateConfig.value.copy(autoCheckEnabled = enabled)
    _updateConfig.value = updated
    storage.saveUpdateConfig(updated)
  }

  fun setUpdateRepoSlug(rawSlug: String) {
    val builtIn = AppUpdater.normalizeRepoSlug(BuildConfig.DEFAULT_UPDATE_REPO)
    if (rawSlug.trim().isEmpty()) {
      resetUpdateRepoToDefault()
      return
    }
    val normalized = AppUpdater.normalizeRepoSlug(rawSlug)
    if (normalized.isEmpty()) {
      showMessage("Use format owner/repo (e.g. username/EasyDesign)")
      return
    }
    val isBuiltIn = builtIn.isNotEmpty() && normalized.equals(builtIn, ignoreCase = true)
    val updated = _updateConfig.value.copy(repoSlug = normalized, isBuiltInSource = isBuiltIn)
    _updateConfig.value = updated
    storage.saveUpdateConfig(updated)
    showMessage(
      if (isBuiltIn) "Using built-in main source: $normalized"
      else "Update repository saved: $normalized"
    )
  }

  fun resetUpdateRepoToDefault() {
    val builtIn = AppUpdater.normalizeRepoSlug(BuildConfig.DEFAULT_UPDATE_REPO)
    val updated = _updateConfig.value.copy(repoSlug = builtIn, isBuiltInSource = builtIn.isNotEmpty())
    _updateConfig.value = updated
    storage.saveUpdateConfig(updated)
    if (builtIn.isNotEmpty()) {
      showMessage("Reset to built-in main source: $builtIn")
    } else {
      showMessage("Update repository cleared")
    }
  }

  fun checkForAppUpdate(silent: Boolean = false) {
    val repo = AppUpdater.normalizeRepoSlug(_updateConfig.value.repoSlug)
    if (repo.isEmpty()) {
      if (!silent) {
        _updateState.value =
          UpdateState.Error("Set your GitHub repository (owner/repo) under About -> App Updates first.")
      }
      return
    }
    checkUpdateJob?.cancel()
    if (!silent) {
      _updateState.value = UpdateState.Checking
    }
    checkUpdateJob =
      viewModelScope.launch {
        val result =
          AppUpdater.checkLatestRelease(
            repoSlug = repo,
            currentVersion = BuildConfig.VERSION_NAME,
            currentVersionCode = BuildConfig.VERSION_CODE,
            preferReleaseApk = !BuildConfig.DEBUG,
          )
        result.fold(
          onSuccess = { release ->
            if (release != null) {
              _updateState.value = UpdateState.UpdateAvailable(release)
            } else if (!silent) {
              _updateState.value = UpdateState.UpToDate(BuildConfig.VERSION_NAME)
            }
          },
          onFailure = { err ->
            if (!silent) {
              _updateState.value = UpdateState.Error(err.message ?: "Update check failed")
            }
          },
        )
      }
  }

  fun downloadAndInstallUpdate(release: AppReleaseInfo) {
    if (_updateState.value is UpdateState.Downloading) return
    _updateState.value = UpdateState.Downloading(release, 0L, release.apkSizeBytes)
    viewModelScope.launch {
      val ctx = getApplication<Application>().applicationContext
      val res =
        AppUpdater.downloadApk(
          context = ctx,
          release = release,
          onProgress = { downloaded, total ->
            _updateState.value = UpdateState.Downloading(release, downloaded, total)
          },
        )
      res.fold(
        onSuccess = { apkFile ->
          if (AppUpdater.canInstallPackages(ctx)) {
            _updateState.value = UpdateState.ReadyToInstall(release, apkFile.absolutePath)
            AppUpdater.launchApkInstaller(ctx, apkFile).onFailure { err ->
              _updateState.value =
                UpdateState.Error("Installer failed to open: ${err.message}")
            }
          } else {
            _updateState.value = UpdateState.NeedsInstallPermission(release, apkFile.absolutePath)
          }
        },
        onFailure = { err ->
          _updateState.value = UpdateState.Error(err.message ?: "APK download failed")
        },
      )
    }
  }

  fun retryInstallApk(release: AppReleaseInfo, apkPath: String) {
    val ctx = getApplication<Application>().applicationContext
    val apkFile = File(apkPath)
    if (!apkFile.exists()) {
      downloadAndInstallUpdate(release)
      return
    }
    if (!AppUpdater.canInstallPackages(ctx)) {
      AppUpdater.openInstallPermissionSettings(ctx)
      _updateState.value = UpdateState.NeedsInstallPermission(release, apkPath)
      return
    }
    _updateState.value = UpdateState.ReadyToInstall(release, apkPath)
    AppUpdater.launchApkInstaller(ctx, apkFile).onFailure { err ->
      _updateState.value = UpdateState.Error("Installer failed to open: ${err.message}")
    }
  }

  fun onAppResumedForPendingUpdate() {
    val pending = _updateState.value as? UpdateState.NeedsInstallPermission ?: return
    val ctx = getApplication<Application>().applicationContext
    val apkFile = File(pending.apkPath)
    if (apkFile.exists() && AppUpdater.canInstallPackages(ctx)) {
      _updateState.value = UpdateState.ReadyToInstall(pending.release, pending.apkPath)
      AppUpdater.launchApkInstaller(ctx, apkFile).onFailure { err ->
        _updateState.value = UpdateState.Error("Installer failed to open: ${err.message}")
      }
    }
  }

  fun dismissUpdateState() {
    if (_updateState.value is UpdateState.Checking) {
      checkUpdateJob?.cancel()
    }
    if (_updateState.value !is UpdateState.Downloading) {
      _updateState.value = UpdateState.Idle
    }
  }
}
