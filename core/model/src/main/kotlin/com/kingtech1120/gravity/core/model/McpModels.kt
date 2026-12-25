package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class McpTransportKind(
    val displayName: String,
    val compatibilityLabel: String,
    val isAndroidSupported: Boolean,
) {
    STREAMABLE_HTTP("Streamable HTTP", "Android-compatible", true),
    HTTP_SSE("HTTP + SSE (Legacy)", "Experimental", true),
    STDIO("stdio (Desktop process)", "Unsupported on Android", false),
}

@Serializable
enum class McpAuthType(val displayName: String) {
    NONE("None"),
    BEARER_TOKEN("Bearer Token (Keystore)"),
    API_KEY_HEADER("API Key Header (Keystore)"),
}

@Serializable
enum class McpConnectionStatus(val displayName: String) {
    DISCONNECTED("Disconnected"),
    CONNECTING("Connecting"),
    CONNECTED("Connected"),
    RECONNECTING("Reconnecting"),
    ERROR("Error"),
    UNSUPPORTED("Unsupported"),
}

@Serializable
data class McpServerDescriptor(
    val id: String,
    val name: String,
    val transport: McpTransportKind = McpTransportKind.STREAMABLE_HTTP,
    val endpointOrCommand: String,
    val authType: McpAuthType = McpAuthType.NONE,
    val authHeaderName: String = "Authorization",
    val timeoutSeconds: Int = 30,
    val isEnabled: Boolean = true,
    val isTrustedForPrivateProjects: Boolean = false,
    val connectionStatus: McpConnectionStatus = McpConnectionStatus.DISCONNECTED,
    val lastError: String? = null,
)

@Serializable
data class McpToolDefinition(
    val serverId: String,
    val name: String,
    val description: String,
    val inputSchemaJson: String = "{}",
    val outputSchemaJson: String? = null,
    val requiredPermission: PermissionType = PermissionType.NETWORK_REQUEST,
    val risk: OperationRisk = OperationRisk.MEDIUM,
)

@Serializable
data class McpResourceDescriptor(
    val serverId: String,
    val uri: String,
    val name: String,
    val mimeType: String? = null,
)

@Serializable
data class McpPromptDescriptor(
    val serverId: String,
    val name: String,
    val description: String,
)

@Serializable
data class McpServerCapabilitiesSnapshot(
    val serverId: String,
    val protocolVersion: String = "2024-11-05",
    val serverName: String = "",
    val sessionId: String? = null,
    val tools: List<McpToolDefinition> = emptyList(),
    val resources: List<McpResourceDescriptor> = emptyList(),
    val prompts: List<McpPromptDescriptor> = emptyList(),
)
