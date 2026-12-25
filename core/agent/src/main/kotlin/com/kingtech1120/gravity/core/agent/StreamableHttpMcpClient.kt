package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.McpAuthType
import com.kingtech1120.gravity.core.model.McpPromptDescriptor
import com.kingtech1120.gravity.core.model.McpResourceDescriptor
import com.kingtech1120.gravity.core.model.McpServerCapabilitiesSnapshot
import com.kingtech1120.gravity.core.model.McpServerDescriptor
import com.kingtech1120.gravity.core.model.McpToolDefinition
import com.kingtech1120.gravity.core.model.McpTransportKind
import com.kingtech1120.gravity.core.model.OperationRisk
import com.kingtech1120.gravity.core.model.PermissionAuditEvent
import com.kingtech1120.gravity.core.model.PermissionDecision
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import com.kingtech1120.gravity.core.security.CredentialRepository
import com.kingtech1120.gravity.core.security.PermissionEvaluator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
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
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StreamableHttpMcpClient @Inject constructor(
    private val credentialRepository: CredentialRepository,
    private val permissionEvaluator: PermissionEvaluator,
    private val permissionRepository: PermissionRepository,
    private val preferencesDataSource: GravityPreferencesDataSource,
) : McpClientTransport {

    private val json = Json { ignoreUnknownKeys = true }
    private val requestCounter = AtomicInteger(1)
    private val servers = ConcurrentHashMap<String, McpServerDescriptor>()
    private val sessions = ConcurrentHashMap<String, String>()
    private val capabilitiesCache = ConcurrentHashMap<String, McpServerCapabilitiesSnapshot>()

    fun getCachedCapabilities(serverId: String): McpServerCapabilitiesSnapshot? = capabilitiesCache[serverId]

    override suspend fun connect(server: McpServerDescriptor): Result<Unit> = withContext(Dispatchers.IO) {
        if (!server.transport.isAndroidSupported) {
            return@withContext Result.failure(
                UnsupportedOperationException("${server.transport.displayName} is unsupported on standard Android. Use Streamable HTTP."),
            )
        }
        val urlError = validateEndpointUrl(server.endpointOrCommand)
        if (urlError != null) {
            return@withContext Result.failure(SecurityException(urlError))
        }

        servers[server.id] = server

        val initParams = buildJsonObject {
            put("protocolVersion", "2024-11-05")
            put("capabilities", buildJsonObject {})
            put(
                "clientInfo",
                buildJsonObject {
                    put("name", "Gravity")
                    put("version", "0.8.0-alpha")
                },
            )
        }

        val initResult = sendJsonRpcWithRetry(server, "initialize", initParams, expectSessionHeader = true)
        if (initResult.isFailure) {
            return@withContext Result.failure(initResult.exceptionOrNull() ?: IllegalStateException("MCP initialize failed"))
        }

        val initJson = initResult.getOrNull()?.jsonObject
        val serverName = initJson?.get("serverInfo")?.jsonObject?.get("name")?.jsonPrimitive?.content ?: server.name

        // Send notifications/initialized (best-effort)
        sendJsonRpcNotification(server, "notifications/initialized")

        val tools = listTools(server.id).getOrDefault(emptyList())
        val resources = listResources(server.id).getOrDefault(emptyList())
        val prompts = listPrompts(server.id).getOrDefault(emptyList())

        capabilitiesCache[server.id] = McpServerCapabilitiesSnapshot(
            serverId = server.id,
            serverName = serverName,
            sessionId = sessions[server.id],
            tools = tools,
            resources = resources,
            prompts = prompts,
        )
        Result.success(Unit)
    }

    override suspend fun listTools(serverId: String): Result<List<McpToolDefinition>> = withContext(Dispatchers.IO) {
        val server = servers[serverId] ?: return@withContext Result.failure(IllegalStateException("MCP server not connected: $serverId"))
        val res = sendJsonRpcWithRetry(server, "tools/list", buildJsonObject {})
        res.map { elem ->
            val arr = elem.jsonObject["tools"]?.jsonArray ?: return@map emptyList()
            arr.mapNotNull { item ->
                val obj = item.jsonObject
                val name = obj["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val desc = UntrustedToolResponseGuard.sanitizeToolDescription(
                    obj["description"]?.jsonPrimitive?.content.orEmpty(),
                )
                val schema = obj["inputSchema"]?.toString() ?: "{}"
                McpToolDefinition(
                    serverId = serverId,
                    name = name,
                    description = desc,
                    inputSchemaJson = schema,
                )
            }
        }
    }

    override suspend fun listResources(serverId: String): Result<List<McpResourceDescriptor>> = withContext(Dispatchers.IO) {
        val server = servers[serverId] ?: return@withContext Result.success(emptyList())
        val res = sendJsonRpcWithRetry(server, "resources/list", buildJsonObject {})
        res.map { elem ->
            val arr = elem.jsonObject["resources"]?.jsonArray ?: return@map emptyList()
            arr.mapNotNull { item ->
                val obj = item.jsonObject
                val uri = obj["uri"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val name = obj["name"]?.jsonPrimitive?.content ?: uri
                val mime = obj["mimeType"]?.jsonPrimitive?.content
                McpResourceDescriptor(serverId, uri, name, mime)
            }
        }
    }

    override suspend fun listPrompts(serverId: String): Result<List<McpPromptDescriptor>> = withContext(Dispatchers.IO) {
        val server = servers[serverId] ?: return@withContext Result.success(emptyList())
        val res = sendJsonRpcWithRetry(server, "prompts/list", buildJsonObject {})
        res.map { elem ->
            val arr = elem.jsonObject["prompts"]?.jsonArray ?: return@map emptyList()
            arr.mapNotNull { item ->
                val obj = item.jsonObject
                val name = obj["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val desc = UntrustedToolResponseGuard.sanitizeToolDescription(
                    obj["description"]?.jsonPrimitive?.content.orEmpty(),
                )
                McpPromptDescriptor(serverId, name, desc)
            }
        }
    }

    override suspend fun callTool(
        serverId: String,
        toolName: String,
        argumentsJson: String,
        policy: PermissionPolicy,
    ): Result<String> = withContext(Dispatchers.IO) {
        val server = servers[serverId] ?: return@withContext Result.failure(IllegalStateException("MCP server not connected: $serverId"))

        // Private project isolation
        if (policy.privacyMode == ProjectPrivacyMode.PRIVATE && !server.isTrustedForPrivateProjects) {
            return@withContext Result.failure(
                SecurityException("Private project blocks calling untrusted remote MCP server '${server.name}'."),
            )
        }

        val prefs = preferencesDataSource.preferences.first()
        val decision = permissionEvaluator.evaluate(
            globalAutonomyCap = prefs.globalAutonomyCap,
            policy = policy,
            permissionType = PermissionType.NETWORK_REQUEST,
            risk = OperationRisk.HIGH,
        )

        permissionRepository.recordAuditEvent(
            PermissionAuditEvent(
                id = UUID.randomUUID().toString(),
                projectId = policy.projectId,
                permissionType = PermissionType.NETWORK_REQUEST,
                actionSummary = "mcp.${server.id}.$toolName",
                decision = when (decision) {
                    is PermissionDecision.Allowed -> "Allowed"
                    is PermissionDecision.RequiresApproval -> "Approval required"
                    is PermissionDecision.Denied -> "Denied"
                },
                risk = OperationRisk.HIGH,
                timestampEpochMs = System.currentTimeMillis(),
            ),
        )

        if (decision !is PermissionDecision.Allowed) {
            return@withContext Result.failure(SecurityException("Permission required to execute MCP tool '$toolName'."))
        }

        val parsedArgs = runCatching { json.parseToJsonElement(argumentsJson).jsonObject }.getOrDefault(buildJsonObject {})
        val params = buildJsonObject {
            put("name", toolName)
            put("arguments", parsedArgs)
        }

        val res = sendJsonRpcOnce(server, "tools/call", params)
        res.map { elem ->
            UntrustedToolResponseGuard.sanitizeExternalToolOutput(elem.toString())
        }
    }

    override suspend fun disconnect(serverId: String) {
        servers.remove(serverId)
        sessions.remove(serverId)
        capabilitiesCache.remove(serverId)
    }

    private suspend fun sendJsonRpcWithRetry(
        server: McpServerDescriptor,
        method: String,
        params: JsonObject,
        expectSessionHeader: Boolean = false,
    ): Result<JsonElement> {
        var lastErr: Throwable = IllegalStateException("MCP request failed")
        for (attempt in 1..2) {
            val res = sendJsonRpcOnce(server, method, params, expectSessionHeader)
            if (res.isSuccess) return res
            lastErr = res.exceptionOrNull() ?: lastErr
            if (lastErr is SecurityException) break
            if (attempt < 2) delay(400L)
        }
        return Result.failure(lastErr)
    }

    private suspend fun sendJsonRpcOnce(
        server: McpServerDescriptor,
        method: String,
        params: JsonObject,
        expectSessionHeader: Boolean = false,
    ): Result<JsonElement> = runCatching {
        val reqId = requestCounter.getAndIncrement()
        val body = buildJsonObject {
            put("jsonrpc", "2.0")
            put("id", reqId)
            put("method", method)
            put("params", params)
        }.toString()

        val conn = (URL(server.endpointOrCommand.trim()).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = server.timeoutSeconds * 1000
            readTimeout = server.timeoutSeconds * 1000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json, text/event-stream")
            sessions[server.id]?.let { sid -> setRequestProperty("Mcp-Session-Id", sid) }

            if (server.authType != McpAuthType.NONE) {
                val secret = credentialRepository.readDecryptedApiKey(keyIdFor(server.id))
                if (!secret.isNullOrBlank()) {
                    val headerValue = if (server.authType == McpAuthType.BEARER_TOKEN) "Bearer $secret" else secret
                    setRequestProperty(server.authHeaderName.ifBlank { "Authorization" }, headerValue)
                }
            }
        }

        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code == 401 || code == 403) {
                throw SecurityException("MCP authentication failed (HTTP $code).")
            }
            if (code !in 200..299) {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IllegalStateException("MCP HTTP $code: ${errBody.take(200)}")
            }

            if (expectSessionHeader) {
                conn.getHeaderField("Mcp-Session-Id")?.takeIf { it.isNotBlank() }?.let { sid ->
                    sessions[server.id] = sid
                }
            }

            val contentType = conn.contentType.orEmpty().lowercase()
            val responseText = if (contentType.contains("text/event-stream")) {
                readFirstSseDataJson(conn)
            } else {
                conn.inputStream.bufferedReader().use { it.readText() }
            }

            val rpc = json.parseToJsonElement(responseText).jsonObject
            rpc["error"]?.let { errObj ->
                val msg = errObj.jsonObject["message"]?.jsonPrimitive?.content ?: errObj.toString()
                throw IllegalStateException("MCP JSON-RPC error: $msg")
            }
            rpc["result"] ?: JsonObject(emptyMap())
        } finally {
            conn.disconnect()
        }
    }

    private fun readFirstSseDataJson(conn: HttpURLConnection): String {
        val reader = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8))
        var line: String?
        while (reader.readLine().also { line = it } != null) {
            val trimmed = line?.trim().orEmpty()
            if (trimmed.startsWith("data:")) {
                val payload = trimmed.removePrefix("data:").trim()
                if (payload.isNotBlank() && payload != "[DONE]") return payload
            }
        }
        return "{}"
    }

    private suspend fun sendJsonRpcNotification(server: McpServerDescriptor, method: String) {
        runCatching {
            val body = buildJsonObject {
                put("jsonrpc", "2.0")
                put("method", method)
            }.toString()
            val conn = (URL(server.endpointOrCommand.trim()).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = server.timeoutSeconds * 1000
                readTimeout = server.timeoutSeconds * 1000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json, text/event-stream")
                sessions[server.id]?.let { sid -> setRequestProperty("Mcp-Session-Id", sid) }
                if (server.authType != McpAuthType.NONE) {
                    val secret = credentialRepository.readDecryptedApiKey(keyIdFor(server.id))
                    if (!secret.isNullOrBlank()) {
                        val headerValue = if (server.authType == McpAuthType.BEARER_TOKEN) "Bearer $secret" else secret
                        setRequestProperty(server.authHeaderName.ifBlank { "Authorization" }, headerValue)
                    }
                }
            }
            try {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                conn.responseCode
            } finally {
                conn.disconnect()
            }
        }
    }

    internal fun validateEndpointUrl(rawUrl: String): String? {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return "Invalid MCP server URL."
        val scheme = uri.scheme?.lowercase() ?: return "URL must include https:// (or http:// for localhost)."
        val host = uri.host?.lowercase() ?: return "URL must include a hostname."
        val isLocal = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
        if (scheme == "http" && !isLocal) {
            return "Remote MCP servers must use HTTPS. Plain HTTP is restricted to localhost."
        }
        if (scheme != "https" && scheme != "http") {
            return "Unsupported MCP URL scheme: $scheme"
        }
        return null
    }

    companion object {
        fun keyIdFor(serverId: String) = "mcp_cred_$serverId"
    }
}
