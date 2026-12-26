package com.kingtech1120.gravity.feature.device

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.agent.ApplicationLauncher
import com.kingtech1120.gravity.core.agent.DeviceAutomationController
import com.kingtech1120.gravity.core.agent.DeviceInformationProvider
import com.kingtech1120.gravity.core.agent.SensitivePackageGuard
import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravityIconButton
import com.kingtech1120.gravity.core.designsystem.components.GravitySwitch
import com.kingtech1120.gravity.core.designsystem.components.GravityTextField
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityShapes
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.DeviceInfoSnapshot
import com.kingtech1120.gravity.core.model.InstalledAppSummary
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PreviewSessionState
import com.kingtech1120.gravity.device.GravityPreviewManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeviceControlUiState(
    val deviceInfo: DeviceInfoSnapshot? = null,
    val installedApps: List<InstalledAppSummary> = emptyList(),
    val previewState: PreviewSessionState = PreviewSessionState(),
    val accessibilityEnabled: Boolean = false,
    val automationActive: Boolean = false,
    val statusMessage: String? = null,
)

@HiltViewModel
class DeviceControlViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val deviceInfoProvider: DeviceInformationProvider,
    private val appLauncher: ApplicationLauncher,
    val previewManager: GravityPreviewManager,
    private val automationController: DeviceAutomationController,
    private val permissionRepository: PermissionRepository,
) : ViewModel() {

    private val deviceInfo = MutableStateFlow<DeviceInfoSnapshot?>(null)
    private val installedApps = MutableStateFlow<List<InstalledAppSummary>>(emptyList())
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DeviceControlUiState> = combine(
        deviceInfo,
        installedApps,
        previewManager.state,
        automationController.isServiceEnabled,
        automationController.isAutomationActive,
        statusMessage,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        DeviceControlUiState(
            deviceInfo = values[0] as DeviceInfoSnapshot?,
            installedApps = values[1] as List<InstalledAppSummary>,
            previewState = values[2] as PreviewSessionState,
            accessibilityEnabled = values[3] as Boolean,
            automationActive = values[4] as Boolean,
            statusMessage = values[5] as String?,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeviceControlUiState())

    fun loadDeviceInfo() {
        viewModelScope.launch {
            val policy = permissionRepository.observePolicy("default").first()
            deviceInfoProvider.getDeviceInfo(policy)
                .onSuccess { deviceInfo.value = it }
                .onFailure { statusMessage.value = it.message }
            deviceInfoProvider.listLaunchableApps(policy)
                .onSuccess { list -> installedApps.value = list.filterNot { SensitivePackageGuard.isSensitivePackage(it.packageName) } }
        }
    }

    fun openPreview(url: String, allowRemoteHttpException: Boolean) {
        viewModelScope.launch {
            val policy = permissionRepository.observePolicy("default").first()
            previewManager.openPreview(url, allowRemoteHttpException, policy)
                .onSuccess { statusMessage.value = null }
                .onFailure { statusMessage.value = it.message }
        }
    }

    fun captureScreenshot() {
        viewModelScope.launch {
            val policy = permissionRepository.observePolicy("default").first()
            previewManager.capturePreviewScreenshot(policy, visionApproved = true)
                .onSuccess { bytes -> statusMessage.value = "Captured ${bytes.size / 1024} KB preview screenshot." }
                .onFailure { statusMessage.value = it.message }
        }
    }

    fun launchApp(packageName: String) {
        viewModelScope.launch {
            val policy = permissionRepository.observePolicy("default").first()
            appLauncher.launchApp(packageName, policy)
                .onFailure { statusMessage.value = it.message }
        }
    }

    fun emergencyStop() {
        automationController.stopImmediately()
        previewManager.close()
        statusMessage.value = "Emergency stop triggered: automation and preview halted."
    }

    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}

@Composable
fun DeviceControlScreen(
    onBack: () -> Unit,
    viewModel: DeviceControlViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    var selectedTab by remember { mutableStateOf("Preview") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = "Device & Preview",
            subtitle = "Permission-gated controls",
            onBack = onBack,
            actions = {
                GravityIconButton(
                    icon = Icons.Default.Stop,
                    contentDescription = "Emergency stop",
                    tint = colors.error,
                    onClick = viewModel::emergencyStop,
                )
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Preview", "Device", "Automation").forEach { tab ->
                GravityButton(
                    text = tab,
                    isPrimary = selectedTab == tab,
                    onClick = {
                        selectedTab = tab
                        if (tab == "Device") viewModel.loadDeviceInfo()
                    },
                )
            }
        }

        uiState.statusMessage?.let { msg ->
            Text(
                text = msg,
                style = GravityTypography.monoSmall,
                color = colors.electricBlue,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        Spacer(Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
            when (selectedTab) {
                "Preview" -> PreviewBrowserTab(uiState = uiState, viewModel = viewModel)
                "Device" -> DeviceAndAppsTab(uiState = uiState, viewModel = viewModel)
                "Automation" -> AutomationTab(uiState = uiState, viewModel = viewModel)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PreviewBrowserTab(
    uiState: DeviceControlUiState,
    viewModel: DeviceControlViewModel,
) {
    val colors = GravityTheme.colors
    var urlInput by remember { mutableStateOf("http://10.0.2.2:5173") }
    var allowRemoteHttp by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GravityTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                placeholder = "http://localhost:5173 or https://...",
                modifier = Modifier.weight(1f),
            )
            GravityButton(
                text = "Open",
                onClick = { viewModel.openPreview(urlInput, allowRemoteHttp) },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Allow remote HTTP exception", style = GravityTypography.bodySmall, color = colors.textSecondary)
            GravitySwitch(checked = allowRemoteHttp, onCheckedChange = { allowRemoteHttp = it })
        }

        if (uiState.previewState.isOpen) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GravityBadge(text = uiState.previewState.environment.displayName)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GravityIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", { viewModel.previewManager.goBack() })
                    GravityIconButton(Icons.AutoMirrored.Filled.ArrowForward, "Forward", { viewModel.previewManager.goForward() })
                    GravityIconButton(Icons.Default.Refresh, "Refresh", { viewModel.previewManager.refresh() })
                    GravityIconButton(Icons.Default.CameraAlt, "Screenshot", { viewModel.captureScreenshot() })
                    GravityIconButton(Icons.Default.Close, "Close", { viewModel.previewManager.close() }, tint = colors.error)
                }
            }

            if (uiState.previewState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.electricBlue)
            }

            uiState.previewState.lastError?.let { err ->
                Text("Load error: $err", style = GravityTypography.monoSmall, color = colors.error)
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = GravityShapes.md,
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.border),
            ) {
                val context = LocalContext.current
                val webView = remember(context) {
                    WebView(context).apply {
                        val sec = viewModel.previewManager.securityPolicy
                        settings.javaScriptEnabled = sec.javaScriptEnabled
                        settings.allowFileAccess = sec.allowFileAccess
                        settings.allowContentAccess = sec.allowContentAccess
                        @Suppress("DEPRECATION")
                        settings.allowFileAccessFromFileURLs = sec.allowFileAccessFromFileUrls
                        @Suppress("DEPRECATION")
                        settings.allowUniversalAccessFromFileURLs = sec.allowUniversalAccessFromFileUrls
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                if (url != null) viewModel.previewManager.onPageStarted(url)
                            }
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (url != null) viewModel.previewManager.onPageFinished(url, view?.title)
                            }
                            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                                viewModel.previewManager.onPageError(error?.description?.toString() ?: "Load failed")
                            }
                        }
                    }
                }
                DisposableEffect(webView) {
                    viewModel.previewManager.attachWebView(webView)
                    if (uiState.previewState.currentUrl.isNotBlank()) {
                        webView.loadUrl(uiState.previewState.currentUrl)
                    }
                    onDispose {
                        viewModel.previewManager.attachWebView(null)
                        webView.destroy()
                    }
                }
                AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
            }
        } else {
            GravityCard {
                Text("Hardened Embedded Preview Browser", style = GravityTypography.labelLarge, color = colors.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    "File access, content access, and native JS bridges are disabled. Localhost (127.0.0.1) targets the device; 10.0.2.2 targets the emulator host.",
                    style = GravityTypography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun DeviceAndAppsTab(
    uiState: DeviceControlUiState,
    viewModel: DeviceControlViewModel,
) {
    val colors = GravityTheme.colors
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            GravityCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Device snapshot", style = GravityTypography.labelLarge, color = colors.onSurface)
                    GravityButton(text = "Refresh", isPrimary = false, onClick = viewModel::loadDeviceInfo)
                }
                Spacer(Modifier.height(6.dp))
                val info = uiState.deviceInfo
                if (info == null) {
                    Text("Tap Refresh to query permitted device info (no IMEI/MAC/serial collected).", style = GravityTypography.bodySmall, color = colors.textSecondary)
                } else {
                    Text(
                        "Android ${info.androidVersion} (SDK ${info.sdkInt})\n${info.manufacturer} ${info.deviceModel}\nScreen: ${info.screenWidthPx}x${info.screenHeightPx} (${info.densityDpi} dpi)\nBattery: ${info.batteryPercent}% (Charging=${info.isCharging})\nRAM avail: ${info.availableRamMb} MB • Net: ${info.networkStatus}",
                        style = GravityTypography.monoSmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }
        item {
            Text("Launchable apps (${uiState.installedApps.size})", style = GravityTypography.labelLarge, color = colors.onSurface)
        }
        items(uiState.installedApps, key = { it.packageName }) { app ->
            GravityCard(onClick = { viewModel.launchApp(app.packageName) }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.appName, style = GravityTypography.bodyMedium, color = colors.onSurface)
                        Text(app.packageName, style = GravityTypography.monoSmall, color = colors.textMuted)
                    }
                    androidx.compose.material3.Icon(Icons.Default.OpenInNew, contentDescription = "Launch", tint = colors.electricBlue)
                }
            }
        }
    }
}

@Composable
private fun AutomationTab(
    uiState: DeviceControlUiState,
    viewModel: DeviceControlViewModel,
) {
    val colors = GravityTheme.colors
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GravityCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Accessibility Service (Experimental)", style = GravityTypography.labelLarge, color = colors.onSurface)
                GravityBadge(
                    text = if (uiState.accessibilityEnabled) "Enabled" else "Disabled",
                    color = if (uiState.accessibilityEnabled) colors.warning else colors.textMuted,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Disabled by default. Requires explicit user activation in Android Accessibility Settings. Sensitive apps, security dialogs, payments, and passwords are strictly excluded.",
                style = GravityTypography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GravityButton(text = "Accessibility settings", isPrimary = false, onClick = viewModel::openAccessibilitySettings, modifier = Modifier.weight(1f))
                GravityButton(text = "Emergency stop", isDestructive = true, onClick = viewModel::emergencyStop, modifier = Modifier.weight(1f))
            }
        }
    }
}
