package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.VoiceActivityEvent
import com.kingtech1120.gravity.core.model.VoicePrivacyPolicy
import com.kingtech1120.gravity.core.model.VoiceSessionState
import com.kingtech1120.gravity.core.model.VoiceSessionStatus
import com.kingtech1120.gravity.core.model.VoiceSettingsConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Coordinates speech recognition, TTS playback, barge-in interruption,
 * and stale-callback rejection using per-session IDs.
 */
class VoiceSessionManager(
    private val recognitionProvider: SpeechRecognitionProvider,
    private val synthesisProvider: SpeechSynthesisProvider,
    private val permissionManager: AudioPermissionManager,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : VoiceEngine {

    private val _state = MutableStateFlow(VoiceSessionState())
    override val state: StateFlow<VoiceSessionState> = _state.asStateFlow()

    private val _events = MutableStateFlow<List<VoiceActivityEvent>>(emptyList())
    override val events: StateFlow<List<VoiceActivityEvent>> = _events.asStateFlow()

    @Volatile
    private var activeSessionId: String = ""
    private var listeningJob: Job? = null

    override fun startListening(config: VoiceSettingsConfig, privacy: VoicePrivacyPolicy) {
        if (!config.voiceEnabled || !privacy.voiceEnabled) {
            updateError("", "Voice features are disabled in Settings.")
            return
        }
        if (!permissionManager.hasRecordAudioPermission()) {
            updateError("", "Microphone permission (RECORD_AUDIO) is required.")
            return
        }
        if (!recognitionProvider.isRecognitionAvailable()) {
            updateError("", "Speech recognition is not available on this device.")
            return
        }

        // Barge-in: stop any active TTS immediately
        synthesisProvider.stop()
        listeningJob?.cancel()

        val newSessionId = "voice-${UUID.randomUUID()}"
        activeSessionId = newSessionId
        _state.value = VoiceSessionState(
            sessionId = newSessionId,
            status = VoiceSessionStatus.LISTENING,
        )
        recordEvent(newSessionId, "Microphone activated", "Listening started")

        listeningJob = scope.launch {
            recognitionProvider.startListening(newSessionId, config, privacy).collect { evt ->
                // Reject stale callbacks from prior/cancelled sessions
                if (evt.sessionId != activeSessionId) return@collect

                when (evt) {
                    is SpeechRecognitionEvent.Ready -> {
                        _state.value = _state.value.copy(
                            status = VoiceSessionStatus.LISTENING,
                            recognitionIsOnDevice = evt.isOnDevice,
                        )
                        recordEvent(evt.sessionId, "Listening", if (evt.isOnDevice) "On-device recognizer" else "System recognizer")
                    }
                    is SpeechRecognitionEvent.RmsChanged -> {
                        _state.value = _state.value.copy(rmsLevelDb = evt.rmsDb)
                    }
                    is SpeechRecognitionEvent.PartialResult -> {
                        _state.value = _state.value.copy(
                            status = VoiceSessionStatus.TRANSCRIBING,
                            partialTranscript = evt.text,
                        )
                        recordEvent(evt.sessionId, "Partial transcript", "Received ${evt.text.length} chars")
                    }
                    is SpeechRecognitionEvent.FinalResult -> {
                        _state.value = _state.value.copy(
                            status = VoiceSessionStatus.IDLE,
                            partialTranscript = evt.text,
                            finalTranscript = evt.text,
                        )
                        recordEvent(evt.sessionId, "Final transcript", "Completed (${evt.text.length} chars)")
                    }
                    is SpeechRecognitionEvent.Error -> {
                        updateError(evt.sessionId, evt.message)
                    }
                }
            }
        }
    }

    override fun stopListening() {
        val currentId = activeSessionId
        if (currentId.isNotEmpty()) {
            recognitionProvider.stopListening(currentId)
        }
    }

    override fun speakResponse(text: String, config: VoiceSettingsConfig) {
        if (!config.voiceEnabled) return
        val spoken = SpokenResponseFormatter.formatForSpeech(text)
        if (spoken.isBlank()) return

        val sessionId = activeSessionId.ifBlank { "voice-${UUID.randomUUID()}".also { activeSessionId = it } }
        scope.launch {
            synthesisProvider.speak(
                sessionId = sessionId,
                text = spoken,
                config = config,
                onStarted = {
                    if (sessionId != activeSessionId) return@speak
                    _state.value = _state.value.copy(
                        sessionId = sessionId,
                        status = VoiceSessionStatus.SPEAKING,
                        lastSpokenSummary = spoken,
                    )
                    recordEvent(sessionId, "Speech playback started", "${spoken.length} chars")
                },
                onDone = {
                    if (sessionId != activeSessionId) return@speak
                    _state.value = _state.value.copy(status = VoiceSessionStatus.IDLE)
                    recordEvent(sessionId, "Speech playback stopped", "Completed")
                },
                onError = { err ->
                    if (sessionId != activeSessionId) return@speak
                    updateError(sessionId, err)
                },
            )
        }
    }

    override fun interruptAndCancel() {
        val prevId = activeSessionId
        activeSessionId = ""
        listeningJob?.cancel()
        listeningJob = null
        if (prevId.isNotEmpty()) {
            recognitionProvider.cancel(prevId)
            recordEvent(prevId, "Session cancelled", "Interrupted and released audio resources")
        }
        synthesisProvider.stop()
        _state.value = VoiceSessionState(status = VoiceSessionStatus.CANCELLED)
    }

    override fun toggleMute() {
        val nextMute = !_state.value.isMuted
        _state.value = _state.value.copy(isMuted = nextMute)
        if (nextMute) {
            stopListening()
        }
    }

    override fun release() {
        interruptAndCancel()
        recognitionProvider.release()
        synthesisProvider.release()
    }

    private fun updateError(sessionId: String, message: String) {
        _state.value = _state.value.copy(
            status = VoiceSessionStatus.ERROR,
            errorMessage = message,
        )
        recordEvent(sessionId.ifBlank { "none" }, "Voice error", message)
    }

    private fun recordEvent(sessionId: String, kind: String, detail: String) {
        val evt = VoiceActivityEvent(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            kind = kind,
            detail = detail,
            timestampEpochMs = System.currentTimeMillis(),
        )
        _events.value = (listOf(evt) + _events.value).take(50)
    }
}
