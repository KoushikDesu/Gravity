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
    HERMES_GATEWAY("Hermes Gateway", "", isLocalCapable = true),
    GEMINI("Google Gemini", "https://generativelanguage.googleapis.com/v1beta/openai"),
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1"),
    OPENAI_COMPATIBLE("OpenAI Compatible", "https://api.openai.com/v1"),
    ANTHROPIC("Anthropic", "https://api.anthropic.com/v1"),
    OLLAMA("Ollama", "http://localhost:11434/v1", isLocalCapable = true),
    CUSTOM("Custom Endpoint", "", isLocalCapable = true),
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
