package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.DeviceInfoSnapshot
import com.kingtech1120.gravity.core.model.DeviceToolExecutionRecord
import com.kingtech1120.gravity.core.model.InstalledAppSummary
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PreviewEnvironment
import com.kingtech1120.gravity.core.model.PreviewSessionState
import kotlinx.coroutines.flow.StateFlow
import java.net.URI

interface DeviceInformationProvider {
    suspend fun getDeviceInfo(policy: PermissionPolicy): Result<DeviceInfoSnapshot>
    suspend fun listLaunchableApps(policy: PermissionPolicy): Result<List<InstalledAppSummary>>
}

interface ApplicationLauncher {
    suspend fun launchApp(packageName: String, policy: PermissionPolicy): Result<Unit>
    suspend fun openAppSettings(policy: PermissionPolicy): Result<Unit>
    suspend fun openExternalUrl(url: String, policy: PermissionPolicy): Result<Unit>
}

interface PreviewManager {
    val state: StateFlow<PreviewSessionState>
    suspend fun openPreview(url: String, allowRemoteHttpException: Boolean, policy: PermissionPolicy): Result<PreviewSessionState>
    fun refresh()
    fun close()
}

interface BrowserController {
    suspend fun navigate(url: String, policy: PermissionPolicy): Result<Unit>
    suspend fun getPageMetadata(): Result<Map<String, String>>
}

interface ScreenshotProvider {
    suspend fun capturePreviewScreenshot(
        policy: PermissionPolicy,
        visionApproved: Boolean,
    ): Result<ByteArray>
}

interface DeviceAutomationController {
    val isServiceEnabled: StateFlow<Boolean>
    val isAutomationActive: StateFlow<Boolean>
    fun stopImmediately()
    suspend fun findUiElements(query: String, policy: PermissionPolicy): Result<List<String>>
    suspend fun performClick(nodeText: String, policy: PermissionPolicy): Result<Unit>
}

interface DeviceCapabilityProvider {
    fun listOperationalTools(): List<String>
    suspend fun executeDeviceTool(
        toolName: String,
        arguments: Map<String, String>,
        policy: PermissionPolicy,
    ): Result<DeviceToolExecutionRecord>
}

object SensitivePackageGuard {
    private val blockedPrefixes = listOf(
        "com.android.settings",
        "com.android.vending",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.android.systemui",
        "com.paypal",
        "com.google.android.apps.walletnfcrel",
    )

    private val sensitiveKeywords = listOf("bank", "wallet", "authenticator", "keyguard", "password", "vault")

    fun isSensitivePackage(packageName: String): Boolean {
        val lower = packageName.lowercase()
        if (blockedPrefixes.any { lower.startsWith(it) }) return true
        return sensitiveKeywords.any { lower.contains(it) }
    }
}

object PreviewUrlValidator {
    private val devServerRegex = Regex("""https?://(localhost|127\.0\.0\.1|10\.0\.2\.2|0\.0\.0\.0):\d{2,5}[^\s]*""")

    fun detectDevServerUrls(terminalOutput: String): List<String> =
        devServerRegex.findAll(terminalOutput).map { it.value.trimEnd('.', ',', ';') }.distinct().toList()

    fun validatePreviewUrl(
        rawUrl: String,
        allowRemoteHttpException: Boolean = false,
    ): Result<Pair<String, PreviewEnvironment>> {
        val trimmed = rawUrl.trim()
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid preview URL."))
        val scheme = uri.scheme?.lowercase()
            ?: return Result.failure(IllegalArgumentException("Preview URL must include http:// or https://."))
        val host = uri.host?.lowercase()
            ?: return Result.failure(IllegalArgumentException("Preview URL must include a host."))

        if (scheme != "http" && scheme != "https") {
            return Result.failure(IllegalArgumentException("Unsupported scheme: $scheme"))
        }

        val isLoopback = host == "localhost" || host == "127.0.0.1"
        val isEmulatorHost = host == "10.0.2.2"

        return when {
            isLoopback -> Result.success(trimmed to PreviewEnvironment.LOCAL_DEVICE)
            isEmulatorHost -> Result.success(trimmed to PreviewEnvironment.EMULATOR_HOST)
            scheme == "https" -> Result.success(trimmed to PreviewEnvironment.REMOTE_HTTPS)
            allowRemoteHttpException -> Result.success(trimmed to PreviewEnvironment.REMOTE_HTTP_EXCEPTION)
            else -> Result.failure(
                SecurityException("Remote HTTP previews are blocked by default. Use HTTPS or enable an explicit exception."),
            )
        }
    }
}
