package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.AgentError
import com.kingtech1120.gravity.core.model.FallbackPolicy
import com.kingtech1120.gravity.core.model.ProviderHealth
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProviderHealthTracker @Inject constructor() {

    private data class ProviderState(
        val health: ProviderHealth = ProviderHealth.READY,
        val cooldownUntilEpochMs: Long = 0L,
        val consecutiveFailures: Int = 0,
        val lastError: String? = null,
    )

    private val states = ConcurrentHashMap<String, ProviderState>()

    fun getHealth(providerId: String, nowEpochMs: Long = System.currentTimeMillis()): ProviderHealth {
        val state = states[providerId] ?: return ProviderHealth.READY
        if (state.health == ProviderHealth.COOLDOWN && nowEpochMs >= state.cooldownUntilEpochMs) {
            return ProviderHealth.READY
        }
        return state.health
    }

    fun isAvailable(providerId: String, nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        return when (getHealth(providerId, nowEpochMs)) {
            ProviderHealth.ACTIVE, ProviderHealth.HEALTHY, ProviderHealth.READY -> true
            ProviderHealth.COOLDOWN, ProviderHealth.AUTH_ERROR, ProviderHealth.QUOTA_EXHAUSTED, ProviderHealth.DISABLED -> false
        }
    }

    fun recordSuccess(providerId: String) {
        states[providerId] = ProviderState(
            health = ProviderHealth.HEALTHY,
            cooldownUntilEpochMs = 0L,
            consecutiveFailures = 0,
            lastError = null,
        )
    }

    fun recordFailure(
        providerId: String,
        error: AgentError,
        policy: FallbackPolicy = FallbackPolicy(),
        nowEpochMs: Long = System.currentTimeMillis(),
    ) {
        val prev = states[providerId] ?: ProviderState()
        val nextFailures = prev.consecutiveFailures + 1

        states[providerId] = when (error) {
            is AgentError.AuthenticationFailure -> ProviderState(
                health = ProviderHealth.AUTH_ERROR,
                consecutiveFailures = nextFailures,
                lastError = error.message,
            )
            is AgentError.RateLimited -> {
                val backoffMs = ((error.retryAfterSeconds?.times(1000L)) ?: (policy.cooldownDurationMs * nextFailures))
                    .coerceAtMost(policy.cooldownDurationMs * 4)
                ProviderState(
                    health = ProviderHealth.COOLDOWN,
                    cooldownUntilEpochMs = nowEpochMs + backoffMs,
                    consecutiveFailures = nextFailures,
                    lastError = error.message,
                )
            }
            is AgentError.ContextLimitExceeded -> {
                // Context overflow does not mean the provider itself is unhealthy.
                prev.copy(lastError = error.message)
            }
            is AgentError.ConnectionFailure, is AgentError.RuntimeUnavailable, is AgentError.ModelUnavailable -> {
                val cooldownMs = (policy.cooldownDurationMs * nextFailures).coerceAtMost(policy.cooldownDurationMs * 4)
                ProviderState(
                    health = ProviderHealth.COOLDOWN,
                    cooldownUntilEpochMs = nowEpochMs + cooldownMs,
                    consecutiveFailures = nextFailures,
                    lastError = error.message,
                )
            }
            else -> prev.copy(consecutiveFailures = nextFailures, lastError = error.message)
        }
    }

    fun reset(providerId: String) {
        states.remove(providerId)
    }
}
