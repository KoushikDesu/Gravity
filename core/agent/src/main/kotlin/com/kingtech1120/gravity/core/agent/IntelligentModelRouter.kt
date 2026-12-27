package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.ModelCapabilities
import com.kingtech1120.gravity.core.model.ModelConfig
import com.kingtech1120.gravity.core.model.ModelDescriptor
import com.kingtech1120.gravity.core.model.ModelExecutionContext
import com.kingtech1120.gravity.core.model.ModelRouteDecision
import com.kingtech1120.gravity.core.model.ModelRoutingConfig
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import com.kingtech1120.gravity.core.model.ProviderConfig
import com.kingtech1120.gravity.core.model.ProviderKind
import com.kingtech1120.gravity.core.model.TaskType
import javax.inject.Inject
import javax.inject.Singleton

object DefaultModelCatalog {
    fun builtInModelsFor(provider: ProviderConfig): List<ModelDescriptor> = when (provider.providerKind) {
        ProviderKind.HERMES_GATEWAY -> listOf(
            ModelDescriptor(
                id = "hermes-agent",
                providerId = provider.id,
                providerKind = ProviderKind.HERMES_GATEWAY,
                displayName = "Hermes Agent (Gateway)",
                capabilities = ModelCapabilities(
                    contextWindowTokens = 128_000,
                    supportsTools = true,
                    supportsReasoning = true,
                    codingScore = 88,
                    reasoningScore = 88,
                ),
            ),
        )
        ProviderKind.GEMINI -> listOf(
            ModelDescriptor(
                id = "gemini-2.5-pro",
                providerId = provider.id,
                providerKind = ProviderKind.GEMINI,
                displayName = "Gemini 2.5 Pro",
                capabilities = ModelCapabilities(
                    contextWindowTokens = 1_000_000,
                    supportsTools = true,
                    supportsVision = true,
                    supportsReasoning = true,
                    codingScore = 92,
                    reasoningScore = 95,
                ),
            ),
            ModelDescriptor(
                id = "gemini-2.5-flash",
                providerId = provider.id,
                providerKind = ProviderKind.GEMINI,
                displayName = "Gemini 2.5 Flash",
                capabilities = ModelCapabilities(
                    contextWindowTokens = 1_000_000,
                    supportsTools = true,
                    supportsVision = true,
                    isFastLowCost = true,
                    codingScore = 82,
                    reasoningScore = 80,
                ),
            ),
        )
        ProviderKind.ANTHROPIC -> listOf(
            ModelDescriptor(
                id = "claude-sonnet-4-20250514",
                providerId = provider.id,
                providerKind = ProviderKind.ANTHROPIC,
                displayName = "Claude Sonnet 4",
                capabilities = ModelCapabilities(
                    contextWindowTokens = 200_000,
                    supportsTools = true,
                    supportsVision = true,
                    supportsReasoning = true,
                    codingScore = 95,
                    reasoningScore = 92,
                ),
            ),
        )
        ProviderKind.OPENROUTER -> listOf(
            ModelDescriptor(
                id = "openrouter/auto",
                providerId = provider.id,
                providerKind = ProviderKind.OPENROUTER,
                displayName = "OpenRouter Auto (Best Available)",
                capabilities = ModelCapabilities(
                    contextWindowTokens = 200_000,
                    supportsTools = true,
                    supportsVision = true,
                    supportsReasoning = true,
                    codingScore = 95,
                    reasoningScore = 94,
                ),
            ),
            ModelDescriptor(
                id = "anthropic/claude-sonnet-4",
                providerId = provider.id,
                providerKind = ProviderKind.OPENROUTER,
                displayName = "Claude Sonnet 4 (OpenRouter)",
                capabilities = ModelCapabilities(
                    contextWindowTokens = 200_000,
                    supportsTools = true,
                    supportsVision = true,
                    supportsReasoning = true,
                    codingScore = 94,
                    reasoningScore = 91,
                ),
            ),
            ModelDescriptor(
                id = "openai/gpt-4.1-mini",
                providerId = provider.id,
                providerKind = ProviderKind.OPENROUTER,
                displayName = "GPT-4.1 Mini (OpenRouter)",
                capabilities = ModelCapabilities(
                    contextWindowTokens = 128_000,
                    supportsTools = true,
                    supportsVision = true,
                    isFastLowCost = true,
                    codingScore = 80,
                    reasoningScore = 78,
                ),
            ),
            ModelDescriptor(
                id = "meta-llama/llama-3.3-70b-instruct:free",
                providerId = provider.id,
                providerKind = ProviderKind.OPENROUTER,
                displayName = "Llama 3.3 70B (Free)",
                capabilities = ModelCapabilities(
                    contextWindowTokens = 128_000,
                    supportsTools = true,
                    isFastLowCost = true,
                    codingScore = 82,
                    reasoningScore = 80,
                ),
                priorityOrder = 2,
            ),
            ModelDescriptor(
                id = "deepseek/deepseek-r1:free",
                providerId = provider.id,
                providerKind = ProviderKind.OPENROUTER,
                displayName = "DeepSeek R1 (Free)",
                capabilities = ModelCapabilities(
                    contextWindowTokens = 64_000,
                    supportsTools = false,
                    supportsReasoning = true,
                    isFastLowCost = true,
                    codingScore = 85,
                    reasoningScore = 90,
                ),
                priorityOrder = 3,
            ),
        )
        ProviderKind.OPENAI_COMPATIBLE -> listOf(
            ModelDescriptor(
                id = "gpt-4.1",
                providerId = provider.id,
                providerKind = ProviderKind.OPENAI_COMPATIBLE,
                displayName = "GPT-4.1",
                capabilities = ModelCapabilities(
                    contextWindowTokens = 128_000,
                    supportsTools = true,
                    supportsVision = true,
                    supportsReasoning = true,
                    codingScore = 90,
                    reasoningScore = 89,
                ),
            ),
        )
        ProviderKind.OLLAMA -> listOf(
            ModelDescriptor(
                id = "qwen2.5-coder:14b",
                providerId = provider.id,
                providerKind = ProviderKind.OLLAMA,
                displayName = "Qwen 2.5 Coder 14B (Local)",
                capabilities = ModelCapabilities(
                    contextWindowTokens = 32_768,
                    supportsTools = true,
                    isFastLowCost = true,
                    codingScore = 84,
                    reasoningScore = 78,
                ),
            ),
        )
        ProviderKind.CUSTOM -> listOf(
            ModelDescriptor(
                id = "custom-model",
                providerId = provider.id,
                providerKind = ProviderKind.CUSTOM,
                displayName = "${provider.name} Model",
                capabilities = ModelCapabilities(contextWindowTokens = 64_000),
            ),
        )
        else -> provider.providerKind.suggestedModels().mapIndexed { idx, modelId ->
            ModelDescriptor(
                id = modelId,
                providerId = provider.id,
                providerKind = provider.providerKind,
                displayName = modelId,
                capabilities = ModelCapabilities(
                    contextWindowTokens = 128_000,
                    supportsTools = true,
                    supportsReasoning = modelId.contains("r1", ignoreCase = true) || modelId.contains("reasoner", ignoreCase = true),
                    isFastLowCost = idx > 0,
                    codingScore = if (idx == 0) 90 else 84,
                    reasoningScore = if (idx == 0) 90 else 82,
                ),
                priorityOrder = idx,
            )
        }
    }
}

