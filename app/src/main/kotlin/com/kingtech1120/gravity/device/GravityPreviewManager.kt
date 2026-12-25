package com.kingtech1120.gravity.device

import android.graphics.Bitmap
import android.graphics.Canvas
import android.webkit.WebView
import com.kingtech1120.gravity.core.agent.BrowserController
import com.kingtech1120.gravity.core.agent.PreviewManager
import com.kingtech1120.gravity.core.agent.PreviewUrlValidator
import com.kingtech1120.gravity.core.agent.ScreenshotProvider
import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.CriticalOperation
import com.kingtech1120.gravity.core.model.OperationRisk
import com.kingtech1120.gravity.core.model.PermissionAuditEvent
import com.kingtech1120.gravity.core.model.PermissionDecision
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.model.PreviewSessionState
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import com.kingtech1120.gravity.core.model.WebViewSecurityPolicy
import com.kingtech1120.gravity.core.security.PermissionEvaluator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.io.ByteArrayOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GravityPreviewManager @Inject constructor(
    private val permissionEvaluator: PermissionEvaluator,
    private val permissionRepository: PermissionRepository,
    private val preferencesDataSource: GravityPreferencesDataSource,
) : PreviewManager, BrowserController, ScreenshotProvider {

    private val _state = MutableStateFlow(PreviewSessionState())
    override val state: StateFlow<PreviewSessionState> = _state.asStateFlow()

    val securityPolicy = WebViewSecurityPolicy()

    @Volatile
    private var attachedWebView: WebView? = null

    fun attachWebView(webView: WebView?) {
        attachedWebView = webView
    }

    override suspend fun openPreview(
        url: String,
        allowRemoteHttpException: Boolean,
        policy: PermissionPolicy,
    ): Result<PreviewSessionState> {
        val validated = PreviewUrlValidator.validatePreviewUrl(url, allowRemoteHttpException)
            .getOrElse { return Result.failure(it) }
        val (safeUrl, env) = validated

        val prefs = preferencesDataSource.preferences.first()
        val decision = permissionEvaluator.evaluate(
            globalAutonomyCap = prefs.globalAutonomyCap,
            policy = policy,
            permissionType = PermissionType.NETWORK_REQUEST,
            risk = OperationRisk.LOW,
        )
        permissionRepository.recordAuditEvent(
            PermissionAuditEvent(
                id = UUID.randomUUID().toString(),
                projectId = policy.projectId,
                permissionType = PermissionType.NETWORK_REQUEST,
                actionSummary = "preview.open($safeUrl)",
                decision = if (decision is PermissionDecision.Allowed) "Allowed" else "Approval required",
                risk = OperationRisk.LOW,
                timestampEpochMs = System.currentTimeMillis(),
            ),
        )

        val nextState = _state.value.copy(
            isOpen = true,
            currentUrl = safeUrl,
            environment = env,
            isLoading = true,
            lastError = null,
            historyUrls = (_state.value.historyUrls + safeUrl).distinct().takeLast(20),
        )
        _state.value = nextState
        attachedWebView?.loadUrl(safeUrl)
        return Result.success(nextState)
    }

    fun onPageStarted(url: String) {
        _state.value = _state.value.copy(
            currentUrl = url,
            isLoading = true,
            lastError = null,
            canGoBack = attachedWebView?.canGoBack() ?: false,
            canGoForward = attachedWebView?.canGoForward() ?: false,
        )
    }

    fun onPageFinished(url: String, title: String?) {
        _state.value = _state.value.copy(
            currentUrl = url,
            pageTitle = title.orEmpty(),
            isLoading = false,
            canGoBack = attachedWebView?.canGoBack() ?: false,
            canGoForward = attachedWebView?.canGoForward() ?: false,
        )
    }

    fun onPageError(description: String) {
        _state.value = _state.value.copy(
            isLoading = false,
            lastError = description,
        )
    }

    override fun refresh() {
        attachedWebView?.reload()
    }

    fun goBack() {
        if (attachedWebView?.canGoBack() == true) attachedWebView?.goBack()
    }

    fun goForward() {
        if (attachedWebView?.canGoForward() == true) attachedWebView?.goForward()
    }

    override fun close() {
        attachedWebView?.stopLoading()
        _state.value = _state.value.copy(isOpen = false, isLoading = false)
    }

    override suspend fun navigate(url: String, policy: PermissionPolicy): Result<Unit> =
        openPreview(url, allowRemoteHttpException = false, policy = policy).map { Unit }

    override suspend fun getPageMetadata(): Result<Map<String, String>> {
        val st = _state.value
        return Result.success(
            mapOf(
                "url" to st.currentUrl,
                "title" to st.pageTitle,
                "environment" to st.environment.displayName,
                "isLoading" to st.isLoading.toString(),
            ),
        )
    }

    override suspend fun capturePreviewScreenshot(
        policy: PermissionPolicy,
        visionApproved: Boolean,
    ): Result<ByteArray> {
        if (policy.privacyMode == ProjectPrivacyMode.PRIVATE && !visionApproved) {
            return Result.failure(
                SecurityException("Private project blocks sharing preview screenshots with external vision models without explicit approval."),
            )
        }
        val prefs = preferencesDataSource.preferences.first()
        val decision = permissionEvaluator.evaluate(
            globalAutonomyCap = prefs.globalAutonomyCap,
            policy = policy,
            permissionType = PermissionType.CAMERA,
            risk = OperationRisk.MEDIUM,
            criticalOperation = if (policy.privacyMode == ProjectPrivacyMode.PRIVATE && !visionApproved) {
                CriticalOperation.SEND_PRIVATE_DATA_EXTERNALLY
            } else {
                null
            },
        )
        if (decision !is PermissionDecision.Allowed && !visionApproved) {
            return Result.failure(SecurityException("Screenshot capture requires user confirmation."))
        }

        val webView = attachedWebView
            ?: return Result.failure(IllegalStateException("Preview browser is not currently open."))
        if (webView.width <= 0 || webView.height <= 0) {
            return Result.failure(IllegalStateException("Preview view has not been laid out yet."))
        }

        val bitmap = Bitmap.createBitmap(webView.width, webView.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        webView.draw(canvas)
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
        val bytes = out.toByteArray()
        _state.value = _state.value.copy(
            lastScreenshotInfo = "Captured ${webView.width}x${webView.height} (${bytes.size / 1024} KB)",
        )
        return Result.success(bytes)
    }
}
