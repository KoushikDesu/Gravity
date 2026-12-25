package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AgentRole(
    val displayName: String,
    val summary: String,
    val preferredTaskType: TaskType,
) {
    LEAD("Gravity Lead", "Coordinates tasks, assigns specialists, and synthesizes final results.", TaskType.PLANNING),
    ARCHITECT("Architect", "Plans system architecture, module boundaries, and data contracts.", TaskType.PLANNING),
    DEVELOPER("Developer", "Implements clean, idiomatic code changes.", TaskType.CODING),
    DEBUGGER("Debugger", "Investigates stack traces, root causes, and edge cases.", TaskType.DEBUGGING),
    REVIEWER("Reviewer", "Audits diffs for correctness, security, and maintainability.", TaskType.REVIEW),
    TESTER("Tester", "Designs and evaluates unit, integration, and regression tests.", TaskType.CODING),
    RESEARCH("Research", "Researches documentation, APIs, and large codebases.", TaskType.LARGE_CONTEXT),
    DOCUMENTATION("Documentation", "Writes concise specifications, changelogs, and guides.", TaskType.QUICK_CHAT),
}

@Serializable
enum class BoardTaskStatus(val displayName: String) {
    PENDING("Pending"),
    ASSIGNED("Assigned"),
    RUNNING("Running"),
    WAITING_FOR_APPROVAL("Waiting for approval"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled"),
}

@Serializable
data class BoardTaskItem(
    val id: String,
    val parentTaskId: String? = null,
    val projectId: String = "default",
    val title: String,
    val description: String = "",
    val assignedRole: AgentRole = AgentRole.LEAD,
    val status: BoardTaskStatus = BoardTaskStatus.PENDING,
    val dependencyIds: List<String> = emptyList(),
    val findings: String = "",
    val progressSummary: String = "",
    val result: String = "",
    val errorDetail: String? = null,
    val recommendation: String = "",
    val depth: Int = 0,
    val estimatedTokensUsed: Int = 0,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long = createdAtEpochMs,
)

@Serializable
data class AgentAssignment(
    val taskId: String,
    val role: AgentRole,
    val objective: String,
    val depth: Int,
)

@Serializable
data class AgentResult(
    val taskId: String,
    val role: AgentRole,
    val success: Boolean,
    val output: String,
    val findings: String = "",
    val estimatedTokens: Int = 0,
    val errorDetail: String? = null,
)

@Serializable
data class AgentMessage(
    val id: String,
    val fromRole: AgentRole,
    val toRole: AgentRole,
    val taskId: String,
    val content: String,
    val timestampEpochMs: Long,
)

@Serializable
data class AgentExecutionPolicy(
    val multiAgentEnabled: Boolean = false,
    val maxConcurrentAgents: Int = 2,
    val maxDelegationDepth: Int = 2,
    val maxIterations: Int = 8,
    val tokenBudget: Int = 24_000,
    val taskTimeoutSeconds: Int = 120,
)

@Serializable
enum class InstructionFileKind(val fileName: String, val priorityOrder: Int) {
    GRAVITY_MD("GRAVITY.md", 1),
    AGENTS_MD("AGENTS.md", 2),
    CLAUDE_MD("CLAUDE.md", 3),
}

@Serializable
data class ProjectInstructionDocument(
    val kind: InstructionFileKind,
    val relativePath: String,
    val content: String,
    val depthFromRoot: Int = 0,
)
