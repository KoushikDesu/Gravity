package com.kingtech1120.gravity.core.agent

import app.cash.turbine.test
import com.kingtech1120.gravity.core.model.AgentCapability
import com.kingtech1120.gravity.core.model.AgentError
import com.kingtech1120.gravity.core.model.AgentEvent
import com.kingtech1120.gravity.core.model.AgentRuntimeStatus
import com.kingtech1120.gravity.core.model.AgentTask
import com.kingtech1120.gravity.core.model.AgentTaskStatus
import com.kingtech1120.gravity.core.model.ApprovalResult
import com.kingtech1120.gravity.core.model.OperationRisk
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.model.ToolInvocationRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import javax.net.ssl.SSLException

class HermesAgentTests {

    @Test
    fun `fake runtime streams started delta and completed events in order`() = runTest {
        val fakeRuntime = FakeTestAgentRuntime()
        val session = fakeRuntime.startSession(
            AgentRequest(
                conversationId = "c1",
                projectId = "p1",
                prompt = "Explain AuthRepository",
                policy = PermissionPolicy(projectId = "p1"),
            ),
        )

        session.events.test {
            assertTrue(awaitItem() is AgentEvent.Started)
            val delta1 = awaitItem() as AgentEvent.Delta
            assertEquals("Hello ", delta1.textChunk)
            val delta2 = awaitItem() as AgentEvent.Delta
            assertEquals("Gravity", delta2.textChunk)
            val completed = awaitItem() as AgentEvent.Completed
            assertEquals("Hello Gravity", completed.summary)
            awaitComplete()
        }
    }

    @Test
    fun `error classifier maps HTTP codes and enforces retry safety`() {
        val authErr = HermesErrorClassifier.fromHttpStatus(401, "unauthorized")
        assertTrue(authErr is AgentError.AuthenticationFailure)
        assertFalse(HermesErrorClassifier.isSafeToRetry(authErr, hasSideEffectsStarted = false))

        val rateLimit = HermesErrorClassifier.fromHttpStatus(429, "slow down")
        assertTrue(rateLimit is AgentError.RateLimited)
        assertTrue(HermesErrorClassifier.isSafeToRetry(rateLimit, hasSideEffectsStarted = false))
        assertFalse(HermesErrorClassifier.isSafeToRetry(rateLimit, hasSideEffectsStarted = true))

        val timeout = HermesErrorClassifier.fromThrowable(SocketTimeoutException("timeout"))
        assertTrue(timeout is AgentError.ConnectionFailure)
        assertTrue(HermesErrorClassifier.isSafeToRetry(timeout, hasSideEffectsStarted = false))

        val tls = HermesErrorClassifier.fromThrowable(SSLException("bad cert"))
        assertTrue(tls is AgentError.ConnectionFailure)
    }

    @Test
    fun `tool invocation record redacts sensitive arguments`() {
        val record = ToolInvocationRecord(
            id = "r1",
            toolName = "network_fetch",
            arguments = mapOf(
                "url" to "https://api.example.com",
                "api_key" to "sk-secret-12345",
                "bearer_token" to "abc.def.ghi",
            ),
            executionScope = "project:p1",
            permissionType = PermissionType.NETWORK_REQUEST,
            risk = OperationRisk.HIGH,
            status = AgentTaskStatus.EXECUTING,
            timestampEpochMs = 1L,
        )

        val redacted = record.redactedArguments()
        assertEquals("https://api.example.com", redacted["url"])
        assertEquals("[REDACTED]", redacted["api_key"])
        assertEquals("[REDACTED]", redacted["bearer_token"])
    }

    @Test
    fun `cancellation emits cancelled event with partial status`() = runTest {
        val runtime = FakeTestAgentRuntime(cancelImmediately = true)
        val session = runtime.startSession(
            AgentRequest(
                conversationId = "c1",
                projectId = "p1",
                prompt = "Stop test",
                policy = PermissionPolicy(projectId = "p1"),
            ),
        )
        session.cancel("Stopped by user")

        session.events.test {
            assertTrue(awaitItem() is AgentEvent.Started)
            val cancelled = awaitItem() as AgentEvent.Cancelled
            assertFalse(cancelled.partialChangesRemain)
            awaitComplete()
        }
    }

    private class FakeTestAgentRuntime(
        private val cancelImmediately: Boolean = false,
    ) : AgentRuntime {
        override val runtimeName: String = "Fake Hermes"
        override val isConnected: Boolean = true
        override val status: StateFlow<AgentRuntimeStatus> = MutableStateFlow(AgentRuntimeStatus.CONNECTED)
        override suspend fun connect(): Result<Unit> = Result.success(Unit)
        override suspend fun disconnect() = Unit
        override suspend fun healthCheck(): Result<List<String>> = Result.success(listOf("hermes-agent"))
        override fun listCapabilities(): Set<AgentCapability> = setOf(AgentCapability.CHAT, AgentCapability.STREAMING)
        override suspend fun resumeSession(sessionId: String): AgentSession? = null
        override suspend fun getTaskStatus(taskId: String): AgentTask? = null

        override suspend fun startSession(request: AgentRequest): AgentSession = object : AgentSession {
            override val sessionId: String = "sess-1"
            override val taskId: String = "task-1"
            private var isCancelled = cancelImmediately

            override val events: Flow<AgentEvent> = flow {
                emit(AgentEvent.Started(taskId, request.prompt, 1L, sessionId))
                if (isCancelled) {
                    emit(AgentEvent.Cancelled(taskId, false, "Stopped by user", 2L, sessionId))
                    return@flow
                }
                emit(AgentEvent.Delta(taskId, "Hello ", 2L, sessionId))
                emit(AgentEvent.Delta(taskId, "Gravity", 3L, sessionId))
                emit(AgentEvent.Completed(taskId, "Hello Gravity", 4L, sessionId))
            }

            override suspend fun sendMessage(request: AgentRequest) = Unit
            override suspend fun submitApproval(result: ApprovalResult) = Unit
            override suspend fun pause() = Unit
            override suspend fun resume() = Unit
            override suspend fun cancel(reason: String) {
                isCancelled = true
            }
        }
    }
}
