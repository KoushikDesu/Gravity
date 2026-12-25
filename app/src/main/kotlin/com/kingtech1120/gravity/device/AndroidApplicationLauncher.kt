package com.kingtech1120.gravity.device

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.kingtech1120.gravity.core.agent.ApplicationLauncher
import com.kingtech1120.gravity.core.agent.SensitivePackageGuard
import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.OperationRisk
import com.kingtech1120.gravity.core.model.PermissionAuditEvent
import com.kingtech1120.gravity.core.model.PermissionDecision
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.security.PermissionEvaluator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidApplicationLauncher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val permissionEvaluator: PermissionEvaluator,
    private val permissionRepository: PermissionRepository,
    private val preferencesDataSource: GravityPreferencesDataSource,
) : ApplicationLauncher {

    override suspend fun launchApp(packageName: String, policy: PermissionPolicy): Result<Unit> {
        if (packageName.isBlank()) return Result.failure(IllegalArgumentException("Package name cannot be blank."))
        if (SensitivePackageGuard.isSensitivePackage(packageName)) {
            return Result.failure(SecurityException("Launching sensitive/system package $packageName is blocked."))
        }

        val prefs = preferencesDataSource.preferences.first()
        val decision = permissionEvaluator.evaluate(
            globalAutonomyCap = prefs.globalAutonomyCap,
            policy = policy,
            permissionType = PermissionType.BACKGROUND_OPERATION,
            risk = OperationRisk.MEDIUM,
        )
        recordAudit(policy.projectId, PermissionType.BACKGROUND_OPERATION, "device.open_application($packageName)", decision)
        if (decision !is PermissionDecision.Allowed) {
            return Result.failure(SecurityException("User approval required to launch $packageName."))
        }

        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return Result.failure(IllegalStateException("Application not found or has no launcher activity: $packageName"))
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(launchIntent) }
    }

    override suspend fun openAppSettings(policy: PermissionPolicy): Result<Unit> {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }
    }

    override suspend fun openExternalUrl(url: String, policy: PermissionPolicy): Result<Unit> {
        val prefs = preferencesDataSource.preferences.first()
        val decision = permissionEvaluator.evaluate(
            globalAutonomyCap = prefs.globalAutonomyCap,
            policy = policy,
            permissionType = PermissionType.NETWORK_REQUEST,
            risk = OperationRisk.MEDIUM,
        )
        recordAudit(policy.projectId, PermissionType.NETWORK_REQUEST, "browser.open_url($url)", decision)
        if (decision !is PermissionDecision.Allowed) {
            return Result.failure(SecurityException("User approval required to open external URL."))
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }
    }

    private suspend fun recordAudit(
        projectId: String,
        type: PermissionType,
        summary: String,
        decision: PermissionDecision,
    ) {
        permissionRepository.recordAuditEvent(
            PermissionAuditEvent(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                permissionType = type,
                actionSummary = summary.take(140),
                decision = if (decision is PermissionDecision.Allowed) "Allowed" else "Blocked",
                risk = OperationRisk.MEDIUM,
                timestampEpochMs = System.currentTimeMillis(),
            ),
        )
    }
}
