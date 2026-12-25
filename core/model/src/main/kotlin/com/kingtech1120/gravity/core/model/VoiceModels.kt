package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class VoiceSessionStatus(val displayName: String) {
    IDLE("Idle"),
    LISTENING("Listening"),
    TRANSCRIBING("Transcribing"),
    PROCESSING("Processing"),
    SPEAKING("Speaking"),
    PAUSED("Paused"),
    ERROR("Error"),
    CANCELLED("Cancelled"),
}

@Serializable
enum class SpeechProcessingMode(val displayName: String) {
    SYSTEM_DEFAULT("Android SpeechRecognizer (On-device if available, else Cloud)"),
    ON_DEVICE_ONLY("On-device only (API 31+)"),
}

@Serializable
data class VoiceSettingsConfig(
    val voiceEnabled: Boolean = true,
    val autoPlaybackEnabled: Boolean = false,
    val autoSubmitFinalTranscript: Boolean = false,
    val pushToTalkEnabled: Boolean = true,
    val cloudVoiceApproved: Boolean = false,
    val retainTranscripts: Boolean = true,
    val recognitionLanguageTag: String = "en-US",
    val selectedVoiceName: String = "System Default",
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val processingMode: SpeechProcessingMode = SpeechProcessingMode.SYSTEM_DEFAULT,
)

@Serializable
data class VoicePrivacyPolicy(
    val voiceEnabled: Boolean = true,
    val cloudVoiceApproved: Boolean = false,
    val persistRawAudio: Boolean = false,
    val privacyMode: ProjectPrivacyMode = ProjectPrivacyMode.STANDARD,
) {
    fun canUseCloudRecognition(): Boolean {
        if (!voiceEnabled) return false
        if (privacyMode == ProjectPrivacyMode.PRIVATE && !cloudVoiceApproved) return false
        return cloudVoiceApproved
    }
}

@Serializable
data class VoiceSessionState(
    val sessionId: String = "",
    val status: VoiceSessionStatus = VoiceSessionStatus.IDLE,
    val isMuted: Boolean = false,
    val partialTranscript: String = "",
    val finalTranscript: String = "",
    val lastSpokenSummary: String = "",
    val recognitionIsOnDevice: Boolean = false,
    val rmsLevelDb: Float = 0f,
    val errorMessage: String? = null,
)

@Serializable
data class VoiceActivityEvent(
    val id: String,
    val sessionId: String,
    val kind: String,
    val detail: String,
    val timestampEpochMs: Long,
)
