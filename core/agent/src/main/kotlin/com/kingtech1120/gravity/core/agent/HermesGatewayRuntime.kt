package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.AgentCapability
import com.kingtech1120.gravity.core.model.AgentError
import com.kingtech1120.gravity.core.model.AgentEvent
import com.kingtech1120.gravity.core.model.AgentRuntimeStatus
import com.kingtech1120.gravity.core.model.AgentTask
import com.kingtech1120.gravity.core.model.AgentTaskStatus
import com.kingtech1120.gravity.core.model.ApprovalResult
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import com.kingtech1120.gravity.core.model.RuntimeProfile
import com.kingtech1120.gravity.core.security.CredentialRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HermesGatewayRuntime @Inject constructor(
    private val preferencesDataSource: GravityPreferencesDataSource,
    private val credentialRepository: CredentialRepository,
) : AgentRuntime, AgentConnection {

    private val json = Json { ignoreUnknownKeys = true }

    private val _profile = MutableStateFlow<RuntimeProfile?>(null)
    override val profile: StateFlow<RuntimeProfile?> = _profile.asStateFlow()

    private val _status = MutableStateFlow(AgentRuntimeStatus.DISCONNECTED)
    override val status: StateFlow<AgentRuntimeStatus> = _status.asStateFlow()

    private val tasks = ConcurrentHashMap<String, AgentTask>()
    private val sessions = ConcurrentHashMap<String, HermesGatewaySession>()

    override val runtimeName: String = "Hermes Gateway"
    override val isConnected: Boolean
        get() = _status.value == AgentRuntimeStatus.CONNECTED

    override suspend fun connect(): Result<Unit> {
        val prefs = preferencesDataSource.preferences.first()
        if (prefs.hermesServerUrl.isBlank()) {
            _status.value = AgentRuntimeStatus.DISCONNECTED
            return Result.failure(IllegalStateException("Hermes server URL is not configured."))
        }
        return connect(
            RuntimeProfile(
                id = "primary",
                name = prefs.hermesProfileName,
                serverUrl = prefs.hermesServerUrl,
                isTrustedForPrivateProjects = prefs.hermesTrustedForPrivate,
                timeoutSeconds = prefs.agentTimeoutSeconds,
                isActive = true,
            ),
        )
    }

    override suspend fun connect(profile: RuntimeProfile): Result<Unit> {
        val validationError = validateServerUrl(profile.serverUrl)
        if (validationError != null) {
            _status.value = AgentRuntimeStatus.ERROR
            return Result.failure(IllegalArgumentException(validationError))
        }
        _profile.value = profile
        _status.value = AgentRuntimeStatus.CONNECTING

        val modelsResult = healthCheck()
        return if (modelsResult.isSuccess) {
            _status.value = AgentRuntimeStatus.CONNECTED
            Result.success(Unit)
        } else {
            _status.value = AgentRuntimeStatus.ERROR
            Result.failure(modelsResult.exceptionOrNull() ?: IllegalStateException("Health check failed"))
        }
    }

    override suspend fun disconnect() {
        _status.value = AgentRuntimeStatus.DISCONNECTED
    }

    override suspend fun healthCheck(): Result<List<String>> = withContext(Dispatchers.IO) {
        val prefs = preferencesDataSource.preferences.first()
        val serverUrl = _profile.value?.serverUrl?.ifBlank { prefs.hermesServerUrl } ?: prefs.hermesServerUrl
        if (serverUrl.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Hermes server URL is blank."))
        }
        val validationError = validateServerUrl(serverUrl)
        if (validationError != null) {
            return@withContext Result.failure(IllegalArgumentException(validationError))
        }

        val token = credentialRepository.readDecryptedApiKey(HERMES_KEY_ID)
        runCatching {
            val conn = (URL("${serverUrl.trimEnd('/')}/v1/models").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                if (!token.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }
            try {
                val code = conn.responseCode
                val body = readBody(conn, code)
                if (code !in 200..299) {
                    val err = HermesErrorClassifier.fromHttpStatus(code, body)
                    throw IllegalStateException(err.message)
                }
                val parsed = runCatching { json.decodeFromString<HermesModelsResponse>(body) }.getOrNull()
                parsed?.data?.map { it.id }.orEmpty()
            } finally {
                conn.disconnect()
            }
        }
    }

    override fun listCapabilities(): Set<AgentCapability> = setOf(
        AgentCapability.CHAT,
        AgentCapability.STREAMING,
    )

    override suspend fun startSession(request: AgentRequest): AgentSession {
        val sessionId = "hermes-${UUID.randomUUID()}"
        val session = HermesGatewaySession(sessionId = sessionId, initialRequest = request)
        sessions[sessionId] = session
        return session
    }

    override suspend fun resumeSession(sessionId: String): AgentSession? = sessions[sessionId]

    override suspend fun getTaskStatus(taskId: String): AgentTask? = tasks[taskId]

    internal fun validateServerUrl(rawUrl: String): String? {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return "Invalid server URL."
        val scheme = uri.scheme?.lowercase() ?: return "URL must include https:// (or http:// for localhost)."
        val host = uri.host?.lowercase() ?: return "URL must include a hostname."
        val isLocal = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
        if (scheme == "http" && !isLocal) {
            return "Remote Hermes servers must use HTTPS. Plain HTTP is restricted to localhost."
        }
        if (scheme != "https" && scheme != "http") {
            return "Unsupported URL scheme: $scheme"
        }
        return null
    }

    private fun readBody(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    }

    inner class HermesGatewaySession(
        override val sessionId: String,
        private val initialRequest: AgentRequest,
    ) : AgentSession {
        override val taskId: String = "task-${UUID.randomUUID()}"

        @Volatile
        private var cancelled = false

        @Volatile
        private var paused = false

        @Volatile
        private var activeConnection: HttpURLConnection? = null

        private val approvalResponses = MutableSharedFlow<ApprovalResult>(extraBufferCapacity = 4)

        override val events: Flow<AgentEvent> = flow {
            val startTime = System.currentTimeMillis()
            emit(AgentEvent.Started(taskId, initialRequest.prompt, startTime, sessionId))

            val prefs = preferencesDataSource.preferences.first()
            val serverUrl = prefs.hermesServerUrl.trim().trimEnd('/')

            // Private project enforcement
            if (initialRequest.policy.privacyMode == ProjectPrivacyMode.PRIVATE && !prefs.hermesTrustedForPrivate) {
                val err = AgentError.PermissionDenied(
                    "Private project policy blocks sending project data to an untrusted remote Hermes server. Mark this gateway as trusted in Settings if self-hosted.",
                )
                emit(AgentEvent.Error(taskId, err.message, recoverable = false, System.currentTimeMillis(), err, sessionId))
                return@flow
            }

            if (serverUrl.isBlank()) {
                val err = AgentError.RuntimeUnavailable(
                    "Hermes server URL is not configured. Open Settings -> AI providers & API keys to set your Hermes Gateway URL.",
                )
                emit(AgentEvent.Error(taskId, err.message, recoverable = false, System.currentTimeMillis(), err, sessionId))
                return@flow
            }

            val urlError = validateServerUrl(serverUrl)
            if (urlError != null) {
                val err = AgentError.ConnectionFailure(urlError)
                emit(AgentEvent.Error(taskId, err.message, recoverable = false, System.currentTimeMillis(), err, sessionId))
                return@flow
            }

            emit(AgentEvent.Planning(taskId, "Connecting to Hermes gateway at $serverUrl", System.currentTimeMillis(), sessionId))
            _status.value = AgentRuntimeStatus.CONNECTING

            val token = credentialRepository.readDecryptedApiKey(HERMES_KEY_ID)
            val messagesPayload = buildList {
                if (initialRequest.configuration.systemInstructions.isNotBlank()) {
                    add(HermesChatMessageDto("system", initialRequest.configuration.systemInstructions))
                }
                initialRequest.history.forEach { (role, content) ->
                    add(HermesChatMessageDto(role, content))
                }
                add(HermesChatMessageDto("user", initialRequest.prompt))
            }

            val bodyJson = json.encodeToString(
                HermesChatCompletionRequest(
                    model = initialRequest.modelId.ifBlank { "hermes-agent" },
                    messages = messagesPayload,
                    stream = initialRequest.configuration.streamingEnabled,
                ),
            )

            var attempt = 0
            val maxAttempts = 2
            var completed = false
            val fullResponse = StringBuilder()

            while (attempt < maxAttempts && !completed && !cancelled) {
                attempt++
                if (attempt > 1) {
                    emit(AgentEvent.RetryStarted(taskId, attempt, maxAttempts, "Retrying transient connection failure", System.currentTimeMillis(), sessionId))
                    delay(800L * attempt)
                }

                try {
                    val conn = (URL("$serverUrl/v1/chat/completions").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        connectTimeout = 15_000
                        readTimeout = initialRequest.configuration.taskTimeoutSeconds * 1000
                        setRequestProperty("Content-Type", "application/json")
                        setRequestProperty("Accept", "text/event-stream")
                        if (!token.isNullOrBlank()) {
                            setRequestProperty("Authorization", "Bearer $token")
                        }
                    }
                    activeConnection = conn

                    conn.outputStream.use { os ->
                        os.write(bodyJson.toByteArray(Charsets.UTF_8))
                    }

                    val code = conn.responseCode
                    if (code !in 200..299) {
                        val errBody = readBody(conn, code)
                        val typed = HermesErrorClassifier.fromHttpStatus(code, errBody)
                        if (HermesErrorClassifier.isSafeToRetry(typed, hasSideEffectsStarted = fullResponse.isNotEmpty()) && attempt < maxAttempts) {
                            continue
                        }
                        _status.value = AgentRuntimeStatus.ERROR
                        emit(AgentEvent.Error(taskId, typed.message, typed.isTransient, System.currentTimeMillis(), typed, sessionId))
                        return@flow
                    }

                    _status.value = AgentRuntimeStatus.CONNECTED
                    val reader = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8))
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        if (cancelled) break
                        while (paused && !cancelled) {
                            delay(100)
                        }
                        val trimmed = line?.trim().orEmpty()
                        if (!trimmed.startsWith("data:")) continue
                        val data = trimmed.removePrefix("data:").trim()
                        if (data == "[DONE]") break

                        val chunk = runCatching { json.decodeFromString<HermesStreamChunk>(data) }.getOrNull() ?: continue
                        val deltaText = chunk.choices.firstOrNull()?.delta?.content
                            ?: chunk.choices.firstOrNull()?.message?.content
                        if (!deltaText.isNullOrEmpty()) {
                            fullResponse.append(deltaText)
                            emit(AgentEvent.Delta(taskId, deltaText, System.currentTimeMillis(), sessionId))
                        }
                    }

                    if (cancelled) {
                        emit(
                            AgentEvent.Cancelled(
                                taskId = taskId,
                                partialChangesRemain = fullResponse.isNotEmpty(),
                                note = if (fullResponse.isNotEmpty()) "Stopped by user. Partial response preserved." else "Stopped by user.",
                                timestampEpochMs = System.currentTimeMillis(),
                                sessionId = sessionId,
                            ),
                        )
                    } else {
                        emit(AgentEvent.Completed(taskId, fullResponse.toString(), System.currentTimeMillis(), sessionId))
                    }
                    completed = true
                } catch (ce: CancellationException) {
                    emit(AgentEvent.Cancelled(taskId, fullResponse.isNotEmpty(), "Stopped by user.", System.currentTimeMillis(), sessionId))
                    throw ce
                } catch (t: Throwable) {
                    val typed = HermesErrorClassifier.fromThrowable(t)
                    if (HermesErrorClassifier.isSafeToRetry(typed, hasSideEffectsStarted = fullResponse.isNotEmpty()) && attempt < maxAttempts) {
                        continue
                    }
                    _status.value = AgentRuntimeStatus.ERROR
                    emit(AgentEvent.Error(taskId, typed.message, typed.isTransient, System.currentTimeMillis(), typed, sessionId))
                    return@flow
                } finally {
                    activeConnection?.disconnect()
                    activeConnection = null
                }
            }
        }.flowOn(Dispatchers.IO)

        override suspend fun sendMessage(request: AgentRequest) {
            // Each turn creates a session stream bound to the conversation.
        }

        override suspend fun submitApproval(result: ApprovalResult) {
            approvalResponses.emit(result)
        }

        override suspend fun pause() {
            paused = true
        }

        override suspend fun resume() {
            paused = false
        }

        override suspend fun cancel(reason: String) {
            cancelled = true
            withContext(Dispatchers.IO) {
                runCatching { activeConnection?.disconnect() }
            }
        }
    }

    companion object {
        const val HERMES_KEY_ID = "hermes_gateway"
    }
}
