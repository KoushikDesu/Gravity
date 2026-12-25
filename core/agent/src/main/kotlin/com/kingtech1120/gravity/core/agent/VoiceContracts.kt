package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.VoiceActivityEvent
import com.kingtech1120.gravity.core.model.VoicePrivacyPolicy
import com.kingtech1120.gravity.core.model.VoiceSessionState
import com.kingtech1120.gravity.core.model.VoiceSettingsConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

sealed interface SpeechRecognitionEvent {
    val sessionId: String
    data class Ready(override val sessionId: String, val isOnDevice: Boolean) : SpeechRecognitionEvent
    data class RmsChanged(override val sessionId: String, val rmsDb: Float) : SpeechRecognitionEvent
    data class PartialResult(override val sessionId: String, val text: String) : SpeechRecognitionEvent
    data class FinalResult(override val sessionId: String, val text: String) : SpeechRecognitionEvent
    data class Error(override val sessionId: String, val message: String) : SpeechRecognitionEvent
}

interface SpeechRecognitionProvider {
    val providerName: String
    fun isRecognitionAvailable(): Boolean
    fun isOnDeviceAvailable(): Boolean
    fun startListening(sessionId: String, config: VoiceSettingsConfig, privacy: VoicePrivacyPolicy): Flow<SpeechRecognitionEvent>
    fun stopListening(sessionId: String)
    fun cancel(sessionId: String)
    fun release()
}

interface SpeechSynthesisProvider {
    val providerName: String
    suspend fun listAvailableVoices(): List<String>
    suspend fun speak(
        sessionId: String,
        text: String,
        config: VoiceSettingsConfig,
        onStarted: () -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit,
    )
    fun stop()
    fun release()
}

interface AudioPermissionManager {
    fun hasRecordAudioPermission(): Boolean
}

interface VoiceActivityDetector {
    fun isSpeechActive(rmsDb: Float): Boolean
}

interface VoiceEngine {
    val state: StateFlow<VoiceSessionState>
    val events: StateFlow<List<VoiceActivityEvent>>
    fun startListening(config: VoiceSettingsConfig, privacy: VoicePrivacyPolicy)
    fun stopListening()
    fun speakResponse(text: String, config: VoiceSettingsConfig)
    fun interruptAndCancel()
    fun toggleMute()
    fun release()
}

/**
 * Extensible contract for future low-latency WebSocket/WebRTC realtime voice APIs
 * (OpenAI Realtime API, Gemini Live API).
 */
interface RealtimeVoiceTransport {
    val transportName: String
    val isOperational: Boolean
    suspend fun connect(endpointUrl: String, privacy: VoicePrivacyPolicy): Result<Unit>
    suspend fun sendAudioFrame(pcm16: ByteArray): Result<Unit>
    suspend fun interrupt()
    suspend fun disconnect()
}
