package com.example

import com.example.data.local.AiModelEntity
import com.example.data.local.ApiKeyEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProviderType
import com.example.data.remote.OpenCodeClient
import com.example.data.remote.ProviderApiClient
import com.example.data.remote.ProviderErrorType
import com.example.domain.ContextAssembler
import com.example.domain.ModelOrchestrator
import com.example.security.KeystoreCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenCodeUnitTest {

  @Test
  fun `context assembler preserves project memory files and chat turns`() {
    val project =
      ProjectEntity(
        id = 1L,
        name = "Billing Service",
        localPath = "/home/dev/billing",
        techStack = "Kotlin, Room",
        systemInstructions = "Always write null-safe Kotlin.",
        memorySummary = "Uses SQLite WAL mode.",
        taskProgress = "Finish invoice exporter",
      )
    val conversation =
      ConversationEntity(
        id = 1L,
        projectId = 1L,
        title = "Exporter",
        unfinishedTaskNote = "Add CSV header",
      )
    val files =
      listOf(
        ProjectFileEntity(
          projectId = 1L,
          fileName = "Exporter.kt",
          relativePath = "src/Exporter.kt",
          contentPreview = "fun export() {}",
          summaryNote = "Main exporter class",
        )
      )
    val systemPrompt = ContextAssembler.buildSystemPrompt(project, conversation, files)
    assertTrue(systemPrompt.contains("Billing Service"))
    assertTrue(systemPrompt.contains("Always write null-safe Kotlin."))
    assertTrue(systemPrompt.contains("Uses SQLite WAL mode."))
    assertTrue(systemPrompt.contains("Finish invoice exporter"))
    assertTrue(systemPrompt.contains("Add CSV header"))
    assertTrue(systemPrompt.contains("src/Exporter.kt"))

    val messages =
      listOf(
        MessageEntity(conversationId = 1L, role = MessageRole.USER.name, content = "Start"),
        MessageEntity(conversationId = 1L, role = MessageRole.ASSISTANT.name, content = "Ready"),
        MessageEntity(
          conversationId = 1L,
          role = MessageRole.SYSTEM_SWITCH.name,
          content = "Switched model",
        ),
      )
    val turns = ContextAssembler.buildChatTurns(messages, "Continue task")
    assertEquals(3, turns.size)
    assertEquals("user", turns[0].role)
    assertEquals("assistant", turns[1].role)
    assertEquals("Continue task", turns[2].content)
  }

  @Test
  fun `orchestrator prioritizes free tier and skips cooled down models`() {
    val orchestrator = ModelOrchestrator(OpenCodeClient(), ProviderApiClient(), KeystoreCrypto())
    val now = 100_000L
    val models =
      listOf(
        AiModelEntity(
          id = 1,
          providerId = ProviderType.GROQ.id,
          modelId = "llama-3.3-70b-versatile",
          displayName = "Groq Llama",
          isFreeTier = true,
          isEnabled = true,
          priorityOrder = 1,
          rateLimitedUntil = now + 60_000L,
        ),
        AiModelEntity(
          id = 2,
          providerId = ProviderType.GEMINI.id,
          modelId = "gemini-2.5-flash",
          displayName = "Gemini Flash",
          isFreeTier = true,
          isEnabled = true,
          priorityOrder = 2,
        ),
        AiModelEntity(
          id = 3,
          providerId = ProviderType.OPENAI_COMPATIBLE.id,
          modelId = "gpt-paid",
          displayName = "Paid Model",
          isFreeTier = false,
          isEnabled = true,
          priorityOrder = 1,
        ),
      )
    val keys =
      listOf(
        ApiKeyEntity(providerId = ProviderType.GROQ.id, label = "Groq", encryptedKey = "enc", baseUrl = ""),
        ApiKeyEntity(providerId = ProviderType.GEMINI.id, label = "Gemini", encryptedKey = "enc", baseUrl = ""),
        ApiKeyEntity(
          providerId = ProviderType.OPENAI_COMPATIBLE.id,
          label = "Custom",
          encryptedKey = "enc",
          baseUrl = "",
        ),
      )

    val queue =
      orchestrator.buildCandidateQueue(
        requestedModel = null,
        allEnabledModels = models,
        enabledKeys = keys,
        openCodeConnected = false,
        preferFreeTier = true,
        nowMs = now,
      )

    assertEquals(2, queue.size)
    assertEquals("gemini-2.5-flash", queue.first().modelId)
    assertEquals("gpt-paid", queue.last().modelId)
  }

  @Test
  fun `quota and rate limit errors classify cleanly for fallback`() {
    val rateLimitErr =
      OpenCodeClient.classifyMessageToFailure(429, """{"error":{"message":"Rate limit exceeded"}}""")
    assertEquals(ProviderErrorType.QUOTA_OR_RATE_LIMIT, rateLimitErr.errorType)

    val quotaErr = OpenCodeClient.classifyMessageToFailure(403, "RESOURCE_EXHAUSTED: quota exceeded")
    assertEquals(ProviderErrorType.QUOTA_OR_RATE_LIMIT, quotaErr.errorType)
  }
}
