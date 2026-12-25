package com.kingtech1120.gravity.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class GitHubUpdateManagerTest {

    @Test
    fun `semver comparison orders newer versions properly`() {
        assertTrue(GitHubUpdateManager.compareSemVer("1.0.1", "1.0.0") > 0)
        assertTrue(GitHubUpdateManager.compareSemVer("1.1.0", "1.0.9") > 0)
        assertEquals(0, GitHubUpdateManager.compareSemVer("1.0.0", "1.0.0"))
        assertTrue(GitHubUpdateManager.compareSemVer("0.8.0", "1.0.0") < 0)
    }

    @Test
    fun `parseLatestRelease detects newer apk asset and ignores up-to-date tag`() {
        val releaseJson = """
            {
              "tag_name": "v1.1.0",
              "body": "Bug fixes and improvements",
              "html_url": "https://github.com/KoushikDesu/Gravity/releases/tag/v1.1.0",
              "assets": [
                {
                  "name": "Gravity-v1.1.0-debug.apk",
                  "browser_download_url": "https://github.com/KoushikDesu/Gravity/releases/download/v1.1.0/Gravity-v1.1.0-debug.apk"
                }
              ]
            }
        """.trimIndent()

        val available = GitHubUpdateManager.parseLatestRelease(releaseJson, "1.0.0")
        assertTrue(available is UpdateCheckResult.UpdateAvailable)
        val info = (available as UpdateCheckResult.UpdateAvailable).release
        assertEquals("v1.1.0", info.tagName)
        assertEquals("Gravity-v1.1.0-debug.apk", info.apkFileName)

        val upToDate = GitHubUpdateManager.parseLatestRelease(releaseJson, "1.1.0")
        assertTrue(upToDate is UpdateCheckResult.UpToDate)
    }

    @Test
    fun `wednesday update check runs only on wednesday and once per day`() {
        val wednesday = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 23, 10, 0, 0) // Wednesday
        }
        val thursday = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 24, 10, 0, 0) // Thursday
        }

        assertTrue(GitHubUpdateManager.shouldRunWednesdayCheck(0L, wednesday.timeInMillis, wednesday))
        assertFalse(GitHubUpdateManager.shouldRunWednesdayCheck(wednesday.timeInMillis, wednesday.timeInMillis + 3_600_000L, wednesday))
        assertFalse(GitHubUpdateManager.shouldRunWednesdayCheck(0L, thursday.timeInMillis, thursday))
    }
}
