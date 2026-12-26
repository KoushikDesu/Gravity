package com.kingtech1120.gravity.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.kingtech1120.gravity.core.agent.SpeechSynthesisProvider
import com.kingtech1120.gravity.core.model.VoiceSettingsConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidTextToSpeechProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : SpeechSynthesisProvider {

    override val providerName: String = "Android TextToSpeech"

    private var tts: TextToSpeech? = null
    private var initDeferred: CompletableDeferred<Boolean>? = null

    private suspend fun ensureInitialized(): Boolean = withContext(Dispatchers.Main) {
        initDeferred?.let { return@withContext it.await() }
        val deferred = CompletableDeferred<Boolean>()
        initDeferred = deferred
        tts = TextToSpeech(context) { status ->
            deferred.complete(status == TextToSpeech.SUCCESS)
        }
        deferred.await()
    }

    override suspend fun listAvailableVoices(): List<String> {
        if (!ensureInitialized()) return emptyList()
        return runCatching {
            tts?.voices?.map { it.name }?.sorted()?.take(25).orEmpty()
        }.getOrDefault(emptyList())
    }

    override suspend fun speak(
        sessionId: String,
        text: String,
        config: VoiceSettingsConfig,
        onStarted: () -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!ensureInitialized()) {
            onError("Android TextToSpeech engine failed to initialize.")
            return
        }
        val engine = tts ?: return
        val isUltronFx = config.selectedVoiceName.contains("Ultron", ignoreCase = true)
        engine.setSpeechRate((if (isUltronFx) 0.94f else config.speechRate).coerceIn(0.5f, 2.0f))
        engine.setPitch((if (isUltronFx) 0.72f else config.pitch).coerceIn(0.5f, 2.0f))
        val locale = Locale.forLanguageTag(config.recognitionLanguageTag)
        engine.language = locale

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == sessionId) onStarted()
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == sessionId) onDone()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == sessionId) onError("TextToSpeech playback error.")
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                if (utteranceId == sessionId) onError("TextToSpeech error ($errorCode).")
            }
        })

        val res = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, sessionId)
        if (res != TextToSpeech.SUCCESS) {
            onError("Failed to queue TextToSpeech utterance.")
        }
    }

    override fun stop() {
        runCatching { tts?.stop() }
    }

    override fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        initDeferred = null
    }
}
