package com.kingtech1120.gravity.voice

import com.kingtech1120.gravity.core.agent.AudioPermissionManager
import com.kingtech1120.gravity.core.agent.SpeechRecognitionProvider
import com.kingtech1120.gravity.core.agent.SpeechSynthesisProvider
import com.kingtech1120.gravity.core.agent.VoiceEngine
import com.kingtech1120.gravity.core.agent.VoiceSessionManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class VoiceBindModule {
    @Binds @Singleton abstract fun bindRecognitionProvider(impl: AndroidSpeechRecognitionProvider): SpeechRecognitionProvider
    @Binds @Singleton abstract fun bindSynthesisProvider(impl: AndroidTextToSpeechProvider): SpeechSynthesisProvider
    @Binds @Singleton abstract fun bindAudioPermissionManager(impl: AndroidAudioPermissionManager): AudioPermissionManager
}

@Module
@InstallIn(SingletonComponent::class)
object VoiceProvideModule {
    @Provides
    @Singleton
    fun provideVoiceEngine(
        recognitionProvider: SpeechRecognitionProvider,
        synthesisProvider: SpeechSynthesisProvider,
        permissionManager: AudioPermissionManager,
    ): VoiceEngine = VoiceSessionManager(
        recognitionProvider = recognitionProvider,
        synthesisProvider = synthesisProvider,
        permissionManager = permissionManager,
    )
}
