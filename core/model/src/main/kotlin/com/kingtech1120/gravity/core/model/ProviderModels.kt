package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProviderHealth(val displayName: String) {
    ACTIVE("Active"),
    HEALTHY("Healthy"),
    READY("Ready"),
    COOLDOWN("Cooldown"),
    AUTH_ERROR("Auth error"),
    DISABLED("Disabled"),
}

@Serializable
enum class TaskType(val displayName: String) {
    CODING("Coding"),
    PLANNING("Planning"),
    REVIEW("Code review"),
    QUICK_CHAT("Quick chat"),
}

@Serializable
data class ProviderConfig(
    val id: String,
    val name: String,
    val keyLabel: String,
    val maskedKey: String,
    val health: ProviderHealth = ProviderHealth.READY,
    val isLocalOnly: Boolean = false,
    val approvedForPrivateProjects: Boolean = false,
    val monthlyLimitUsd: Double? = null,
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
)
