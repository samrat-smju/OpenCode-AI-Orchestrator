package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.OpenCodeRepository
import com.example.data.local.AiModelEntity
import com.example.data.local.ApiKeyEntity
import com.example.data.local.AppPreferences
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.OpenCodeDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProviderType
import com.example.data.local.ThemeMode
import com.example.data.local.UserSettings
import com.example.data.remote.OpenCodeHealthResult
import com.example.domain.ModelSwitchNotice
import com.example.security.KeystoreCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class WorkspaceTab {
  CHAT,
  MODELS,
  API_SETTINGS,
  PROJECT_MEMORY,
}

enum class ConnectionState {
  CHECKING,
  CONNECTED,
  OFFLINE,
}

data class OpenCodeStatus(
  val state: ConnectionState = ConnectionState.CHECKING,
  val version: String? = null,
  val latencyMs: Long = 0L,
  val errorMessage: String? = null,
  val lastCheckedAt: Long = 0L,
)

class OpenCodeViewModel(application: Application) : AndroidViewModel(application) {
  private val crypto = KeystoreCrypto()
  private val db = OpenCodeDatabase.getInstance(application)
  private val preferences = AppPreferences(application, crypto)
  private val repository = OpenCodeRepository(db, preferences, crypto)

  private val _activeTab = MutableStateFlow(WorkspaceTab.CHAT)
  val activeTab: StateFlow<WorkspaceTab> = _activeTab.asStateFlow()

  private val _openCodeStatus = MutableStateFlow(OpenCodeStatus())
  val openCodeStatus: StateFlow<OpenCodeStatus> = _openCodeStatus.asStateFlow()

  private val _isSending = MutableStateFlow(false)
  val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

  private val _isDiscovering = MutableStateFlow(false)
  val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

  private val _testingKeyId = MutableStateFlow<Long?>(null)
  val testingKeyId: StateFlow<Long?> = _testingKeyId.asStateFlow()

  private val _latestSwitchBanner = MutableStateFlow<ModelSwitchNotice?>(null)
  val latestSwitchBanner: StateFlow<ModelSwitchNotice?> = _latestSwitchBanner.asStateFlow()

  private val _snackbarEvents = MutableSharedFlow<String>()
  val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

