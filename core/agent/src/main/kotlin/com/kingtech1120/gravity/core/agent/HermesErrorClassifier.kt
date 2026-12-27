package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.AgentError
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

object HermesErrorClassifier {

    fun fromHttpStatus(statusCode: Int, responseBody: String): AgentError {
        val snippet = responseBody.trim().take(160)
        val suffix = if (snippet.isNotBlank()) " — $snippet" else ""
        return when (statusCode) {
            401, 403 -> AgentError.AuthenticationFailure("Authentication failed (HTTP $statusCode)$suffix")
            404 -> AgentError.ModelUnavailable("Requested model or endpoint not found (HTTP 404)$suffix")
            408 -> AgentError.ConnectionFailure("Request timed out (HTTP 408)$suffix")
            410 -> AgentError.ModelUnavailable("Model or endpoint retired/gone (HTTP 410)$suffix")
            413 -> AgentError.ContextLimitExceeded("Context window or payload limit exceeded (HTTP 413)$suffix")
            429 -> AgentError.RateLimited("Provider rate-limited (HTTP 429)$suffix")
            400, 422 -> {
                if (responseBody.contains("context", ignoreCase = true) || responseBody.contains("token", ignoreCase = true)) {
                    AgentError.ContextLimitExceeded("Context limit exceeded: $snippet")
                } else {
                    AgentError.InvalidToolCall("Bad request (HTTP $statusCode): $snippet")
                }
            }
            in 500..599 -> AgentError.RuntimeUnavailable("Provider server error (HTTP $statusCode)$suffix")
            else -> AgentError.Unknown("Unexpected HTTP $statusCode from provider$suffix")
        }
    }

    fun fromThrowable(t: Throwable): AgentError = when (t) {
        is SocketTimeoutException -> AgentError.ConnectionFailure("Connection timed out waiting for Hermes gateway.")
        is UnknownHostException -> AgentError.ConnectionFailure("Cannot resolve Hermes server hostname.")
        is SSLException -> AgentError.ConnectionFailure("TLS/HTTPS verification failed: ${t.message ?: "certificate error"}")
        is IOException -> AgentError.ConnectionFailure("Network I/O error: ${t.message ?: "disconnected"}")
        is kotlinx.coroutines.CancellationException -> AgentError.Cancelled("Cancelled by user")
        else -> AgentError.Unknown(t.message ?: "Unknown Hermes runtime error")
    }

    fun isSafeToRetry(error: AgentError, hasSideEffectsStarted: Boolean): Boolean {
        if (hasSideEffectsStarted) return false
        return error.isTransient
    }
}
