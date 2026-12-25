package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.AgentEvent
import com.kingtech1120.gravity.core.model.ApprovalResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Honest unconfigured runtime used in v0.1.0-alpha before Hermes / LLM providers
 * are wired in Phase 2. Never fabricates live AI responses or hidden reasoning.
 */
class UnconfiguredAgentRuntime : AgentRuntime {
    override val runtimeName: String = "Hermes Runtime (Not Connected)"
    override val isConnected: Boolean = false

    override suspend fun startSession(request: AgentRequest): AgentSession {
        val taskId = "pending-${System.currentTimeMillis()}"
        return object : AgentSession {
            override val taskId: String = taskId
            override val events: Flow<AgentEvent> = flow {
                val now = System.currentTimeMillis()
                emit(AgentEvent.Started(taskId, request.prompt, now))
                emit(
                    AgentEvent.Error(
                        taskId = taskId,
                        message = "Hermes agent runtime and live provider HTTP clients are scheduled for Phase 2 (v0.2.0-alpha). Your message was saved locally.",
                        recoverable = false,
                        timestampEpochMs = now + 10,
                    ),
                )
            }

            override suspend fun submitApproval(result: ApprovalResult) = Unit
            override suspend fun pause() = Unit
            override suspend fun resume() = Unit
            override suspend fun cancel(reason: String) = Unit
        }
    }
}
