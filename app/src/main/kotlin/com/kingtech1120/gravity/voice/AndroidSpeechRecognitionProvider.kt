package com.kingtech1120.gravity.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.kingtech1120.gravity.core.agent.AudioPermissionManager
import com.kingtech1120.gravity.core.agent.SpeechRecognitionEvent
import com.kingtech1120.gravity.core.agent.SpeechRecognitionProvider
import com.kingtech1120.gravity.core.model.SpeechProcessingMode
import com.kingtech1120.gravity.core.model.VoicePrivacyPolicy
import com.kingtech1120.gravity.core.model.VoiceSettingsConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidAudioPermissionManager @Inject constructor(
    @ApplicationContext private val context: Context,
) : AudioPermissionManager {
    override fun hasRecordAudioPermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
}

@Singleton
class AndroidSpeechRecognitionProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : SpeechRecognitionProvider {

    override val providerName: String = "Android SpeechRecognizer"
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    override fun isRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context) || isOnDeviceAvailable()

    override fun isOnDeviceAvailable(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        } else {
            false
        }

    override fun startListening(
        sessionId: String,
        config: VoiceSettingsConfig,
        privacy: VoicePrivacyPolicy,
    ): Flow<SpeechRecognitionEvent> = callbackFlow {
        val useOnDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isOnDeviceAvailable()
        if (!useOnDevice && config.processingMode == SpeechProcessingMode.ON_DEVICE_ONLY) {
            trySend(SpeechRecognitionEvent.Error(sessionId, "On-device speech recognition is unavailable on this device."))
            close()
            return@callbackFlow
        }
        if (!useOnDevice && !privacy.canUseCloudRecognition()) {
            trySend(
                SpeechRecognitionEvent.Error(
                    sessionId,
                    "Cloud voice recognition is not approved for this project. Enable Cloud Voice Approval in Voice Settings or use an on-device recognizer.",
                ),
            )
            close()
            return@callbackFlow
        }

        mainHandler.post {
            runCatching {
                recognizer?.destroy()
                val instance = if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                } else {
                    SpeechRecognizer.createSpeechRecognizer(context)
                }
                recognizer = instance

                instance.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        trySend(SpeechRecognitionEvent.Ready(sessionId, useOnDevice))
                    }

                    override fun onBeginningOfSpeech() = Unit

                    override fun onRmsChanged(rmsdB: Float) {
                        trySend(SpeechRecognitionEvent.RmsChanged(sessionId, rmsdB))
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() = Unit

                    override fun onError(error: Int) {
                        trySend(SpeechRecognitionEvent.Error(sessionId, mapError(error)))
                        close()
                    }

                    override fun onResults(results: Bundle?) {
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        trySend(SpeechRecognitionEvent.FinalResult(sessionId, text))
                        close()
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (text.isNotBlank()) {
                            trySend(SpeechRecognitionEvent.PartialResult(sessionId, text))
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, config.recognitionLanguageTag)
                }
                instance.startListening(intent)
            }.onFailure { err ->
                trySend(SpeechRecognitionEvent.Error(sessionId, err.message ?: "Failed to start SpeechRecognizer"))
                close()
            }
        }

        awaitClose {
            mainHandler.post {
                runCatching { recognizer?.cancel() }
            }
        }
    }

    override fun stopListening(sessionId: String) {
        mainHandler.post { runCatching { recognizer?.stopListening() } }
    }

    override fun cancel(sessionId: String) {
        mainHandler.post { runCatching { recognizer?.cancel() } }
    }

    override fun release() {
        mainHandler.post {
            runCatching { recognizer?.destroy() }
            recognizer = null
        }
    }

    private fun mapError(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
        SpeechRecognizer.ERROR_CLIENT -> "Speech client error"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during speech recognition"
        SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer busy"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected (timeout)"
        else -> "Speech recognition error ($code)"
    }
}
