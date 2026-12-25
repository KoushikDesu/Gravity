package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class McpTransportKind(val displayName: String) {
    STDIO("stdio (Local process)"),
    STREAMABLE_HTTP("Streamable HTTP (Remote)"),
}

@Serializable
data class McpServerDescriptor(
    val id: String,
    val name: String,
    val transport: McpTransportKind,
    val endpointOrCommand: String,
    val isEnabled: Boolean = false,
    val isTrustedForPrivateProjects: Boolean = false,
)

@Serializable
data class McpToolDefinition(
    val serverId: String,
    val name: String,
    val description: String,
    val inputSchemaJson: String = "{}",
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
