package com.kingtech1120.gravity.device

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.kingtech1120.gravity.core.agent.DeviceAutomationController
import com.kingtech1120.gravity.core.agent.SensitivePackageGuard
import com.kingtech1120.gravity.core.model.PermissionPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Experimental AccessibilityService — disabled by default and requires explicit
 * user activation in Android System Accessibility Settings.
 * Excludes sensitive packages, system security dialogs, and never collects passwords/OTPs.
 */
class GravityAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        ExperimentalAccessibilityController.setServiceConnected(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString().orEmpty()
        if (SensitivePackageGuard.isSensitivePackage(pkg)) {
            return
        }
    }

    override fun onInterrupt() {
        ExperimentalAccessibilityController.stopAll()
    }

    override fun onDestroy() {
        ExperimentalAccessibilityController.setServiceConnected(false)
        super.onDestroy()
    }
}

@Singleton
class ExperimentalAccessibilityController @Inject constructor() : DeviceAutomationController {

    override val isServiceEnabled: StateFlow<Boolean> = _serviceEnabled.asStateFlow()
    override val isAutomationActive: StateFlow<Boolean> = _automationActive.asStateFlow()

    override fun stopImmediately() {
        stopAll()
    }

    override suspend fun findUiElements(query: String, policy: PermissionPolicy): Result<List<String>> {
        if (!_serviceEnabled.value) {
            return Result.failure(IllegalStateException("Experimental Accessibility Service is disabled. Enable it in Android Settings if needed."))
        }
        return Result.success(emptyList())
    }

    override suspend fun performClick(nodeText: String, policy: PermissionPolicy): Result<Unit> {
        if (!_serviceEnabled.value) {
            return Result.failure(IllegalStateException("Experimental Accessibility Service is disabled."))
        }
        return Result.failure(UnsupportedOperationException("Explicit user-triggered automation confirmation required."))
    }

    companion object {
        private val _serviceEnabled = MutableStateFlow(false)
        private val _automationActive = MutableStateFlow(false)

        fun setServiceConnected(connected: Boolean) {
            _serviceEnabled.value = connected
            if (!connected) _automationActive.value = false
        }

        fun stopAll() {
            _automationActive.value = false
        }
    }
}
