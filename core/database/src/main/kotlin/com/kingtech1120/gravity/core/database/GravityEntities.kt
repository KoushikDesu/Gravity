package com.kingtech1120.gravity.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val projectId: String?,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("conversationId")],
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String,
    val content: String,
    val timestampEpochMs: Long,
    val elapsedLabel: String?,
    val statusBadge: String?,
    val thinkingStepsJson: String?,
    val codeSnippetJson: String?,
    val pendingApprovalJson: String?,
    val isMockOrPlaceholder: Boolean,
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val relativePath: String,
    val currentBranch: String,
    val privacyMode: String,
    val autonomyMode: String,
    val activeAgentStatus: String,
    val lastActivityLabel: String,
    val recentChangesSummary: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "project_settings")
data class ProjectSettingsEntity(
    @PrimaryKey val projectId: String,
    val subagentAllowed: Boolean,
    val backgroundExecutionAllowed: Boolean,
    val isolatedMemoryEnabled: Boolean,
    val dependencyInstallAllowed: Boolean,
    val gitPushAllowed: Boolean,
)

@Entity(tableName = "permission_policies")
data class PermissionPolicyEntity(
    @PrimaryKey val projectId: String,
    val autonomyMode: String,
    val privacyMode: String,
    val preset: String,
    val toolScopesJson: String,
    val allowedDirectoriesJson: String,
    val allowedCommandCategoriesJson: String,
    val allowedNetworkDomainsJson: String,
    val maxResourceUsageMb: Int,
    val maxApiCostUsd: Double,
)

@Entity(
    tableName = "permission_audit_events",
    indices = [Index("projectId"), Index("timestampEpochMs")],
)
data class PermissionAuditEventEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val permissionType: String,
    val actionSummary: String,
    val decision: String,
    val risk: String,
    val timestampEpochMs: Long,
)

@Entity(tableName = "provider_configs")
data class ProviderConfigEntity(
    @PrimaryKey val id: String,
    val name: String,
    val providerKind: String,
    val endpointUrl: String,
    val keyLabel: String,
    val maskedKey: String,
    val priority: Int,
    val isEnabled: Boolean,
    val health: String,
    val isLocalOnly: Boolean,
    val approvedForPrivateProjects: Boolean,
    val monthlyLimitUsd: Double?,
    val monthlyTokenLimit: Long?,
    val cooldownUntilEpochMs: Long,
)

@Entity(tableName = "model_configs")
data class ModelConfigEntity(
    @PrimaryKey val id: String,
    val providerId: String,
    val displayName: String,
    val contextWindowLabel: String,
    val supportsTools: Boolean,
    val supportsVision: Boolean,
    val priorityOrder: Int,
    val health: String,
)

@Entity(tableName = "agent_tasks")
data class AgentTaskEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val projectId: String?,
    val objective: String,
    val currentStepIndex: Int,
    val totalSteps: Int,
    val status: String,
    val modelName: String,
    val providerName: String,
    val tokenCount: Int,
    val estimatedCostUsd: Double,
    val elapsedSeconds: Int,
)

@Entity(
    tableName = "agent_activity_events",
    indices = [Index("taskId"), Index("timestampEpochMs")],
)
data class AgentActivityEventEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val eventType: String,
    val summary: String,
    val timestampEpochMs: Long,
)

@Entity(tableName = "memory_metadata")
data class MemoryMetadataEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val scope: String,
    val importance: String,
    val category: String,
    val projectId: String?,
    val isPrivateIsolated: Boolean,
    val isPinned: Boolean,
    val embeddingRef: String?,
    val createdAtLabel: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "skill_metadata")
data class SkillMetadataEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val instructions: String,
    val version: String,
    val category: String,
    val requiredCapabilitiesJson: String,
    val requiredPermissionsJson: String,
    val source: String,
    val isEnabled: Boolean,
    val isBuiltIn: Boolean,
)

@Entity(
    tableName = "board_tasks",
    indices = [Index("projectId"), Index("status")],
)
data class BoardTaskEntity(
    @PrimaryKey val id: String,
    val parentTaskId: String?,
    val projectId: String,
    val title: String,
    val description: String,
    val assignedRole: String,
    val status: String,
    val dependencyIdsJson: String,
    val findings: String,
    val progressSummary: String,
    val result: String,
    val errorDetail: String?,
    val recommendation: String,
    val depth: Int,
    val estimatedTokensUsed: Int,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "mcp_servers")
data class McpServerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val transport: String,
    val endpointOrCommand: String,
    val authType: String,
    val authHeaderName: String,
    val timeoutSeconds: Int,
    val isEnabled: Boolean,
    val isTrustedForPrivateProjects: Boolean,
    val connectionStatus: String,
    val lastError: String?,
)

@Entity(tableName = "http_integrations")
data class HttpIntegrationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val baseUrl: String,
    val authType: String,
    val authHeaderName: String,
    val timeoutSeconds: Int,
    val isEnabled: Boolean,
    val isTrustedForPrivateProjects: Boolean,
)

@Entity(tableName = "workspace_configs")
data class WorkspaceConfigEntity(
    @PrimaryKey val id: String,
    val treeUri: String?,
    val displayName: String,
    val status: String,
    val usedBytes: Long,
    val quotaBytes: Long,
)
