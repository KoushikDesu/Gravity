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
    val apiKeyUrl: String = "",
) {
    OPENROUTER(
        displayName = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        apiKeyUrl = "https://openrouter.ai/keys",
    ),
    GEMINI(
        displayName = "Google AI Studio (Gemini)",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
        apiKeyUrl = "https://aistudio.google.com/app/apikey",
    ),
    ANTHROPIC(
        displayName = "Anthropic (Claude)",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        apiKeyUrl = "https://console.anthropic.com/settings/keys",
    ),
    OPENAI_COMPATIBLE(
        displayName = "OpenAI API",
        defaultBaseUrl = "https://api.openai.com/v1",
        apiKeyUrl = "https://platform.openai.com/api-keys",
    ),
    NOUS_PORTAL(
        displayName = "Nous Portal",
        defaultBaseUrl = "https://inference-api.nousresearch.com/v1",
        apiKeyUrl = "https://portal.nousresearch.com",
    ),
    DEEPSEEK(
        displayName = "DeepSeek",
        defaultBaseUrl = "https://api.deepseek.com/v1",
        apiKeyUrl = "https://platform.deepseek.com/api_keys",
    ),
    XAI(
        displayName = "xAI (Grok)",
        defaultBaseUrl = "https://api.x.ai/v1",
        apiKeyUrl = "https://console.x.ai",
    ),
    NVIDIA_NIM(
        displayName = "NVIDIA NIM",
        defaultBaseUrl = "https://integrate.api.nvidia.com/v1",
        apiKeyUrl = "https://build.nvidia.com/explore/discover",
    ),
    ZAI_GLM(
        displayName = "Z.AI / GLM",
        defaultBaseUrl = "https://api.z.ai/api/paas/v4",
        apiKeyUrl = "https://z.ai/manage-apikey/apikey-list",
    ),
    KIMI_MOONSHOT(
        displayName = "Kimi / Moonshot",
        defaultBaseUrl = "https://api.moonshot.ai/v1",
        apiKeyUrl = "https://platform.moonshot.ai/console/api-keys",
    ),
    ALIBABA_QWEN(
        displayName = "Qwen Cloud (Alibaba)",
        defaultBaseUrl = "https://dashscope-intl.aliyuncs.com/compatible-mode/v1",
        apiKeyUrl = "https://bailian.console.alibabacloud.com/",
    ),
    MINIMAX(
        displayName = "MiniMax",
        defaultBaseUrl = "https://api.minimax.io/v1",
        apiKeyUrl = "https://platform.minimax.io/",
    ),
    STEPFUN(
        displayName = "StepFun Step Plan",
        defaultBaseUrl = "https://api.stepfun.ai/v1",
        apiKeyUrl = "https://platform.stepfun.ai/",
    ),
    XIAOMI_MIMO(
        displayName = "Xiaomi MiMo",
        defaultBaseUrl = "https://api.xiaomimimo.com/v1",
        apiKeyUrl = "https://platform.xiaomimimo.com/",
    ),
    NOVITA(
        displayName = "NovitaAI",
        defaultBaseUrl = "https://api.novita.ai/v3/openai",
        apiKeyUrl = "https://novita.ai/settings/key-management",
    ),
    HUGGINGFACE(
        displayName = "Hugging Face",
        defaultBaseUrl = "https://router.huggingface.co/v1",
        apiKeyUrl = "https://huggingface.co/settings/tokens",
    ),
    VERCEL_AI_GATEWAY(
        displayName = "Vercel AI Gateway",
        defaultBaseUrl = "https://ai-gateway.vercel.sh/v1",
        apiKeyUrl = "https://vercel.com/dashboard/ai-gateway",
    ),
    KILOCODE(
        displayName = "Kilo Code",
        defaultBaseUrl = "https://api.kilo.ai/api/gateway",
        apiKeyUrl = "https://kilocode.ai/",
    ),
    OPENCODE_ZEN(
        displayName = "OpenCode Zen",
        defaultBaseUrl = "https://opencode.ai/zen/v1",
        apiKeyUrl = "https://opencode.ai/",
    ),
    ARCEE(
        displayName = "Arcee AI",
        defaultBaseUrl = "https://api.arcee.ai/api/v1",
        apiKeyUrl = "https://conductor.arcee.ai/",
    ),
    GMI(
        displayName = "GMI Cloud",
        defaultBaseUrl = "https://api.gmi-serving.com/v1",
        apiKeyUrl = "https://console.gmicloud.ai/",
    ),
    GITHUB_COPILOT(
        displayName = "GitHub Models / Copilot",
        defaultBaseUrl = "https://models.inference.ai.azure.com",
        apiKeyUrl = "https://github.com/settings/tokens",
    ),
    GROQ(
        displayName = "Groq",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        apiKeyUrl = "https://console.groq.com/keys",
    ),
    TOGETHER(
        displayName = "Together AI",
        defaultBaseUrl = "https://api.together.xyz/v1",
        apiKeyUrl = "https://api.together.xyz/settings/api-keys",
    ),
    FIREWORKS(
        displayName = "Fireworks AI",
        defaultBaseUrl = "https://api.fireworks.ai/inference/v1",
        apiKeyUrl = "https://fireworks.ai/account/api-keys",
    ),
    MISTRAL(
        displayName = "Mistral AI",
        defaultBaseUrl = "https://api.mistral.ai/v1",
        apiKeyUrl = "https://console.mistral.ai/api-keys/",
    ),
    OLLAMA(
        displayName = "Ollama (Local)",
        defaultBaseUrl = "http://localhost:11434/v1",
        isLocalCapable = true,
    ),
    OLLAMA_CLOUD(
        displayName = "Ollama Cloud",
        defaultBaseUrl = "https://ollama.com/v1",
        apiKeyUrl = "https://ollama.com/settings/keys",
    ),
    LM_STUDIO(
        displayName = "LM Studio (Local)",
        defaultBaseUrl = "http://127.0.0.1:1234/v1",
        isLocalCapable = true,
    ),
    HERMES_GATEWAY(
        displayName = "Hermes Gateway",
        defaultBaseUrl = "",
        isLocalCapable = true,
    ),
    CUSTOM(
        displayName = "Custom Endpoint",
        defaultBaseUrl = "",
        isLocalCapable = true,
    );

    fun suggestedModels(): List<String> = when (this) {
        OPENROUTER -> listOf(
            "openrouter/auto",
            "anthropic/claude-opus-4.6",
            "anthropic/claude-sonnet-4.6",
            "anthropic/claude-sonnet-4",
            "anthropic/claude-3.7-sonnet",
            "anthropic/claude-3.5-haiku",
            "google/gemini-2.5-pro",
            "google/gemini-2.5-flash",
            "google/gemini-2.0-flash-exp:free",
            "openai/gpt-5.4",
            "openai/gpt-4.1",
            "openai/gpt-4o",
            "openai/o3-mini",
            "deepseek/deepseek-r1",
            "deepseek/deepseek-r1:free",
            "deepseek/deepseek-chat",
            "nousresearch/hermes-4-405b",
            "nousresearch/hermes-3-llama-3.1-405b",
            "nousresearch/hermes-3-llama-3.1-70b",
            "qwen/qwen-2.5-coder-32b-instruct:free",
            "meta-llama/llama-3.3-70b-instruct:free",
            "mistralai/mistral-small-3.1-24b-instruct:free",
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
            "claude-opus-4-6",
            "claude-sonnet-4-6",
            "claude-sonnet-4-20250514",
            "claude-opus-4-20250514",
            "claude-haiku-4-5-20251001",
            "claude-3-7-sonnet-latest",
            "claude-3-5-sonnet-latest",
            "claude-3-5-haiku-latest",
        )
        OPENAI_COMPATIBLE -> listOf(
            "gpt-5.4",
            "gpt-5.4-mini",
            "gpt-5",
            "gpt-4.1",
            "gpt-4.1-mini",
            "gpt-4.1-nano",
            "gpt-4o",
            "gpt-4o-mini",
            "o3",
            "o4-mini",
            "o3-mini",
        )
        NOUS_PORTAL -> listOf(
            "hermes-4-405b",
            "hermes-4-70b",
            "Hermes-3-Llama-3.1-405B",
            "Hermes-3-Llama-3.1-70B",
            "Hermes-3-Llama-3.1-8B",
            "DeepHermes-3-Mistral-24B-Preview",
        )
        DEEPSEEK -> listOf("deepseek-chat", "deepseek-reasoner")
        XAI -> listOf("grok-4", "grok-4-fast", "grok-3", "grok-3-mini", "grok-2-vision-1212")
        NVIDIA_NIM -> listOf(
            "nvidia/nemotron-3-super-120b-a12b",
            "nvidia/llama-3.3-nemotron-super-49b-v1.5",
            "deepseek-ai/deepseek-r1",
            "qwen/qwen2.5-coder-32b-instruct",
        )
        ZAI_GLM -> listOf("glm-5", "glm-4.7", "glm-4.6", "glm-4.5", "glm-4.5-flash")
        KIMI_MOONSHOT -> listOf("kimi-k2.5", "kimi-k2-thinking", "moonshot-v1-128k")
        ALIBABA_QWEN -> listOf("qwen3-coder-plus", "qwen3-235b-a22b", "qwen-max", "qwen-plus", "qwen-turbo")
        MINIMAX -> listOf("MiniMax-M2.5", "MiniMax-M2.1", "MiniMax-Text-01")
        STEPFUN -> listOf("step-3.5-flash", "step-2-16k")
        XIAOMI_MIMO -> listOf("mimo-v2-pro", "mimo-v2-omni", "mimo-v2-flash")
        NOVITA -> listOf("deepseek/deepseek-r1", "deepseek/deepseek-v3", "qwen/qwen-2.5-coder-32b-instruct")
        HUGGINGFACE -> listOf("Qwen/Qwen2.5-Coder-32B-Instruct", "deepseek-ai/DeepSeek-R1", "meta-llama/Llama-3.3-70B-Instruct")
        VERCEL_AI_GATEWAY -> listOf("anthropic/claude-sonnet-4.6", "openai/gpt-5.4", "google/gemini-2.5-pro")
        KILOCODE -> listOf("anthropic/claude-sonnet-4", "google/gemini-2.5-pro", "openai/gpt-4.1")
        OPENCODE_ZEN -> listOf("claude-sonnet-4-6", "gpt-5.4", "gemini-2.5-pro", "deepseek-r1")
        ARCEE -> listOf("trinity-large-thinking", "trinity-mini")
        GMI -> listOf("deepseek-ai/DeepSeek-R1", "Qwen/Qwen2.5-Coder-32B-Instruct")
        GITHUB_COPILOT -> listOf("gpt-4.1", "gpt-4o", "claude-3.7-sonnet", "o3-mini")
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
        OLLAMA, OLLAMA_CLOUD -> listOf("qwen2.5-coder:14b", "qwen2.5-coder:7b", "llama3.2:latest", "deepseek-r1:14b", "codellama:latest")
        LM_STUDIO -> listOf("local-model", "qwen2.5-coder-14b-instruct", "deepseek-r1-distill-qwen-14b")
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
