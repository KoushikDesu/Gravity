package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.AgentError
import com.kingtech1120.gravity.core.model.FallbackPolicy
import com.kingtech1120.gravity.core.model.ModelDescriptor
import com.kingtech1120.gravity.core.model.ProviderConfig
import com.kingtech1120.gravity.core.model.ProviderKind
import com.kingtech1120.gravity.core.security.CredentialRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Serializable
private data class AnthropicMessageRequest(
    val model: String,
    @kotlinx.serialization.SerialName("max_tokens") val maxTokens: Int = 4096,
    val system: String? = null,
    val messages: List<HermesChatMessageDto>,
    val stream: Boolean = true,
)

@Serializable
private data class AnthropicStreamEvent(
    val type: String? = null,
    val delta: AnthropicDeltaDto? = null,
)

@Serializable
private data class AnthropicDeltaDto(
    val type: String? = null,
    val text: String? = null,
)

data class AgentToolCall(
    val id: String,
    val name: String,
    val argumentsJson: String,
)

sealed interface ToolTurnOutcome {
    data class Success(
        val content: String,
        val toolCalls: List<AgentToolCall>,
        val modelId: String,
        val providerName: String,
        val fallbackEvents: List<ProviderStreamEvent.FallbackTriggered> = emptyList(),
    ) : ToolTurnOutcome

    data class Failure(
        val error: AgentError,
        val fallbackEvents: List<ProviderStreamEvent.FallbackTriggered> = emptyList(),
    ) : ToolTurnOutcome
}

sealed interface ProviderStreamEvent {
    data class TextDelta(val chunk: String) : ProviderStreamEvent
    data class FallbackTriggered(
        val fromModel: String,
        val toModel: String,
        val reason: String,
    ) : ProviderStreamEvent
    data class Completed(val modelId: String, val providerName: String) : ProviderStreamEvent
    data class Failed(val error: AgentError) : ProviderStreamEvent
}

