package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.AgentError
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

object HermesErrorClassifier {

    fun fromHttpStatus(statusCode: Int, responseBody: String): AgentError = when (statusCode) {
        401, 403 -> AgentError.AuthenticationFailure("Authentication failed (HTTP $statusCode). Check your Hermes API_SERVER_KEY.")
        404 -> AgentError.ModelUnavailable("Requested model or endpoint not found (HTTP 404).")
        413 -> AgentError.ContextLimitExceeded("Context window or payload limit exceeded (HTTP 413).")
        429 -> AgentError.RateLimited("Hermes gateway rate-limited (HTTP 429). Retry shortly.")
        400, 422 -> {
            if (responseBody.contains("context", ignoreCase = true) || responseBody.contains("token", ignoreCase = true)) {
                AgentError.ContextLimitExceeded("Context limit exceeded: ${responseBody.take(160)}")
            } else {
                AgentError.InvalidToolCall("Bad request (HTTP $statusCode): ${responseBody.take(160)}")
            }
        }
        in 500..599 -> AgentError.RuntimeUnavailable("Hermes server error (HTTP $statusCode).")
        else -> AgentError.Unknown("Unexpected HTTP $statusCode from Hermes gateway.")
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
