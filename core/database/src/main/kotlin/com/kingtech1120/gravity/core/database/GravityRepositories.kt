package com.kingtech1120.gravity.core.database

import com.kingtech1120.gravity.core.model.AgentRole
import com.kingtech1120.gravity.core.model.ApprovalRequest
import com.kingtech1120.gravity.core.model.AutonomyMode
import com.kingtech1120.gravity.core.model.BoardTaskItem
import com.kingtech1120.gravity.core.model.BoardTaskStatus
import com.kingtech1120.gravity.core.model.CodeDiffSnippet
import com.kingtech1120.gravity.core.model.Conversation
import com.kingtech1120.gravity.core.model.HttpIntegrationConfig
import com.kingtech1120.gravity.core.model.McpAuthType
import com.kingtech1120.gravity.core.model.McpConnectionStatus
import com.kingtech1120.gravity.core.model.McpServerDescriptor
import com.kingtech1120.gravity.core.model.McpTransportKind
import com.kingtech1120.gravity.core.model.MemoryEntry
import com.kingtech1120.gravity.core.model.MemoryImportance
import com.kingtech1120.gravity.core.model.MemoryScope
import com.kingtech1120.gravity.core.model.Message
import com.kingtech1120.gravity.core.model.MessageRole
import com.kingtech1120.gravity.core.model.ModelConfig
import com.kingtech1120.gravity.core.model.OperationRisk
import com.kingtech1120.gravity.core.model.PermissionAuditEvent
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionPreset
import com.kingtech1120.gravity.core.model.PermissionScope
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.model.Project
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import com.kingtech1120.gravity.core.model.ProviderConfig
import com.kingtech1120.gravity.core.model.ProviderHealth
import com.kingtech1120.gravity.core.model.ProviderKind
import com.kingtech1120.gravity.core.model.SkillCategory
import com.kingtech1120.gravity.core.model.SkillMetadata
import com.kingtech1120.gravity.core.model.SkillSource
import com.kingtech1120.gravity.core.model.ThinkingStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val dbJson = Json { ignoreUnknownKeys = true }

@Singleton
class ConversationRepository @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
) {
    fun observeConversations(query: String = ""): Flow<List<Conversation>> {
        val source = if (query.isBlank()) {
            conversationDao.observeActiveConversations()
        } else {
            conversationDao.searchConversations(query.trim())
        }
        return source.map { list -> list.map { it.toDomain() } }
    }

    fun observeMessages(conversationId: String): Flow<List<Message>> =
        messageDao.observeMessages(conversationId).map { list -> list.map { it.toDomain() } }

    suspend fun createConversation(title: String = "New conversation", projectId: String? = null): Conversation {
        val now = System.currentTimeMillis()
        val conv = Conversation(
            id = UUID.randomUUID().toString(),
            title = title,
            projectId = projectId,
            isPinned = false,
            isArchived = false,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        )
        conversationDao.upsert(conv.toEntity())
        return conv
    }

    suspend fun renameConversation(id: String, newTitle: String) {
        conversationDao.rename(id, newTitle.trim().ifEmpty { "Untitled" }, System.currentTimeMillis())
    }

    suspend fun setPinned(id: String, pinned: Boolean) {
        conversationDao.setPinned(id, pinned, System.currentTimeMillis())
    }

    suspend fun archiveConversation(id: String) {
        conversationDao.setArchived(id, true, System.currentTimeMillis())
    }

    suspend fun deleteConversation(id: String) {
        conversationDao.deleteById(id)
    }

    suspend fun addMessage(message: Message) {
        messageDao.upsert(message.toEntity())
        val existing = conversationDao.getById(message.conversationId)
        if (existing != null) {
            val updatedTitle = if (existing.title == "New conversation" && message.role == MessageRole.USER) {
                message.content.trim().take(42).ifEmpty { existing.title }
            } else {
                existing.title
            }
            conversationDao.rename(
                id = existing.id,
                title = updatedTitle,
                updatedAt = message.timestampEpochMs,
            )
        }
    }
}

