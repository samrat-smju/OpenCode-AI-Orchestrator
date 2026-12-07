package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ProviderType(
  val id: String,
  val displayName: String,
  val defaultBaseUrl: String,
  val supportsFreeTier: Boolean,
  val keyHint: String,
) {
  GEMINI(
    id = "google",
    displayName = "Google Gemini",
    defaultBaseUrl = "https://generativelanguage.googleapis.com",
    supportsFreeTier = true,
    keyHint = "AIza...",
  ),
  GROQ(
    id = "groq",
    displayName = "Groq",
    defaultBaseUrl = "https://api.groq.com/openai/v1",
    supportsFreeTier = true,
    keyHint = "gsk_...",
  ),
  CEREBRAS(
    id = "cerebras",
    displayName = "Cerebras",
    defaultBaseUrl = "https://api.cerebras.ai/v1",
    supportsFreeTier = true,
    keyHint = "csk-...",
  ),
  OPENROUTER(
    id = "openrouter",
    displayName = "OpenRouter",
    defaultBaseUrl = "https://openrouter.ai/api/v1",
    supportsFreeTier = true,
    keyHint = "sk-or-v1-...",
  ),
  NVIDIA_NIM(
    id = "nvidia",
    displayName = "NVIDIA NIM",
    defaultBaseUrl = "https://integrate.api.nvidia.com/v1",
    supportsFreeTier = true,
    keyHint = "nvapi-...",
  ),
  HUGGING_FACE(
    id = "huggingface",
    displayName = "Hugging Face",
    defaultBaseUrl = "https://router.huggingface.co/v1",
    supportsFreeTier = true,
    keyHint = "hf_...",
  ),
  OPENAI_COMPATIBLE(
    id = "custom",
    displayName = "Custom OpenAI-Compatible",
    defaultBaseUrl = "https://api.openai.com/v1",
    supportsFreeTier = false,
    keyHint = "sk-...",
  );

  companion object {
    fun fromId(id: String): ProviderType =
      entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: OPENAI_COMPATIBLE
  }
}

enum class MessageRole {
  USER,
  ASSISTANT,
  SYSTEM_SWITCH,
}

enum class ThemeMode {
  SYSTEM,
  DARK,
  LIGHT,
}

@Entity(tableName = "projects")
data class ProjectEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val localPath: String,
  val treeUri: String? = null,
  val openCodeProjectId: String? = null,
  val techStack: String = "",
  val systemInstructions: String = "",
  val memorySummary: String = "",
  val taskProgress: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val lastOpenedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "project_files",
  foreignKeys = [
    ForeignKey(
      entity = ProjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["projectId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("projectId")],
)
data class ProjectFileEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val projectId: Long,
  val fileName: String,
  val relativePath: String,
  val uriString: String? = null,
  val contentPreview: String = "",
  val summaryNote: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "conversations",
  foreignKeys = [
    ForeignKey(
      entity = ProjectEntity::class,
      parentColumns = ["id"],
      childColumns = ["projectId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("projectId")],
)
data class ConversationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val projectId: Long,
  val title: String,
  val openCodeSessionId: String? = null,
  val activeProviderId: String? = null,
  val activeModelId: String? = null,
  val unfinishedTaskNote: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "messages",
  foreignKeys = [
    ForeignKey(
      entity = ConversationEntity::class,
      parentColumns = ["id"],
      childColumns = ["conversationId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("conversationId")],
)
data class MessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val conversationId: Long,
  val role: String,
  val content: String,
  val providerId: String? = null,
  val modelId: String? = null,
  val routedVia: String? = null,
  val switchedFromModel: String? = null,
  val switchReason: String? = null,
  val latencyMs: Long? = null,
  val isError: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "api_keys")
data class ApiKeyEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val providerId: String,
  val label: String,
  val encryptedKey: String,
  val baseUrl: String,
  val isEnabled: Boolean = true,
  val lastTestStatus: String? = null,
  val lastTestSuccess: Boolean? = null,
  val lastTestLatencyMs: Long? = null,
  val lastTestedAt: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "ai_models", indices = [Index(value = ["providerId", "modelId"], unique = true)])
data class AiModelEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val providerId: String,
  val modelId: String,
  val displayName: String,
  val isFreeTier: Boolean = false,
  val isEnabled: Boolean = true,
  val isDefault: Boolean = false,
  val priorityOrder: Int = 100,
  val contextWindow: Int = 32768,
  val rateLimitedUntil: Long = 0L,
  val lastError: String? = null,
  val discoveredFrom: String = "catalog",
)
