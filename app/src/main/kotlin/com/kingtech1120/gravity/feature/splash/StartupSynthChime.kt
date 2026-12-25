package com.kingtech1120.gravity.feature.splash

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates a short, original 220ms electronic harmonic chime using PCM synthesis.
 * No external or copyrighted audio assets are used.
 */
object StartupSynthChime {
    fun playAsync() {
        Thread {
            runCatching {
                val sampleRate = 22050
                val durationSec = 0.22
                val numSamples = (sampleRate * durationSec).toInt()
                val pcm = ShortArray(numSamples)

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val env = exp(-t * 14.0) * (1.0 - exp(-t * 180.0))
                    val fundamental = sin(2.0 * PI * 523.25 * t) // C5
                    val fifth = 0.45 * sin(2.0 * PI * 783.99 * t) // G5
                    val octave = 0.25 * sin(2.0 * PI * 1046.50 * t) // C6
                    val sample = ((fundamental + fifth + octave) * env * 0.28 * Short.MAX_VALUE).toInt()
                    pcm[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(260)
                track.stop()
                track.release()
            }
        }.start()
    }
}
