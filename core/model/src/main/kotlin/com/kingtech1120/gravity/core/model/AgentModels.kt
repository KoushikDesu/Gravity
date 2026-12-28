package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AgentTaskStatus(val displayName: String) {
    QUEUED("Queued"),
    STARTING("Starting"),
    RUNNING("Running"),
    PLANNING("Planning"),
    EXECUTING("Executing"),
    WAITING_FOR_APPROVAL("Waiting"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled"),
}

@Serializable
enum class AgentRuntimeStatus(val displayName: String) {
    DISCONNECTED("Disconnected"),
    CONNECTING("Connecting"),
    CONNECTED("Connected"),
    RECONNECTING("Reconnecting"),
    ERROR("Error"),
}

@Serializable
enum class AgentCapability(val displayName: String) {
    CHAT("Chat"),
    STREAMING("Streaming"),
    TOOL_CALLING("Tool calling"),
    SUBAGENTS("Subagents"),
    MEMORY("Persistent memory"),
    SKILLS("Skills"),
    MCP("MCP tools"),
    PAUSE_RESUME("Pause & resume"),
}

@Serializable
enum class AgentVerbosity(val displayName: String) {
    CONCISE("Concise"),
    BALANCED("Balanced"),
    DETAILED("Detailed"),
}

@Serializable
enum class ReasoningEffort(val displayName: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
}

@Serializable
data class AgentConfiguration(
    val systemInstructions: String = "",
    val maxIterations: Int = 12,
    val taskTimeoutSeconds: Int = 120,
    val verbosity: AgentVerbosity = AgentVerbosity.BALANCED,
    val reasoningEffort: ReasoningEffort = ReasoningEffort.MEDIUM,
    val streamingEnabled: Boolean = true,
    val debugLogging: Boolean = false,
)

@Serializable
data class RuntimeProfile(
    val id: String,
    val name: String,
    val serverUrl: String,
    val isTrustedForPrivateProjects: Boolean = false,
    val timeoutSeconds: Int = 60,
    val isActive: Boolean = false,
)

@Serializable
data class ThinkingStep(
    val id: String,
    val label: String,
    val detail: String = "",
    val status: AgentTaskStatus,
    val durationLabel: String = "",
)

@Serializable
data class SubagentActivity(
    val id: String,
    val name: String,
    val role: String,
    val status: AgentTaskStatus,
)

@Serializable
data class ToolInvocationRecord(
    val id: String,
    val toolName: String,
    val arguments: Map<String, String>,
    val executionScope: String,
    val permissionType: PermissionType,
    val risk: OperationRisk,
    val status: AgentTaskStatus,
    val resultSummary: String? = null,
    val errorDetail: String? = null,
    val timestampEpochMs: Long,
) {
    fun redactedArguments(): Map<String, String> = arguments.mapValues { (key, value) ->
        if (SENSITIVE_KEY_REGEX.containsMatchIn(key)) "[REDACTED]" else value
    }

    companion object {
        private val SENSITIVE_KEY_REGEX = Regex(
            "(key|token|secret|password|auth|credential|bearer)",
            RegexOption.IGNORE_CASE,
        )
    }
}

sealed interface AgentError {
    val message: String
    val isTransient: Boolean

    data class RuntimeUnavailable(override val message: String) : AgentError {
        override val isTransient: Boolean = true
    }
    data class ConnectionFailure(override val message: String) : AgentError {
        override val isTransient: Boolean = true
    }
    data class AuthenticationFailure(override val message: String) : AgentError {
        override val isTransient: Boolean = false
    }
    data class ModelUnavailable(override val message: String) : AgentError {
        override val isTransient: Boolean = true
    }
    data class RateLimited(override val message: String, val retryAfterSeconds: Int? = null) : AgentError {
        override val isTransient: Boolean = true
    }
    data class ContextLimitExceeded(override val message: String) : AgentError {
        override val isTransient: Boolean = false
    }
    data class InvalidToolCall(override val message: String) : AgentError {
        override val isTransient: Boolean = false
    }
    data class PermissionDenied(override val message: String) : AgentError {
        override val isTransient: Boolean = false
    }
    data class CommandFailed(override val message: String, val exitCode: Int? = null) : AgentError {
        override val isTransient: Boolean = false
    }
    data class WorkspaceUnavailable(override val message: String) : AgentError {
        override val isTransient: Boolean = false
    }
    data class SessionExpired(override val message: String) : AgentError {
        override val isTransient: Boolean = false
    }
    data class UnsupportedCapability(override val message: String) : AgentError {
        override val isTransient: Boolean = false
    }
    data class Cancelled(override val message: String = "Cancelled by user") : AgentError {
        override val isTransient: Boolean = false
    }
    data class Unknown(override val message: String) : AgentError {
        override val isTransient: Boolean = false
    }
}

@Serializable
data class TodoItem(
    val id: String,
    val content: String,
    val status: String = "pending", // pending, in_progress, completed, cancelled
)

@Serializable
data class AgentTask(
    val id: String,
    val sessionId: String = id,
    val conversationId: String,
    val projectId: String?,
    val objective: String,
    val currentStepIndex: Int,
    val totalSteps: Int,
    val status: AgentTaskStatus,
    val modelName: String,
    val providerName: String,
    val tokenCount: Int = 0,
    val estimatedCostUsd: Double = 0.0,
    val elapsedSeconds: Int = 0,
    val steps: List<ThinkingStep> = emptyList(),
    val modifiedFiles: List<String> = emptyList(),
    val subagents: List<SubagentActivity> = emptyList(),
    val commandOutput: String = "",
    val partialChangesNote: String? = null,
)

sealed interface AgentEvent {
    val taskId: String
    val sessionId: String
    val timestampEpochMs: Long

    data class Started(
        override val taskId: String,
        val objective: String,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class Planning(
        override val taskId: String,
        val summary: String,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class Delta(
        override val taskId: String,
        val textChunk: String,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class ToolSelected(
        override val taskId: String,
        val record: ToolInvocationRecord,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class ReadingFiles(
        override val taskId: String,
        val files: List<String>,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class EditingFiles(
        override val taskId: String,
        val files: List<String>,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class ExecutingCommand(
        override val taskId: String,
        val command: String,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class CommandCompleted(
        override val taskId: String,
        val command: String,
        val exitCode: Int,
        val outputPreview: String,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class WaitingForApproval(
        override val taskId: String,
        val request: ApprovalRequest,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class ApprovalResolved(
        override val taskId: String,
        val result: ApprovalResult,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class RetryStarted(
        override val taskId: String,
        val attempt: Int,
        val maxAttempts: Int,
        val reason: String,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class ModelFallback(
        override val taskId: String,
        val fromModel: String,
        val toModel: String,
        val reason: String,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class Error(
        override val taskId: String,
        val message: String,
        val recoverable: Boolean,
        override val timestampEpochMs: Long,
        val typedError: AgentError? = null,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class Completed(
        override val taskId: String,
        val summary: String,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent

    data class Cancelled(
        override val taskId: String,
        val partialChangesRemain: Boolean,
        val note: String,
        override val timestampEpochMs: Long,
        override val sessionId: String = taskId,
    ) : AgentEvent
}
