package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.PreviewEnvironment
import com.kingtech1120.gravity.core.model.WebViewSecurityPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceControlTests {

    @Test
    fun `preview url validator detects dev servers and separates localhost emulator and remote`() {
        val detected = PreviewUrlValidator.detectDevServerUrls("Local: http://localhost:5173/ ready in 120ms")
        assertEquals(listOf("http://localhost:5173/"), detected)

        val local = PreviewUrlValidator.validatePreviewUrl("http://localhost:3000").getOrThrow()
        assertEquals(PreviewEnvironment.LOCAL_DEVICE, local.second)

        val emulator = PreviewUrlValidator.validatePreviewUrl("http://10.0.2.2:8080").getOrThrow()
        assertEquals(PreviewEnvironment.EMULATOR_HOST, emulator.second)

        val httpsRemote = PreviewUrlValidator.validatePreviewUrl("https://staging.example.com").getOrThrow()
        assertEquals(PreviewEnvironment.REMOTE_HTTPS, httpsRemote.second)
    }

    @Test
    fun `remote http preview is rejected unless explicit exception is approved`() {
        val rejected = PreviewUrlValidator.validatePreviewUrl("http://staging.example.com", allowRemoteHttpException = false)
        assertTrue(rejected.isFailure)
        assertTrue(rejected.exceptionOrNull() is SecurityException)

        val allowed = PreviewUrlValidator.validatePreviewUrl("http://staging.example.com", allowRemoteHttpException = true)
        assertTrue(allowed.isSuccess)
        assertEquals(PreviewEnvironment.REMOTE_HTTP_EXCEPTION, allowed.getOrThrow().second)
    }

    @Test
    fun `webview security policy disables file access content access and js bridge by default`() {
        val policy = WebViewSecurityPolicy()
        assertFalse(policy.allowFileAccess)
        assertFalse(policy.allowContentAccess)
        assertFalse(policy.allowFileAccessFromFileUrls)
        assertFalse(policy.allowUniversalAccessFromFileUrls)
        assertFalse(policy.exposeNativeJsBridge)
    }

    @Test
    fun `sensitive package guard blocks settings play store and banking apps`() {
        assertTrue(SensitivePackageGuard.isSensitivePackage("com.android.settings"))
        assertTrue(SensitivePackageGuard.isSensitivePackage("com.android.vending"))
        assertTrue(SensitivePackageGuard.isSensitivePackage("com.example.mybank.app"))
        assertTrue(SensitivePackageGuard.isSensitivePackage("com.example.passwordmanager"))
        assertFalse(SensitivePackageGuard.isSensitivePackage("com.kingtech1120.sample"))
    }
}
