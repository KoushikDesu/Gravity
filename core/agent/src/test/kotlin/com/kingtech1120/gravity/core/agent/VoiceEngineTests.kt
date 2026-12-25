package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import com.kingtech1120.gravity.core.model.VoicePrivacyPolicy
import com.kingtech1120.gravity.core.model.VoiceSessionStatus
import com.kingtech1120.gravity.core.model.VoiceSettingsConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceEngineTests {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `voice session handles partial and final transcription and ignores stale callbacks`() = runTest {
        val fakeRec = FakeRecognitionProvider()
        val fakeTts = FakeSynthesisProvider()
        val manager = VoiceSessionManager(
            recognitionProvider = fakeRec,
            synthesisProvider = fakeTts,
            permissionManager = object : AudioPermissionManager {
                override fun hasRecordAudioPermission() = true
            },
            scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler)),
        )

        manager.startListening(VoiceSettingsConfig(), VoicePrivacyPolicy(cloudVoiceApproved = true))
        val activeId = manager.state.value.sessionId
        assertEquals(VoiceSessionStatus.LISTENING, manager.state.value.status)

        // Emit stale callback from old session — must be ignored
        fakeRec.emit(SpeechRecognitionEvent.FinalResult("stale-session-999", "wrong text"))
        assertEquals("", manager.state.value.finalTranscript)

        // Emit valid partial & final callbacks
        fakeRec.emit(SpeechRecognitionEvent.PartialResult(activeId, "Open my"))
        assertEquals(VoiceSessionStatus.TRANSCRIBING, manager.state.value.status)
        assertEquals("Open my", manager.state.value.partialTranscript)

        fakeRec.emit(SpeechRecognitionEvent.FinalResult(activeId, "Open my current project"))
        assertEquals(VoiceSessionStatus.IDLE, manager.state.value.status)
        assertEquals("Open my current project", manager.state.value.finalTranscript)
    }

    @Test
    fun `microphone permission denial transitions to error state`() = runTest {
        val manager = VoiceSessionManager(
            recognitionProvider = FakeRecognitionProvider(),
            synthesisProvider = FakeSynthesisProvider(),
            permissionManager = object : AudioPermissionManager {
                override fun hasRecordAudioPermission() = false
            },
            scope = backgroundScope,
        )

        manager.startListening(VoiceSettingsConfig(), VoicePrivacyPolicy())
        assertEquals(VoiceSessionStatus.ERROR, manager.state.value.status)
        assertTrue(manager.state.value.errorMessage?.contains("RECORD_AUDIO") == true)
    }

    @Test
    fun `interruptAndCancel stops TTS and cancels active recognition`() = runTest {
        val fakeRec = FakeRecognitionProvider()
        val fakeTts = FakeSynthesisProvider()
        val manager = VoiceSessionManager(
            recognitionProvider = fakeRec,
            synthesisProvider = fakeTts,
            permissionManager = object : AudioPermissionManager {
                override fun hasRecordAudioPermission() = true
            },
            scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler)),
        )

        manager.startListening(VoiceSettingsConfig(), VoicePrivacyPolicy(cloudVoiceApproved = true))
        manager.interruptAndCancel()
        assertEquals(VoiceSessionStatus.CANCELLED, manager.state.value.status)
        assertTrue(fakeRec.cancelledCalled)
        assertTrue(fakeTts.stoppedCalled)
    }

    @Test
    fun `spoken response formatter strips code blocks markdown and secrets`() {
        val raw = """
            Here is the fix using `api_key=sk-ant-1234567890abcdef1234`:
            ```kotlin
            fun secret() = "code"
            ```
            **Done!**
        """.trimIndent()

        val spoken = SpokenResponseFormatter.formatForSpeech(raw)
        assertFalse(spoken.contains("sk-ant-1234567890abcdef1234"))
        assertFalse(spoken.contains("fun secret()"))
        assertTrue(spoken.contains("Code snippet omitted"))
        assertTrue(spoken.contains("Done!"))
    }

    @Test
    fun `cloud privacy policy blocks cloud voice in private projects without approval`() {
        val unapprovedPrivate = VoicePrivacyPolicy(
            voiceEnabled = true,
            cloudVoiceApproved = false,
            privacyMode = ProjectPrivacyMode.PRIVATE,
        )
        assertFalse(unapprovedPrivate.canUseCloudRecognition())

        val approved = unapprovedPrivate.copy(cloudVoiceApproved = true)
        assertTrue(approved.canUseCloudRecognition())
    }

    private class FakeRecognitionProvider : SpeechRecognitionProvider {
        override val providerName: String = "Fake"
        private val flow = MutableSharedFlow<SpeechRecognitionEvent>(extraBufferCapacity = 16)
        var cancelledCalled = false

        suspend fun emit(event: SpeechRecognitionEvent) {
            flow.emit(event)
        }

        override fun isRecognitionAvailable(): Boolean = true
        override fun isOnDeviceAvailable(): Boolean = true
        override fun startListening(sessionId: String, config: VoiceSettingsConfig, privacy: VoicePrivacyPolicy): Flow<SpeechRecognitionEvent> = flow
        override fun stopListening(sessionId: String) = Unit
        override fun cancel(sessionId: String) {
            cancelledCalled = true
        }
        override fun release() = Unit
    }

    private class FakeSynthesisProvider : SpeechSynthesisProvider {
        override val providerName: String = "Fake TTS"
        var stoppedCalled = false

        override suspend fun listAvailableVoices(): List<String> = listOf("Default")
        override suspend fun speak(
            sessionId: String,
            text: String,
            config: VoiceSettingsConfig,
            onStarted: () -> Unit,
            onDone: () -> Unit,
            onError: (String) -> Unit,
        ) {
            onStarted()
            onDone()
        }

        override fun stop() {
            stoppedCalled = true
        }

        override fun release() = Unit
    }
}
