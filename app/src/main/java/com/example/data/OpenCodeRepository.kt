package com.example.data

import com.example.data.local.AiModelEntity
import com.example.data.local.ApiKeyEntity
import com.example.data.local.AppPreferences
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole
import com.example.data.local.OpenCodeDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProviderType
import com.example.data.local.ThemeMode
import com.example.data.local.UserSettings
import com.example.data.remote.DiscoveredModel
import com.example.data.remote.OpenCodeClient
import com.example.data.remote.OpenCodeHealthResult
import com.example.data.remote.ProviderApiClient
import com.example.data.remote.ProviderTestResult
import com.example.domain.ContextAssembler
import com.example.domain.ModelOrchestrator
import com.example.domain.ModelSwitchNotice
import com.example.domain.OrchestrationResult
import com.example.security.KeystoreCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

data class SendMessageOutcome(
  val success: Boolean,
  val activeModel: AiModelEntity?,
  val switchNotices: List<ModelSwitchNotice>,
  val errorMessage: String? = null,
)

class OpenCodeRepository(
  private val db: OpenCodeDatabase,
  private val preferences: AppPreferences,
  private val crypto: KeystoreCrypto,
  private val openCodeClient: OpenCodeClient = OpenCodeClient(),
  private val providerApiClient: ProviderApiClient = ProviderApiClient(),
) {
  private val projectDao = db.projectDao()
  private val projectFileDao = db.projectFileDao()
  private val conversationDao = db.conversationDao()
  private val messageDao = db.messageDao()
  private val apiKeyDao = db.apiKeyDao()
  private val aiModelDao = db.aiModelDao()
  private val orchestrator = ModelOrchestrator(openCodeClient, providerApiClient, crypto)

  val settingsFlow: Flow<UserSettings> = preferences.settingsFlow
  val projectsFlow: Flow<List<ProjectEntity>> = projectDao.observeAllProjects()
  val allConversationsFlow: Flow<List<ConversationEntity>> = conversationDao.observeAllConversations()
  val apiKeysFlow: Flow<List<ApiKeyEntity>> = apiKeyDao.observeAllKeys()
  val modelsFlow: Flow<List<AiModelEntity>> = aiModelDao.observeAllModels()

  fun observeConversations(projectId: Long): Flow<List<ConversationEntity>> =
    conversationDao.observeConversationsForProject(projectId)

  fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
    messageDao.observeMessagesForConversation(conversationId)

  fun observeProjectFiles(projectId: Long): Flow<List<ProjectFileEntity>> =
    projectFileDao.observeFilesForProject(projectId)

  suspend fun ensureCatalogSeeded() {
    if (aiModelDao.getModelCount() == 0) {
      aiModelDao.insertModelsIgnore(OpenCodeDatabase.defaultFreeTierCatalog())
    }
  }

  suspend fun setActiveSelection(projectId: Long, conversationId: Long) {
    preferences.setActiveSelection(projectId, conversationId)
    if (projectId > 0L) projectDao.touchProject(projectId)
  }

  suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)

  suspend fun setPreferFreeTier(prefer: Boolean) = preferences.setPreferFreeTier(prefer)

  suspend fun setAutoSwitchOnQuota(enabled: Boolean) = preferences.setAutoSwitchOnQuota(enabled)

  suspend fun updateOpenCodeConfig(
    url: String,
    username: String,
    password: String,
    autoDetect: Boolean,
  ) = preferences.updateOpenCodeConfig(url, username, password, autoDetect)

  suspend fun checkOpenCodeHealth(): OpenCodeHealthResult {
    val settings = preferences.settingsFlow.first()
    return openCodeClient.checkHealth(
      baseUrl = settings.openCodeUrl,
      username = settings.openCodeUsername,
      password = settings.openCodePassword,
    )
  }

  suspend fun syncWithOpenCodeServer(): Result<String> {
    val settings = preferences.settingsFlow.first()
    val health =
      openCodeClient.checkHealth(
        settings.openCodeUrl,
        settings.openCodeUsername,
        settings.openCodePassword,
      )
    if (!health.isHealthy) {
      return Result.failure(IllegalStateException(health.errorMessage ?: "OpenCode server offline"))
    }

    var syncedProjects = 0
    openCodeClient
      .fetchProjects(settings.openCodeUrl, settings.openCodeUsername, settings.openCodePassword)
      .onSuccess { remoteProjects ->
        for (rp in remoteProjects) {
          val existing = projectDao.getProjectByOpenCodeId(rp.id)
          if (existing == null) {
            projectDao.insertProject(
              ProjectEntity(
                name = rp.name,
                localPath = rp.path,
                openCodeProjectId = rp.id,
              )
            )
            syncedProjects++
          }
        }
      }

    var syncedModels = 0
    openCodeClient
      .fetchProvidersAndModels(
        settings.openCodeUrl,
        settings.openCodeUsername,
        settings.openCodePassword,
      )
      .onSuccess { discovered ->
        syncedModels = mergeDiscoveredModels(discovered)
      }

    return Result.success("Synced $syncedProjects projects and $syncedModels models from OpenCode")
  }

  suspend fun createProject(
    name: String,
    localPath: String,
    treeUri: String? = null,
    techStack: String = "",
    systemInstructions: String = "",
    memorySummary: String = "",
  ): Pair<Long, Long> {
    val projectId =
      projectDao.insertProject(
        ProjectEntity(
          name = name.trim(),
          localPath = localPath.trim(),
          treeUri = treeUri,
          techStack = techStack.trim(),
          systemInstructions = systemInstructions.trim(),
          memorySummary = memorySummary.trim(),
        )
      )
    val convId =
      conversationDao.insertConversation(
        ConversationEntity(
          projectId = projectId,
          title = "Main Session",
        )
      )
    preferences.setActiveSelection(projectId, convId)
    return projectId to convId
  }

  suspend fun updateProjectMemory(project: ProjectEntity) {
    projectDao.updateProject(project.copy(lastOpenedAt = System.currentTimeMillis()))
  }

  suspend fun deleteProject(projectId: Long) {
    projectDao.deleteProjectById(projectId)
  }

  suspend fun attachProjectFile(
    projectId: Long,
    fileName: String,
    relativePath: String,
    uriString: String?,
    contentPreview: String,
    summaryNote: String,
  ): Long {
    return projectFileDao.insertFile(
      ProjectFileEntity(
        projectId = projectId,
        fileName = fileName,
        relativePath = relativePath,
        uriString = uriString,
        contentPreview = contentPreview.take(4000),
        summaryNote = summaryNote.trim(),
      )
    )
  }

  suspend fun deleteProjectFile(fileId: Long) = projectFileDao.deleteFileById(fileId)

  suspend fun createConversation(projectId: Long, title: String): Long {
    val id =
      conversationDao.insertConversation(
        ConversationEntity(
          projectId = projectId,
          title = title.trim().ifEmpty { "New Session" },
        )
      )
    preferences.setActiveSelection(projectId, id)
    return id
  }

  suspend fun updateConversationTaskNote(conversationId: Long, note: String) {
    val conv = conversationDao.getConversationById(conversationId) ?: return
    conversationDao.updateConversation(
      conv.copy(unfinishedTaskNote = note.trim(), updatedAt = System.currentTimeMillis())
    )
  }

  suspend fun deleteConversation(conversationId: Long) {
    conversationDao.deleteConversationById(conversationId)
  }

  suspend fun setConversationModel(conversationId: Long, model: AiModelEntity) {
    val conv = conversationDao.getConversationById(conversationId) ?: return
    conversationDao.updateConversation(
      conv.copy(
        activeProviderId = model.providerId,
        activeModelId = model.modelId,
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  // --- API Keys ---

  fun maskEncryptedKey(encryptedKey: String): String =
    crypto.maskKey(crypto.decrypt(encryptedKey))

  fun decryptKey(encryptedKey: String): String = crypto.decrypt(encryptedKey)

  suspend fun addApiKey(
    provider: ProviderType,
    label: String,
    rawKey: String,
    customBaseUrl: String,
    syncToOpenCode: Boolean = false,
  ): Long {
    val base = customBaseUrl.trim().ifEmpty { provider.defaultBaseUrl }
    val id =
      apiKeyDao.insertKey(
        ApiKeyEntity(
          providerId = provider.id,
          label = label.trim().ifEmpty { "${provider.displayName} Key" },
          encryptedKey = crypto.encrypt(rawKey.trim()),
          baseUrl = base,
          isEnabled = true,
        )
      )
    if (syncToOpenCode) {
      val settings = preferences.settingsFlow.first()
      openCodeClient.pushProviderAuth(
        settings.openCodeUrl,
        settings.openCodeUsername,
        settings.openCodePassword,
        provider.id,
        rawKey.trim(),
      )
    }
    return id
  }

  suspend fun toggleApiKeyEnabled(key: ApiKeyEntity, enabled: Boolean) {
    apiKeyDao.updateKey(key.copy(isEnabled = enabled))
  }

  suspend fun deleteApiKey(keyId: Long) = apiKeyDao.deleteKeyById(keyId)

  suspend fun testApiKeyAndDiscover(key: ApiKeyEntity): ProviderTestResult {
    val provider = ProviderType.fromId(key.providerId)
    val rawKey = crypto.decrypt(key.encryptedKey)
    val result =
      providerApiClient.testConnectionAndDiscoverModels(
        provider = provider,
        apiKey = rawKey,
        baseUrl = key.baseUrl.ifBlank { provider.defaultBaseUrl },
      )
    apiKeyDao.updateKey(
      key.copy(
        lastTestStatus = result.message,
        lastTestSuccess = result.success,
        lastTestLatencyMs = result.latencyMs,
        lastTestedAt = System.currentTimeMillis(),
      )
    )
    if (result.success && result.discoveredModels.isNotEmpty()) {
      mergeDiscoveredModels(result.discoveredModels)
    }
    return result
  }

  suspend fun discoverAllModelsFromEnabledKeys(): Int {
    val enabled = apiKeyDao.getEnabledKeys()
    var count = 0
    for (key in enabled) {
      val res = testApiKeyAndDiscover(key)
      if (res.success) count += res.discoveredModels.size
    }
    return count
  }

  private suspend fun mergeDiscoveredModels(discovered: List<DiscoveredModel>): Int {
    var added = 0
    var nextPriority = 50
    for (d in discovered.take(40)) {
      val existing = aiModelDao.findModel(d.providerId, d.modelId)
      if (existing == null) {
        aiModelDao.upsertModel(
          AiModelEntity(
            providerId = d.providerId,
            modelId = d.modelId,
            displayName = d.displayName,
            isFreeTier = d.isFreeTier,
            isEnabled = d.isFreeTier, // Auto-enable free-tier models; keep paid models toggleable
            isDefault = false,
            priorityOrder = if (d.isFreeTier) nextPriority++ else nextPriority + 200,
            contextWindow = d.contextWindow,
            discoveredFrom = d.discoveredFrom,
          )
        )
        added++
      }
    }
    return added
  }

  // --- Models ---

  suspend fun toggleModelEnabled(model: AiModelEntity, enabled: Boolean) {
    aiModelDao.updateModel(model.copy(isEnabled = enabled))
  }

  suspend fun setDefaultModel(model: AiModelEntity) {
    aiModelDao.clearDefaultFlag()
    aiModelDao.setDefaultById(model.id)
    if (!model.isEnabled) {
      aiModelDao.updateModel(model.copy(isEnabled = true, isDefault = true))
    }
  }

  suspend fun clearModelCooldown(modelId: Long) = aiModelDao.clearRateLimit(modelId)

  suspend fun moveModelPriority(model: AiModelEntity, moveUp: Boolean, currentList: List<AiModelEntity>) {
    val index = currentList.indexOfFirst { it.id == model.id }
    if (index == -1) return
    val swapIndex = if (moveUp) index - 1 else index + 1
    if (swapIndex !in currentList.indices) return
    val other = currentList[swapIndex]
    val pA = index + 1
    val pB = swapIndex + 1
    aiModelDao.updateModel(model.copy(priorityOrder = pB))
    aiModelDao.updateModel(other.copy(priorityOrder = pA))
  }

  // --- Messaging & Automatic Fallback ---

  suspend fun sendMessageWithFallback(
    projectId: Long,
    conversationId: Long,
    userPrompt: String,
    requestedModel: AiModelEntity?,
    openCodeConnected: Boolean,
  ): SendMessageOutcome {
    val trimmedPrompt = userPrompt.trim()
    if (trimmedPrompt.isEmpty()) {
      return SendMessageOutcome(false, requestedModel, emptyList(), "Message cannot be empty")
    }

    val project = projectDao.getProjectById(projectId)
    var conversation = conversationDao.getConversationById(conversationId)
    val files = projectFileDao.getFilesForProject(projectId)
    val existingMessages = messageDao.getMessagesForConversation(conversationId)

    // Persist user message immediately so chat history is never lost even on crash/network drop
    messageDao.insertMessage(
      MessageEntity(
        conversationId = conversationId,
        role = MessageRole.USER.name,
        content = trimmedPrompt,
      )
    )

    // Auto-title first conversation message if still generic
    if (conversation != null &&
      (conversation.title == "Main Session" || conversation.title == "New Session") &&
      existingMessages.none { it.role == MessageRole.USER.name }
    ) {
      val autoTitle = trimmedPrompt.lines().first().take(42)
      conversation = conversation.copy(title = autoTitle)
      conversationDao.updateConversation(conversation)
    }

    val settings = preferences.settingsFlow.first()

    // Ensure OpenCode session exists if server is connected
    var sessionId = conversation?.openCodeSessionId
    if (openCodeConnected && sessionId.isNullOrBlank()) {
      val created =
        openCodeClient.createSession(
          baseUrl = settings.openCodeUrl,
          username = settings.openCodeUsername,
          password = settings.openCodePassword,
          title = conversation?.title ?: project?.name ?: "OpenCode Session",
        )
      if (created.isSuccess) {
        sessionId = created.getOrThrow()
        if (conversation != null) {
          conversation = conversation.copy(openCodeSessionId = sessionId)
          conversationDao.updateConversation(conversation)
        }
      }
    }

    val systemPrompt = ContextAssembler.buildSystemPrompt(project, conversation, files)
    val chatHistory = ContextAssembler.buildChatTurns(existingMessages, trimmedPrompt)

    val enabledModels = aiModelDao.getEnabledModelsOrdered()
    val enabledKeys = apiKeyDao.getEnabledKeys()

    val candidates =
      orchestrator.buildCandidateQueue(
        requestedModel = requestedModel,
        allEnabledModels = enabledModels,
        enabledKeys = enabledKeys,
        openCodeConnected = openCodeConnected,
        preferFreeTier = settings.preferFreeTier,
      )

    val outcome =
      orchestrator.executeWithFallback(
        candidates = candidates,
        enabledKeys = enabledKeys,
        openCodeConnected = openCodeConnected,
        openCodeUrl = settings.openCodeUrl,
        openCodeUsername = settings.openCodeUsername,
        openCodePassword = settings.openCodePassword,
        openCodeSessionId = sessionId,
        autoSwitchOnQuota = settings.autoSwitchOnQuota,
        systemPrompt = systemPrompt,
        history = chatHistory,
        latestPrompt = trimmedPrompt,
        onModelRateLimited = { model, until, reason ->
          aiModelDao.markRateLimited(model.id, until, reason)
        },
      )

    return when (outcome) {
      is OrchestrationResult.Success -> {
        // Persist any switch notices directly into the conversation timeline
        for (notice in outcome.switchNotices) {
          messageDao.insertMessage(
            MessageEntity(
              conversationId = conversationId,
              role = MessageRole.SYSTEM_SWITCH.name,
              content =
                "Switched from ${notice.fromDisplayName} to ${notice.toDisplayName} (${notice.reason}). Full project context restored.",
              providerId = outcome.selectedModel.providerId,
              modelId = notice.toModelId,
              switchedFromModel = notice.fromDisplayName,
              switchReason = notice.reason,
            )
          )
        }

        val resp = outcome.response
        messageDao.insertMessage(
          MessageEntity(
            conversationId = conversationId,
            role = MessageRole.ASSISTANT.name,
            content = resp.text,
            providerId = resp.providerId,
            modelId = resp.modelId,
            routedVia = resp.routedVia,
            latencyMs = resp.latencyMs,
          )
        )

        if (conversation != null) {
          conversationDao.updateConversation(
            conversation.copy(
              activeProviderId = outcome.selectedModel.providerId,
              activeModelId = outcome.selectedModel.modelId,
              updatedAt = System.currentTimeMillis(),
            )
          )
        }
        if (projectId > 0L) projectDao.touchProject(projectId)

        SendMessageOutcome(
          success = true,
          activeModel = outcome.selectedModel,
          switchNotices = outcome.switchNotices,
        )
      }
      is OrchestrationResult.Failure -> {
        messageDao.insertMessage(
          MessageEntity(
            conversationId = conversationId,
            role = MessageRole.ASSISTANT.name,
            content = outcome.message,
            isError = true,
          )
        )
        SendMessageOutcome(
          success = false,
          activeModel = requestedModel,
          switchNotices = emptyList(),
          errorMessage = outcome.message,
        )
      }
    }
  }
}
