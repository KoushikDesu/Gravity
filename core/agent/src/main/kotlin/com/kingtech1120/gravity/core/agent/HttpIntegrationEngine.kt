package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.HttpIntegrationConfig
import com.kingtech1120.gravity.core.model.HttpIntegrationRequest
import com.kingtech1120.gravity.core.model.HttpIntegrationResponse
import com.kingtech1120.gravity.core.model.McpAuthType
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
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HttpIntegrationEngine @Inject constructor(
    private val credentialRepository: CredentialRepository,
    private val permissionEvaluator: PermissionEvaluator,
    private val permissionRepository: PermissionRepository,
    private val preferencesDataSource: GravityPreferencesDataSource,
) {

    suspend fun execute(
        config: HttpIntegrationConfig,
        request: HttpIntegrationRequest,
        policy: PermissionPolicy,
    ): Result<HttpIntegrationResponse> = withContext(Dispatchers.IO) {
        if (!config.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Integration '${config.name}' is disabled."))
        }
        if (policy.privacyMode == ProjectPrivacyMode.PRIVATE && !config.isTrustedForPrivateProjects) {
            return@withContext Result.failure(
                SecurityException("Private project blocks calling untrusted HTTP integration '${config.name}'."),
            )
        }

        val fullUrl = buildTargetUrl(config.baseUrl, request.path, request.queryParams)
        val urlErr = validateUrl(fullUrl)
        if (urlErr != null) return@withContext Result.failure(SecurityException(urlErr))

        val prefs = preferencesDataSource.preferences.first()
        val risk = if (request.method.isIdempotentSafeRetry) OperationRisk.MEDIUM else OperationRisk.HIGH
        val decision = permissionEvaluator.evaluate(
            globalAutonomyCap = prefs.globalAutonomyCap,
            policy = policy,
            permissionType = PermissionType.NETWORK_REQUEST,
            risk = risk,
        )
        permissionRepository.recordAuditEvent(
            PermissionAuditEvent(
                id = UUID.randomUUID().toString(),
                projectId = policy.projectId,
                permissionType = PermissionType.NETWORK_REQUEST,
                actionSummary = "http.${config.name}: ${request.method.verb} ${request.path}",
                decision = if (decision is PermissionDecision.Allowed) "Allowed" else "Blocked",
                risk = risk,
                timestampEpochMs = System.currentTimeMillis(),
            ),
        )
        if (decision !is PermissionDecision.Allowed) {
            return@withContext Result.failure(SecurityException("Permission required for HTTP ${request.method.verb} on '${config.name}'."))
        }

        val maxAttempts = if (request.method.isIdempotentSafeRetry) request.maxRetries.coerceIn(1, 3) else 1
        var lastError: Throwable = IllegalStateException("HTTP request failed")

        for (attempt in 1..maxAttempts) {
            if (attempt > 1) delay(400L * attempt)
            val startMs = System.currentTimeMillis()
            val attemptRes = runCatching {
                val conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = request.method.verb
                    connectTimeout = config.timeoutSeconds * 1000
                    readTimeout = config.timeoutSeconds * 1000
                    setRequestProperty("Accept", "application/json")
                    request.headers.forEach { (k, v) ->
                        if (!k.equals("Authorization", ignoreCase = true)) {
                            setRequestProperty(k, v)
                        }
                    }
                    if (config.authType != McpAuthType.NONE) {
                        val secret = credentialRepository.readDecryptedApiKey(keyIdFor(config.id))
                        if (!secret.isNullOrBlank()) {
                            val headerVal = if (config.authType == McpAuthType.BEARER_TOKEN) "Bearer $secret" else secret
                            setRequestProperty(config.authHeaderName.ifBlank { "Authorization" }, headerVal)
                        }
                    }
                    val jsonBody = request.jsonBody
                    if (jsonBody != null && !request.method.isIdempotentSafeRetry) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json")
                        outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
                    }
                }
                try {
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    val sanitized = SecretRedactionFilter.redactSecrets(raw)
                    val truncated = sanitized.length > 16_000
                    val body = if (truncated) sanitized.take(16_000) + "\n...[truncated]" else sanitized
                    HttpIntegrationResponse(
                        statusCode = code,
                        body = body,
                        durationMs = System.currentTimeMillis() - startMs,
                        truncated = truncated,
                    )
                } finally {
                    conn.disconnect()
                }
            }

            if (attemptRes.isSuccess) return@withContext attemptRes
            lastError = attemptRes.exceptionOrNull() ?: lastError
        }

        Result.failure(lastError)
    }

    private fun buildTargetUrl(baseUrl: String, path: String, query: Map<String, String>): String {
        val base = baseUrl.trim().trimEnd('/')
        val cleanPath = if (path.isBlank()) "" else "/" + path.trimStart('/')
        if (query.isEmpty()) return "$base$cleanPath"
        val qs = query.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        return "$base$cleanPath?$qs"
    }

    private fun validateUrl(rawUrl: String): String? {
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return "Invalid HTTP URL."
        val scheme = uri.scheme?.lowercase() ?: return "URL must use https:// or localhost http://."
        val host = uri.host?.lowercase() ?: return "URL missing host."
        val isLocal = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
        if (scheme == "http" && !isLocal) return "Remote HTTP integrations must use HTTPS."
        if (scheme != "https" && scheme != "http") return "Unsupported URL scheme: $scheme"
        return null
    }

    companion object {
        fun keyIdFor(integrationId: String) = "http_cred_$integrationId"
    }
}
