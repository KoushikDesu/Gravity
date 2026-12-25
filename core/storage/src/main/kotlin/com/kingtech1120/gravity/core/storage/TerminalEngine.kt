package com.kingtech1120.gravity.core.storage

import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.PermissionAuditEvent
import com.kingtech1120.gravity.core.model.PermissionDecision
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.model.TerminalCommandRequest
import com.kingtech1120.gravity.core.model.TerminalExecutionResult
import com.kingtech1120.gravity.core.model.TerminalTarget
import com.kingtech1120.gravity.core.security.PermissionEvaluator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TerminalEngine @Inject constructor(
    private val permissionEvaluator: PermissionEvaluator,
    private val permissionRepository: PermissionRepository,
    private val preferencesDataSource: GravityPreferencesDataSource,
    private val termuxAdapter: TermuxAdapter,
    private val sshAdapter: SshExecutionAdapter,
) {

    suspend fun execute(
        request: TerminalCommandRequest,
        policy: PermissionPolicy,
        authorizedProjectRoot: File,
    ): TerminalExecutionResult {
        val prefs = preferencesDataSource.preferences.first()
        val decision = permissionEvaluator.evaluate(
            globalAutonomyCap = prefs.globalAutonomyCap,
            policy = policy,
            permissionType = PermissionType.TERMINAL_COMMAND,
            risk = request.risk,
        )

        permissionRepository.recordAuditEvent(
            PermissionAuditEvent(
                id = UUID.randomUUID().toString(),
                projectId = policy.projectId,
                permissionType = PermissionType.TERMINAL_COMMAND,
                actionSummary = "${request.target.name}: ${redactSecrets(request.command)}".take(140),
                decision = when (decision) {
                    is PermissionDecision.Allowed -> "Allowed"
                    is PermissionDecision.RequiresApproval -> "Approval required"
                    is PermissionDecision.Denied -> "Denied"
                },
                risk = request.risk,
                timestampEpochMs = System.currentTimeMillis(),
            ),
        )

        if (decision !is PermissionDecision.Allowed) {
            val reason = when (decision) {
                is PermissionDecision.RequiresApproval -> decision.reason
                is PermissionDecision.Denied -> decision.reason
                else -> "Blocked"
            }
            return TerminalExecutionResult(
                command = request.command,
                target = request.target,
                exitCode = -1,
                stdout = "",
                stderr = reason,
            )
        }

        return when (request.target) {
            TerminalTarget.APP_SANDBOX -> executeInSandbox(request, authorizedProjectRoot)
            TerminalTarget.TERMUX -> termuxAdapter.dispatch(request)
            TerminalTarget.SSH -> sshAdapter.execute(request, null)
            TerminalTarget.HERMES_REMOTE -> TerminalExecutionResult(
                command = request.command,
                target = TerminalTarget.HERMES_REMOTE,
                exitCode = -1,
                stdout = "",
                stderr = "Hermes remote terminal dispatch requires an active Hermes gateway tool session.",
            )
        }
    }

    internal suspend fun executeInSandbox(
        request: TerminalCommandRequest,
        authorizedProjectRoot: File,
    ): TerminalExecutionResult = withContext(Dispatchers.IO) {
        val workDirResult = WorkspacePathGuard.resolveSafe(authorizedProjectRoot, request.workingDirectory)
        val workDir = workDirResult.getOrElse { err ->
            return@withContext TerminalExecutionResult(
                command = request.command,
                target = TerminalTarget.APP_SANDBOX,
                exitCode = -1,
                stdout = "",
                stderr = err.message ?: "Invalid working directory.",
            )
        }

        val startMs = System.currentTimeMillis()
        var process: Process? = null
        try {
            val pb = ProcessBuilder("/system/bin/sh", "-c", request.command)
                .directory(workDir)
            if (isWindowsTestHost()) {
                pb.command("cmd.exe", "/c", request.command)
            }
            request.environmentVariables.forEach { (k, v) ->
                pb.environment()[k] = v
            }

            process = pb.start()
            val finished = process.waitFor(request.timeoutSeconds.toLong(), TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return@withContext TerminalExecutionResult(
                    command = request.command,
                    target = TerminalTarget.APP_SANDBOX,
                    exitCode = -1,
                    stdout = "",
                    stderr = "Command timed out after ${request.timeoutSeconds}s.",
                    timedOut = true,
                    durationMs = System.currentTimeMillis() - startMs,
                )
            }

            val rawOut = process.inputStream.bufferedReader().use { it.readText() }
            val rawErr = process.errorStream.bufferedReader().use { it.readText() }
            val (out, outTrunc) = truncateAndRedact(rawOut, request.maxOutputChars)
            val (err, errTrunc) = truncateAndRedact(rawErr, request.maxOutputChars)

            TerminalExecutionResult(
                command = request.command,
                target = TerminalTarget.APP_SANDBOX,
                exitCode = process.exitValue(),
                stdout = out,
                stderr = err,
                truncated = outTrunc || errTrunc,
                durationMs = System.currentTimeMillis() - startMs,
            )
        } catch (ce: CancellationException) {
            process?.destroyForcibly()
            throw ce
        } catch (t: Throwable) {
            TerminalExecutionResult(
                command = request.command,
                target = TerminalTarget.APP_SANDBOX,
                exitCode = -1,
                stdout = "",
                stderr = redactSecrets(t.message ?: "Execution failed"),
                durationMs = System.currentTimeMillis() - startMs,
            )
        }
    }

    private fun isWindowsTestHost(): Boolean =
        System.getProperty("os.name")?.contains("Windows", ignoreCase = true) == true

    companion object {
        private val secretRegexes = listOf(
            Regex("sk-[A-Za-z0-9_\\-]{16,}"),
            Regex("AIza[0-9A-Za-z_\\-]{20,}"),
            Regex("(?i)(api_key|token|secret|password)\\s*=\\s*\\S+"),
        )

        fun redactSecrets(text: String): String {
            var res = text
            secretRegexes.forEach { res = it.replace(res, "[REDACTED]") }
            return res
        }

        fun truncateAndRedact(text: String, maxChars: Int): Pair<String, Boolean> {
            val redacted = redactSecrets(text)
            return if (redacted.length > maxChars) {
                redacted.take(maxChars) + "\n...[truncated]" to true
            } else {
                redacted to false
            }
        }
    }
}
