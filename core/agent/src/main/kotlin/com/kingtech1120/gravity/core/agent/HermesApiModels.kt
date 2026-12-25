package com.kingtech1120.gravity.core.agent

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HermesChatMessageDto(
    val role: String,
    val content: String,
)

@Serializable
data class HermesChatCompletionRequest(
    val model: String = "hermes-agent",
    val messages: List<HermesChatMessageDto>,
    val stream: Boolean = true,
)

@Serializable
data class HermesStreamChunk(
    val id: String? = null,
    val model: String? = null,
    val choices: List<HermesStreamChoice> = emptyList(),
)

@Serializable
data class HermesStreamChoice(
    val index: Int = 0,
    val delta: HermesStreamDelta? = null,
    val message: HermesChatMessageDto? = null,
    @SerialName("finish_reason") val finishReason: String? = null,
)

@Serializable
data class HermesStreamDelta(
    val role: String? = null,
    val content: String? = null,
)

@Serializable
data class HermesModelsResponse(
    val data: List<HermesModelDto> = emptyList(),
)

@Serializable
data class HermesModelDto(
    val id: String,
)