@Singleton
class IntelligentModelRouter @Inject constructor(
    private val healthTracker: ProviderHealthTracker,
) : ModelRouter {

    override suspend fun selectModel(
        taskType: TaskType,
        privacyMode: ProjectPrivacyMode,
        routingConfig: ModelRoutingConfig,
        providers: List<ProviderConfig>,
        models: List<ModelConfig>,
    ): ModelConfig? {
        val decision = route(
            context = ModelExecutionContext(taskType = taskType, privacyMode = privacyMode),
            routingConfig = routingConfig,
            providers = providers,
            customDescriptors = models.map { m ->
                val provider = providers.firstOrNull { it.id == m.providerId }
                ModelDescriptor(
                    id = m.id,
                    providerId = m.providerId,
                    providerKind = provider?.providerKind ?: ProviderKind.OPENAI_COMPATIBLE,
                    displayName = m.displayName,
                    capabilities = ModelCapabilities(supportsTools = m.supportsTools, supportsVision = m.supportsVision),
                    priorityOrder = m.priorityOrder,
                    health = m.health,
                )
            },
        ) ?: return null

        return ModelConfig(
            id = decision.model.id,
            providerId = decision.provider.id,
            displayName = decision.model.displayName,
            contextWindowLabel = "${decision.model.capabilities.contextWindowTokens / 1000}k",
            supportsTools = decision.model.capabilities.supportsTools,
            supportsVision = decision.model.capabilities.supportsVision,
            priorityOrder = decision.model.priorityOrder,
            health = decision.provider.health,
        )
    }

    fun route(
        context: ModelExecutionContext,
        routingConfig: ModelRoutingConfig,
        providers: List<ProviderConfig>,
        customDescriptors: List<ModelDescriptor> = emptyList(),
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ModelRouteDecision? {
        // 1. Filter enabled & healthy providers
        val eligibleProviders = providers
            .filter { it.isEnabled && healthTracker.isAvailable(it.id, nowEpochMs) }
            .filter { provider ->
                if (context.privacyMode == ProjectPrivacyMode.PRIVATE && routingConfig.privateProjectProviderLock) {
                    provider.isLocalOnly || provider.approvedForPrivateProjects || provider.providerKind.isLocalCapable
                } else {
                    true
                }
            }
            .sortedWith(
                compareBy<ProviderConfig>(
                    { if (routingConfig.localOnlyPreferred && !it.isLocalOnly && !it.providerKind.isLocalCapable) 1 else 0 },
                    { it.priority },
                ),
            )

        if (eligibleProviders.isEmpty()) return null

        // 2. Build candidate (ModelDescriptor, ProviderConfig) pairs
        val candidates = eligibleProviders.flatMap { provider ->
            val descriptors = customDescriptors.filter { it.providerId == provider.id }
                .ifEmpty { DefaultModelCatalog.builtInModelsFor(provider) }
            descriptors.map { it to provider }
        }.filter { (model, _) ->
            (!context.requiresVision || model.capabilities.supportsVision) &&
                (!context.requiresTools || model.capabilities.supportsTools) &&
                (context.estimatedInputTokens <= 0 || model.capabilities.contextWindowTokens >= context.estimatedInputTokens)
        }

        if (candidates.isEmpty()) return null

        // 3. Manual override
        routingConfig.manualOverrideModelId?.let { overrideId ->
            candidates.firstOrNull { (m, _) -> m.id == overrideId }?.let { (m, p) ->
                val fallbacks = candidates.filterNot { it.first.id == m.id && it.second.id == p.id }
                return ModelRouteDecision(
                    model = m,
                    provider = p,
                    selectionReason = "Manual override selected ${m.displayName}",
                    fallbackChain = fallbacks,
                )
            }
        }

        // 4. Role-based explicit preference or automatic task scoring
        val ranked = if (!routingConfig.automaticRoutingEnabled && routingConfig.defaultModelId != null) {
            candidates.sortedBy { (m, p) -> if (m.id == routingConfig.defaultModelId) -1 else p.priority }
        } else {
            candidates.sortedByDescending { (model, provider) ->
                scoreCandidate(model, provider, context, routingConfig)
            }
        }

        val primary = ranked.first()
        val reason = buildSelectionReason(primary.first, primary.second, context, routingConfig)
        return ModelRouteDecision(
            model = primary.first,
            provider = primary.second,
            selectionReason = reason,
            fallbackChain = ranked.drop(1),
        )
    }

    private fun scoreCandidate(
        model: ModelDescriptor,
        provider: ProviderConfig,
        context: ModelExecutionContext,
        routingConfig: ModelRoutingConfig,
    ): Int {
        var score = 100 - (provider.priority * 10) - (model.priorityOrder * 5)
        if (routingConfig.localOnlyPreferred && (provider.isLocalOnly || provider.providerKind == ProviderKind.OLLAMA)) {
            score += 40
        }
        when (context.taskType) {
            TaskType.QUICK_CHAT, TaskType.COMMAND_INTERPRETATION -> {
                if (model.id == routingConfig.fastModelId) score += 50
                if (model.capabilities.isFastLowCost) score += 30
            }
            TaskType.LARGE_CONTEXT -> {
                score += (model.capabilities.contextWindowTokens / 25_000).coerceAtMost(50)
            }
            TaskType.DEBUGGING, TaskType.PLANNING -> {
                if (model.id == routingConfig.reasoningModelId) score += 50
                score += model.capabilities.reasoningScore / 2
            }
            TaskType.VISION -> {
                if (model.id == routingConfig.visionModelId) score += 50
                if (model.capabilities.supportsVision) score += 35
            }
            TaskType.CODING, TaskType.REVIEW -> {
                if (model.id == routingConfig.codingModelId) score += 50
                score += model.capabilities.codingScore / 2
            }
            TaskType.TRANSCRIPTION -> {
                if (model.capabilities.supportsAudioInput) score += 60
            }
            TaskType.SPEECH_SYNTHESIS -> {
                if (model.capabilities.supportsAudioOutput) score += 60
            }
            TaskType.REALTIME_VOICE -> {
                if (model.capabilities.supportsRealtimeVoice) score += 70
            }
        }
        return score
    }

    private fun buildSelectionReason(
        model: ModelDescriptor,
        provider: ProviderConfig,
        context: ModelExecutionContext,
        routingConfig: ModelRoutingConfig,
    ): String {
        val privacyTag = if (context.privacyMode == ProjectPrivacyMode.PRIVATE) " (Private-approved)" else ""
        val modeTag = if (routingConfig.automaticRoutingEnabled) "Auto-routed for ${context.taskType.displayName}" else "Default selection"
        return "$modeTag -> ${model.displayName} via ${provider.name}$privacyTag"
    }
}