@Singleton
class ProjectRepository @Inject constructor(
    private val projectDao: ProjectDao,
) {
    fun observeProjects(): Flow<List<Project>> =
        projectDao.observeProjects().map { list -> list.map { it.toDomain() } }

    suspend fun getProject(id: String): Project? = projectDao.getById(id)?.toDomain()

    suspend fun saveProject(project: Project) {
        projectDao.upsert(project.toEntity())
    }

    suspend fun deleteProject(id: String) {
        projectDao.deleteById(id)
    }
}

@Singleton
class PermissionRepository @Inject constructor(
    private val dao: PermissionPolicyDao,
) {
    fun observePolicy(projectId: String): Flow<PermissionPolicy> =
        dao.observePolicy(projectId).map { entity ->
            entity?.toDomain() ?: PermissionPolicy(projectId = projectId)
        }

    suspend fun savePolicy(policy: PermissionPolicy) {
        dao.upsertPolicy(policy.toEntity())
    }

    fun observeAuditEvents(projectId: String): Flow<List<PermissionAuditEvent>> =
        dao.observeAuditEvents(projectId).map { list -> list.map { it.toDomain() } }

    fun observeAllAuditEvents(): Flow<List<PermissionAuditEvent>> =
        dao.observeAllAuditEvents().map { list -> list.map { it.toDomain() } }

    suspend fun recordAuditEvent(event: PermissionAuditEvent) {
        dao.insertAuditEvent(event.toEntity())
    }
}

@Singleton
class ProviderRepository @Inject constructor(
    private val dao: ProviderAndModelDao,
) {
    fun observeProviders(): Flow<List<ProviderConfig>> =
        dao.observeProviders().map { list -> list.map { it.toDomain() } }

    suspend fun saveProvider(config: ProviderConfig) {
        dao.upsertProvider(config.toEntity())
    }

    suspend fun deleteProvider(id: String) {
        dao.deleteModelsForProvider(id)
        dao.deleteProvider(id)
    }

    fun observeModels(): Flow<List<ModelConfig>> =
        dao.observeModels().map { list -> list.map { it.toDomain() } }

    suspend fun saveModel(model: ModelConfig) {
        dao.upsertModel(model.toEntity())
    }

    suspend fun deleteModel(id: String) {
        dao.deleteModel(id)
    }

    suspend fun saveAllProviders(providers: List<ProviderConfig>) {
        providers.forEachIndexed { idx, p ->
            dao.upsertProvider(p.copy(priority = idx).toEntity())
        }
    }

    suspend fun saveAllModelsForProvider(models: List<ModelConfig>) {
        models.forEachIndexed { idx, m ->
            dao.upsertModel(m.copy(priorityOrder = idx).toEntity())
        }
    }
}

@Singleton
class MemoryAndSkillRepository @Inject constructor(
    private val dao: MemoryAndSkillDao,
) {
    fun observeMemories(): Flow<List<MemoryEntry>> =
        dao.observeMemories().map { list -> list.map { it.toDomain() } }

    suspend fun saveMemory(entry: MemoryEntry) {
        dao.upsertMemory(entry.toEntity())
    }

    suspend fun setMemoryPinned(id: String, pinned: Boolean) {
        dao.setMemoryPinned(id, pinned, System.currentTimeMillis())
    }

    suspend fun deleteMemory(id: String) {
        dao.deleteMemory(id)
    }

    suspend fun clearGlobalMemories() {
        dao.clearGlobalMemories()
    }

    suspend fun clearProjectMemories(projectId: String) {
        dao.clearProjectMemories(projectId)
    }

    fun observeSkills(): Flow<List<SkillMetadata>> =
        dao.observeSkills().map { list -> list.map { it.toDomain() } }

    suspend fun saveSkill(skill: SkillMetadata) {
        dao.upsertSkill(skill.toEntity())
    }

    suspend fun deleteSkill(id: String) {
        dao.deleteSkill(id)
    }
}

