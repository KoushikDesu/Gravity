package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.database.ProviderRepository
import com.kingtech1120.gravity.core.database.TaskBoardRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.AgentAssignment
import com.kingtech1120.gravity.core.model.AgentExecutionPolicy
import com.kingtech1120.gravity.core.model.AgentResult
import com.kingtech1120.gravity.core.model.AgentRole
import com.kingtech1120.gravity.core.model.BoardTaskItem
import com.kingtech1120.gravity.core.model.BoardTaskStatus
import com.kingtech1120.gravity.core.model.McpPromptDescriptor
import com.kingtech1120.gravity.core.model.McpResourceDescriptor
import com.kingtech1120.gravity.core.model.McpServerDescriptor
import com.kingtech1120.gravity.core.model.McpToolDefinition
import com.kingtech1120.gravity.core.model.ModelExecutionContext
import com.kingtech1120.gravity.core.model.ModelRouteDecision
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface McpClientTransport {
    suspend fun connect(server: McpServerDescriptor): Result<Unit>
    suspend fun listTools(serverId: String): Result<List<McpToolDefinition>>
    suspend fun listResources(serverId: String): Result<List<McpResourceDescriptor>>
    suspend fun listPrompts(serverId: String): Result<List<McpPromptDescriptor>>
    suspend fun callTool(serverId: String, toolName: String, argumentsJson: String, policy: PermissionPolicy): Result<String>
    suspend fun disconnect(serverId: String)
}

interface AgentTaskBoard {
    suspend fun createTask(task: BoardTaskItem): Result<BoardTaskItem>
    suspend fun updateStatus(taskId: String, status: BoardTaskStatus, summary: String = "")
    suspend fun validateNoCycles(tasks: List<BoardTaskItem>): Boolean
}

@Singleton
class GravityAgentOrchestrator @Inject constructor(
    private val taskBoardRepository: TaskBoardRepository,
    private val modelRouter: IntelligentModelRouter,
    private val providerRepository: ProviderRepository,
    private val preferencesDataSource: GravityPreferencesDataSource,
) : AgentTaskBoard {

    override suspend fun createTask(task: BoardTaskItem): Result<BoardTaskItem> {
        val existing = taskBoardRepository.observeTasks().first()
        val candidateList = existing + task
        if (!validateNoCycles(candidateList)) {
            return Result.failure(IllegalArgumentException("Circular task dependency detected."))
        }
        taskBoardRepository.saveTask(task)
        return Result.success(task)
    }

    override suspend fun updateStatus(taskId: String, status: BoardTaskStatus, summary: String) {
        val existing = taskBoardRepository.observeTasks().first().firstOrNull { it.id == taskId } ?: return
        taskBoardRepository.saveTask(
            existing.copy(
                status = status,
                progressSummary = summary.ifBlank { existing.progressSummary },
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun validateNoCycles(tasks: List<BoardTaskItem>): Boolean {
        val byId = tasks.associateBy { it.id }
        val visiting = mutableSetOf<String>()
        val visited = mutableSetOf<String>()

        fun hasCycle(id: String): Boolean {
            if (id in visited) return false
            if (!visiting.add(id)) return true
            val deps = byId[id]?.dependencyIds.orEmpty()
            for (dep in deps) {
                if (hasCycle(dep)) return true
            }
            visiting.remove(id)
            visited.add(id)
            return false
        }

        return tasks.none { hasCycle(it.id) }
    }

    suspend fun canDelegate(
        assignment: AgentAssignment,
        policy: AgentExecutionPolicy,
        tokensUsedSoFar: Int,
    ): Result<Unit> {
        if (assignment.depth > policy.maxDelegationDepth) {
            return Result.failure(IllegalStateException("Delegation depth ${assignment.depth} exceeds max ${policy.maxDelegationDepth}."))
        }
        if (tokensUsedSoFar >= policy.tokenBudget) {
            return Result.failure(IllegalStateException("Token budget (${policy.tokenBudget}) exhausted."))
        }
        return Result.success(Unit)
    }

    suspend fun routeForRole(
        role: AgentRole,
        privacyMode: ProjectPrivacyMode,
    ): ModelRouteDecision? {
        val prefs = preferencesDataSource.preferences.first()
        val providers = providerRepository.observeProviders().first()
        return modelRouter.route(
            context = ModelExecutionContext(
                taskType = role.preferredTaskType,
                privacyMode = privacyMode,
            ),
            routingConfig = prefs.toModelRoutingConfig(),
            providers = providers,
        )
    }

    suspend fun cancelDelegatedTree(rootTaskId: String) {
        val all = taskBoardRepository.observeTasks().first()
        all.filter { it.id == rootTaskId || it.parentTaskId == rootTaskId }
            .filter { it.status == BoardTaskStatus.PENDING || it.status == BoardTaskStatus.ASSIGNED || it.status == BoardTaskStatus.RUNNING }
            .forEach { task ->
                taskBoardRepository.saveTask(
                    task.copy(
                        status = BoardTaskStatus.CANCELLED,
                        progressSummary = "Cancelled with parent task.",
                        updatedAtEpochMs = System.currentTimeMillis(),
                    ),
                )
            }
    }

    suspend fun createSampleDelegation(
        objective: String,
        role: AgentRole,
        projectId: String = "default",
    ): BoardTaskItem {
        val now = System.currentTimeMillis()
        val task = BoardTaskItem(
            id = "board-${UUID.randomUUID()}",
            projectId = projectId,
            title = objective.take(64),
            description = objective,
            assignedRole = role,
            status = BoardTaskStatus.ASSIGNED,
            progressSummary = "Assigned to ${role.displayName}",
            createdAtEpochMs = now,
        )
        taskBoardRepository.saveTask(task)
        return task
    }
}
