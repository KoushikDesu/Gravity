package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
data class WorkspaceFileNode(
    val relativePath: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0L,
    val lastModifiedEpochMs: Long = 0L,
)

@Serializable
data class FileSearchMatch(
    val relativePath: String,
    val lineNumber: Int,
    val linePreview: String,
)

@Serializable
data class FilePatchProposal(
    val relativePath: String,
    val originalContent: String,
    val proposedContent: String,
    val unifiedDiff: String,
    val originalSha256: String,
)

@Serializable
enum class TerminalTarget(val displayName: String) {
    APP_SANDBOX("Gravity Sandbox"),
    TERMUX("Termux (RUN_COMMAND)"),
    SSH("Remote SSH"),
    HERMES_REMOTE("Hermes Remote"),
}

@Serializable
data class TerminalCommandRequest(
    val command: String,
    val workingDirectory: String,
    val environmentVariables: Map<String, String> = emptyMap(),
    val target: TerminalTarget = TerminalTarget.APP_SANDBOX,
    val timeoutSeconds: Int = 30,
    val maxOutputChars: Int = 16_000,
    val risk: OperationRisk = OperationRisk.MEDIUM,
    val requiresApproval: Boolean = true,
)

@Serializable
data class TerminalExecutionResult(
    val command: String,
    val target: TerminalTarget,
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val truncated: Boolean = false,
    val timedOut: Boolean = false,
    val cancelled: Boolean = false,
    val durationMs: Long = 0L,
)

@Serializable
enum class SshAuthMode(val displayName: String) {
    KEY("SSH Private Key (Keystore)"),
    PASSWORD("Password (Keystore)"),
}

@Serializable
data class SshHostConfig(
    val id: String,
    val name: String,
    val host: String,
    val port: Int = 22,
    val username: String,
    val remoteProjectDirectory: String,
    val expectedHostKeyFingerprint: String,
    val authMode: SshAuthMode = SshAuthMode.KEY,
)

@Serializable
data class GitStatusSummary(
    val isRepository: Boolean,
    val currentBranch: String = "",
    val stagedFiles: List<String> = emptyList(),
    val modifiedFiles: List<String> = emptyList(),
    val untrackedFiles: List<String> = emptyList(),
    val clean: Boolean = true,
)

@Serializable
data class GitCommitEntry(
    val hashShort: String,
    val message: String,
    val author: String,
    val timestampEpochMs: Long,
)

@Serializable
data class GitHubAccountConfig(
    val username: String = "",
    val defaultRepoUrl: String = "",
    val hasTokenStored: Boolean = false,
)
