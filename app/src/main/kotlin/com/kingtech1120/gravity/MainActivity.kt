package com.kingtech1120.gravity

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.kingtech1120.gravity.core.datastore.GravityPreferences
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.navigation.GravityNavHost
import com.kingtech1120.gravity.update.GitHubUpdateManager
import com.kingtech1120.gravity.update.UpdateCheckResult
import com.kingtech1120.gravity.update.UpdateReleaseInfo
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesDataSource: GravityPreferencesDataSource

    @Inject
    lateinit var updateManager: GitHubUpdateManager

    private var pendingUpdateRelease by mutableStateOf<UpdateReleaseInfo?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        runWednesdayUpdateCheckIfDue()

        setContent {
            val prefs by preferencesDataSource.preferences.collectAsStateWithLifecycle(
                initialValue = GravityPreferences(),
            )
            GravityTheme(
                themeMode = prefs.themeMode,
                reducedMotionOverride = prefs.reducedMotionOverride,
            ) {
                GravityNavHost()

                pendingUpdateRelease?.let { release ->
                    AlertDialog(
                        onDismissRequest = {
                            lifecycleScope.launch {
                                preferencesDataSource.setDismissedUpdateTag(release.tagName)
                            }
                            pendingUpdateRelease = null
                        },
                        title = { Text("Gravity ${release.tagName} Available") },
                        text = {
                            Text(
                                "A new release of Gravity is available on GitHub.\n\n" +
                                    release.releaseNotes.take(280).ifBlank { "Tap Update to download and install the latest APK." },
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val target = release
                                    pendingUpdateRelease = null
                                    lifecycleScope.launch {
                                        updateManager.downloadAndInstallApk(target)
                                    }
                                },
                            ) {
                                Text("Update")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    lifecycleScope.launch {
                                        preferencesDataSource.setDismissedUpdateTag(release.tagName)
                                    }
                                    pendingUpdateRelease = null
                                },
                            ) {
                                Text("Cancel")
                            }
                        },
                    )
                }
            }
        }
    }

    private fun runWednesdayUpdateCheckIfDue() {
        lifecycleScope.launch {
            val prefs = preferencesDataSource.preferences.first()
            if (!prefs.wednesdayAutoUpdateEnabled) return@launch
            if (!GitHubUpdateManager.shouldRunWednesdayCheck(prefs.lastUpdateCheckEpochMs)) return@launch

            preferencesDataSource.setLastUpdateCheckEpochMs(System.currentTimeMillis())
            val res = updateManager.checkForUpdates()
            if (res is UpdateCheckResult.UpdateAvailable && res.release.tagName != prefs.dismissedUpdateTag) {
                if (prefs.notificationsEnabled) {
                    updateManager.showWednesdayUpdateNotification(res.release)
                }
                pendingUpdateRelease = res.release
            }
        }
    }
}
