package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import com.example.BuildConfig
import com.example.domain.GeometryEngine
import com.example.model.AiConfig
import com.example.model.AiProfile
import com.example.model.AiProviderType
import com.example.model.AppScreen
import com.example.model.AutoBackupConfig
import com.example.model.BackupSnapshotMeta
import com.example.model.ClearanceMode
import com.example.model.CurrencyOption
import com.example.model.DefaultData
import com.example.model.DoorSwingType
import com.example.model.EasyDesignState
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.MeasurementUnit
import com.example.model.ObjectPreset
import com.example.model.ProjectCategory
import com.example.model.RoomConfig
import com.example.model.ShutterConfig
import com.example.model.ThemeMode
import com.example.model.ViewMode
import com.example.model.WallSide
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

class LayoutStorage(private val context: Context) {

  private val prefs: SharedPreferences =
    context.getSharedPreferences("easydesign_layout_storage", Context.MODE_PRIVATE)

  private val legacyPrefs: SharedPreferences by lazy {
    context.getSharedPreferences("plancraft_layout_storage", Context.MODE_PRIVATE)
  }

  private val snapshotDir: File by lazy {
    File(context.filesDir, "backup_snapshots").apply { mkdirs() }
  }

  fun loadState(): EasyDesignState {
    val raw =
      prefs.getString(KEY_STATE_JSON, null)
        ?: legacyPrefs.getString(LEGACY_KEY_STATE_JSON, null)
        ?: return EasyDesignState()
    return runCatching { parseJson(raw) }.getOrElse { EasyDesignState() }
  }

  fun saveState(state: EasyDesignState) {
    val json = serializeToJson(state, includeUiPrefs = true)
    prefs.edit().putString(KEY_STATE_JSON, json).apply()
  }

  fun loadAiProfiles(): List<AiProfile> {
    val rawJson = prefs.getString(KEY_AI_PROFILES_JSON, null)
    if (!rawJson.isNullOrBlank()) {
      val parsed =
        runCatching {
          val arr = JSONArray(rawJson)
          buildList {
            for (i in 0 until arr.length()) {
              val o = arr.optJSONObject(i) ?: continue
              val rawProvider = o.optString("providerType", "")
              val provider = runCatching { AiProviderType.valueOf(rawProvider) }.getOrNull() ?: continue
              if (provider == AiProviderType.NONE) continue
              val testState =
                when {
                  o.isNull("lastTestOk") || !o.has("lastTestOk") -> null
                  else -> o.optBoolean("lastTestOk")
                }
              add(
                AiProfile(
                  id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                  displayName = o.optString("displayName", ""),
                  providerType = provider,
                  baseUrl = o.optString("baseUrl", provider.defaultBaseUrl).ifBlank { provider.defaultBaseUrl },
                  modelId = o.optString("modelId", provider.defaultModel).ifBlank { provider.defaultModel },
                  customApiKey = o.optString("customApiKey", ""),
                  lastTestOk = testState,
                  lastTestNote = o.optString("lastTestNote", ""),
                )
              )
            }
          }
        }.getOrDefault(emptyList())
      if (parsed.isNotEmpty()) return parsed
    }

    // Seamless migration from legacy single-provider storage
    val legacy = loadLegacySingleAiConfig()
    return if (legacy.isProviderSelected()) {
      listOf(AiProfile.fromAiConfig(legacy, id = "legacy_migrated"))
    } else {
      emptyList()
    }
  }

  fun loadActiveAiProfileId(): String? {
    if (prefs.contains(KEY_AI_ACTIVE_PROFILE_ID)) {
      return prefs.getString(KEY_AI_ACTIVE_PROFILE_ID, null)?.takeIf { it.isNotBlank() }
    }
    val legacy = loadLegacySingleAiConfig()
    return if (legacy.isProviderSelected()) "legacy_migrated" else null
  }

