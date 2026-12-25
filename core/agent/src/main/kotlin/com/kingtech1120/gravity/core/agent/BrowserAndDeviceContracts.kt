package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.PermissionPolicy

/**
 * Extensible contracts for Prompt 07 (browser inspection, localhost previews,
 * screenshot UI analysis, and controlled Android app/device testing).
 * All implementations must enforce PermissionEvaluator and project boundaries.
 */
interface BrowserControlBridge {
    suspend fun openLocalhostServer(port: Int, path: String = "/", policy: PermissionPolicy): Result<Unit>
    suspend fun openPrototypeUrl(url: String, policy: PermissionPolicy): Result<Unit>
    suspend fun captureScreenshotForAnalysis(policy: PermissionPolicy): Result<ByteArray>
}

interface AndroidDeviceBridge {
    suspend fun readPermittedDeviceInfo(policy: PermissionPolicy): Result<Map<String, String>>
    suspend fun openInstalledApp(packageName: String, policy: PermissionPolicy): Result<Unit>
    suspend fun runAppSmokeCheck(packageName: String, policy: PermissionPolicy): Result<String>
}
