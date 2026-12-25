package com.kingtech1120.gravity.core.storage

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.kingtech1120.gravity.core.model.TerminalCommandRequest
import com.kingtech1120.gravity.core.model.TerminalExecutionResult
import com.kingtech1120.gravity.core.model.TerminalTarget
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TermuxAdapter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun isTermuxInstalled(): Boolean = runCatching {
        context.packageManager.getPackageInfo(TERMUX_PACKAGE, 0)
        true
    }.getOrDefault(false)

    fun hasRunCommandPermission(): Boolean =
        context.checkSelfPermission(PERMISSION_RUN_COMMAND) == PackageManager.PERMISSION_GRANTED

    fun buildRunCommandIntent(request: TerminalCommandRequest): Intent {
        val parts = request.command.trim().split(Regex("\\s+"))
        val executable = parts.firstOrNull().orEmpty()
        val resolvedPath = if (executable.startsWith("/")) executable else "/data/data/com.termux/files/usr/bin/$executable"
        val args = if (parts.size > 1) parts.drop(1).toTypedArray() else emptyArray()

        return Intent(ACTION_RUN_COMMAND).apply {
            setClassName(TERMUX_PACKAGE, TERMUX_RUN_COMMAND_SERVICE)
            putExtra(EXTRA_PATH, resolvedPath)
            putExtra(EXTRA_ARGUMENTS, args)
            putExtra(EXTRA_WORKDIR, request.workingDirectory)
            putExtra(EXTRA_BACKGROUND, true)
        }
    }

    fun dispatch(request: TerminalCommandRequest): TerminalExecutionResult {
        if (!isTermuxInstalled()) {
            return TerminalExecutionResult(
                command = request.command,
                target = TerminalTarget.TERMUX,
                exitCode = -1,
                stdout = "",
                stderr = "Termux (com.termux) is not installed. Install Termux and enable allow-external-apps=true in ~/.termux/termux.properties.",
            )
        }
        if (!hasRunCommandPermission()) {
            return TerminalExecutionResult(
                command = request.command,
                target = TerminalTarget.TERMUX,
                exitCode = -1,
                stdout = "",
                stderr = "Missing com.termux.permission.RUN_COMMAND. Grant permission in Android App Settings and set allow-external-apps=true in ~/.termux/termux.properties.",
            )
        }
        return runCatching {
            val intent = buildRunCommandIntent(request)
            context.startService(intent)
            TerminalExecutionResult(
                command = request.command,
                target = TerminalTarget.TERMUX,
                exitCode = 0,
                stdout = "Dispatched command to Termux RunCommandService.",
                stderr = "",
            )
        }.getOrElse { err ->
            TerminalExecutionResult(
                command = request.command,
                target = TerminalTarget.TERMUX,
                exitCode = -1,
                stdout = "",
                stderr = "Failed to dispatch to Termux: ${err.message}",
            )
        }
    }

    companion object {
        const val TERMUX_PACKAGE = "com.termux"
        const val TERMUX_RUN_COMMAND_SERVICE = "com.termux.app.RunCommandService"
        const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"
        const val PERMISSION_RUN_COMMAND = "com.termux.permission.RUN_COMMAND"
        const val EXTRA_PATH = "com.termux.RUN_COMMAND_PATH"
        const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
        const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
        const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
    }
}
