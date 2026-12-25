package com.kingtech1120.gravity.core.storage

import com.kingtech1120.gravity.core.model.SshHostConfig
import com.kingtech1120.gravity.core.model.TerminalCommandRequest
import com.kingtech1120.gravity.core.model.TerminalExecutionResult
import com.kingtech1120.gravity.core.model.TerminalTarget
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SshExecutionAdapter @Inject constructor() {

    fun validateHostConfig(config: SshHostConfig): Result<Unit> {
        if (config.host.isBlank()) return Result.failure(IllegalArgumentException("SSH host cannot be blank."))
        if (config.port !in 1..65535) return Result.failure(IllegalArgumentException("Invalid SSH port: ${config.port}"))
        if (config.username.isBlank()) return Result.failure(IllegalArgumentException("SSH username cannot be blank."))
        if (config.expectedHostKeyFingerprint.isBlank()) {
            return Result.failure(SecurityException("SSH host-key fingerprint is required. Host-key verification cannot be disabled."))
        }
        return Result.success(Unit)
    }

    fun execute(request: TerminalCommandRequest, config: SshHostConfig?): TerminalExecutionResult {
        if (config == null) {
            return TerminalExecutionResult(
                command = request.command,
                target = TerminalTarget.SSH,
                exitCode = -1,
                stdout = "",
                stderr = "No SSH host profile configured.",
            )
        }
        val validation = validateHostConfig(config)
        if (validation.isFailure) {
            return TerminalExecutionResult(
                command = request.command,
                target = TerminalTarget.SSH,
                exitCode = -1,
                stdout = "",
                stderr = validation.exceptionOrNull()?.message ?: "Invalid SSH configuration.",
            )
        }
        return TerminalExecutionResult(
            command = request.command,
            target = TerminalTarget.SSH,
            exitCode = -1,
            stdout = "",
            stderr = "SSH host ${config.username}@${config.host}:${config.port} validated (fingerprint pinned). Interactive SSH transport is scheduled for the next phase.",
        )
    }
}
