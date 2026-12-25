package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ExecutionDomain(val displayName: String) {
    ANDROID_NATIVE("Android Native"),
    GRAVITY_SANDBOX("Gravity Sandbox"),
    TERMUX("Termux"),
    REMOTE_SERVER("Remote Server"),
    ACCESSIBILITY("Accessibility (Experimental)"),
}

@Serializable
data class DeviceInfoSnapshot(
    val androidVersion: String,
    val sdkInt: Int,
    val deviceModel: String,
    val manufacturer: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val densityDpi: Int,
    val availableAppStorageBytes: Long,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val availableRamMb: Long,
    val networkStatus: String,
)

@Serializable
data class InstalledAppSummary(
    val packageName: String,
    val appName: String,
)

@Serializable
enum class PreviewEnvironment(val displayName: String) {
    LOCAL_DEVICE("Device localhost (Termux / Local)"),
    EMULATOR_HOST("Emulator Host (10.0.2.2)"),
    REMOTE_HTTPS("Remote HTTPS"),
    REMOTE_HTTP_EXCEPTION("Remote HTTP (Explicit Exception)"),
}

@Serializable
data class PreviewSessionState(
    val isOpen: Boolean = false,
    val currentUrl: String = "",
    val pageTitle: String = "",
    val environment: PreviewEnvironment = PreviewEnvironment.LOCAL_DEVICE,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val lastError: String? = null,
    val historyUrls: List<String> = emptyList(),
    val lastScreenshotInfo: String? = null,
)

@Serializable
data class WebViewSecurityPolicy(
    val allowFileAccess: Boolean = false,
    val allowContentAccess: Boolean = false,
    val allowFileAccessFromFileUrls: Boolean = false,
    val allowUniversalAccessFromFileUrls: Boolean = false,
    val javaScriptEnabled: Boolean = true,
    val exposeNativeJsBridge: Boolean = false,
)

@Serializable
data class DeviceToolExecutionRecord(
    val id: String,
    val toolName: String,
    val domain: ExecutionDomain,
    val permissionDecision: String,
    val success: Boolean,
    val durationMs: Long,
    val sanitizedResult: String,
    val errorDetail: String? = null,
    val timestampEpochMs: Long,
)