@Singleton
class TaskBoardRepository @Inject constructor(
    private val dao: BoardTaskDao,
) {
    fun observeTasks(): Flow<List<BoardTaskItem>> =
        dao.observeTasks().map { list -> list.map { it.toDomain() } }

    suspend fun saveTask(task: BoardTaskItem) {
        dao.upsertTask(task.toEntity())
    }

    suspend fun deleteTask(id: String) {
        dao.deleteTask(id)
    }

    suspend fun clearFinished() {
        dao.clearFinished()
    }
}

@Singleton
class IntegrationConfigRepository @Inject constructor(
    private val dao: McpAndIntegrationDao,
) {
    fun observeMcpServers(): Flow<List<McpServerDescriptor>> =
        dao.observeMcpServers().map { list -> list.map { it.toDomain() } }

    suspend fun saveMcpServer(server: McpServerDescriptor) {
        dao.upsertMcpServer(server.toEntity())
    }

    suspend fun deleteMcpServer(id: String) {
        dao.deleteMcpServer(id)
    }

    fun observeHttpIntegrations(): Flow<List<HttpIntegrationConfig>> =
        dao.observeHttpIntegrations().map { list -> list.map { it.toDomain() } }

    suspend fun saveHttpIntegration(config: HttpIntegrationConfig) {
        dao.upsertHttpIntegration(config.toEntity())
    }

    suspend fun deleteHttpIntegration(id: String) {
        dao.deleteHttpIntegration(id)
    }
}

// --- Mappers ---