  fun saveAiProfiles(profiles: List<AiProfile>, activeProfileId: String?) {
    val cleanProfiles = profiles.filter { it.providerType != AiProviderType.NONE }
    val arr = JSONArray()
    for (p in cleanProfiles) {
      arr.put(
        JSONObject().apply {
          put("id", p.id)
          put("displayName", p.displayName.trim())
          put("providerType", p.providerType.name)
          put("baseUrl", p.baseUrl.trim())
          put("modelId", p.modelId.trim())
          put("customApiKey", p.customApiKey)
          if (p.lastTestOk != null) put("lastTestOk", p.lastTestOk)
          put("lastTestNote", p.lastTestNote)
        }
      )
    }
    val activeProfile = cleanProfiles.firstOrNull { it.id == activeProfileId }
    val editor =
      prefs
        .edit()
        .putString(KEY_AI_PROFILES_JSON, arr.toString())
        .putString(KEY_AI_ACTIVE_PROFILE_ID, activeProfile?.id ?: "")
    if (activeProfile != null) {
      editor
        .putBoolean(KEY_AI_USER_CHOSEN, true)
        .putString(KEY_AI_PROVIDER, activeProfile.providerType.name)
        .putString(KEY_AI_BASE_URL, activeProfile.baseUrl)
        .putString(KEY_AI_MODEL, activeProfile.modelId)
        .putString(KEY_AI_KEY, activeProfile.customApiKey)
    } else {
      editor
        .remove(KEY_AI_USER_CHOSEN)
        .remove(KEY_AI_PROVIDER)
        .remove(KEY_AI_BASE_URL)
        .remove(KEY_AI_MODEL)
        .remove(KEY_AI_KEY)
    }
    editor.apply()
  }

  private fun loadLegacySingleAiConfig(): AiConfig {
    val userChosen = prefs.getBoolean(KEY_AI_USER_CHOSEN, false)
    if (!userChosen) {
      return AiConfig()
    }
    val rawProvider = prefs.getString(KEY_AI_PROVIDER, AiProviderType.NONE.name)
    if (rawProvider.isNullOrBlank() || rawProvider == "BUILTIN_FREE") {
      return AiConfig()
    }
    val provider =
      runCatching { AiProviderType.valueOf(rawProvider) }
        .getOrDefault(AiProviderType.NONE)
    if (provider == AiProviderType.NONE) {
      return AiConfig()
    }
    val baseUrl = prefs.getString(KEY_AI_BASE_URL, provider.defaultBaseUrl) ?: provider.defaultBaseUrl
    val modelId = prefs.getString(KEY_AI_MODEL, provider.defaultModel) ?: provider.defaultModel
    val apiKey = prefs.getString(KEY_AI_KEY, "") ?: ""
    return AiConfig(
      providerType = provider,
      baseUrl = baseUrl,
      modelId = modelId,
      customApiKey = apiKey,
    )
  }

  fun loadAiConfig(): AiConfig {
    val profiles = loadAiProfiles()
    val activeId = loadActiveAiProfileId()
    val active = profiles.firstOrNull { it.id == activeId }
    if (active != null) return active.toAiConfig()
    if (prefs.contains(KEY_AI_ACTIVE_PROFILE_ID)) return AiConfig()
    return loadLegacySingleAiConfig()
  }

  fun saveAiConfig(config: AiConfig) {
    if (config.providerType == AiProviderType.NONE) {
      clearAiConfig()
      return
    }
    val profiles = loadAiProfiles().toMutableList()
    val existingIdx =
      profiles.indexOfFirst {
        it.providerType == config.providerType && it.modelId == config.modelId
      }
    val updated =
      if (existingIdx >= 0) {
        val prev = profiles[existingIdx]
        val next = prev.copy(baseUrl = config.baseUrl, modelId = config.modelId, customApiKey = config.customApiKey)
        profiles[existingIdx] = next
        next
      } else {
        val created = AiProfile.fromAiConfig(config)
        profiles.add(created)
        created
      }
    saveAiProfiles(profiles, updated.id)
  }

  fun clearAiConfig() {
    prefs
      .edit()
      .remove(KEY_AI_PROFILES_JSON)
      .remove(KEY_AI_ACTIVE_PROFILE_ID)
      .remove(KEY_AI_USER_CHOSEN)
      .remove(KEY_AI_PROVIDER)
      .remove(KEY_AI_BASE_URL)
      .remove(KEY_AI_MODEL)
      .remove(KEY_AI_KEY)
      .apply()
  }

  fun loadEncryptionDefault(): Boolean = prefs.getBoolean(KEY_BACKUP_ENCRYPT_DEFAULT, true)

