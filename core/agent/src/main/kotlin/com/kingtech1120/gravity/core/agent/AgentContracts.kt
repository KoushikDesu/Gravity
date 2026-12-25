package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.AgentEvent
import com.kingtech1120.gravity.core.model.AgentTask
import com.kingtech1120.gravity.core.model.ApprovalResult
import com.kingtech1120.gravity.core.model.MemoryEntry
import com.kingtech1120.gravity.core.model.MemoryScope
import com.kingtech1120.gravity.core.model.ModelConfig
import com.kingtech1120.gravity.core.model.ModelRoutingConfig
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import com.kingtech1120.gravity.core.model.ProviderConfig
import com.kingtech1120.gravity.core.model.SkillMetadata
import com.kingtech1120.gravity.core.model.TaskType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class AgentRequest(
    val conversationId: String,
    val projectId: String?,
    val prompt: String,
    val taskType: TaskType = TaskType.CODING,
    val policy: PermissionPolicy,
)

data class AgentResponse(
    val taskId: String,
    val text: String,
    val modelUsed: String,
    val providerUsed: String,
    val isRuntimeConnected: Boolean,
)

interface AgentSession {
    val taskId: String
    val events: Flow<AgentEvent>
    suspend fun submitApproval(result: ApprovalResult)
    suspend fun pause()
    suspend fun resume()
    suspend fun cancel(reason: String = "Cancelled by user")
}

interface AgentRuntime {
    val runtimeName: String
    val isConnected: Boolean
    suspend fun startSession(request: AgentRequest): AgentSession
}

interface ToolRegistry {
    fun listAvailableToolIds(): List<String>
}

interface ToolExecutor {
    suspend fun executeTool(
        toolId: String,
        arguments: Map<String, String>,
        policy: PermissionPolicy,
    ): Result<String>
}

interface ModelRouter {
    suspend fun selectModel(
        taskType: TaskType,
        privacyMode: ProjectPrivacyMode,
        routingConfig: ModelRoutingConfig,
        providers: List<ProviderConfig>,
        models: List<ModelConfig>,
    ): ModelConfig?
}

interface MemoryRepository {
    fun observeMemories(scope: MemoryScope?, projectId: String?): Flow<List<MemoryEntry>>
    suspend fun storeMemory(entry: MemoryEntry)
    suspend fun deleteMemory(id: String)
}

interface SkillRegistry {
    fun observeSkills(): Flow<List<SkillMetadata>>
    suspend fun setSkillEnabled(skillId: String, enabled: Boolean)
}

interface ExecutionEnvironment {
    val environmentName: String
    val isAvailable: Boolean
    suspend fun runCommand(command: String, workingDirectory: String): Result<String>
}

interface TaskCoordinator {
    val activeTask: StateFlow<AgentTask?>
    suspend fun pauseActiveTask()
    suspend fun resumeActiveTask()
    suspend fun stopActiveTask()
}
