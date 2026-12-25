package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AutonomyMode(
    val displayName: String,
    val subtitle: String,
) {
    PRIVATE(
        displayName = "Private",
        subtitle = "Isolated project context. Blocks unapproved external transmission and requires explicit approval for external services.",
    ),
    STANDARD(
        displayName = "Standard",
        subtitle = "Permits routine file edits and analysis inside AI_Workspace. Asks before destructive, external, or credential actions.",
    ),
    TURBO(
        displayName = "Turbo",
        subtitle = "High-autonomy mode for routine dev workflows. Critical security and irreversible operations still require approval.",
    ),
}

@Serializable
enum class ProjectPrivacyMode(val displayName: String) {
    PRIVATE("Private"),
    STANDARD("Standard"),
}

@Serializable
enum class PermissionPreset(val displayName: String) {
    ASK_BEFORE_ACTING("Ask before acting"),
    STANDARD_DEVELOPMENT("Standard development"),
    TURBO_DEVELOPMENT("Turbo development"),
    PRIVATE_DEVELOPMENT("Private development"),
    CUSTOM("Custom"),
}

@Serializable
enum class PermissionType(
    val displayName: String,
    val description: String,
    val isSensitiveByDefault: Boolean = false,
) {
    FILE_READ("File reading", "Read files inside authorized project directories"),
    FILE_CREATE("File creation", "Create new source or config files"),
    FILE_EDIT("File editing", "Modify existing project files"),
    FILE_DELETE("File deletion", "Delete files from the workspace", isSensitiveByDefault = true),
    FOLDER_ACCESS("Folder access", "Browse directory trees in AI_Workspace"),
    TERMINAL_COMMAND("Terminal commands", "Execute shell or build commands", isSensitiveByDefault = true),
    NETWORK_REQUEST("Network requests", "Make outbound HTTP/API requests", isSensitiveByDefault = true),
    PACKAGE_INSTALL("Package installation", "Install project dependencies or SDK packages", isSensitiveByDefault = true),
    GIT_OPERATION("Git operations", "Run local Git status, diff, commit, or branch actions"),
    GITHUB_ACCESS("GitHub access", "Push, pull, or interact with remote GitHub repositories", isSensitiveByDefault = true),
    MEMORY_READ_WRITE("Memory reading & writing", "Read or store persistent developer memories"),
    SKILL_INSTALL("Skill installation", "Install or update reusable Gravity skill packages", isSensitiveByDefault = true),
    SUBAGENT_CREATE("Subagent creation", "Spawn specialized helper subagents for parallel work"),
    MICROPHONE("Microphone", "Capture voice input for dictation and Gravity Live", isSensitiveByDefault = true),
    CAMERA("Camera", "Capture images or scan visual context", isSensitiveByDefault = true),
    NOTIFICATIONS("Notifications", "Post task progress and approval alerts"),
    BACKGROUND_OPERATION("Background operation", "Continue active agent tasks while minimized"),
}

@Serializable
enum class PermissionScope(val displayName: String) {
    ALWAYS_ASK("Always ask"),
    ALLOW_ONCE("Allow once"),
    ALLOW_TASK("Allow during this task"),
    ALLOW_PROJECT("Allow for this project"),
    DENY("Deny"),
}

@Serializable
enum class OperationRisk {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL,
}

@Serializable
enum class CriticalOperation(val description: String) {
    ACCESS_CREDENTIALS("Accessing credentials and secrets"),
    DELETE_UNRELATED_WORKSPACE("Deleting unrelated projects or entire workspaces"),
    SYSTEM_DESTRUCTIVE_COMMAND("Factory resets or system-wide destructive commands"),
    SEND_PRIVATE_DATA_EXTERNALLY("Sending private project data externally"),
    PURCHASE_OR_PAID_RESOURCE("Purchasing services or creating paid resources"),
    PUBLISH_PUBLICLY("Publishing code or artifacts publicly"),
    PUSH_PROTECTED_BRANCH("Pushing to protected remote branches"),
    MODIFY_SECURITY_RESTRICTIONS("Changing security restrictions"),
    IRREVERSIBLE_OUT_OF_SCOPE("Irreversible operations outside authorized scope"),
}

