package com.kingtech1120.gravity.device

import com.kingtech1120.gravity.core.agent.ApplicationLauncher
import com.kingtech1120.gravity.core.agent.BrowserController
import com.kingtech1120.gravity.core.agent.DeviceAutomationController
import com.kingtech1120.gravity.core.agent.DeviceCapabilityProvider
import com.kingtech1120.gravity.core.agent.DeviceInformationProvider
import com.kingtech1120.gravity.core.agent.PreviewManager
import com.kingtech1120.gravity.core.agent.ScreenshotProvider
import com.kingtech1120.gravity.core.model.DeviceToolExecutionRecord
import com.kingtech1120.gravity.core.model.ExecutionDomain
import com.kingtech1120.gravity.core.model.PermissionPolicy
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GravityDeviceCapabilityProvider @Inject constructor(
    private val deviceInfoProvider: AndroidDeviceInformationProvider,
    private val appLauncher: AndroidApplicationLauncher,
    private val previewManager: GravityPreviewManager,
    private val accessibilityController: ExperimentalAccessibilityController,
) : DeviceCapabilityProvider {

    override fun listOperationalTools(): List<String> = listOf(
        "device.get_information",
        "device.open_application",
        "device.open_settings",
        "browser.open_url",
        "browser.get_page_info",
        "preview.open",
        "preview.refresh",
        "preview.close",
        "preview.capture_screenshot",
        "terminal.execute",
    )

    override suspend fun executeDeviceTool(
        toolName: String,
        arguments: Map<String, String>,
        policy: PermissionPolicy,
    ): Result<DeviceToolExecutionRecord> {
        val start = System.currentTimeMillis()
        val outcome: Result<String> = when (toolName) {
            "device.get_information" -> deviceInfoProvider.getDeviceInfo(policy).map { info ->
                "Android ${info.androidVersion} (SDK ${info.sdkInt}), ${info.manufacturer} ${info.deviceModel}, ${info.screenWidthPx}x${info.screenHeightPx}, Battery ${info.batteryPercent}%, Net=${info.networkStatus}"
            }
            "device.open_application" -> appLauncher.launchApp(arguments["packageName"].orEmpty(), policy).map {
                "Launched ${arguments["packageName"]}"
            }
            "device.open_settings" -> appLauncher.openAppSettings(policy).map { "Opened App Settings" }
            "browser.open_url" -> appLauncher.openExternalUrl(arguments["url"].orEmpty(), policy).map {
                "Opened ${arguments["url"]}"
            }
            "browser.get_page_info" -> previewManager.getPageMetadata().map { it.toString() }
            "preview.open" -> previewManager.openPreview(
                url = arguments["url"].orEmpty(),
                allowRemoteHttpException = arguments["allowRemoteHttp"] == "true",
                policy = policy,
            ).map { "Preview opened: ${it.currentUrl}" }
            "preview.refresh" -> {
                previewManager.refresh()
                Result.success("Preview refreshed")
            }
            "preview.close" -> {
                previewManager.close()
                Result.success("Preview closed")
            }
            "preview.capture_screenshot" -> previewManager.capturePreviewScreenshot(
                policy = policy,
                visionApproved = arguments["visionApproved"] == "true",
            ).map { bytes -> "Captured PNG (${bytes.size} bytes)" }
            "device.find_ui_element" -> accessibilityController.findUiElements(arguments["query"].orEmpty(), policy).map { it.toString() }
            else -> Result.failure(UnsupportedOperationException("Tool not operational: $toolName"))
        }

        val duration = System.currentTimeMillis() - start
        val domain = when {
            toolName.startsWith("preview.") || toolName.startsWith("browser.") -> ExecutionDomain.ANDROID_NATIVE
            toolName.startsWith("device.find_ui") || toolName.startsWith("device.perform_ui") -> ExecutionDomain.ACCESSIBILITY
            else -> ExecutionDomain.ANDROID_NATIVE
        }

        return outcome.map { resultText ->
            DeviceToolExecutionRecord(
                id = UUID.randomUUID().toString(),
                toolName = toolName,
                domain = domain,
                permissionDecision = "Evaluated",
                success = true,
                durationMs = duration,
                sanitizedResult = resultText,
                timestampEpochMs = System.currentTimeMillis(),
            )
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DeviceControlModule {
    @Binds @Singleton abstract fun bindDeviceInfo(impl: AndroidDeviceInformationProvider): DeviceInformationProvider
    @Binds @Singleton abstract fun bindAppLauncher(impl: AndroidApplicationLauncher): ApplicationLauncher
    @Binds @Singleton abstract fun bindPreviewManager(impl: GravityPreviewManager): PreviewManager
    @Binds @Singleton abstract fun bindBrowserController(impl: GravityPreviewManager): BrowserController
    @Binds @Singleton abstract fun bindScreenshotProvider(impl: GravityPreviewManager): ScreenshotProvider
    @Binds @Singleton abstract fun bindAutomationController(impl: ExperimentalAccessibilityController): DeviceAutomationController
    @Binds @Singleton abstract fun bindDeviceCapabilityProvider(impl: GravityDeviceCapabilityProvider): DeviceCapabilityProvider
}
