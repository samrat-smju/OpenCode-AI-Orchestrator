package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    ProjectEntity::class,
    ProjectFileEntity::class,
    ConversationEntity::class,
    MessageEntity::class,
    ApiKeyEntity::class,
    AiModelEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class OpenCodeDatabase : RoomDatabase() {
  abstract fun projectDao(): ProjectDao
  abstract fun projectFileDao(): ProjectFileDao
  abstract fun conversationDao(): ConversationDao
  abstract fun messageDao(): MessageDao
  abstract fun apiKeyDao(): ApiKeyDao
  abstract fun aiModelDao(): AiModelDao

  companion object {
    @Volatile private var INSTANCE: OpenCodeDatabase? = null

    fun getInstance(context: Context): OpenCodeDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                OpenCodeDatabase::class.java,
                "opencode_companion.db",
              )
              .fallbackToDestructiveMigration()
              .build()
              .also { INSTANCE = it }
        }
    }

    /**
     * Built-in catalog of well-known free-tier coding models across supported providers.
     * Live model discovery augments and updates this catalog dynamically.
     */
    fun defaultFreeTierCatalog(): List<AiModelEntity> = listOf(
      AiModelEntity(
        providerId = ProviderType.GEMINI.id,
        modelId = "gemini-2.5-flash",
        displayName = "Gemini 2.5 Flash",
        isFreeTier = true,
        isEnabled = true,
        isDefault = true,
        priorityOrder = 1,
        contextWindow = 1_000_000,
        discoveredFrom = "catalog",
      ),
      AiModelEntity(
        providerId = ProviderType.GROQ.id,
        modelId = "llama-3.3-70b-versatile",
        displayName = "Llama 3.3 70B Versatile",
        isFreeTier = true,
        isEnabled = true,
        isDefault = false,
        priorityOrder = 2,
        contextWindow = 128_000,
        discoveredFrom = "catalog",
      ),
      AiModelEntity(
        providerId = ProviderType.CEREBRAS.id,
        modelId = "llama-3.3-70b",
        displayName = "Cerebras Llama 3.3 70B",
        isFreeTier = true,
        isEnabled = true,
        isDefault = false,
        priorityOrder = 3,
        contextWindow = 128_000,
        discoveredFrom = "catalog",
      ),
      AiModelEntity(
        providerId = ProviderType.OPENROUTER.id,
        modelId = "qwen/qwen3-coder:free",
        displayName = "Qwen3 Coder (Free)",
        isFreeTier = true,
        isEnabled = true,
        isDefault = false,
        priorityOrder = 4,
        contextWindow = 262_144,
        discoveredFrom = "catalog",
      ),
      AiModelEntity(
        providerId = ProviderType.OPENROUTER.id,
        modelId = "deepseek/deepseek-r1-0528:free",
        displayName = "DeepSeek R1 (Free)",
        isFreeTier = true,
        isEnabled = true,
        isDefault = false,
        priorityOrder = 5,
        contextWindow = 163_840,
        discoveredFrom = "catalog",
      ),
      AiModelEntity(
        providerId = ProviderType.NVIDIA_NIM.id,
        modelId = "meta/llama-3.3-70b-instruct",
        displayName = "NIM Llama 3.3 70B Instruct",
        isFreeTier = true,
        isEnabled = true,
        isDefault = false,
        priorityOrder = 6,
        contextWindow = 128_000,
        discoveredFrom = "catalog",
      ),
      AiModelEntity(
        providerId = ProviderType.HUGGING_FACE.id,
        modelId = "Qwen/Qwen2.5-Coder-32B-Instruct",
        displayName = "Qwen 2.5 Coder 32B",
        isFreeTier = true,
        isEnabled = true,
        isDefault = false,
        priorityOrder = 7,
        contextWindow = 32_768,
        discoveredFrom = "catalog",
      ),
      AiModelEntity(
        providerId = ProviderType.GEMINI.id,
        modelId = "gemini-2.5-flash-lite",
        displayName = "Gemini 2.5 Flash-Lite",
        isFreeTier = true,
        isEnabled = true,
        isDefault = false,
        priorityOrder = 8,
        contextWindow = 1_000_000,
        discoveredFrom = "catalog",
      ),
      AiModelEntity(
        providerId = ProviderType.GROQ.id,
        modelId = "qwen/qwen3-32b",
        displayName = "Groq Qwen3 32B",
        isFreeTier = true,
        isEnabled = true,
        isDefault = false,
        priorityOrder = 9,
        contextWindow = 131_072,
        discoveredFrom = "catalog",
      ),
    )
  }
}
