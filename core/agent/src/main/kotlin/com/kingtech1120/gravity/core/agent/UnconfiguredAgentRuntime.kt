package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.AgentCapability
import com.kingtech1120.gravity.core.model.AgentError
import com.kingtech1120.gravity.core.model.AgentEvent
import com.kingtech1120.gravity.core.model.AgentRuntimeStatus
import com.kingtech1120.gravity.core.model.AgentTask
import com.kingtech1120.gravity.core.model.ApprovalResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

class UnconfiguredAgentRuntime : AgentRuntime {
    override val runtimeName: String = "Hermes Gateway (Not Configured)"
    override val isConnected: Boolean = false
    private val _status = MutableStateFlow(AgentRuntimeStatus.DISCONNECTED)
    override val status: StateFlow<AgentRuntimeStatus> = _status.asStateFlow()

    override suspend fun connect(): Result<Unit> =
        Result.failure(IllegalStateException("No Hermes server URL configured."))

    override suspend fun disconnect() {
        _status.value = AgentRuntimeStatus.DISCONNECTED
    }

    override suspend fun healthCheck(): Result<List<String>> =
        Result.failure(IllegalStateException("Hermes gateway not configured."))

    override fun listCapabilities(): Set<AgentCapability> = emptySet()

    override suspend fun startSession(request: AgentRequest): AgentSession {
        val taskId = "unconfigured-${System.currentTimeMillis()}"
        return object : AgentSession {
            override val sessionId: String = taskId
            override val taskId: String = taskId
            override val events: Flow<AgentEvent> = flow {
                val now = System.currentTimeMillis()
                emit(AgentEvent.Started(taskId, request.prompt, now, sessionId))
                emit(
                    AgentEvent.Error(
                        taskId = taskId,
                        message = "Hermes gateway URL is not configured. Open Settings -> AI providers & Hermes gateway to connect.",
                        recoverable = false,
                        timestampEpochMs = now + 10,
                        typedError = AgentError.RuntimeUnavailable("Hermes gateway URL is not configured."),
                        sessionId = sessionId,
                    ),
                )
            }

            override suspend fun sendMessage(request: AgentRequest) = Unit
            override suspend fun submitApproval(result: ApprovalResult) = Unit
            override suspend fun pause() = Unit
            override suspend fun resume() = Unit
            override suspend fun cancel(reason: String) = Unit
        }
    }

    override suspend fun resumeSession(sessionId: String): AgentSession? = null
    override suspend fun getTaskStatus(taskId: String): AgentTask? = null
}
