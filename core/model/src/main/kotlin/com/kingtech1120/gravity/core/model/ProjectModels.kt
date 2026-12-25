package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Project(
    val id: String,
    val name: String,
    val description: String,
    val relativePath: String,
    val currentBranch: String = "main",
    val privacyMode: ProjectPrivacyMode = ProjectPrivacyMode.STANDARD,
    val autonomyMode: AutonomyMode = AutonomyMode.STANDARD,
    val activeAgentStatus: String = "Idle",
    val lastActivityLabel: String = "Just now",
    val recentChangesSummary: String = "No recent changes",
    val updatedAtEpochMs: Long,
)

@Serializable
data class ProjectSettings(
    val projectId: String,
    val subagentAllowed: Boolean = true,
    val backgroundExecutionAllowed: Boolean = false,
    val isolatedMemoryEnabled: Boolean = true,
    val dependencyInstallAllowed: Boolean = false,
    val gitPushAllowed: Boolean = false,
)

@Serializable
enum class WorkspaceFolderStatus {
    NOT_CONFIGURED,
    CONNECTED,
    PERMISSION_REVOKED,
}

@Serializable
data class WorkspaceConfig(
    val treeUri: String? = null,
    val displayName: String = "AI_Workspace",
    val status: WorkspaceFolderStatus = WorkspaceFolderStatus.NOT_CONFIGURED,
    val usedBytes: Long = 0L,
    val quotaBytes: Long = 8L * 1024L * 1024L * 1024L,
    val initializedSubfolders: List<String> = emptyList(),
)
