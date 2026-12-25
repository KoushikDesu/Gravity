package com.kingtech1120.gravity.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import com.kingtech1120.gravity.core.agent.DeviceInformationProvider
import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.DeviceInfoSnapshot
import com.kingtech1120.gravity.core.model.InstalledAppSummary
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
class AndroidDeviceInformationProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val permissionEvaluator: PermissionEvaluator,
    private val permissionRepository: PermissionRepository,
    private val preferencesDataSource: GravityPreferencesDataSource,
) : DeviceInformationProvider {

    override suspend fun getDeviceInfo(policy: PermissionPolicy): Result<DeviceInfoSnapshot> {
        val prefs = preferencesDataSource.preferences.first()
        val decision = permissionEvaluator.evaluate(
            globalAutonomyCap = prefs.globalAutonomyCap,
            policy = policy,
            permissionType = PermissionType.FOLDER_ACCESS,
            risk = OperationRisk.LOW,
        )
        permissionRepository.recordAuditEvent(
            PermissionAuditEvent(
                id = UUID.randomUUID().toString(),
                projectId = policy.projectId,
                permissionType = PermissionType.FOLDER_ACCESS,
                actionSummary = "device.get_information",
                decision = if (decision is PermissionDecision.Allowed) "Allowed" else "Blocked",
                risk = OperationRisk.LOW,
                timestampEpochMs = System.currentTimeMillis(),
            ),
        )
        if (decision !is PermissionDecision.Allowed) {
            return Result.failure(SecurityException("Permission required for device information."))
        }

        val dm = context.resources.displayMetrics
        val statFs = StatFs(context.filesDir.absolutePath)
        val availableBytes = statFs.availableBytes

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val availRamMb = memInfo.availMem / (1024L * 1024L)

        val networkStatus = readNetworkSummary()

        return Result.success(
            DeviceInfoSnapshot(
                androidVersion = Build.VERSION.RELEASE ?: "Unknown",
                sdkInt = Build.VERSION.SDK_INT,
                deviceModel = Build.MODEL ?: "Unknown",
                manufacturer = Build.MANUFACTURER ?: "Unknown",
                screenWidthPx = dm.widthPixels,
                screenHeightPx = dm.heightPixels,
                densityDpi = dm.densityDpi,
                availableAppStorageBytes = availableBytes,
                batteryPercent = batteryPct,
                isCharging = isCharging,
                availableRamMb = availRamMb,
                networkStatus = networkStatus,
            ),
        )
    }

    override suspend fun listLaunchableApps(policy: PermissionPolicy): Result<List<InstalledAppSummary>> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = context.packageManager.queryIntentActivities(intent, 0)
        val apps = resolved.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            val label = info.loadLabel(context.packageManager)?.toString() ?: pkg
            InstalledAppSummary(packageName = pkg, appName = label)
        }.distinctBy { it.packageName }.sortedBy { it.appName.lowercase() }
        return Result.success(apps)
    }

    private fun readNetworkSummary(): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return "Unknown"
        val active = cm.activeNetwork ?: return "Offline"
        val caps = cm.getNetworkCapabilities(active) ?: return "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
    }
}
