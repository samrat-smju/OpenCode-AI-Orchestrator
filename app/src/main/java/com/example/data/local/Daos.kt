package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
  @Query("SELECT * FROM projects ORDER BY lastOpenedAt DESC")
  fun observeAllProjects(): Flow<List<ProjectEntity>>

  @Query("SELECT * FROM projects WHERE id = :id")
  suspend fun getProjectById(id: Long): ProjectEntity?

  @Query("SELECT * FROM projects WHERE openCodeProjectId = :openCodeId LIMIT 1")
  suspend fun getProjectByOpenCodeId(openCodeId: String): ProjectEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertProject(project: ProjectEntity): Long

  @Update suspend fun updateProject(project: ProjectEntity)

  @Query("UPDATE projects SET lastOpenedAt = :timestamp WHERE id = :id")
  suspend fun touchProject(id: Long, timestamp: Long = System.currentTimeMillis())

  @Query("DELETE FROM projects WHERE id = :id")
  suspend fun deleteProjectById(id: Long)
}

@Dao
interface ProjectFileDao {
  @Query("SELECT * FROM project_files WHERE projectId = :projectId ORDER BY updatedAt DESC")
  fun observeFilesForProject(projectId: Long): Flow<List<ProjectFileEntity>>

  @Query("SELECT * FROM project_files WHERE projectId = :projectId ORDER BY updatedAt DESC")
  suspend fun getFilesForProject(projectId: Long): List<ProjectFileEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFile(file: ProjectFileEntity): Long

  @Query("DELETE FROM project_files WHERE id = :id")
  suspend fun deleteFileById(id: Long)
}

@Dao
interface ConversationDao {
  @Query("SELECT * FROM conversations WHERE projectId = :projectId ORDER BY updatedAt DESC")
  fun observeConversationsForProject(projectId: Long): Flow<List<ConversationEntity>>

  @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
  fun observeAllConversations(): Flow<List<ConversationEntity>>

  @Query("SELECT * FROM conversations WHERE id = :id")
  suspend fun getConversationById(id: Long): ConversationEntity?

  @Query("SELECT * FROM conversations WHERE openCodeSessionId = :sessionId LIMIT 1")
  suspend fun getByOpenCodeSessionId(sessionId: String): ConversationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertConversation(conversation: ConversationEntity): Long

  @Update suspend fun updateConversation(conversation: ConversationEntity)

  @Query("DELETE FROM conversations WHERE id = :id")
  suspend fun deleteConversationById(id: Long)
}

@Dao
interface MessageDao {
  @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
  fun observeMessagesForConversation(conversationId: Long): Flow<List<MessageEntity>>

  @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
  suspend fun getMessagesForConversation(conversationId: Long): List<MessageEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMessage(message: MessageEntity): Long

  @Query("DELETE FROM messages WHERE conversationId = :conversationId")
  suspend fun clearConversationMessages(conversationId: Long)
}

@Dao
interface ApiKeyDao {
  @Query("SELECT * FROM api_keys ORDER BY createdAt DESC")
  fun observeAllKeys(): Flow<List<ApiKeyEntity>>

  @Query("SELECT * FROM api_keys WHERE isEnabled = 1 ORDER BY createdAt ASC")
  suspend fun getEnabledKeys(): List<ApiKeyEntity>

  @Query("SELECT * FROM api_keys WHERE providerId = :providerId AND isEnabled = 1 ORDER BY createdAt ASC")
  suspend fun getEnabledKeysForProvider(providerId: String): List<ApiKeyEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertKey(key: ApiKeyEntity): Long

  @Update suspend fun updateKey(key: ApiKeyEntity)

  @Delete suspend fun deleteKey(key: ApiKeyEntity)

  @Query("DELETE FROM api_keys WHERE id = :id")
  suspend fun deleteKeyById(id: Long)
}

@Dao
interface AiModelDao {
  @Query("SELECT * FROM ai_models ORDER BY isFreeTier DESC, priorityOrder ASC, displayName ASC")
  fun observeAllModels(): Flow<List<AiModelEntity>>

  @Query("SELECT * FROM ai_models WHERE isEnabled = 1 ORDER BY isDefault DESC, isFreeTier DESC, priorityOrder ASC")
  suspend fun getEnabledModelsOrdered(): List<AiModelEntity>

  @Query("SELECT * FROM ai_models WHERE providerId = :providerId AND modelId = :modelId LIMIT 1")
  suspend fun findModel(providerId: String, modelId: String): AiModelEntity?

  @Query("SELECT COUNT(*) FROM ai_models")
  suspend fun getModelCount(): Int

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertModelsIgnore(models: List<AiModelEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertModel(model: AiModelEntity): Long

  @Update suspend fun updateModel(model: AiModelEntity)

  @Query("UPDATE ai_models SET isDefault = 0")
  suspend fun clearDefaultFlag()

  @Query("UPDATE ai_models SET isDefault = 1 WHERE id = :id")
  suspend fun setDefaultById(id: Long)

  @Query("UPDATE ai_models SET rateLimitedUntil = :untilMs, lastError = :reason WHERE id = :id")
  suspend fun markRateLimited(id: Long, untilMs: Long, reason: String?)

  @Query("UPDATE ai_models SET rateLimitedUntil = 0, lastError = NULL WHERE id = :id")
  suspend fun clearRateLimit(id: Long)

  @Query("DELETE FROM ai_models WHERE id = :id")
  suspend fun deleteModelById(id: Long)
}