  val settings: StateFlow<UserSettings> =
    repository.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = UserSettings(),
    )

  val projects: StateFlow<List<ProjectEntity>> =
    repository.projectsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val allConversations: StateFlow<List<ConversationEntity>> =
    repository.allConversationsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val apiKeys: StateFlow<List<ApiKeyEntity>> =
    repository.apiKeysFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val models: StateFlow<List<AiModelEntity>> =
    repository.modelsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val activeProject: StateFlow<ProjectEntity?> =
    combine(projects, settings) { projectList, prefs ->
        projectList.firstOrNull { it.id == prefs.activeProjectId } ?: projectList.firstOrNull()
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val activeProjectConversations: StateFlow<List<ConversationEntity>> =
    activeProject
      .flatMapLatest { proj ->
        if (proj == null) flowOf(emptyList()) else repository.observeConversations(proj.id)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val activeConversation: StateFlow<ConversationEntity?> =
    combine(activeProjectConversations, settings) { convs, prefs ->
        convs.firstOrNull { it.id == prefs.activeConversationId } ?: convs.firstOrNull()
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val activeMessages: StateFlow<List<MessageEntity>> =
    activeConversation
      .flatMapLatest { conv ->
        if (conv == null) flowOf(emptyList()) else repository.observeMessages(conv.id)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val activeProjectFiles: StateFlow<List<ProjectFileEntity>> =
    activeProject
      .flatMapLatest { proj ->
        if (proj == null) flowOf(emptyList()) else repository.observeProjectFiles(proj.id)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  /**
   * Resolves the currently active AI model:
   * 1) Active conversation's selected model if still enabled
   * 2) Default enabled model
   * 3) Highest-priority enabled free-tier model
   */
  val activeModel: StateFlow<AiModelEntity?> =
    combine(models, activeConversation, settings) { modelList, conv, prefs ->
        val enabled = modelList.filter { it.isEnabled }
        val convMatch =
          if (conv?.activeModelId != null) {
            enabled.firstOrNull {
              it.modelId == conv.activeModelId && it.providerId == conv.activeProviderId
            }
          } else null
        convMatch
          ?: enabled.firstOrNull { it.isDefault }
          ?: (if (prefs.preferFreeTier) enabled.firstOrNull { it.isFreeTier } else null)
          ?: enabled.firstOrNull()
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  init {
    viewModelScope.launch { repository.ensureCatalogSeeded() }
    startOpenCodeHealthPolling()
  }

  private fun startOpenCodeHealthPolling() {
    viewModelScope.launch {
      while (true) {
        val currentSettings = settings.value
        if (currentSettings.autoDetectOpenCode) {
          performHealthCheck(silent = true)
        }
        delay(8_000L)
      }
    }
  }

  fun performHealthCheck(silent: Boolean = false) {
    viewModelScope.launch {
      if (!silent) {
        _openCodeStatus.value = _openCodeStatus.value.copy(state = ConnectionState.CHECKING)
      }
      val res: OpenCodeHealthResult = repository.checkOpenCodeHealth()
      _openCodeStatus.value =
        OpenCodeStatus(
          state = if (res.isHealthy) ConnectionState.CONNECTED else ConnectionState.OFFLINE,
          version = res.version,
          latencyMs = res.latencyMs,
          errorMessage = res.errorMessage,
          lastCheckedAt = System.currentTimeMillis(),
        )
      if (!silent) {
        if (res.isHealthy) {
          _snackbarEvents.emit(
            "Connected to OpenCode ${res.version ?: ""} (${res.latencyMs}ms)".trim()
          )
        } else {
          _snackbarEvents.emit("OpenCode offline: ${res.errorMessage ?: "Connection refused"}")
        }
      }
    }
  }

  fun syncFromOpenCodeServer() {
    viewModelScope.launch {
      _isDiscovering.value = true
      val health = repository.checkOpenCodeHealth()
      _openCodeStatus.value =
        OpenCodeStatus(
          state = if (health.isHealthy) ConnectionState.CONNECTED else ConnectionState.OFFLINE,
          version = health.version,
          latencyMs = health.latencyMs,
          errorMessage = health.errorMessage,
          lastCheckedAt = System.currentTimeMillis(),
        )
      val result = repository.syncWithOpenCodeServer()
      _isDiscovering.value = false
      result
        .onSuccess { _snackbarEvents.emit(it) }
        .onFailure { _snackbarEvents.emit(it.localizedMessage ?: "OpenCode sync failed") }
    }
  }

  fun navigateTo(tab: WorkspaceTab) {
    _activeTab.value = tab
  }

  fun cycleThemeMode() {
    viewModelScope.launch {
      val next =
        when (settings.value.themeMode) {
          ThemeMode.DARK -> ThemeMode.LIGHT
          ThemeMode.LIGHT -> ThemeMode.SYSTEM
          ThemeMode.SYSTEM -> ThemeMode.DARK
        }
      repository.setThemeMode(next)
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.setThemeMode(mode) }
  }

  fun setPreferFreeTier(prefer: Boolean) {
    viewModelScope.launch { repository.setPreferFreeTier(prefer) }
  }

  fun setAutoSwitchOnQuota(enabled: Boolean) {
    viewModelScope.launch { repository.setAutoSwitchOnQuota(enabled) }
  }

  fun saveOpenCodeServerConfig(
    url: String,
    username: String,
    password: String,
    autoDetect: Boolean,
  ) {
    viewModelScope.launch {
      repository.updateOpenCodeConfig(url, username, password, autoDetect)
      performHealthCheck(silent = false)
    }
  }

  fun selectProject(project: ProjectEntity) {
    viewModelScope.launch {
      val convs = allConversations.value.filter { it.projectId == project.id }
      val firstConvId = convs.firstOrNull()?.id ?: repository.createConversation(project.id, "Main Session")
      repository.setActiveSelection(project.id, firstConvId)
      _activeTab.value = WorkspaceTab.CHAT
    }
  }

  fun selectConversation(conversation: ConversationEntity) {
    viewModelScope.launch {
      repository.setActiveSelection(conversation.projectId, conversation.id)
      _activeTab.value = WorkspaceTab.CHAT
    }
  }

  fun createProject(
    name: String,
    localPath: String,
    techStack: String,
    systemInstructions: String,
    memorySummary: String,
  ) {
    viewModelScope.launch {
      if (name.isBlank()) return@launch
      repository.createProject(
        name = name,
        localPath = localPath,
        techStack = techStack,
        systemInstructions = systemInstructions,
        memorySummary = memorySummary,
      )
      _snackbarEvents.emit("Project \"$name\" created")
    }
  }

  fun openLocalProjectFolder(treeUri: Uri) {
    viewModelScope.launch {
      val context = getApplication<Application>()
      val folderName =
        treeUri.lastPathSegment
          ?.substringAfterLast(':')
          ?.substringAfterLast('/')
          ?.ifBlank { "Local Project" } ?: "Local Project"
      val decodedPath = treeUri.lastPathSegment?.substringAfter(':') ?: treeUri.toString()
      repository.createProject(
        name = folderName,
        localPath = decodedPath,
        treeUri = treeUri.toString(),
      )
      _snackbarEvents.emit("Opened local project: $folderName")
    }
  }

  fun attachFileFromUri(uri: Uri, summaryNote: String = "") {
    val project = activeProject.value ?: return
    viewModelScope.launch {
      val context = getApplication<Application>()
      val (name, preview) = readFileNameAndPreview(context, uri)
      repository.attachProjectFile(
        projectId = project.id,
        fileName = name,
        relativePath = name,
        uriString = uri.toString(),
        contentPreview = preview,
        summaryNote = summaryNote,
      )
      _snackbarEvents.emit("Attached $name to ${project.name} context")
    }
  }

  fun removeProjectFile(fileId: Long) {
    viewModelScope.launch { repository.deleteProjectFile(fileId) }
  }

  fun updateProjectMemory(
    project: ProjectEntity,
    name: String,
    localPath: String,
    techStack: String,
    systemInstructions: String,
    memorySummary: String,
    taskProgress: String,
  ) {
    viewModelScope.launch {
      repository.updateProjectMemory(
        project.copy(
          name = name.trim().ifEmpty { project.name },
          localPath = localPath.trim(),
          techStack = techStack.trim(),
          systemInstructions = systemInstructions.trim(),
          memorySummary = memorySummary.trim(),
          taskProgress = taskProgress.trim(),
        )
      )
      _snackbarEvents.emit("Saved project context & memory")
    }
  }

  fun deleteProject(projectId: Long) {
    viewModelScope.launch {
      repository.deleteProject(projectId)
      _snackbarEvents.emit("Project removed")
    }
  }

  fun createNewConversation(title: String = "New Session") {
    viewModelScope.launch {
      val proj = activeProject.value
      if (proj == null) {
        repository.createProject(
          name = "Default Workspace",
          localPath = "~/opencode-workspace",
        )
        _snackbarEvents.emit("Created workspace & new session")
        return@launch
      }
      repository.createConversation(proj.id, title)
      _activeTab.value = WorkspaceTab.CHAT
    }
  }

  fun updateUnfinishedTaskNote(note: String) {
    val conv = activeConversation.value ?: return
    viewModelScope.launch {
      repository.updateConversationTaskNote(conv.id, note)
      _snackbarEvents.emit("Task progress saved")
    }
  }

  fun deleteConversation(conversationId: Long) {
    viewModelScope.launch { repository.deleteConversation(conversationId) }
  }

  fun selectModelForActiveConversation(model: AiModelEntity) {
    viewModelScope.launch {
      val conv = activeConversation.value
      if (conv != null) {
        repository.setConversationModel(conv.id, model)
      } else {
        repository.setDefaultModel(model)
      }
      _snackbarEvents.emit("Active model: ${model.displayName}")
    }
  }

  fun toggleModelEnabled(model: AiModelEntity, enabled: Boolean) {
    viewModelScope.launch { repository.toggleModelEnabled(model, enabled) }
  }

  fun setDefaultModel(model: AiModelEntity) {
    viewModelScope.launch {
      repository.setDefaultModel(model)
      _snackbarEvents.emit("Default model set to ${model.displayName}")
    }
  }

  fun moveModelPriority(model: AiModelEntity, moveUp: Boolean) {
    viewModelScope.launch {
      repository.moveModelPriority(model, moveUp, models.value)
    }
  }

  fun clearModelCooldown(model: AiModelEntity) {
    viewModelScope.launch {
      repository.clearModelCooldown(model.id)
      _snackbarEvents.emit("Reset cooldown for ${model.displayName}")
    }
  }

  fun discoverModelsFromAllKeys() {
    viewModelScope.launch {
      _isDiscovering.value = true
      val discoveredCount = repository.discoverAllModelsFromEnabledKeys()
      if (_openCodeStatus.value.state == ConnectionState.CONNECTED) {
        repository.syncWithOpenCodeServer()
      }
      _isDiscovering.value = false
      _snackbarEvents.emit(
        if (discoveredCount > 0) "Discovered $discoveredCount models from connected providers"
        else "Add & enable an API key or connect OpenCode to discover live models"
      )
    }
  }

  fun addApiKey(
    provider: ProviderType,
    label: String,
    rawKey: String,
    baseUrl: String,
    syncToOpenCode: Boolean,
  ) {
    viewModelScope.launch {
      if (rawKey.isBlank()) {
        _snackbarEvents.emit("API key cannot be empty")
        return@launch
      }
      val keyId = repository.addApiKey(provider, label, rawKey, baseUrl, syncToOpenCode)
      _snackbarEvents.emit("Saved ${provider.displayName} key securely")
      // Automatically test connection & discover models for the newly added key
      val saved = apiKeys.value.firstOrNull { it.id == keyId }
      if (saved != null) testApiKey(saved)
    }
  }

  fun toggleApiKeyEnabled(key: ApiKeyEntity, enabled: Boolean) {
    viewModelScope.launch { repository.toggleApiKeyEnabled(key, enabled) }
  }

  fun deleteApiKey(keyId: Long) {
    viewModelScope.launch {
      repository.deleteApiKey(keyId)
      _snackbarEvents.emit("API key deleted")
    }
  }

  fun testApiKey(key: ApiKeyEntity) {
    viewModelScope.launch {
      _testingKeyId.value = key.id
      val res = repository.testApiKeyAndDiscover(key)
      _testingKeyId.value = null
      _snackbarEvents.emit(
        if (res.success) "${ProviderType.fromId(key.providerId).displayName}: ${res.message} (${res.latencyMs}ms)"
        else "${ProviderType.fromId(key.providerId).displayName} failed: ${res.message}"
      )
    }
  }

  fun maskKey(encryptedKey: String): String = repository.maskEncryptedKey(encryptedKey)

  fun decryptKey(encryptedKey: String): String = repository.decryptKey(encryptedKey)

  fun dismissSwitchBanner() {
    _latestSwitchBanner.value = null
  }

  fun sendMessage(promptText: String) {
    val trimmed = promptText.trim()
    if (trimmed.isEmpty() || _isSending.value) return

    viewModelScope.launch {
      _isSending.value = true
      try {
        // Ensure a project and conversation exist
        var projId = activeProject.value?.id ?: -1L
        var convId = activeConversation.value?.id ?: -1L
        if (projId <= 0L) {
          val (createdProjId, createdConvId) =
            repository.createProject("Quick Coding Session", "~/opencode-workspace")
          projId = createdProjId
          convId = createdConvId
        }
        if (convId <= 0L) {
          convId = repository.createConversation(projId, "Main Session")
        }

        val outcome =
          repository.sendMessageWithFallback(
            projectId = projId,
            conversationId = convId,
            userPrompt = trimmed,
            requestedModel = activeModel.value,
            openCodeConnected = _openCodeStatus.value.state == ConnectionState.CONNECTED,
          )

        if (outcome.switchNotices.isNotEmpty()) {
          _latestSwitchBanner.value = outcome.switchNotices.last()
          _snackbarEvents.emit(
            "Switched to ${outcome.switchNotices.last().toDisplayName} automatically"
          )
        } else if (!outcome.success && outcome.errorMessage != null) {
          _snackbarEvents.emit(outcome.errorMessage)
        }
      } finally {
        _isSending.value = false
      }
    }
  }

  private suspend fun readFileNameAndPreview(context: Context, uri: Uri): Pair<String, String> =
    withContext(Dispatchers.IO) {
      var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "file.txt"
      context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (cursor.moveToFirst() && nameIdx >= 0) {
          displayName = cursor.getString(nameIdx) ?: displayName
        }
      }
      val text =
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
              val buf = CharArray(4000)
              val read = reader.read(buf)
              if (read > 0) String(buf, 0, read) else ""
            } ?: ""
          }
          .getOrDefault("")
      displayName to text
    }
}
