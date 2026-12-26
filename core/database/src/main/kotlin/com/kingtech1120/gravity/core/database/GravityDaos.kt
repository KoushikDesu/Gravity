package com.kingtech1120.gravity.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations WHERE isArchived = 0 ORDER BY isPinned DESC, updatedAtEpochMs DESC")
    fun observeActiveConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE isArchived = 0 AND title LIKE '%' || :query || '%' ORDER BY isPinned DESC, updatedAtEpochMs DESC")
    fun searchConversations(query: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun getById(id: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ConversationEntity)

    @Query("UPDATE conversations SET title = :title, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun rename(id: String, title: String, updatedAt: Long)

    @Query("UPDATE conversations SET isPinned = :pinned, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE conversations SET isArchived = :archived, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, updatedAt: Long)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestampEpochMs ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MessageEntity)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtEpochMs DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PermissionPolicyDao {
    @Query("SELECT * FROM permission_policies WHERE projectId = :projectId")
    fun observePolicy(projectId: String): Flow<PermissionPolicyEntity?>

    @Query("SELECT * FROM permission_policies WHERE projectId = :projectId")
    suspend fun getPolicy(projectId: String): PermissionPolicyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPolicy(entity: PermissionPolicyEntity)

    @Query("SELECT * FROM permission_audit_events WHERE projectId = :projectId ORDER BY timestampEpochMs DESC LIMIT 50")
    fun observeAuditEvents(projectId: String): Flow<List<PermissionAuditEventEntity>>

    @Query("SELECT * FROM permission_audit_events ORDER BY timestampEpochMs DESC LIMIT 100")
    fun observeAllAuditEvents(): Flow<List<PermissionAuditEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditEvent(entity: PermissionAuditEventEntity)
}

@Dao
interface ProviderAndModelDao {
    @Query("SELECT * FROM provider_configs ORDER BY priority ASC, name ASC")
    fun observeProviders(): Flow<List<ProviderConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProvider(entity: ProviderConfigEntity)

    @Query("DELETE FROM provider_configs WHERE id = :id")
    suspend fun deleteProvider(id: String)

    @Query("SELECT * FROM model_configs ORDER BY priorityOrder ASC")
    fun observeModels(): Flow<List<ModelConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModel(entity: ModelConfigEntity)

    @Query("DELETE FROM model_configs WHERE id = :id")
    suspend fun deleteModel(id: String)

    @Query("DELETE FROM model_configs WHERE providerId = :providerId")
    suspend fun deleteModelsForProvider(providerId: String)
}

@Dao
interface MemoryAndSkillDao {
    @Query("SELECT * FROM memory_metadata ORDER BY isPinned DESC, createdAtEpochMs DESC")
    fun observeMemories(): Flow<List<MemoryMetadataEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(entity: MemoryMetadataEntity)

    @Query("UPDATE memory_metadata SET isPinned = :pinned, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun setMemoryPinned(id: String, pinned: Boolean, updatedAt: Long)

    @Query("DELETE FROM memory_metadata WHERE id = :id")
    suspend fun deleteMemory(id: String)

    @Query("DELETE FROM memory_metadata WHERE scope = 'GLOBAL'")
    suspend fun clearGlobalMemories()

    @Query("DELETE FROM memory_metadata WHERE scope = 'PROJECT' AND projectId = :projectId")
    suspend fun clearProjectMemories(projectId: String)

    @Query("SELECT * FROM skill_metadata ORDER BY isBuiltIn DESC, name ASC")
    fun observeSkills(): Flow<List<SkillMetadataEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkill(entity: SkillMetadataEntity)

    @Query("DELETE FROM skill_metadata WHERE id = :id")
    suspend fun deleteSkill(id: String)
}

@Dao
interface BoardTaskDao {
    @Query("SELECT * FROM board_tasks ORDER BY createdAtEpochMs DESC")
    fun observeTasks(): Flow<List<BoardTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(entity: BoardTaskEntity)

    @Query("DELETE FROM board_tasks WHERE id = :id")
    suspend fun deleteTask(id: String)

    @Query("DELETE FROM board_tasks WHERE status IN ('COMPLETED', 'CANCELLED', 'FAILED')")
    suspend fun clearFinished()
}

@Dao
interface McpAndIntegrationDao {
    @Query("SELECT * FROM mcp_servers ORDER BY name ASC")
    fun observeMcpServers(): Flow<List<McpServerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMcpServer(entity: McpServerEntity)

    @Query("DELETE FROM mcp_servers WHERE id = :id")
    suspend fun deleteMcpServer(id: String)

    @Query("SELECT * FROM http_integrations ORDER BY name ASC")
    fun observeHttpIntegrations(): Flow<List<HttpIntegrationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHttpIntegration(entity: HttpIntegrationEntity)

    @Query("DELETE FROM http_integrations WHERE id = :id")
    suspend fun deleteHttpIntegration(id: String)
}