@Singleton
class MultiProviderGateway @Inject constructor(
    private val credentialRepository: CredentialRepository,
    private val healthTracker: ProviderHealthTracker,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun validateEndpointUrl(rawUrl: String): String? {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return "Invalid endpoint URL."
        val scheme = uri.scheme?.lowercase() ?: return "URL must use https:// (or http:// for localhost)."
        val host = uri.host?.lowercase() ?: return "URL must include a hostname."
        val isLocal = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
        if (scheme == "http" && !isLocal) {
            return "Remote providers must use HTTPS. Plain HTTP is restricted to localhost."
        }
        if (scheme != "https" && scheme != "http") {
            return "Unsupported URL scheme: $scheme"
        }
        return null
    }

    fun streamWithFallback(
        candidates: List<Pair<ModelDescriptor, ProviderConfig>>,
        messages: List<Pair<String, String>>,
        fallbackPolicy: FallbackPolicy = FallbackPolicy(),
        hasSideEffectsStarted: () -> Boolean = { false },
    ): Flow<ProviderStreamEvent> = flow {
        if (candidates.isEmpty()) {
            emit(ProviderStreamEvent.Failed(AgentError.ModelUnavailable("No eligible model/provider available for this request.")))
            return@flow
        }

        var lastError: AgentError = AgentError.Unknown("All providers failed.")
        var anyTextEmitted = false

        for (index in candidates.indices) {
            val (model, provider) = candidates[index]
            if (index > 0) {
                if (anyTextEmitted || hasSideEffectsStarted()) {
                    emit(ProviderStreamEvent.Failed(lastError))
                    return@flow
                }
                val prev = candidates[index - 1].first
                emit(
                    ProviderStreamEvent.FallbackTriggered(
                        fromModel = prev.displayName,
                        toModel = model.displayName,
                        reason = lastError.message,
                    ),
                )
            }

            val baseUrl = provider.endpointUrl.ifBlank { provider.providerKind.defaultBaseUrl }.trimEnd('/')
            val urlErr = validateEndpointUrl(baseUrl)
            if (urlErr != null) {
                lastError = AgentError.ConnectionFailure(urlErr)
                continue
            }

            val apiKey = credentialRepository.readDecryptedApiKey(provider.id)
            var attempt = 0
            var succeeded = false

            while (attempt < fallbackPolicy.maxRetriesPerProvider && !succeeded) {
                attempt++
                if (attempt > 1) {
                    val jitter = Random.nextLong(50L, 250L)
                    val delayMs = (fallbackPolicy.baseBackoffMs * attempt + jitter).coerceAtMost(fallbackPolicy.maxBackoffMs)
                    delay(delayMs)
                }

                try {
                    streamSingleProvider(
                        provider = provider,
                        model = model,
                        baseUrl = baseUrl,
                        apiKey = apiKey,
                        messages = messages,
                        onDelta = { chunk ->
                            anyTextEmitted = true
                            emit(ProviderStreamEvent.TextDelta(chunk))
                        },
                    )
                    healthTracker.recordSuccess(provider.id)
                    emit(ProviderStreamEvent.Completed(model.id, provider.name))
                    succeeded = true
                    return@flow
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (e: ProviderHttpException) {
                    val classified = HermesErrorClassifier.fromHttpStatus(e.statusCode, e.body)
                    lastError = AgentError.Unknown("[${provider.name} • ${model.id}] ${classified.message}")
                    healthTracker.recordFailure(provider.id, classified, fallbackPolicy)
                    if (!HermesErrorClassifier.isSafeToRetry(classified, anyTextEmitted || hasSideEffectsStarted())) {
                        break
                    }
                } catch (t: Throwable) {
                    val classified = HermesErrorClassifier.fromThrowable(t)
                    lastError = AgentError.Unknown("[${provider.name} • ${model.id}] ${classified.message}")
                    healthTracker.recordFailure(provider.id, classified, fallbackPolicy)
                    if (!HermesErrorClassifier.isSafeToRetry(classified, anyTextEmitted || hasSideEffectsStarted())) {
                        break
                    }
                }
            }

            if (!fallbackPolicy.allowCrossProviderFallback) break
        }

        emit(ProviderStreamEvent.Failed(lastError))
    }.flowOn(Dispatchers.IO)

    private suspend fun streamSingleProvider(
        provider: ProviderConfig,
        model: ModelDescriptor,
        baseUrl: String,
        apiKey: String?,
        messages: List<Pair<String, String>>,
        onDelta: suspend (String) -> Unit,
    ) {
        val isAnthropic = provider.providerKind == ProviderKind.ANTHROPIC
        val endpoint = if (isAnthropic) "$baseUrl/messages" else "$baseUrl/chat/completions"

        val payloadJson = if (isAnthropic) {
            val systemText = messages.filter { it.first == "system" }.joinToString("\n\n") { it.second }.ifBlank { null }
            val nonSystem = messages.filterNot { it.first == "system" }.map { HermesChatMessageDto(it.first, it.second) }
            json.encodeToString(
                AnthropicMessageRequest(
                    model = model.id,
                    system = systemText,
                    messages = nonSystem,
                    stream = true,
                ),
            )
        } else {
            json.encodeToString(
                HermesChatCompletionRequest(
                    model = model.id,
                    messages = messages.map { HermesChatMessageDto(it.first, it.second) },
                    stream = true,
                ),
            )
        }

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 90_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "text/event-stream")
            if (isAnthropic) {
                if (!apiKey.isNullOrBlank()) setRequestProperty("x-api-key", apiKey)
                setRequestProperty("anthropic-version", "2023-06-01")
            } else if (!apiKey.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
        }

        try {
            conn.outputStream.use { it.write(payloadJson.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw ProviderHttpException(code, errBody)
            }

            val reader = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8))
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val trimmed = line?.trim().orEmpty()
                if (!trimmed.startsWith("data:")) continue
                val data = trimmed.removePrefix("data:").trim()
                if (data == "[DONE]") break

                if (isAnthropic) {
                    val evt = runCatching { json.decodeFromString<AnthropicStreamEvent>(data) }.getOrNull() ?: continue
                    val text = evt.delta?.text
                    if (!text.isNullOrEmpty()) onDelta(text)
                } else {
                    val chunk = runCatching { json.decodeFromString<HermesStreamChunk>(data) }.getOrNull() ?: continue
                    val text = chunk.choices.firstOrNull()?.delta?.content ?: chunk.choices.firstOrNull()?.message?.content
                    if (!text.isNullOrEmpty()) onDelta(text)
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private class ProviderHttpException(val statusCode: Int, val body: String) : Exception("HTTP $statusCode")

    suspend fun chatTurnWithTools(
        candidates: List<Pair<ModelDescriptor, ProviderConfig>>,
        messages: List<JsonObject>,
        tools: JsonArray,
        fallbackPolicy: FallbackPolicy = FallbackPolicy(),
        onRetryStatus: ((String) -> Unit)? = null,
    ): ToolTurnOutcome = kotlinx.coroutines.withContext(Dispatchers.IO) {
        if (candidates.isEmpty()) {
            return@withContext ToolTurnOutcome.Failure(
                AgentError.ModelUnavailable("No eligible model/provider available for this request."),
            )
        }

        var lastError: AgentError = AgentError.Unknown("All providers failed.")
        val fallbackEvents = mutableListOf<ProviderStreamEvent.FallbackTriggered>()

        for (index in candidates.indices) {
            val (model, provider) = candidates[index]
            if (index > 0) {
                val prev = candidates[index - 1].first
                fallbackEvents += ProviderStreamEvent.FallbackTriggered(
                    fromModel = prev.displayName,
                    toModel = model.displayName,
                    reason = lastError.message,
                )
            }

            val baseUrl = provider.endpointUrl.ifBlank { provider.providerKind.defaultBaseUrl }.trimEnd('/')
            val urlErr = validateEndpointUrl(baseUrl)
            if (urlErr != null) {
                lastError = AgentError.ConnectionFailure(urlErr)
                continue
            }

            val apiKey = credentialRepository.readDecryptedApiKey(provider.id)
            var attempt = 0
            while (attempt < fallbackPolicy.maxRetriesPerProvider) {
                attempt++
                if (attempt > 1) {
                    val waitMs = if (lastError is AgentError.RateLimited) {
                        (10_000L * (attempt - 1)).coerceAtMost(30_000L)
                    } else {
                        (fallbackPolicy.baseBackoffMs * attempt).coerceIn(2_000L, fallbackPolicy.maxBackoffMs)
                    }
                    val totalSecs = (waitMs / 1_000L).toInt().coerceAtLeast(1)
                    for (remaining in totalSecs downTo 1) {
                        onRetryStatus?.invoke(
                            "⏳ waiting on ${provider.name} — retrying in ${remaining}s (attempt ${attempt - 1}/${fallbackPolicy.maxRetriesPerProvider})",
                        )
                        delay(1_000L)
                    }
                }
                try {
                    val (content, toolCalls) = executeSingleToolTurn(
                        provider = provider,
                        model = model,
                        baseUrl = baseUrl,
                        apiKey = apiKey,
                        messages = messages,
                        tools = tools,
                    )
                    healthTracker.recordSuccess(provider.id)
                    return@withContext ToolTurnOutcome.Success(
                        content = content,
                        toolCalls = toolCalls,
                        modelId = model.id,
                        providerName = provider.name,
                        fallbackEvents = fallbackEvents,
                    )
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (e: ProviderHttpException) {
                    lastError = HermesErrorClassifier.fromHttpStatus(e.statusCode, e.body)
                    healthTracker.recordFailure(provider.id, lastError, fallbackPolicy)
                    if (!HermesErrorClassifier.isSafeToRetry(lastError, false)) break
                } catch (t: Throwable) {
                    lastError = HermesErrorClassifier.fromThrowable(t)
                    healthTracker.recordFailure(provider.id, lastError, fallbackPolicy)
                    if (!HermesErrorClassifier.isSafeToRetry(lastError, false)) break
                }
            }
            if (!fallbackPolicy.allowCrossProviderFallback) break
        }
        ToolTurnOutcome.Failure(lastError, fallbackEvents)
    }

    private fun executeSingleToolTurn(
        provider: ProviderConfig,
        model: ModelDescriptor,
        baseUrl: String,
        apiKey: String?,
        messages: List<JsonObject>,
        tools: JsonArray,
    ): Pair<String, List<AgentToolCall>> {
        val isAnthropic = provider.providerKind == ProviderKind.ANTHROPIC
        val endpoint = if (isAnthropic) "$baseUrl/messages" else "$baseUrl/chat/completions"

        val payloadJson = if (isAnthropic) {
            val systemText = messages.filter { it["role"]?.jsonPrimitive?.content == "system" }
                .joinToString("\n\n") { it["content"]?.jsonPrimitive?.content.orEmpty() }
            val nonSystem = messages.filterNot { it["role"]?.jsonPrimitive?.content == "system" }
            buildJsonObject {
                put("model", model.id)
                put("max_tokens", 4096)
                if (systemText.isNotBlank()) put("system", systemText)
                put("messages", JsonArray(nonSystem.map { m ->
                    val role = m["role"]?.jsonPrimitive?.content ?: "user"
                    val mappedRole = if (role == "tool") "user" else role
                    buildJsonObject {
                        put("role", mappedRole)
                        put("content", m["content"]?.jsonPrimitive?.content.orEmpty())
                    }
                }))
                put("stream", false)
            }.toString()
        } else {
            buildJsonObject {
                put("model", model.id)
                put("messages", JsonArray(messages))
                if (tools.isNotEmpty() && model.capabilities.supportsTools) {
                    put("tools", tools)
                    put("tool_choice", "auto")
                }
                put("stream", false)
            }.toString()
        }

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 90_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            if (isAnthropic) {
                if (!apiKey.isNullOrBlank()) setRequestProperty("x-api-key", apiKey)
                setRequestProperty("anthropic-version", "2023-06-01")
            } else if (!apiKey.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
        }

        return try {
            conn.outputStream.use { it.write(payloadJson.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw ProviderHttpException(code, errBody)
            }
            val raw = conn.inputStream.bufferedReader().use { it.readText() }
            val obj = json.parseToJsonElement(raw).jsonObject
            if (isAnthropic) {
                val text = obj["content"]?.jsonArray
                    ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.content }
                    ?.joinToString("")
                    .orEmpty()
                text to emptyList()
            } else {
                val msg = obj["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("message")?.jsonObject
                val content = msg?.get("content")?.let { elem ->
                    if (elem is JsonPrimitive && elem.isString) elem.content else ""
                }.orEmpty()
                val calls = msg?.get("tool_calls")?.jsonArray?.mapNotNull { tc ->
                    val tcObj = tc.jsonObject
                    val id = tcObj["id"]?.jsonPrimitive?.content ?: "call_${System.nanoTime()}"
                    val fn = tcObj["function"]?.jsonObject ?: return@mapNotNull null
                    val name = fn["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val args = fn["arguments"]?.jsonPrimitive?.content ?: "{}"
                    AgentToolCall(id = id, name = name, argumentsJson = args)
                }.orEmpty()
                content to calls
            }
        } finally {
            conn.disconnect()
        }
    }
}
