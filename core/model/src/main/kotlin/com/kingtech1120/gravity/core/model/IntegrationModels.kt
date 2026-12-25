package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class IntegrationSourceKind(val displayName: String) {
    BUILT_IN("Built-in Gravity"),
    WORKSPACE("Workspace"),
    BROWSER("Browser & Preview"),
    DEVICE_CONTROL("Device Control"),
    MCP("MCP Server"),
    HTTP_API("HTTP API"),
    PLUGIN("Plugin"),
}

@Serializable
data class UnifiedToolDescriptor(
    val uniqueId: String,
    val humanName: String,
    val description: String,
    val inputSchemaJson: String = "{}",
    val outputSchemaJson: String? = null,
    val risk: OperationRisk = OperationRisk.MEDIUM,
    val requiredPermissions: List<PermissionType> = emptyList(),
    val requiresNetwork: Boolean = false,
    val timeoutSeconds: Int = 30,
    val sourceKind: IntegrationSourceKind,
    val sourceId: String,
    val isAvailable: Boolean = true,
)

@Serializable
enum class HttpMethod(val verb: String, val isIdempotentSafeRetry: Boolean) {
    GET("GET", true),
    POST("POST", false),
    PUT("PUT", false),
    PATCH("PATCH", false),
    DELETE("DELETE", false),
}

@Serializable
data class HttpIntegrationConfig(
    val id: String,
    val name: String,
    val baseUrl: String,
    val authType: McpAuthType = McpAuthType.NONE,
    val authHeaderName: String = "Authorization",
    val timeoutSeconds: Int = 30,
    val isEnabled: Boolean = true,
    val isTrustedForPrivateProjects: Boolean = false,
)

@Serializable
data class HttpIntegrationRequest(
    val integrationId: String,
    val method: HttpMethod,
    val path: String,
    val queryParams: Map<String, String> = emptyMap(),
    val headers: Map<String, String> = emptyMap(),
    val jsonBody: String? = null,
    val maxRetries: Int = 2,
)

@Serializable
data class HttpIntegrationResponse(
    val statusCode: Int,
    val body: String,
    val durationMs: Long,
    val truncated: Boolean = false,
)

@Serializable
data class IntegrationActivityEvent(
    val id: String,
    val integrationName: String,
    val connectionStatus: String,
    val toolName: String,
    val stageSummary: String,
    val permissionDecision: String,
    val durationMs: Long = 0L,
    val success: Boolean = true,
    val sanitizedSummary: String = "",
    val timestampEpochMs: Long,
)
