package com.example.domain

import com.example.data.local.AiModelEntity
import com.example.data.local.ApiKeyEntity
import com.example.data.local.ProviderType
import com.example.data.remote.ChatTurn
import com.example.data.remote.LlmResponse
import com.example.data.remote.OpenCodeClient
import com.example.data.remote.ProviderApiClient
import com.example.data.remote.ProviderErrorType
import com.example.data.remote.ProviderFailureException
import com.example.security.KeystoreCrypto

data class ModelSwitchNotice(
  val fromModelId: String,
  val fromDisplayName: String,
  val toModelId: String,
  val toDisplayName: String,
  val reason: String,
)

sealed interface OrchestrationResult {
  data class Success(
    val response: LlmResponse,
    val selectedModel: AiModelEntity,
    val switchNotices: List<ModelSwitchNotice>,
  ) : OrchestrationResult

  data class Failure(
    val message: String,
    val attemptedModels: List<String>,
  ) : OrchestrationResult
}

class ModelOrchestrator(
  private val openCodeClient: OpenCodeClient,
  private val providerApiClient: ProviderApiClient,
  private val crypto: KeystoreCrypto,
) {
  /**
   * Builds an ordered list of compatible models to attempt.
   * Prioritizes requested model first, then free-tier models (if preferFreeTier), then priorityOrder.
   */
  fun buildCandidateQueue(
    requestedModel: AiModelEntity?,
    allEnabledModels: List<AiModelEntity>,
    enabledKeys: List<ApiKeyEntity>,
    openCodeConnected: Boolean,
    preferFreeTier: Boolean,
    nowMs: Long = System.currentTimeMillis(),
  ): List<AiModelEntity> {
    val activeProvidersWithKeys = enabledKeys.map { it.providerId.lowercase() }.toSet()

    val compatible =
      allEnabledModels.filter { model ->
        val hasDirectKey = model.providerId.lowercase() in activeProvidersWithKeys
        val notInCooldown = model.rateLimitedUntil <= nowMs
        (hasDirectKey || openCodeConnected) && notInCooldown
      }

    // If all models are in cooldown, allow retrying them sorted by oldest cooldown
    val pool =
      compatible.ifEmpty {
        allEnabledModels.filter { model ->
          (model.providerId.lowercase() in activeProvidersWithKeys) || openCodeConnected
        }
      }

    val sortedRest =
      pool
        .filter { it.id != requestedModel?.id }
        .sortedWith(
          compareByDescending<AiModelEntity> { if (preferFreeTier) it.isFreeTier else false }
            .thenByDescending { it.isDefault }
            .thenBy { it.priorityOrder }
            .thenBy { it.displayName }
        )

    return if (requestedModel != null && pool.any { it.id == requestedModel.id }) {
      listOf(requestedModel) + sortedRest
    } else if (requestedModel != null && (requestedModel.providerId.lowercase() in activeProvidersWithKeys || openCodeConnected)) {
      listOf(requestedModel) + sortedRest
    } else {
      sortedRest
    }
  }

  suspend fun executeWithFallback(
    candidates: List<AiModelEntity>,
    enabledKeys: List<ApiKeyEntity>,
    openCodeConnected: Boolean,
    openCodeUrl: String,
    openCodeUsername: String,
    openCodePassword: String,
    openCodeSessionId: String?,
    autoSwitchOnQuota: Boolean,
    systemPrompt: String,
    history: List<ChatTurn>,
    latestPrompt: String,
    onModelRateLimited: suspend (AiModelEntity, Long, String) -> Unit,
  ): OrchestrationResult {
    if (candidates.isEmpty()) {
      return OrchestrationResult.Failure(
        message =
          "No compatible AI models are available. Add an API key in API & Server Settings or connect to a running OpenCode server.",
        attemptedModels = emptyList(),
      )
    }

    val switchNotices = mutableListOf<ModelSwitchNotice>()
    val attempted = mutableListOf<String>()
    var previousFailedModel: AiModelEntity? = null
    var previousFailureReason: String? = null

    for ((index, candidate) in candidates.withIndex()) {
      if (index > 0 && previousFailedModel != null && previousFailureReason != null) {
        switchNotices +=
          ModelSwitchNotice(
            fromModelId = previousFailedModel.modelId,
            fromDisplayName = previousFailedModel.displayName,
            toModelId = candidate.modelId,
            toDisplayName = candidate.displayName,
            reason = previousFailureReason,
          )
      }

      attempted += "${candidate.providerId}/${candidate.modelId}"
      val matchingKeys = enabledKeys.filter { it.providerId.equals(candidate.providerId, ignoreCase = true) }

      // Try OpenCode server first if connected and session exists
      if (openCodeConnected && !openCodeSessionId.isNullOrBlank()) {
        val openCodeResult =
          openCodeClient.sendSessionMessage(
            baseUrl = openCodeUrl,
            username = openCodeUsername,
            password = openCodePassword,
            sessionId = openCodeSessionId,
            providerId = candidate.providerId,
            modelId = candidate.modelId,
            prompt = latestPrompt,
            systemContext = systemPrompt,
          )
        if (openCodeResult.isSuccess) {
          return OrchestrationResult.Success(
            response = openCodeResult.getOrThrow(),
            selectedModel = candidate,
            switchNotices = switchNotices,
          )
        }
        val err = openCodeResult.exceptionOrNull()
        // If OpenCode failed and we have no direct key for this candidate, treat as candidate failure
        if (matchingKeys.isEmpty()) {
          val reason = classifyFailureReason(err)
          val cooldownMs = cooldownForError(err)
          onModelRateLimited(candidate, System.currentTimeMillis() + cooldownMs, reason)
          previousFailedModel = candidate
          previousFailureReason = reason
          if (!autoSwitchOnQuota) {
            return OrchestrationResult.Failure(
              message = "${candidate.displayName} failed: $reason",
              attemptedModels = attempted,
            )
          }
          continue
        }
      }

      // Try each enabled API key for this provider directly
      var lastKeyError: Throwable? = null
      var succeededResponse: LlmResponse? = null
      val providerType = ProviderType.fromId(candidate.providerId)

      for (keyEntity in matchingKeys) {
        val decrypted = crypto.decrypt(keyEntity.encryptedKey)
        if (decrypted.isBlank()) continue
        val directResult =
          providerApiClient.generateCompletion(
            provider = providerType,
            apiKey = decrypted,
            baseUrl = keyEntity.baseUrl.ifBlank { providerType.defaultBaseUrl },
            modelId = candidate.modelId,
            history = history,
            systemPrompt = systemPrompt,
          )
        if (directResult.isSuccess) {
          succeededResponse = directResult.getOrThrow()
          break
        } else {
          lastKeyError = directResult.exceptionOrNull()
        }
      }

      if (succeededResponse != null) {
        return OrchestrationResult.Success(
          response = succeededResponse,
          selectedModel = candidate,
          switchNotices = switchNotices,
        )
      }

      val reason = classifyFailureReason(lastKeyError)
      val cooldownMs = cooldownForError(lastKeyError)
      onModelRateLimited(candidate, System.currentTimeMillis() + cooldownMs, reason)
      previousFailedModel = candidate
      previousFailureReason = reason

      if (!autoSwitchOnQuota) {
        return OrchestrationResult.Failure(
          message = "${candidate.displayName} failed: $reason",
          attemptedModels = attempted,
        )
      }
    }

    return OrchestrationResult.Failure(
      message =
        "All ${attempted.size} compatible models failed or reached quota. Last error: ${previousFailureReason ?: "Unavailable"}",
      attemptedModels = attempted,
    )
  }

  private fun classifyFailureReason(error: Throwable?): String {
    return when (error) {
      is ProviderFailureException ->
        when (error.errorType) {
          ProviderErrorType.QUOTA_OR_RATE_LIMIT ->
            "Quota / rate limit (${error.httpCode ?: 429})"
          ProviderErrorType.AUTH_ERROR ->
            "Auth error (${error.httpCode ?: 401})"
          ProviderErrorType.MODEL_UNAVAILABLE ->
            "Model unavailable (${error.httpCode ?: 404})"
          ProviderErrorType.NETWORK_ERROR -> "Network unreachable"
          ProviderErrorType.SERVER_ERROR ->
            "Provider error (${error.httpCode ?: 500})"
        }
      else -> error?.localizedMessage ?: "Unavailable"
    }
  }

  private fun cooldownForError(error: Throwable?): Long {
    return when (error) {
      is ProviderFailureException ->
        when (error.errorType) {
          ProviderErrorType.QUOTA_OR_RATE_LIMIT -> 5 * 60_000L
          ProviderErrorType.AUTH_ERROR -> 10 * 60_000L
          ProviderErrorType.MODEL_UNAVAILABLE -> 15 * 60_000L
          ProviderErrorType.NETWORK_ERROR, ProviderErrorType.SERVER_ERROR -> 60_000L
        }
      else -> 60_000L
    }
  }
}
