package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.AgentError
import com.kingtech1120.gravity.core.model.FallbackPolicy
import com.kingtech1120.gravity.core.model.ModelExecutionContext
import com.kingtech1120.gravity.core.model.ModelRoutingConfig
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import com.kingtech1120.gravity.core.model.ProviderConfig
import com.kingtech1120.gravity.core.model.ProviderHealth
import com.kingtech1120.gravity.core.model.ProviderKind
import com.kingtech1120.gravity.core.model.TaskType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IntelligentModelRouterTest {

    private val geminiProvider = ProviderConfig(
        id = "gemini_1",
        name = "Gemini Work",
        providerKind = ProviderKind.GEMINI,
        priority = 1,
        approvedForPrivateProjects = false,
    )

    private val anthropicProvider = ProviderConfig(
        id = "anthropic_1",
        name = "Anthropic Primary",
        providerKind = ProviderKind.ANTHROPIC,
        priority = 0,
        approvedForPrivateProjects = true,
    )

    private val ollamaProvider = ProviderConfig(
        id = "ollama_local",
        name = "Local Ollama",
        providerKind = ProviderKind.OLLAMA,
        priority = 2,
        isLocalOnly = true,
        approvedForPrivateProjects = true,
    )

    @Test
    fun `automatic selection picks coding specialist for coding and vision model for vision`() {
        val tracker = ProviderHealthTracker()
        val router = IntelligentModelRouter(tracker)
        val providers = listOf(geminiProvider, anthropicProvider, ollamaProvider)

        val codingDecision = router.route(
            context = ModelExecutionContext(taskType = TaskType.CODING),
            routingConfig = ModelRoutingConfig(automaticRoutingEnabled = true),
            providers = providers,
        )
        assertNotNull(codingDecision)
        assertEquals("claude-sonnet-4-20250514", codingDecision!!.model.id)

        val visionDecision = router.route(
            context = ModelExecutionContext(taskType = TaskType.VISION, requiresVision = true),
            routingConfig = ModelRoutingConfig(automaticRoutingEnabled = true),
            providers = providers,
        )
        assertNotNull(visionDecision)
        assertTrue(visionDecision!!.model.capabilities.supportsVision)
    }

    @Test
    fun `manual override forces specific model when eligible`() {
        val tracker = ProviderHealthTracker()
        val router = IntelligentModelRouter(tracker)
        val providers = listOf(geminiProvider, anthropicProvider, ollamaProvider)

        val decision = router.route(
            context = ModelExecutionContext(taskType = TaskType.CODING),
            routingConfig = ModelRoutingConfig(manualOverrideModelId = "gemini-2.5-flash"),
            providers = providers,
        )
        assertNotNull(decision)
        assertEquals("gemini-2.5-flash", decision!!.model.id)
    }

    @Test
    fun `private project lock blocks unapproved cloud providers`() {
        val tracker = ProviderHealthTracker()
        val router = IntelligentModelRouter(tracker)

        val decision = router.route(
            context = ModelExecutionContext(
                taskType = TaskType.CODING,
                privacyMode = ProjectPrivacyMode.PRIVATE,
            ),
            routingConfig = ModelRoutingConfig(privateProjectProviderLock = true),
            providers = listOf(geminiProvider), // approvedForPrivateProjects = false
        )
        assertNull(decision)
    }

    @Test
    fun `circuit breaker puts rate-limited provider in cooldown and routes to fallback`() {
        val tracker = ProviderHealthTracker()
        val router = IntelligentModelRouter(tracker)
        val now = 1_000_000L

        tracker.recordFailure(
            providerId = anthropicProvider.id,
            error = AgentError.RateLimited("429"),
            policy = FallbackPolicy(cooldownDurationMs = 30_000L),
            nowEpochMs = now,
        )
        assertEquals(ProviderHealth.COOLDOWN, tracker.getHealth(anthropicProvider.id, now))
        assertFalse(tracker.isAvailable(anthropicProvider.id, now))

        val decision = router.route(
            context = ModelExecutionContext(taskType = TaskType.CODING),
            routingConfig = ModelRoutingConfig(),
            providers = listOf(anthropicProvider, geminiProvider),
            nowEpochMs = now + 5_000L,
        )
        assertNotNull(decision)
        assertEquals(geminiProvider.id, decision!!.provider.id)

        // After cooldown expires, provider becomes available again
        assertTrue(tracker.isAvailable(anthropicProvider.id, now + 31_000L))
    }

    @Test
    fun `invalid credentials mark provider auth error immediately`() {
        val tracker = ProviderHealthTracker()
        tracker.recordFailure(
            providerId = geminiProvider.id,
            error = AgentError.AuthenticationFailure("401"),
        )
        assertEquals(ProviderHealth.AUTH_ERROR, tracker.getHealth(geminiProvider.id))
        assertFalse(tracker.isAvailable(geminiProvider.id))
    }

    @Test
    fun `context manager preserves system rules and recent messages within budget`() {
        val cm = ContextManager()
        val history = (1..20).map { i ->
            "user" to "Message $i: " + "x".repeat(400)
        }
        val result = cm.assembleContext(
            systemInstructions = "Always obey Gravity security rules.",
            history = history,
            currentPrompt = "Fix AuthRepository",
            contextWindowTokens = 2_000,
            responseBudgetTokens = 500,
        )

        assertTrue(result.trimmedMessageCount > 0)
        assertTrue(result.summaryInserted)
        assertFalse(result.overflowsWindow)
        assertEquals("Always obey Gravity security rules.", result.messages.first().second)
        assertEquals("Fix AuthRepository", result.messages.last().second)
    }
}