@Serializable
data class PermissionPolicy(
    val projectId: String,
    val autonomyMode: AutonomyMode = AutonomyMode.STANDARD,
    val privacyMode: ProjectPrivacyMode = ProjectPrivacyMode.STANDARD,
    val preset: PermissionPreset = PermissionPreset.STANDARD_DEVELOPMENT,
    val toolScopes: Map<PermissionType, PermissionScope> = defaultToolScopes(preset),
    val allowedDirectories: List<String> = emptyList(),
    val allowedCommandCategories: List<String> = listOf("build", "test", "lint"),
    val allowedNetworkDomains: List<String> = emptyList(),
    val maxResourceUsageMb: Int = 512,
    val maxApiCostUsd: Double = 5.0,
) {
    companion object {
        fun defaultToolScopes(preset: PermissionPreset): Map<PermissionType, PermissionScope> = when (preset) {
            PermissionPreset.ASK_BEFORE_ACTING -> PermissionType.entries.associateWith { PermissionScope.ALWAYS_ASK }
            PermissionPreset.STANDARD_DEVELOPMENT -> PermissionType.entries.associateWith { type ->
                when (type) {
                    PermissionType.FILE_READ,
                    PermissionType.FILE_CREATE,
                    PermissionType.FILE_EDIT,
                    PermissionType.FOLDER_ACCESS,
                    PermissionType.MEMORY_READ_WRITE,
                    PermissionType.NOTIFICATIONS -> PermissionScope.ALLOW_PROJECT
                    else -> PermissionScope.ALWAYS_ASK
                }
            }
            PermissionPreset.TURBO_DEVELOPMENT -> PermissionType.entries.associateWith { type ->
                when (type) {
                    PermissionType.FILE_READ,
                    PermissionType.FILE_CREATE,
                    PermissionType.FILE_EDIT,
                    PermissionType.FOLDER_ACCESS,
                    PermissionType.TERMINAL_COMMAND,
                    PermissionType.PACKAGE_INSTALL,
                    PermissionType.GIT_OPERATION,
                    PermissionType.MEMORY_READ_WRITE,
                    PermissionType.SUBAGENT_CREATE,
                    PermissionType.NOTIFICATIONS,
                    PermissionType.BACKGROUND_OPERATION -> PermissionScope.ALLOW_PROJECT
                    PermissionType.FILE_DELETE,
                    PermissionType.GITHUB_ACCESS,
                    PermissionType.NETWORK_REQUEST,
                    PermissionType.SKILL_INSTALL -> PermissionScope.ALWAYS_ASK
                    PermissionType.MICROPHONE,
                    PermissionType.CAMERA -> PermissionScope.ALWAYS_ASK
                }
            }
            PermissionPreset.PRIVATE_DEVELOPMENT -> PermissionType.entries.associateWith { type ->
                when (type) {
                    PermissionType.FILE_READ,
                    PermissionType.FILE_CREATE,
                    PermissionType.FILE_EDIT,
                    PermissionType.FOLDER_ACCESS,
                    PermissionType.MEMORY_READ_WRITE -> PermissionScope.ALLOW_PROJECT
                    PermissionType.NETWORK_REQUEST,
                    PermissionType.GITHUB_ACCESS -> PermissionScope.DENY
                    else -> PermissionScope.ALWAYS_ASK
                }
            }
            PermissionPreset.CUSTOM -> defaultToolScopes(PermissionPreset.STANDARD_DEVELOPMENT)
        }
    }
}

sealed interface PermissionDecision {
    data class Allowed(val reason: String) : PermissionDecision
    data class RequiresApproval(
        val reason: String,
        val risk: OperationRisk,
        val criticalOperation: CriticalOperation? = null,
    ) : PermissionDecision
    data class Denied(val reason: String) : PermissionDecision
}

@Serializable
data class ApprovalRequest(
    val id: String,
    val projectId: String,
    val taskId: String,
    val permissionType: PermissionType,
    val title: String,
    val commandOrTarget: String,
    val risk: OperationRisk,
    val criticalOperation: CriticalOperation? = null,
    val requestedAtEpochMs: Long,
)

@Serializable
data class ApprovalResult(
    val requestId: String,
    val approved: Boolean,
    val grantedScope: PermissionScope,
    val decidedAtEpochMs: Long,
)

@Serializable
data class PermissionAuditEvent(
    val id: String,
    val projectId: String,
    val permissionType: PermissionType,
    val actionSummary: String,
    val decision: String,
    val risk: OperationRisk,
    val timestampEpochMs: Long,
)
