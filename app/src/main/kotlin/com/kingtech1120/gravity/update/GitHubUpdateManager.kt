package com.kingtech1120.gravity.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.kingtech1120.gravity.BuildConfig
import com.kingtech1120.gravity.MainActivity
import com.kingtech1120.gravity.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

data class UpdateReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val htmlUrl: String,
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: UpdateReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

@Singleton
class GitHubUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkForUpdates(): UpdateCheckResult = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Gravity-Android/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = conn.responseCode
                if (code in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    return@withContext parseLatestRelease(body, BuildConfig.VERSION_NAME)
                }
            } finally {
                conn.disconnect()
            }

            // Fallback to main-branch debug manifest when no formal GitHub Release is published yet
            val fallbackConn = (URL(MAIN_VERSION_MANIFEST_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 12_000
                setRequestProperty("User-Agent", "Gravity-Android/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = fallbackConn.responseCode
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error("GitHub returned HTTP $code")
                }
                val body = fallbackConn.inputStream.bufferedReader().use { it.readText() }
                parseLatestRelease(body, BuildConfig.VERSION_NAME)
            } finally {
                fallbackConn.disconnect()
            }
        }.getOrElse { err ->
            UpdateCheckResult.Error(err.message ?: "Unable to reach GitHub")
        }
    }

    suspend fun downloadAndInstallApk(
        release: UpdateReleaseInfo,
        onProgress: (Int) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        val url = release.apkDownloadUrl
            ?: return@withContext Result.failure(IllegalStateException("No APK asset attached to ${release.tagName}."))
        if (!url.startsWith("https://")) {
            return@withContext Result.failure(SecurityException("Update APK URL must use HTTPS."))
        }

        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { it.delete() }
            val safeFileName = (release.apkFileName ?: "Gravity-${release.tagName}.apk")
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
            val targetFile = File(updatesDir, safeFileName)

            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Gravity-Android/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("Download failed with HTTP $code")
                }
                val total = conn.contentLengthLong.coerceAtLeast(1L)
                var downloaded = 0L
                conn.inputStream.use { input ->
                    targetFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            onProgress(((downloaded * 100) / total).toInt().coerceIn(0, 100))
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }

            launchApkInstaller(targetFile)
            targetFile
        }
    }

    fun launchApkInstaller(apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun showWednesdayUpdateNotification(release: UpdateReleaseInfo) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Gravity Updates",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Weekly Wednesday update checks from GitHub"
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_UPDATE_ACTION, "prompt")
        }
        val openPending = PendingIntent.getActivity(
            context,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val updateNowIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_UPDATE_ACTION, "update")
        }
        val updatePending = PendingIntent.getActivity(
            context,
            1002,
            updateNowIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val cancelIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_UPDATE_ACTION, "cancel")
        }
        val cancelPending = PendingIntent.getActivity(
            context,
            1003,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Gravity ${release.tagName} Available")
            .setContentText("Tap Update to install the latest release from GitHub.")
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "Update", updatePending)
            .addAction(0, "Cancel", cancelPending)
            .build()

        runCatching { nm.notify(NOTIFICATION_ID, notification) }
    }

    companion object {
        const val GITHUB_REPO_URL = "https://github.com/KoushikDesu/Gravity"
        const val LATEST_RELEASE_API = "https://api.github.com/repos/KoushikDesu/Gravity/releases/latest"
        const val MAIN_VERSION_MANIFEST_URL = "https://raw.githubusercontent.com/KoushikDesu/Gravity/main/release/version.json"
        const val CHANNEL_ID = "gravity_updates"
        const val NOTIFICATION_ID = 1120
        const val EXTRA_UPDATE_ACTION = "gravity_update_action"

        private val parseJson = Json { ignoreUnknownKeys = true }

        fun isWednesday(calendar: Calendar = Calendar.getInstance()): Boolean =
            calendar.get(Calendar.DAY_OF_WEEK) == Calendar.WEDNESDAY

        fun shouldRunWednesdayCheck(
            lastCheckEpochMs: Long,
            nowEpochMs: Long = System.currentTimeMillis(),
            calendar: Calendar = Calendar.getInstance().apply { timeInMillis = nowEpochMs },
        ): Boolean {
            if (!isWednesday(calendar)) return false
            if (lastCheckEpochMs <= 0L) return true
            val lastCal = Calendar.getInstance().apply { timeInMillis = lastCheckEpochMs }
            val sameDay = lastCal.get(Calendar.YEAR) == calendar.get(Calendar.YEAR) &&
                lastCal.get(Calendar.DAY_OF_YEAR) == calendar.get(Calendar.DAY_OF_YEAR)
            return !sameDay
        }

        fun parseLatestRelease(rawJson: String, currentVersion: String): UpdateCheckResult {
            val obj = parseJson.parseToJsonElement(rawJson).jsonObject
            val tagName = obj["tag_name"]?.jsonPrimitive?.content?.trim()
                ?: return UpdateCheckResult.Error("Missing tag_name in GitHub release.")
            val normalizedLatest = tagName.removePrefix("v").substringBefore("-")
            val normalizedCurrent = currentVersion.removePrefix("v").substringBefore("-")
            if (compareSemVer(normalizedLatest, normalizedCurrent) <= 0) {
                return UpdateCheckResult.UpToDate(currentVersion)
            }
            val body = obj["body"]?.jsonPrimitive?.content.orEmpty()
            val htmlUrl = obj["html_url"]?.jsonPrimitive?.content ?: "$GITHUB_REPO_URL/releases/latest"
            val assets = obj["assets"]?.jsonArray.orEmpty()
            var apkUrl: String? = null
            var apkName: String? = null
            for (asset in assets) {
                val a = asset.jsonObject
                val name = a["name"]?.jsonPrimitive?.content.orEmpty()
                val dl = a["browser_download_url"]?.jsonPrimitive?.content.orEmpty()
                if (name.endsWith(".apk", ignoreCase = true) && dl.startsWith("https://")) {
                    apkName = name
                    apkUrl = dl
                    break
                }
            }
            return UpdateCheckResult.UpdateAvailable(
                UpdateReleaseInfo(
                    tagName = tagName,
                    versionName = normalizedLatest,
                    releaseNotes = body,
                    apkDownloadUrl = apkUrl,
                    apkFileName = apkName,
                    htmlUrl = htmlUrl,
                ),
            )
        }

        fun compareSemVer(a: String, b: String): Int {
            val pa = a.split(".").map { it.toIntOrNull() ?: 0 }
            val pb = b.split(".").map { it.toIntOrNull() ?: 0 }
            val max = maxOf(pa.size, pb.size)
            for (i in 0 until max) {
                val va = pa.getOrElse(i) { 0 }
                val vb = pb.getOrElse(i) { 0 }
                if (va != vb) return va.compareTo(vb)
            }
            return 0
        }
    }
}
