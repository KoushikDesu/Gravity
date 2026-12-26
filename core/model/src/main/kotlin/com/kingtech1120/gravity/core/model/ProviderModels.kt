package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProviderHealth(val displayName: String) {
    ACTIVE("Active"),
    HEALTHY("Healthy"),
    READY("Ready"),
    COOLDOWN("Cooldown"),
    AUTH_ERROR("Auth error"),
    QUOTA_EXHAUSTED("Quota exhausted"),
    DISABLED("Disabled"),
}

typealias ProviderHealthStatus = ProviderHealth

@Serializable
enum class ProviderKind(
    val displayName: String,
    val defaultBaseUrl: String,
    val isLocalCapable: Boolean = false,
) {
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1"),
    GEMINI("Google Gemini", "https://generativelanguage.googleapis.com/v1beta/openai"),
    ANTHROPIC("Anthropic", "https://api.anthropic.com/v1"),
    OPENAI_COMPATIBLE("OpenAI", "https://api.openai.com/v1"),
    NOUS_PORTAL("Nous Research", "https://inference-api.nousresearch.com/v1"),
    DEEPSEEK("DeepSeek", "https://api.deepseek.com/v1"),
    GROQ("Groq", "https://api.groq.com/openai/v1"),
    TOGETHER("Together AI", "https://api.together.xyz/v1"),
    FIREWORKS("Fireworks AI", "https://api.fireworks.ai/inference/v1"),
    MISTRAL("Mistral AI", "https://api.mistral.ai/v1"),
    XAI("xAI Grok", "https://api.x.ai/v1"),
    OLLAMA("Ollama (Local)", "http://localhost:11434/v1", isLocalCapable = true),
    HERMES_GATEWAY("Hermes Gateway", "", isLocalCapable = true),
    CUSTOM("Custom Endpoint", "", isLocalCapable = true);

    fun suggestedModels(): List<String> = when (this) {
        OPENROUTER -> listOf(
            "openrouter/auto",
            "meta-llama/llama-3.3-70b-instruct:free",
            "deepseek/deepseek-r1:free",
            "google/gemini-2.0-flash-exp:free",
            "qwen/qwen-2.5-coder-32b-instruct:free",
            "mistralai/mistral-small-3.1-24b-instruct:free",
            "nousresearch/hermes-3-llama-3.1-405b",
            "nousresearch/hermes-3-llama-3.1-70b",
            "anthropic/claude-sonnet-4",
            "anthropic/claude-3.7-sonnet",
            "anthropic/claude-3.5-haiku",
            "google/gemini-2.5-pro",
            "google/gemini-2.5-flash",
            "openai/gpt-4.1",
            "openai/gpt-4o",
            "openai/o3-mini",
            "deepseek/deepseek-chat",
            "deepseek/deepseek-r1",
            "qwen/qwen-2.5-coder-32b-instruct",
            "meta-llama/llama-3.3-70b-instruct",
        )
        GEMINI -> listOf(
            "gemini-2.5-pro",
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash",
            "gemini-2.0-flash-lite",
            "gemini-1.5-pro",
            "gemini-1.5-flash",
        )
        ANTHROPIC -> listOf(
            "claude-sonnet-4-20250514",
            "claude-opus-4-20250514",
            "claude-3-7-sonnet-latest",
            "claude-3-5-sonnet-latest",
            "claude-3-5-haiku-latest",
        )
        OPENAI_COMPATIBLE -> listOf(
            "gpt-4.1",
            "gpt-4.1-mini",
            "gpt-4.1-nano",
            "gpt-4o",
            "gpt-4o-mini",
            "o3-mini",
            "o4-mini",
            "o1",
        )
        NOUS_PORTAL -> listOf(
            "Hermes-3-Llama-3.1-405B",
            "Hermes-3-Llama-3.1-70B",
            "Hermes-3-Llama-3.1-8B",
            "DeepHermes-3-Llama-3-8B-Preview",
            "DeepHermes-3-Mistral-24B-Preview",
        )
        DEEPSEEK -> listOf("deepseek-chat", "deepseek-reasoner")
        GROQ -> listOf(
            "llama-3.3-70b-versatile",
            "llama-3.1-8b-instant",
            "deepseek-r1-distill-llama-70b",
            "qwen-2.5-coder-32b",
            "mixtral-8x7b-32768",
        )
        TOGETHER -> listOf(
            "Qwen/Qwen2.5-Coder-32B-Instruct",
            "meta-llama/Llama-3.3-70B-Instruct-Turbo",
            "deepseek-ai/DeepSeek-R1",
            "deepseek-ai/DeepSeek-V3",
        )
        FIREWORKS -> listOf(
            "accounts/fireworks/models/deepseek-r1",
            "accounts/fireworks/models/deepseek-v3",
            "accounts/fireworks/models/qwen2p5-coder-32b-instruct",
            "accounts/fireworks/models/llama-v3p3-70b-instruct",
        )
        MISTRAL -> listOf(
            "codestral-latest",
            "mistral-large-latest",
            "mistral-medium-latest",
            "mistral-small-latest",
            "devstral-small-2505",
        )
        XAI -> listOf("grok-3", "grok-3-mini", "grok-2-vision-1212")
        OLLAMA -> listOf("qwen2.5-coder:14b", "qwen2.5-coder:7b", "llama3.2:latest", "deepseek-r1:14b", "codellama:latest")
        HERMES_GATEWAY -> listOf("hermes-default", "anthropic/claude-sonnet-4", "google/gemini-2.5-pro", "openai/gpt-4o")
        CUSTOM -> listOf("default-model")
    }
}