  fun saveEncryptionDefault(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_BACKUP_ENCRYPT_DEFAULT, enabled).apply()
  }

  fun loadAutoBackupConfig(): AutoBackupConfig {
    return AutoBackupConfig(
      enabled = prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, false),
      intervalMinutes = prefs.getInt(KEY_AUTO_BACKUP_INTERVAL, 15),
      keepMaxCount = prefs.getInt(KEY_AUTO_BACKUP_KEEP_MAX, 10).coerceIn(3, 50),
      lastBackupMillis = prefs.getLong(KEY_AUTO_BACKUP_LAST_MS, 0L),
      folderUri = prefs.getString(KEY_AUTO_BACKUP_FOLDER_URI, "") ?: "",
      folderLabel = prefs.getString(KEY_AUTO_BACKUP_FOLDER_LABEL, "") ?: "",
    )
  }

  fun saveAutoBackupConfig(config: AutoBackupConfig) {
    prefs
      .edit()
      .putBoolean(KEY_AUTO_BACKUP_ENABLED, config.enabled)
      .putInt(KEY_AUTO_BACKUP_INTERVAL, config.intervalMinutes)
      .putInt(KEY_AUTO_BACKUP_KEEP_MAX, config.keepMaxCount.coerceIn(3, 50))
      .putLong(KEY_AUTO_BACKUP_LAST_MS, config.lastBackupMillis)
      .putString(KEY_AUTO_BACKUP_FOLDER_URI, config.folderUri)
      .putString(KEY_AUTO_BACKUP_FOLDER_LABEL, config.folderLabel)
      .apply()
  }

  fun loadUpdateConfig(): UpdateConfig {
    val builtInRepo = AppUpdater.normalizeRepoSlug(BuildConfig.DEFAULT_UPDATE_REPO)
    val savedRepo = AppUpdater.normalizeRepoSlug(prefs.getString(KEY_UPDATE_REPO_SLUG, "") ?: "")
    val effectiveRepo = savedRepo.ifEmpty { builtInRepo }
    val usingBuiltIn = savedRepo.isEmpty() && builtInRepo.isNotEmpty()
    val defaultAutoCheck = builtInRepo.isNotEmpty()
    val autoCheck =
      if (prefs.contains(KEY_UPDATE_AUTO_CHECK)) {
        prefs.getBoolean(KEY_UPDATE_AUTO_CHECK, defaultAutoCheck)
      } else {
        defaultAutoCheck
      }
    return UpdateConfig(
      autoCheckEnabled = autoCheck,
      repoSlug = effectiveRepo,
      isBuiltInSource = usingBuiltIn,
    )
  }

  fun saveUpdateConfig(config: UpdateConfig) {
    val normalized = AppUpdater.normalizeRepoSlug(config.repoSlug)
    val builtInRepo = AppUpdater.normalizeRepoSlug(BuildConfig.DEFAULT_UPDATE_REPO)
    val editor = prefs.edit().putBoolean(KEY_UPDATE_AUTO_CHECK, config.autoCheckEnabled)
    if (normalized.isEmpty() || (config.isBuiltInSource && normalized == builtInRepo)) {
      editor.remove(KEY_UPDATE_REPO_SLUG)
    } else {
      editor.putString(KEY_UPDATE_REPO_SLUG, normalized)
    }
    editor.apply()
  }

  fun hasUserSelectedCurrency(): Boolean = prefs.getBoolean(KEY_CURRENCY_USER_SELECTED, false)

  fun markUserSelectedCurrency() {
    prefs.edit().putBoolean(KEY_CURRENCY_USER_SELECTED, true).apply()
  }

  fun getAiSuggestShownCount(): Int = prefs.getInt(KEY_AI_SUGGEST_SHOWN_COUNT, 0)

  fun incrementAiSuggestShownCount(): Int {
    val next = getAiSuggestShownCount() + 1
    prefs.edit().putInt(KEY_AI_SUGGEST_SHOWN_COUNT, next).apply()
    return next
  }

  fun resetAiSuggestShownCount() {
    prefs.edit().putInt(KEY_AI_SUGGEST_SHOWN_COUNT, 0).apply()
  }

  fun listSnapshots(): List<BackupSnapshotMeta> {
    val files = snapshotDir.listFiles { f -> f.isFile && f.name.endsWith(".pcbak") } ?: return emptyList()
    return files
      .mapNotNull { file ->
        runCatching {
          val text = file.readText()
          val inspection = BackupCrypto.inspectBackup(text)
          val id = file.name.removeSuffix(".pcbak")
          val label = prefs.getString("snap_label_$id", id) ?: id
          val isAuto = id.startsWith("snap_auto_")
          BackupSnapshotMeta(
            id = id,
            label = label,
            timestampMillis = inspection.createdAtMillis,
            encrypted = inspection.isEncrypted,
            projectCount = inspection.projectCount,
            sizeBytes = file.length(),
            isAuto = isAuto,
          )
        }
          .getOrNull()
      }
      .sortedByDescending { it.timestampMillis }
  }

  fun saveSnapshot(
    label: String,
    packedBackupText: String,
    isAuto: Boolean = false,
  ): BackupSnapshotMeta {
    val prefix = if (isAuto) "snap_auto" else "snap"
    val id = "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}"
    val file = File(snapshotDir, "$id.pcbak")
    file.writeText(packedBackupText)
    prefs.edit().putString("snap_label_$id", label).apply()
    val inspection = BackupCrypto.inspectBackup(packedBackupText)
    return BackupSnapshotMeta(
      id = id,
      label = label,
      timestampMillis = inspection.createdAtMillis,
      encrypted = inspection.isEncrypted,
      projectCount = inspection.projectCount,
      sizeBytes = file.length(),
      isAuto = isAuto,
    )
  }

  fun pruneAutoSnapshots(keepMax: Int) {
    val autoSnaps = listSnapshots().filter { it.isAuto }
    if (autoSnaps.size <= keepMax) return
    autoSnaps.drop(keepMax.coerceAtLeast(1)).forEach { deleteSnapshot(it.id) }
  }

  fun writeAutoBackupToFolder(
    folderUriString: String,
    packedBackupText: String,
    keepMaxCount: Int,
  ): Result<String> {
    return runCatching {
      val treeUri = Uri.parse(folderUriString)
      val resolver = context.contentResolver
      val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
      val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
      val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
      val fileName = "$AUTO_BACKUP_FILE_PREFIX$stamp.json"
      val newFileUri =
        DocumentsContract.createDocument(resolver, parentDocUri, "application/json", fileName)
          ?: error("Could not create backup file in selected folder")
      resolver.openOutputStream(newFileUri)?.use { out ->
        out.write(packedBackupText.toByteArray(Charsets.UTF_8))
      } ?: error("Could not open selected folder for writing")
      pruneAutoBackupsInFolder(treeUri, keepMaxCount)
      fileName
    }
  }

  private fun pruneAutoBackupsInFolder(treeUri: Uri, keepMax: Int) {
    val safeKeep = keepMax.coerceAtLeast(1)
    runCatching {
      val resolver = context.contentResolver
      val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
      val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
      val projection =
        arrayOf(
          DocumentsContract.Document.COLUMN_DOCUMENT_ID,
          DocumentsContract.Document.COLUMN_DISPLAY_NAME,
          DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
      val matches = mutableListOf<Triple<String, String, Long>>()
      resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
        while (cursor.moveToNext()) {
          val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
          val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "" else ""
          val mod = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
          if (name.startsWith(AUTO_BACKUP_FILE_PREFIX)) {
            matches.add(Triple(docId, name, mod))
          }
        }
      }
      if (matches.size <= safeKeep) return
      matches
        .sortedWith(compareByDescending<Triple<String, String, Long>> { it.third }.thenByDescending { it.second })
        .drop(safeKeep)
        .forEach { (docId, _, _) ->
          val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
          DocumentsContract.deleteDocument(resolver, docUri)
        }
    }
  }

  fun readSnapshotContent(snapshotId: String): String? {
    val file = File(snapshotDir, "$snapshotId.pcbak")
    return if (file.exists()) file.readText() else null
  }

  fun deleteSnapshot(snapshotId: String) {
    File(snapshotDir, "$snapshotId.pcbak").delete()
    prefs.edit().remove("snap_label_$snapshotId").apply()
  }

  fun serializeToJson(
    state: EasyDesignState,
    includeUiPrefs: Boolean = false,
    includeAiNonSecret: Boolean = true,
  ): String {
    val root = JSONObject()
    root.put("format", "easydesign-workspace-v2")
    root.put("activeProjectId", state.activeProjectId)

    // Ensure active project reflects live room/shutter/objects
    val syncedProjects =
      if (state.projects.any { it.id == state.activeProjectId }) {
        state.projects.map { proj ->
          if (proj.id == state.activeProjectId) {
            proj.copy(room = state.room, shutter = state.shutter, objects = state.objects)
          } else {
            proj
          }
        }
      } else {
        state.projects
      }

    val projectsArr = JSONArray()
    for (proj in syncedProjects) {
      projectsArr.put(serializeProject(proj))
    }
    root.put("projects", projectsArr)

    // Also store top-level room/shutter/objects for backward-compatibility with v1 tools
    root.put("room", serializeRoom(state.room))
    root.put("shutter", serializeShutter(state.shutter))
    root.put("objects", serializeObjects(state.objects))

    val presetsArr = JSONArray()
    for (preset in state.customPresets) {
      presetsArr.put(
        JSONObject().apply {
          put("id", preset.id)
          put("name", preset.name)
          put("widthIn", preset.widthIn)
          put("depthIn", preset.depthIn)
          put("heightIn", preset.heightIn)
          put("elevationIn", preset.elevationIn)
          put("color", preset.color)
          put("category", preset.category)
          put("defaultPrice", preset.defaultPrice)
        }
      )
    }
    root.put("customPresets", presetsArr)
    root.put("currency", state.currency.name)
    root.put("customCurrencySymbol", state.customCurrencySymbol)

    if (includeAiNonSecret) {
      val ai = loadAiConfig()
      root.put(
        "aiConfig",
        JSONObject().apply {
          put("providerType", ai.providerType.name)
          put("baseUrl", ai.baseUrl)
          put("modelId", ai.modelId)
        },
      )
    }

    if (includeUiPrefs) {
      root.put("currentScreen", state.currentScreen.name)
      root.put("hasCompletedWelcome", state.hasCompletedWelcome)
      root.put("viewMode", state.viewMode.name)
      root.put("clearanceMode", state.clearanceMode.name)
      root.put("measurementUnit", state.measurementUnit.name)
      root.put("snap1Inch", state.snap1Inch)
      root.put("themeMode", state.themeMode.name)
      root.put("isDarkTheme", state.isDarkTheme)
      root.put("dismissedGuideBanner", state.dismissedGuideBanner)
      root.put("showFloatingAiButton", state.showFloatingAiButton)
      root.put("hasInteracted", state.hasInteracted)
    }

    return root.toString(2)
  }

  fun parseJson(jsonString: String): EasyDesignState {
    val root = JSONObject(jsonString)
    val format = root.optString("format", "easydesign-layout-v1")

    val customPresets = parsePresets(root.optJSONArray("customPresets"))

    val projects = mutableListOf<LayoutProject>()
    val projectsArr = root.optJSONArray("projects")
    if (projectsArr != null && projectsArr.length() > 0) {
      for (i in 0 until projectsArr.length()) {
        val pObj = projectsArr.optJSONObject(i) ?: continue
        projects.add(parseProject(pObj))
      }
    }

    val parsedProjects: List<LayoutProject>
    val activeProject: LayoutProject?

    if (format == "easydesign-workspace-v2" || format == "plancraft-workspace-v2") {
      parsedProjects = projects
      val reqActiveId = root.optString("activeProjectId", "")
      activeProject = parsedProjects.find { it.id == reqActiveId } ?: parsedProjects.firstOrNull()
    } else {
      // Legacy v1 single-room import -> wrap into a project alongside starter projects if empty
      val room = parseRoom(root.optJSONObject("room"))
      val shutter = GeometryEngine.clampShutterToRoom(parseShutter(root.optJSONObject("shutter")), room)
      val objects = parseObjects(root.optJSONArray("objects"), room)
      val importedProj =
        LayoutProject(
          id = "proj_imported_${UUID.randomUUID().toString().take(6)}",
          name = root.optString("projectName", "Imported Room Plan").ifBlank { "Imported Room Plan" },
          category = ProjectCategory.SHOP,
          room = room,
          shutter = shutter,
          objects = objects,
          updatedAtMillis = System.currentTimeMillis(),
        )
      parsedProjects = listOf(importedProj)
      activeProject = importedProj
    }

    val viewMode =
      runCatching { ViewMode.valueOf(root.optString("viewMode", "PLAN_2D")) }
        .getOrDefault(ViewMode.PLAN_2D)
    val clearanceMode =
      runCatching { ClearanceMode.valueOf(root.optString("clearanceMode", "SELECTED")) }
        .getOrDefault(ClearanceMode.SELECTED)
    val measurementUnit =
      runCatching {
        MeasurementUnit.valueOf(root.optString("measurementUnit", "FT_IN"))
      }
        .getOrDefault(MeasurementUnit.FT_IN)
    val hasCompletedWelcome = root.optBoolean("hasCompletedWelcome", false)
    val rawScreen =
      runCatching { AppScreen.valueOf(root.optString("currentScreen", AppScreen.WELCOME.name)) }
        .getOrDefault(if (hasCompletedWelcome) AppScreen.DASHBOARD else AppScreen.WELCOME)
    val currentScreen =
      if (!hasCompletedWelcome) AppScreen.WELCOME
      else if (rawScreen == AppScreen.EDITOR && activeProject == null) AppScreen.DASHBOARD
      else rawScreen
    val snap1Inch = root.optBoolean("snap1Inch", true)
    val themeMode =
      if (root.has("themeMode")) {
        runCatching { ThemeMode.valueOf(root.optString("themeMode", ThemeMode.SYSTEM.name)) }
          .getOrDefault(ThemeMode.SYSTEM)
      } else {
        ThemeMode.SYSTEM
      }
    val isDarkTheme = root.optBoolean("isDarkTheme", false)
    val dismissedGuideBanner = root.optBoolean("dismissedGuideBanner", false)
    val showFloatingAiButton = root.optBoolean("showFloatingAiButton", true)
    val hasInteracted = root.optBoolean("hasInteracted", false)
    val currency =
      runCatching { CurrencyOption.valueOf(root.optString("currency", CurrencyOption.USD.name)) }
        .getOrDefault(CurrencyOption.USD)
    val customCurrencySymbol = root.optString("customCurrencySymbol", "$").ifBlank { "$" }

    return EasyDesignState(
      currentScreen = currentScreen,
      hasCompletedWelcome = hasCompletedWelcome,
      projects = parsedProjects,
      activeProjectId = activeProject?.id ?: "",
      room = activeProject?.room ?: RoomConfig(),
      shutter = activeProject?.shutter ?: ShutterConfig(),
      objects = activeProject?.objects ?: emptyList(),
      customPresets = customPresets,
      selectedObjectId = null,
      measurementUnit = measurementUnit,
      currency = currency,
      customCurrencySymbol = customCurrencySymbol,
      viewMode = viewMode,
      clearanceMode = clearanceMode,
      snap1Inch = snap1Inch,
      themeMode = themeMode,
      isDarkTheme = isDarkTheme,
      dismissedGuideBanner = dismissedGuideBanner,
      showFloatingAiButton = showFloatingAiButton,
      hasInteracted = hasInteracted,
    )
  }

  private fun serializeProject(project: LayoutProject): JSONObject {
    return JSONObject().apply {
      put("id", project.id)
      put("name", project.name)
      put("category", project.category.name)
      put("updatedAtMillis", project.updatedAtMillis)
      put("room", serializeRoom(project.room))
      put("shutter", serializeShutter(project.shutter))
      put("objects", serializeObjects(project.objects))
    }
  }

  private fun parseProject(obj: JSONObject): LayoutProject {
    val category =
      runCatching { ProjectCategory.valueOf(obj.optString("category", "ROOM")) }
        .getOrDefault(ProjectCategory.ROOM)
    val room = parseRoom(obj.optJSONObject("room"), category.defaultRoom)
    val shutter =
      GeometryEngine.clampShutterToRoom(
        parseShutter(obj.optJSONObject("shutter"), category.defaultShutter),
        room,
      )
    val objects = parseObjects(obj.optJSONArray("objects"), room)
    return LayoutProject(
      id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
      name = obj.optString("name", "Untitled Layout").ifBlank { "Untitled Layout" },
      category = category,
      room = room,
      shutter = shutter,
      objects = objects,
      updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
    )
  }

  private fun serializeRoom(room: RoomConfig): JSONObject =
    JSONObject().apply {
      put("widthIn", room.widthIn)
      put("lengthIn", room.lengthIn)
      put("wallHeightIn", room.wallHeightIn)
    }

  private fun parseRoom(roomObj: JSONObject?, fallback: RoomConfig = RoomConfig()): RoomConfig {
    if (roomObj == null) return fallback
    return RoomConfig(
      widthIn = roomObj.optInt("widthIn", fallback.widthIn).coerceIn(24, 1200),
      lengthIn = roomObj.optInt("lengthIn", fallback.lengthIn).coerceIn(24, 1200),
      wallHeightIn = roomObj.optInt("wallHeightIn", fallback.wallHeightIn).coerceIn(48, 240),
    )
  }

  private fun serializeShutter(shutter: ShutterConfig): JSONObject =
    JSONObject().apply {
      put("wall", shutter.wall.name)
      put("offsetIn", shutter.offsetIn)
      put("widthIn", shutter.widthIn)
      put("heightIn", shutter.heightIn)
      put("swingType", shutter.swingType.name)
      put("mountSide", shutter.mountSide.name)
      put("boxType", shutter.boxType.name)
      put("boxDepthIn", shutter.boxDepthIn)
      put("boxHeightIn", shutter.boxHeightIn)
      put("openPercent", shutter.openPercent)
      put("hasSideGuides", shutter.hasSideGuides)
      put("hasThresholdStrip", shutter.hasThresholdStrip)
      put("hasWicketDoor", shutter.hasWicketDoor)
      put("color", shutter.color.name)
    }

  private fun parseShutter(
    shutterObj: JSONObject?,
    fallback: ShutterConfig = ShutterConfig(),
  ): ShutterConfig {
    if (shutterObj == null) return fallback
    return ShutterConfig(
      wall =
        runCatching { WallSide.valueOf(shutterObj.optString("wall", fallback.wall.name)) }
          .getOrDefault(fallback.wall),
      offsetIn = shutterObj.optInt("offsetIn", fallback.offsetIn),
      widthIn = shutterObj.optInt("widthIn", fallback.widthIn),
      heightIn = shutterObj.optInt("heightIn", fallback.heightIn),
      swingType =
        runCatching {
          DoorSwingType.valueOf(shutterObj.optString("swingType", fallback.swingType.name))
        }
          .getOrDefault(fallback.swingType),
      mountSide =
        runCatching {
          com.example.model.ShutterMountSide.valueOf(
            shutterObj.optString("mountSide", fallback.mountSide.name)
          )
        }
          .getOrDefault(fallback.mountSide),
      boxType =
        runCatching {
          com.example.model.ShutterBoxType.valueOf(
            shutterObj.optString("boxType", fallback.boxType.name)
          )
        }
          .getOrDefault(fallback.boxType),
      boxDepthIn = shutterObj.optInt("boxDepthIn", fallback.boxDepthIn).coerceIn(4, 24),
      boxHeightIn = shutterObj.optInt("boxHeightIn", fallback.boxHeightIn).coerceIn(6, 28),
      openPercent = shutterObj.optInt("openPercent", fallback.openPercent).coerceIn(0, 100),
      hasSideGuides = shutterObj.optBoolean("hasSideGuides", fallback.hasSideGuides),
      hasThresholdStrip = shutterObj.optBoolean("hasThresholdStrip", fallback.hasThresholdStrip),
      hasWicketDoor = shutterObj.optBoolean("hasWicketDoor", fallback.hasWicketDoor),
      color =
        runCatching {
          com.example.model.ShutterColor.valueOf(
            shutterObj.optString("color", fallback.color.name)
          )
        }
          .getOrDefault(fallback.color),
    )
  }

  private fun serializeObjects(objects: List<LayoutObject>): JSONArray {
    val objectsArr = JSONArray()
    for (obj in objects) {
      objectsArr.put(
        JSONObject().apply {
          put("id", obj.id)
          put("name", obj.name)
          put("widthIn", obj.widthIn)
          put("depthIn", obj.depthIn)
          put("heightIn", obj.heightIn)
          put("elevationIn", obj.elevationIn)
          put("xIn", obj.xIn)
          put("yIn", obj.yIn)
          put("rotation", obj.rotation)
          put("color", obj.color)
          put("category", obj.category)
          put("price", obj.price)
        }
      )
    }
    return objectsArr
  }

  private fun parseObjects(objectsArr: JSONArray?, room: RoomConfig): List<LayoutObject> {
    val objects = mutableListOf<LayoutObject>()
    if (objectsArr != null) {
      for (i in 0 until objectsArr.length()) {
        val o = objectsArr.optJSONObject(i) ?: continue
        val rawPrice = o.optDouble("price", 0.0)
        val item =
          LayoutObject(
            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = o.optString("name", "Object").ifBlank { "Object" },
            widthIn = o.optInt("widthIn", 24).coerceIn(2, 600),
            depthIn = o.optInt("depthIn", 24).coerceIn(2, 600),
            heightIn = o.optInt("heightIn", 30).coerceIn(2, 240),
            elevationIn = o.optInt("elevationIn", 0).coerceIn(0, 200),
            xIn = o.optInt("xIn", 0),
            yIn = o.optInt("yIn", 0),
            rotation = ((o.optInt("rotation", 0) % 360) + 360) % 360,
            color = o.optString("color", "#10A37F").ifBlank { "#10A37F" },
            category = o.optString("category", "Custom").ifBlank { "Custom" },
            price = if (rawPrice.isFinite() && rawPrice >= 0.0) rawPrice else 0.0,
          )
        objects.add(GeometryEngine.clampObjectToRoom(item, room))
      }
    }
    return objects
  }

  private fun parsePresets(presetsArr: JSONArray?): List<ObjectPreset> {
    val customPresets = mutableListOf<ObjectPreset>()
    if (presetsArr != null) {
      for (i in 0 until presetsArr.length()) {
        val p = presetsArr.optJSONObject(i) ?: continue
        val rawPrice = p.optDouble("defaultPrice", 0.0)
        customPresets.add(
          ObjectPreset(
            id = p.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = p.optString("name", "Custom").ifBlank { "Custom" },
            widthIn = p.optInt("widthIn", 24).coerceIn(2, 600),
            depthIn = p.optInt("depthIn", 24).coerceIn(2, 600),
            heightIn = p.optInt("heightIn", 30).coerceIn(2, 240),
            elevationIn = p.optInt("elevationIn", 0).coerceIn(0, 200),
            color = p.optString("color", "#10A37F").ifBlank { "#10A37F" },
            category = p.optString("category", "Custom").ifBlank { "Custom" },
            isCustom = true,
            defaultPrice = if (rawPrice.isFinite() && rawPrice >= 0.0) rawPrice else 0.0,
          )
        )
      }
    }
    return customPresets
  }

  companion object {
    private const val KEY_STATE_JSON = "easydesign_state_v1"
    private const val LEGACY_KEY_STATE_JSON = "plancraft_state_v1"
    private const val KEY_AI_PROVIDER = "ai_provider_type"
    private const val KEY_AI_BASE_URL = "ai_base_url"
    private const val KEY_AI_MODEL = "ai_model_id"
    private const val KEY_AI_KEY = "ai_custom_key"
    private const val KEY_AI_USER_CHOSEN = "ai_user_chosen_provider"
    private const val KEY_AI_PROFILES_JSON = "ai_saved_profiles_v1"
    private const val KEY_AI_ACTIVE_PROFILE_ID = "ai_active_profile_id_v1"
    private const val KEY_BACKUP_ENCRYPT_DEFAULT = "backup_encrypt_default"
    private const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
    private const val KEY_AUTO_BACKUP_INTERVAL = "auto_backup_interval_min"
    private const val KEY_AUTO_BACKUP_KEEP_MAX = "auto_backup_keep_max"
    private const val KEY_AUTO_BACKUP_LAST_MS = "auto_backup_last_ms"
    private const val KEY_AUTO_BACKUP_FOLDER_URI = "auto_backup_folder_uri"
    private const val KEY_AUTO_BACKUP_FOLDER_LABEL = "auto_backup_folder_label"
    private const val AUTO_BACKUP_FILE_PREFIX = "easydesign_autobackup_"
    private const val KEY_UPDATE_AUTO_CHECK = "update_auto_check"
    private const val KEY_UPDATE_REPO_SLUG = "update_repo_slug"
    private const val KEY_CURRENCY_USER_SELECTED = "currency_user_selected"
    private const val KEY_AI_SUGGEST_SHOWN_COUNT = "ai_suggest_shown_count"
  }
}