private fun ConversationEntity.toDomain() = Conversation(
    id = id,
    title = title,
    projectId = projectId,
    isPinned = isPinned,
    isArchived = isArchived,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

private fun Conversation.toEntity() = ConversationEntity(
    id = id,
    title = title,
    projectId = projectId,
    isPinned = isPinned,
    isArchived = isArchived,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

private fun MessageEntity.toDomain() = Message(
    id = id,
    conversationId = conversationId,
    role = runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.ASSISTANT),
    content = content,
    timestampEpochMs = timestampEpochMs,
    elapsedLabel = elapsedLabel,
    statusBadge = statusBadge,
    thinkingSteps = thinkingStepsJson?.let { runCatching { dbJson.decodeFromString<List<ThinkingStep>>(it) }.getOrNull() }.orEmpty(),
    codeSnippet = codeSnippetJson?.let { runCatching { dbJson.decodeFromString<CodeDiffSnippet>(it) }.getOrNull() },
    pendingApproval = pendingApprovalJson?.let { runCatching { dbJson.decodeFromString<ApprovalRequest>(it) }.getOrNull() },
    isMockOrPlaceholder = isMockOrPlaceholder,
)

private fun Message.toEntity() = MessageEntity(
    id = id,
    conversationId = conversationId,
    role = role.name,
    content = content,
    timestampEpochMs = timestampEpochMs,
    elapsedLabel = elapsedLabel,
    statusBadge = statusBadge,
    thinkingStepsJson = if (thinkingSteps.isEmpty()) null else dbJson.encodeToString(thinkingSteps),
    codeSnippetJson = codeSnippet?.let { dbJson.encodeToString(it) },
    pendingApprovalJson = pendingApproval?.let { dbJson.encodeToString(it) },
    isMockOrPlaceholder = isMockOrPlaceholder,
)

private fun ProjectEntity.toDomain() = Project(
    id = id,
    name = name,
    description = description,
    relativePath = relativePath,
    currentBranch = currentBranch,
    privacyMode = runCatching { ProjectPrivacyMode.valueOf(privacyMode) }.getOrDefault(ProjectPrivacyMode.STANDARD),
    autonomyMode = runCatching { AutonomyMode.valueOf(autonomyMode) }.getOrDefault(AutonomyMode.STANDARD),
    activeAgentStatus = activeAgentStatus,
    lastActivityLabel = lastActivityLabel,
    recentChangesSummary = recentChangesSummary,
    updatedAtEpochMs = updatedAtEpochMs,
)

private fun Project.toEntity() = ProjectEntity(
    id = id,
    name = name,
    description = description,
    relativePath = relativePath,
    currentBranch = currentBranch,
    privacyMode = privacyMode.name,
    autonomyMode = autonomyMode.name,
    activeAgentStatus = activeAgentStatus,
    lastActivityLabel = lastActivityLabel,
    recentChangesSummary = recentChangesSummary,
    updatedAtEpochMs = updatedAtEpochMs,
)

private fun PermissionPolicyEntity.toDomain(): PermissionPolicy {
    val presetEnum = runCatching { PermissionPreset.valueOf(preset) }.getOrDefault(PermissionPreset.STANDARD_DEVELOPMENT)
    val scopes = runCatching { dbJson.decodeFromString<Map<PermissionType, PermissionScope>>(toolScopesJson) }
        .getOrElse { PermissionPolicy.defaultToolScopes(presetEnum) }
    return PermissionPolicy(
        projectId = projectId,
        autonomyMode = runCatching { AutonomyMode.valueOf(autonomyMode) }.getOrDefault(AutonomyMode.STANDARD),
        privacyMode = runCatching { ProjectPrivacyMode.valueOf(privacyMode) }.getOrDefault(ProjectPrivacyMode.STANDARD),
        preset = presetEnum,
        toolScopes = scopes,
        allowedDirectories = runCatching { dbJson.decodeFromString<List<String>>(allowedDirectoriesJson) }.getOrDefault(emptyList()),
        allowedCommandCategories = runCatching { dbJson.decodeFromString<List<String>>(allowedCommandCategoriesJson) }.getOrDefault(listOf("build", "test", "lint")),
        allowedNetworkDomains = runCatching { dbJson.decodeFromString<List<String>>(allowedNetworkDomainsJson) }.getOrDefault(emptyList()),
        maxResourceUsageMb = maxResourceUsageMb,
        maxApiCostUsd = maxApiCostUsd,
    )
}

private fun PermissionPolicy.toEntity() = PermissionPolicyEntity(
    projectId = projectId,
    autonomyMode = autonomyMode.name,
    privacyMode = privacyMode.name,
    preset = preset.name,
    toolScopesJson = dbJson.encodeToString(toolScopes),
    allowedDirectoriesJson = dbJson.encodeToString(allowedDirectories),
    allowedCommandCategoriesJson = dbJson.encodeToString(allowedCommandCategories),
    allowedNetworkDomainsJson = dbJson.encodeToString(allowedNetworkDomains),
    maxResourceUsageMb = maxResourceUsageMb,
    maxApiCostUsd = maxApiCostUsd,
)

private fun PermissionAuditEventEntity.toDomain() = PermissionAuditEvent(
    id = id,
    projectId = projectId,
    permissionType = runCatching { PermissionType.valueOf(permissionType) }.getOrDefault(PermissionType.TERMINAL_COMMAND),
    actionSummary = actionSummary,
    decision = decision,
    risk = runCatching { OperationRisk.valueOf(risk) }.getOrDefault(OperationRisk.MEDIUM),
    timestampEpochMs = timestampEpochMs,
)

private fun PermissionAuditEvent.toEntity() = PermissionAuditEventEntity(
    id = id,
    projectId = projectId,
    permissionType = permissionType.name,
    actionSummary = actionSummary,
    decision = decision,
    risk = risk.name,
    timestampEpochMs = timestampEpochMs,
)

private fun ProviderConfigEntity.toDomain() = ProviderConfig(
    id = id,
    name = name,
    providerKind = runCatching { ProviderKind.valueOf(providerKind) }.getOrDefault(ProviderKind.OPENAI_COMPATIBLE),
    endpointUrl = endpointUrl,
    keyLabel = keyLabel,
    maskedKey = maskedKey,
    priority = priority,
    isEnabled = isEnabled,
    health = runCatching { ProviderHealth.valueOf(health) }.getOrDefault(ProviderHealth.READY),
    isLocalOnly = isLocalOnly,
    approvedForPrivateProjects = approvedForPrivateProjects,
    monthlyLimitUsd = monthlyLimitUsd,
    monthlyTokenLimit = monthlyTokenLimit,
    cooldownUntilEpochMs = cooldownUntilEpochMs,
)

private fun ProviderConfig.toEntity() = ProviderConfigEntity(
    id = id,
    name = name,
    providerKind = providerKind.name,
    endpointUrl = endpointUrl,
    keyLabel = keyLabel,
    maskedKey = maskedKey,
    priority = priority,
    isEnabled = isEnabled,
    health = health.name,
    isLocalOnly = isLocalOnly,
    approvedForPrivateProjects = approvedForPrivateProjects,
    monthlyLimitUsd = monthlyLimitUsd,
    monthlyTokenLimit = monthlyTokenLimit,
    cooldownUntilEpochMs = cooldownUntilEpochMs,
)

private fun ModelConfigEntity.toDomain() = ModelConfig(
    id = id,
    providerId = providerId,
    displayName = displayName,
    contextWindowLabel = contextWindowLabel,
    supportsTools = supportsTools,
    supportsVision = supportsVision,
    priorityOrder = priorityOrder,
    health = runCatching { ProviderHealth.valueOf(health) }.getOrDefault(ProviderHealth.READY),
)

private fun ModelConfig.toEntity() = ModelConfigEntity(
    id = id,
    providerId = providerId,
    displayName = displayName,
    contextWindowLabel = contextWindowLabel,
    supportsTools = supportsTools,
    supportsVision = supportsVision,
    priorityOrder = priorityOrder,
    health = health.name,
)

private fun MemoryMetadataEntity.toDomain() = MemoryEntry(
    id = id,
    title = title,
    content = content,
    scope = runCatching { MemoryScope.valueOf(scope) }.getOrDefault(MemoryScope.PROJECT),
    importance = runCatching { MemoryImportance.valueOf(importance) }.getOrDefault(MemoryImportance.NORMAL),
    category = category,
    projectId = projectId,
    isPrivateIsolated = isPrivateIsolated,
    isPinned = isPinned,
    embeddingRef = embeddingRef,
    createdAtLabel = createdAtLabel,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

private fun MemoryEntry.toEntity() = MemoryMetadataEntity(
    id = id,
    title = title,
    content = content,
    scope = scope.name,
    importance = importance.name,
    category = category,
    projectId = projectId,
    isPrivateIsolated = isPrivateIsolated,
    isPinned = isPinned,
    embeddingRef = embeddingRef,
    createdAtLabel = createdAtLabel,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

private fun SkillMetadataEntity.toDomain() = SkillMetadata(
    id = id,
    name = name,
    description = description,
    instructions = instructions,
    version = version,
    category = runCatching { SkillCategory.valueOf(category) }.getOrDefault(SkillCategory.GENERAL),
    requiredCapabilities = runCatching { dbJson.decodeFromString<List<String>>(requiredCapabilitiesJson) }.getOrDefault(emptyList()),
    requiredPermissions = runCatching { dbJson.decodeFromString<List<PermissionType>>(requiredPermissionsJson) }.getOrDefault(emptyList()),
    source = runCatching { SkillSource.valueOf(source) }.getOrDefault(SkillSource.BUILT_IN),
    isEnabled = isEnabled,
    isBuiltIn = isBuiltIn,
)

private fun SkillMetadata.toEntity() = SkillMetadataEntity(
    id = id,
    name = name,
    description = description,
    instructions = instructions,
    version = version,
    category = category.name,
    requiredCapabilitiesJson = dbJson.encodeToString(requiredCapabilities),
    requiredPermissionsJson = dbJson.encodeToString(requiredPermissions),
    source = source.name,
    isEnabled = isEnabled,
    isBuiltIn = isBuiltIn,
)

private fun BoardTaskEntity.toDomain() = BoardTaskItem(
    id = id,
    parentTaskId = parentTaskId,
    projectId = projectId,
    title = title,
    description = description,
    assignedRole = runCatching { AgentRole.valueOf(assignedRole) }.getOrDefault(AgentRole.LEAD),
    status = runCatching { BoardTaskStatus.valueOf(status) }.getOrDefault(BoardTaskStatus.PENDING),
    dependencyIds = runCatching { dbJson.decodeFromString<List<String>>(dependencyIdsJson) }.getOrDefault(emptyList()),
    findings = findings,
    progressSummary = progressSummary,
    result = result,
    errorDetail = errorDetail,
    recommendation = recommendation,
    depth = depth,
    estimatedTokensUsed = estimatedTokensUsed,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

private fun McpServerEntity.toDomain() = McpServerDescriptor(
    id = id,
    name = name,
    transport = runCatching { McpTransportKind.valueOf(transport) }.getOrDefault(McpTransportKind.STREAMABLE_HTTP),
    endpointOrCommand = endpointOrCommand,
    authType = runCatching { McpAuthType.valueOf(authType) }.getOrDefault(McpAuthType.NONE),
    authHeaderName = authHeaderName,
    timeoutSeconds = timeoutSeconds,
    isEnabled = isEnabled,
    isTrustedForPrivateProjects = isTrustedForPrivateProjects,
    connectionStatus = runCatching { McpConnectionStatus.valueOf(connectionStatus) }.getOrDefault(McpConnectionStatus.DISCONNECTED),
    lastError = lastError,
)

private fun McpServerDescriptor.toEntity() = McpServerEntity(
    id = id,
    name = name,
    transport = transport.name,
    endpointOrCommand = endpointOrCommand,
    authType = authType.name,
    authHeaderName = authHeaderName,
    timeoutSeconds = timeoutSeconds,
    isEnabled = isEnabled,
    isTrustedForPrivateProjects = isTrustedForPrivateProjects,
    connectionStatus = connectionStatus.name,
    lastError = lastError,
)

private fun HttpIntegrationEntity.toDomain() = HttpIntegrationConfig(
    id = id,
    name = name,
    baseUrl = baseUrl,
    authType = runCatching { McpAuthType.valueOf(authType) }.getOrDefault(McpAuthType.NONE),
    authHeaderName = authHeaderName,
    timeoutSeconds = timeoutSeconds,
    isEnabled = isEnabled,
    isTrustedForPrivateProjects = isTrustedForPrivateProjects,
)

private fun HttpIntegrationConfig.toEntity() = HttpIntegrationEntity(
    id = id,
    name = name,
    baseUrl = baseUrl,
    authType = authType.name,
    authHeaderName = authHeaderName,
    timeoutSeconds = timeoutSeconds,
    isEnabled = isEnabled,
    isTrustedForPrivateProjects = isTrustedForPrivateProjects,
)

private fun BoardTaskItem.toEntity() = BoardTaskEntity(
    id = id,
    parentTaskId = parentTaskId,
    projectId = projectId,
    title = title,
    description = description,
    assignedRole = assignedRole.name,
    status = status.name,
    dependencyIdsJson = dbJson.encodeToString(dependencyIds),
    findings = findings,
    progressSummary = progressSummary,
    result = result,
    errorDetail = errorDetail,
    recommendation = recommendation,
    depth = depth,
    estimatedTokensUsed = estimatedTokensUsed,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)