@Serializable
enum class TaskType(val displayName: String) {
    QUICK_CHAT("Quick chat"),
    COMMAND_INTERPRETATION("Command interpretation"),
    CODING("Code generation"),
    DEBUGGING("Complex debugging"),
    PLANNING("Architecture planning"),
    REVIEW("Code review"),
    LARGE_CONTEXT("Large codebase analysis"),
    VISION("UI / Vision analysis"),
    TRANSCRIPTION("Audio transcription"),
    SPEECH_SYNTHESIS("Speech synthesis"),
    REALTIME_VOICE("Realtime voice conversation"),
}

@Serializable
data class ModelCapabilities(
    val contextWindowTokens: Int = 128_000,
    val maxOutputTokens: Int = 8_192,
    val supportsTools: Boolean = true,
    val supportsVision: Boolean = false,
    val supportsReasoning: Boolean = false,
    val supportsStreaming: Boolean = true,
    val supportsAudioInput: Boolean = false,
    val supportsAudioOutput: Boolean = false,
    val supportsRealtimeVoice: Boolean = false,
    val isFastLowCost: Boolean = false,
    val codingScore: Int = 70,
    val reasoningScore: Int = 70,
)

@Serializable
data class ModelDescriptor(
    val id: String,
    val providerId: String,
    val providerKind: ProviderKind = ProviderKind.OPENAI_COMPATIBLE,
    val displayName: String,
    val capabilities: ModelCapabilities = ModelCapabilities(),
    val priorityOrder: Int = 0,
    val costPer1kInputUsd: Double = 0.0,
    val costPer1kOutputUsd: Double = 0.0,
    val health: ProviderHealth = ProviderHealth.READY,
)

@Serializable
data class ProviderConfig(
    val id: String,
    val name: String,
    val providerKind: ProviderKind = ProviderKind.OPENAI_COMPATIBLE,
    val endpointUrl: String = providerKind.defaultBaseUrl,
    val keyLabel: String = "Primary Key",
    val maskedKey: String = "",
    val priority: Int = 0,
    val isEnabled: Boolean = true,
    val health: ProviderHealth = ProviderHealth.READY,
    val isLocalOnly: Boolean = false,
    val approvedForPrivateProjects: Boolean = false,
    val monthlyLimitUsd: Double? = null,
    val monthlyTokenLimit: Long? = null,
    val cooldownUntilEpochMs: Long = 0L,
)

@Serializable
data class ModelConfig(
    val id: String,
    val providerId: String,
    val displayName: String,
    val contextWindowLabel: String,
    val supportsTools: Boolean = true,
    val supportsVision: Boolean = false,
    val priorityOrder: Int = 0,
    val health: ProviderHealth = ProviderHealth.READY,
)

@Serializable
data class ModelRoutingConfig(
    val automaticRoutingEnabled: Boolean = true,
    val privateProjectProviderLock: Boolean = true,
    val localOnlyPreferred: Boolean = false,
    val manualOverrideModelId: String? = null,
    val defaultModelId: String? = null,
    val fastModelId: String? = null,
    val codingModelId: String? = null,
    val reasoningModelId: String? = null,
    val visionModelId: String? = null,
    val fallbackOrderModelIds: List<String> = emptyList(),
)

typealias ModelSelectionPolicy = ModelRoutingConfig

@Serializable
data class FallbackPolicy(
    val maxRetriesPerProvider: Int = 2,
    val baseBackoffMs: Long = 500L,
    val maxBackoffMs: Long = 4_000L,
    val cooldownDurationMs: Long = 30_000L,
    val allowCrossProviderFallback: Boolean = true,
)

@Serializable
data class ModelExecutionContext(
    val taskType: TaskType = TaskType.CODING,
    val privacyMode: ProjectPrivacyMode = ProjectPrivacyMode.STANDARD,
    val requiresVision: Boolean = false,
    val requiresTools: Boolean = false,
    val estimatedInputTokens: Int = 0,
    val hasSideEffectsStarted: Boolean = false,
)

@Serializable
data class ModelRouteDecision(
    val model: ModelDescriptor,
    val provider: ProviderConfig,
    val selectionReason: String,
    val fallbackChain: List<Pair<ModelDescriptor, ProviderConfig>> = emptyList(),
)

@Serializable
data class ModelUsageRecord(
    val id: String,
    val modelId: String,
    val providerId: String,
    val estimatedInputTokens: Int,
    val estimatedOutputTokens: Int,
    val estimatedCostUsd: Double,
    val timestampEpochMs: Long,
)

@Serializable
data class ContextAssemblyResult(
    val messages: List<Pair<String, String>>,
    val estimatedTokens: Int,
    val contextWindowTokens: Int,
    val trimmedMessageCount: Int,
    val summaryInserted: Boolean,
    val overflowsWindow: Boolean,
)
