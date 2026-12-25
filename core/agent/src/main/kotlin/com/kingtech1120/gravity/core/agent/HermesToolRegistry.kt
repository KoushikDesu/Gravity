package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.AgentTaskStatus
import com.kingtech1120.gravity.core.model.CriticalOperation
import com.kingtech1120.gravity.core.model.OperationRisk
import com.kingtech1120.gravity.core.model.PermissionAuditEvent
import com.kingtech1120.gravity.core.model.PermissionDecision
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.model.ToolInvocationRecord
import com.kingtech1120.gravity.core.security.PermissionEvaluator
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HermesToolRegistry @Inject constructor(
    private val permissionEvaluator: PermissionEvaluator,
    private val permissionRepository: PermissionRepository,
    private val preferencesDataSource: GravityPreferencesDataSource,
) : ToolRegistry, ToolExecutor {

    private val toolDefinitions = mapOf(
        "file_read" to Pair(PermissionType.FILE_READ, OperationRisk.LOW),
        "search_files" to Pair(PermissionType.FOLDER_ACCESS, OperationRisk.LOW),
        "file_edit" to Pair(PermissionType.FILE_EDIT, OperationRisk.MEDIUM),
        "terminal_exec" to Pair(PermissionType.TERMINAL_COMMAND, OperationRisk.HIGH),
        "network_fetch" to Pair(PermissionType.NETWORK_REQUEST, OperationRisk.HIGH),
        "git_status" to Pair(PermissionType.GIT_OPERATION, OperationRisk.LOW),
        "memory_query" to Pair(PermissionType.MEMORY_READ_WRITE, OperationRisk.LOW),
        "skill_run" to Pair(PermissionType.SKILL_INSTALL, OperationRisk.MEDIUM),
        "subagent_spawn" to Pair(PermissionType.SUBAGENT_CREATE, OperationRisk.MEDIUM),
        "mcp_call" to Pair(PermissionType.NETWORK_REQUEST, OperationRisk.HIGH),
    )

    override fun listAvailableToolIds(): List<String> = listOf("chat_stream", "models_list")

    override fun isToolAvailable(toolId: String): Boolean = toolId in listAvailableToolIds()

    override suspend fun executeTool(
        toolId: String,
        arguments: Map<String, String>,
        policy: PermissionPolicy,
    ): Result<ToolInvocationRecord> {
        val (permType, risk) = toolDefinitions[toolId]
            ?: return Result.failure(IllegalArgumentException("Unsupported tool: $toolId"))

        val prefs = preferencesDataSource.preferences.first()
        val critical = detectCriticalOperation(toolId, arguments)
        val decision = permissionEvaluator.evaluate(
            globalAutonomyCap = prefs.globalAutonomyCap,
            policy = policy,
            permissionType = permType,
            risk = risk,
            criticalOperation = critical,
        )

        val now = System.currentTimeMillis()
        val record = ToolInvocationRecord(
            id = UUID.randomUUID().toString(),
            toolName = toolId,
            arguments = arguments,
            executionScope = "project:${policy.projectId}",
            permissionType = permType,
            risk = risk,
            status = when (decision) {
                is PermissionDecision.Allowed -> AgentTaskStatus.EXECUTING
                is PermissionDecision.RequiresApproval -> AgentTaskStatus.WAITING_FOR_APPROVAL
                is PermissionDecision.Denied -> AgentTaskStatus.CANCELLED
            },
            timestampEpochMs = now,
        )

        val redactedArgs = record.redactedArguments().entries.joinToString(", ") { "${it.key}=${it.value}" }
        permissionRepository.recordAuditEvent(
            PermissionAuditEvent(
                id = UUID.randomUUID().toString(),
                projectId = policy.projectId,
                permissionType = permType,
                actionSummary = "$toolId($redactedArgs)".take(140),
                decision = when (decision) {
                    is PermissionDecision.Allowed -> "Allowed"
                    is PermissionDecision.RequiresApproval -> "Approval required"
                    is PermissionDecision.Denied -> "Denied"
                },
                risk = risk,
                timestampEpochMs = now,
            ),
        )

        return when (decision) {
            is PermissionDecision.Denied -> Result.failure(SecurityException(decision.reason))
            is PermissionDecision.RequiresApproval -> Result.failure(IllegalStateException(decision.reason))
            is PermissionDecision.Allowed -> Result.success(
                record.copy(
                    status = AgentTaskStatus.COMPLETED,
                    resultSummary = "Evaluated and permitted; execution bridge pending Phase 3.",
                ),
            )
        }
    }

    private fun detectCriticalOperation(toolId: String, arguments: Map<String, String>): CriticalOperation? {
        val combined = arguments.values.joinToString(" ").lowercase()
        return when {
            combined.contains("api_key") || combined.contains("keystore") -> CriticalOperation.ACCESS_CREDENTIALS
            combined.contains("rm -rf") || combined.contains("format") -> CriticalOperation.SYSTEM_DESTRUCTIVE_COMMAND
            toolId == "git_status" && combined.contains("push --force") -> CriticalOperation.PUSH_PROTECTED_BRANCH
            else -> null
        }
    }
}
