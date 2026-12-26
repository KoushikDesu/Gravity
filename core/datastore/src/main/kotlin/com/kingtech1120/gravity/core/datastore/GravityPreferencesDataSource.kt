package com.kingtech1120.gravity.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kingtech1120.gravity.core.model.AgentConfiguration
import com.kingtech1120.gravity.core.model.AgentVerbosity
import com.kingtech1120.gravity.core.model.AppThemeMode
import com.kingtech1120.gravity.core.model.AutonomyMode
import com.kingtech1120.gravity.core.model.ModelRoutingConfig
import com.kingtech1120.gravity.core.model.ReasoningEffort
import com.kingtech1120.gravity.core.model.SpeechProcessingMode
import com.kingtech1120.gravity.core.model.VoiceSettingsConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.gravityDataStore: DataStore<Preferences> by preferencesDataStore(name = "gravity_preferences")

data class GravityPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val selectedLanguageCode: String = "en",
    val startupSoundEnabled: Boolean = true,
    val reducedMotionOverride: Boolean = false,
    val globalAutonomyCap: AutonomyMode = AutonomyMode.STANDARD,
    val workspaceTreeUri: String? = null,
    val workspaceDisplayName: String = "AI_Workspace",
    val autoMemoryCreation: Boolean = true,
    val autoModelRouting: Boolean = true,
    val privateProviderLock: Boolean = true,
    val localOnlyPreferred: Boolean = false,
    val voiceName: String = "Ultron FX",
    val notificationsEnabled: Boolean = true,
    val developerVerboseLogs: Boolean = false,
    // Hermes Gateway & Agent Configuration (v0.2.0-alpha)
    val hermesServerUrl: String = "",
    val hermesProfileName: String = "Primary Hermes Gateway",
    val hermesTrustedForPrivate: Boolean = false,
    val agentSystemInstructions: String = "",
    val agentMaxIterations: Int = 12,
    val agentTimeoutSeconds: Int = 120,
    val agentStreamingEnabled: Boolean = true,
    val agentVerbosity: AgentVerbosity = AgentVerbosity.BALANCED,
    val agentReasoningEffort: ReasoningEffort = ReasoningEffort.MEDIUM,
    // Model Intelligence (v0.3.0-alpha)
    val defaultModelId: String = "",
    val fastModelId: String = "",
    val codingModelId: String = "",
    val reasoningModelId: String = "",
    val visionModelId: String = "",
    val manualOverrideModelId: String = "",
    // Voice Engine (v0.7.0-alpha)
    val voiceEnabled: Boolean = true,
    val voiceAutoPlayback: Boolean = false,
    val voiceAutoSubmit: Boolean = false,
    val voicePushToTalk: Boolean = true,
    val voiceCloudApproved: Boolean = false,
    val voiceRetainTranscripts: Boolean = true,
    val voiceLanguageTag: String = "en-US",
    val voiceSpeechRate: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val voiceProcessingMode: SpeechProcessingMode = SpeechProcessingMode.SYSTEM_DEFAULT,
    // GitHub Auto-Update (v1.0.0)
    val wednesdayAutoUpdateEnabled: Boolean = true,
    val lastUpdateCheckEpochMs: Long = 0L,
    val dismissedUpdateTag: String = "",
) {
    fun toVoiceSettingsConfig(): VoiceSettingsConfig = VoiceSettingsConfig(
        voiceEnabled = voiceEnabled,
        autoPlaybackEnabled = voiceAutoPlayback,
        autoSubmitFinalTranscript = voiceAutoSubmit,
        pushToTalkEnabled = voicePushToTalk,
        cloudVoiceApproved = voiceCloudApproved,
        retainTranscripts = voiceRetainTranscripts,
        recognitionLanguageTag = voiceLanguageTag,
        selectedVoiceName = voiceName,
        speechRate = voiceSpeechRate,
        pitch = voicePitch,
        processingMode = voiceProcessingMode,
    )
    fun toModelRoutingConfig(): ModelRoutingConfig = ModelRoutingConfig(
        automaticRoutingEnabled = autoModelRouting,
        privateProjectProviderLock = privateProviderLock,
        localOnlyPreferred = localOnlyPreferred,
        manualOverrideModelId = manualOverrideModelId.ifBlank { null },
        defaultModelId = defaultModelId.ifBlank { null },
        fastModelId = fastModelId.ifBlank { null },
        codingModelId = codingModelId.ifBlank { null },
        reasoningModelId = reasoningModelId.ifBlank { null },
        visionModelId = visionModelId.ifBlank { null },
    )
    fun toAgentConfiguration(): AgentConfiguration = AgentConfiguration(
        systemInstructions = agentSystemInstructions,
        maxIterations = agentMaxIterations,
        taskTimeoutSeconds = agentTimeoutSeconds,
        verbosity = agentVerbosity,
        reasoningEffort = agentReasoningEffort,
        streamingEnabled = agentStreamingEnabled,
        debugLogging = developerVerboseLogs,
    )
}

@Singleton
class GravityPreferencesDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val STARTUP_SOUND_ENABLED = booleanPreferencesKey("startup_sound_enabled")
        val REDUCED_MOTION_OVERRIDE = booleanPreferencesKey("reduced_motion_override")
        val GLOBAL_AUTONOMY_CAP = stringPreferencesKey("global_autonomy_cap")
        val WORKSPACE_TREE_URI = stringPreferencesKey("workspace_tree_uri")
        val WORKSPACE_DISPLAY_NAME = stringPreferencesKey("workspace_display_name")
        val AUTO_MEMORY_CREATION = booleanPreferencesKey("auto_memory_creation")
        val AUTO_MODEL_ROUTING = booleanPreferencesKey("auto_model_routing")
        val PRIVATE_PROVIDER_LOCK = booleanPreferencesKey("private_provider_lock")
        val LOCAL_ONLY_PREFERRED = booleanPreferencesKey("local_only_preferred")
        val VOICE_NAME = stringPreferencesKey("voice_name")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEVELOPER_VERBOSE_LOGS = booleanPreferencesKey("developer_verbose_logs")

        val HERMES_SERVER_URL = stringPreferencesKey("hermes_server_url")
        val HERMES_PROFILE_NAME = stringPreferencesKey("hermes_profile_name")
        val HERMES_TRUSTED_PRIVATE = booleanPreferencesKey("hermes_trusted_private")
        val AGENT_SYSTEM_INSTRUCTIONS = stringPreferencesKey("agent_system_instructions")
        val AGENT_MAX_ITERATIONS = intPreferencesKey("agent_max_iterations")
        val AGENT_TIMEOUT_SECONDS = intPreferencesKey("agent_timeout_seconds")
        val AGENT_STREAMING_ENABLED = booleanPreferencesKey("agent_streaming_enabled")
        val AGENT_VERBOSITY = stringPreferencesKey("agent_verbosity")
        val AGENT_REASONING_EFFORT = stringPreferencesKey("agent_reasoning_effort")
        val DEFAULT_MODEL_ID = stringPreferencesKey("default_model_id")
        val FAST_MODEL_ID = stringPreferencesKey("fast_model_id")
        val CODING_MODEL_ID = stringPreferencesKey("coding_model_id")
        val REASONING_MODEL_ID = stringPreferencesKey("reasoning_model_id")
        val VISION_MODEL_ID = stringPreferencesKey("vision_model_id")
        val MANUAL_OVERRIDE_MODEL_ID = stringPreferencesKey("manual_override_model_id")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val VOICE_AUTO_PLAYBACK = booleanPreferencesKey("voice_auto_playback")
        val VOICE_AUTO_SUBMIT = booleanPreferencesKey("voice_auto_submit")
        val VOICE_PUSH_TO_TALK = booleanPreferencesKey("voice_push_to_talk")
        val VOICE_CLOUD_APPROVED = booleanPreferencesKey("voice_cloud_approved")
        val VOICE_RETAIN_TRANSCRIPTS = booleanPreferencesKey("voice_retain_transcripts")
        val VOICE_LANGUAGE_TAG = stringPreferencesKey("voice_language_tag")
        val VOICE_SPEECH_RATE = floatPreferencesKey("voice_speech_rate")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val VOICE_PROCESSING_MODE = stringPreferencesKey("voice_processing_mode")
        val WEDNESDAY_AUTO_UPDATE_ENABLED = booleanPreferencesKey("wednesday_auto_update_enabled")
        val LAST_UPDATE_CHECK_EPOCH_MS = longPreferencesKey("last_update_check_epoch_ms")
        val DISMISSED_UPDATE_TAG = stringPreferencesKey("dismissed_update_tag")
    }

    val preferences: Flow<GravityPreferences> = context.gravityDataStore.data.map { prefs ->
        GravityPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() } ?: AppThemeMode.DARK,
            selectedLanguageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            startupSoundEnabled = prefs[Keys.STARTUP_SOUND_ENABLED] ?: true,
            reducedMotionOverride = prefs[Keys.REDUCED_MOTION_OVERRIDE] ?: false,
            globalAutonomyCap = prefs[Keys.GLOBAL_AUTONOMY_CAP]?.let { runCatching { AutonomyMode.valueOf(it) }.getOrNull() } ?: AutonomyMode.STANDARD,
            workspaceTreeUri = prefs[Keys.WORKSPACE_TREE_URI],
            workspaceDisplayName = prefs[Keys.WORKSPACE_DISPLAY_NAME] ?: "AI_Workspace",
            autoMemoryCreation = prefs[Keys.AUTO_MEMORY_CREATION] ?: true,
            autoModelRouting = prefs[Keys.AUTO_MODEL_ROUTING] ?: true,
            privateProviderLock = prefs[Keys.PRIVATE_PROVIDER_LOCK] ?: true,
            localOnlyPreferred = prefs[Keys.LOCAL_ONLY_PREFERRED] ?: false,
            voiceName = prefs[Keys.VOICE_NAME] ?: "Ultron FX",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            developerVerboseLogs = prefs[Keys.DEVELOPER_VERBOSE_LOGS] ?: false,
            hermesServerUrl = prefs[Keys.HERMES_SERVER_URL] ?: "",
            hermesProfileName = prefs[Keys.HERMES_PROFILE_NAME] ?: "Primary Hermes Gateway",
            hermesTrustedForPrivate = prefs[Keys.HERMES_TRUSTED_PRIVATE] ?: false,
            agentSystemInstructions = prefs[Keys.AGENT_SYSTEM_INSTRUCTIONS] ?: "",
            agentMaxIterations = prefs[Keys.AGENT_MAX_ITERATIONS] ?: 12,
            agentTimeoutSeconds = prefs[Keys.AGENT_TIMEOUT_SECONDS] ?: 120,
            agentStreamingEnabled = prefs[Keys.AGENT_STREAMING_ENABLED] ?: true,
            agentVerbosity = prefs[Keys.AGENT_VERBOSITY]?.let { runCatching { AgentVerbosity.valueOf(it) }.getOrNull() } ?: AgentVerbosity.BALANCED,
            agentReasoningEffort = prefs[Keys.AGENT_REASONING_EFFORT]?.let { runCatching { ReasoningEffort.valueOf(it) }.getOrNull() } ?: ReasoningEffort.MEDIUM,
            defaultModelId = prefs[Keys.DEFAULT_MODEL_ID] ?: "",
            fastModelId = prefs[Keys.FAST_MODEL_ID] ?: "",
            codingModelId = prefs[Keys.CODING_MODEL_ID] ?: "",
            reasoningModelId = prefs[Keys.REASONING_MODEL_ID] ?: "",
            visionModelId = prefs[Keys.VISION_MODEL_ID] ?: "",
            manualOverrideModelId = prefs[Keys.MANUAL_OVERRIDE_MODEL_ID] ?: "",
            voiceEnabled = prefs[Keys.VOICE_ENABLED] ?: true,
            voiceAutoPlayback = prefs[Keys.VOICE_AUTO_PLAYBACK] ?: false,
            voiceAutoSubmit = prefs[Keys.VOICE_AUTO_SUBMIT] ?: false,
            voicePushToTalk = prefs[Keys.VOICE_PUSH_TO_TALK] ?: true,
            voiceCloudApproved = prefs[Keys.VOICE_CLOUD_APPROVED] ?: false,
            voiceRetainTranscripts = prefs[Keys.VOICE_RETAIN_TRANSCRIPTS] ?: true,
            voiceLanguageTag = prefs[Keys.VOICE_LANGUAGE_TAG] ?: "en-US",
            voiceSpeechRate = prefs[Keys.VOICE_SPEECH_RATE] ?: 1.0f,
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.0f,
            voiceProcessingMode = prefs[Keys.VOICE_PROCESSING_MODE]?.let {
                runCatching { SpeechProcessingMode.valueOf(it) }.getOrNull()
            } ?: SpeechProcessingMode.SYSTEM_DEFAULT,
            wednesdayAutoUpdateEnabled = prefs[Keys.WEDNESDAY_AUTO_UPDATE_ENABLED] ?: true,
            lastUpdateCheckEpochMs = prefs[Keys.LAST_UPDATE_CHECK_EPOCH_MS] ?: 0L,
            dismissedUpdateTag = prefs[Keys.DISMISSED_UPDATE_TAG] ?: "",
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) { context.gravityDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed } }
    suspend fun setThemeMode(mode: AppThemeMode) { context.gravityDataStore.edit { it[Keys.THEME_MODE] = mode.name } }
    suspend fun setLanguageCode(code: String) { context.gravityDataStore.edit { it[Keys.LANGUAGE_CODE] = code } }
    suspend fun setStartupSoundEnabled(enabled: Boolean) { context.gravityDataStore.edit { it[Keys.STARTUP_SOUND_ENABLED] = enabled } }
    suspend fun setReducedMotionOverride(enabled: Boolean) { context.gravityDataStore.edit { it[Keys.REDUCED_MOTION_OVERRIDE] = enabled } }
    suspend fun setGlobalAutonomyCap(mode: AutonomyMode) { context.gravityDataStore.edit { it[Keys.GLOBAL_AUTONOMY_CAP] = mode.name } }

    suspend fun setWorkspaceTreeUri(uri: String?, displayName: String) {
        context.gravityDataStore.edit {
            if (uri == null) it.remove(Keys.WORKSPACE_TREE_URI) else it[Keys.WORKSPACE_TREE_URI] = uri
            it[Keys.WORKSPACE_DISPLAY_NAME] = displayName
        }
    }

    suspend fun setAutoMemoryCreation(enabled: Boolean) { context.gravityDataStore.edit { it[Keys.AUTO_MEMORY_CREATION] = enabled } }
    suspend fun setAutoModelRouting(enabled: Boolean) { context.gravityDataStore.edit { it[Keys.AUTO_MODEL_ROUTING] = enabled } }
    suspend fun setPrivateProviderLock(enabled: Boolean) { context.gravityDataStore.edit { it[Keys.PRIVATE_PROVIDER_LOCK] = enabled } }
    suspend fun setLocalOnlyPreferred(enabled: Boolean) { context.gravityDataStore.edit { it[Keys.LOCAL_ONLY_PREFERRED] = enabled } }
    suspend fun setVoiceName(name: String) { context.gravityDataStore.edit { it[Keys.VOICE_NAME] = name } }
    suspend fun setNotificationsEnabled(enabled: Boolean) { context.gravityDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled } }
    suspend fun setDeveloperVerboseLogs(enabled: Boolean) { context.gravityDataStore.edit { it[Keys.DEVELOPER_VERBOSE_LOGS] = enabled } }
    suspend fun setWednesdayAutoUpdateEnabled(enabled: Boolean) { context.gravityDataStore.edit { it[Keys.WEDNESDAY_AUTO_UPDATE_ENABLED] = enabled } }
    suspend fun setLastUpdateCheckEpochMs(epochMs: Long) { context.gravityDataStore.edit { it[Keys.LAST_UPDATE_CHECK_EPOCH_MS] = epochMs } }
    suspend fun setDismissedUpdateTag(tag: String) { context.gravityDataStore.edit { it[Keys.DISMISSED_UPDATE_TAG] = tag } }

    suspend fun setHermesConnection(url: String, profileName: String, trustedForPrivate: Boolean) {
        context.gravityDataStore.edit {
            it[Keys.HERMES_SERVER_URL] = url.trim().trimEnd('/')
            it[Keys.HERMES_PROFILE_NAME] = profileName.trim().ifEmpty { "Primary Hermes Gateway" }
            it[Keys.HERMES_TRUSTED_PRIVATE] = trustedForPrivate
        }
    }

    suspend fun setAgentConfiguration(config: AgentConfiguration) {
        context.gravityDataStore.edit {
            it[Keys.AGENT_SYSTEM_INSTRUCTIONS] = config.systemInstructions
            it[Keys.AGENT_MAX_ITERATIONS] = config.maxIterations
            it[Keys.AGENT_TIMEOUT_SECONDS] = config.taskTimeoutSeconds
            it[Keys.AGENT_STREAMING_ENABLED] = config.streamingEnabled
            it[Keys.AGENT_VERBOSITY] = config.verbosity.name
            it[Keys.AGENT_REASONING_EFFORT] = config.reasoningEffort.name
        }
    }

    suspend fun setModelSelectionPolicy(policy: ModelRoutingConfig) {
        context.gravityDataStore.edit {
            it[Keys.AUTO_MODEL_ROUTING] = policy.automaticRoutingEnabled
            it[Keys.PRIVATE_PROVIDER_LOCK] = policy.privateProjectProviderLock
            it[Keys.LOCAL_ONLY_PREFERRED] = policy.localOnlyPreferred
            it[Keys.DEFAULT_MODEL_ID] = policy.defaultModelId.orEmpty()
            it[Keys.FAST_MODEL_ID] = policy.fastModelId.orEmpty()
            it[Keys.CODING_MODEL_ID] = policy.codingModelId.orEmpty()
            it[Keys.REASONING_MODEL_ID] = policy.reasoningModelId.orEmpty()
            it[Keys.VISION_MODEL_ID] = policy.visionModelId.orEmpty()
            it[Keys.MANUAL_OVERRIDE_MODEL_ID] = policy.manualOverrideModelId.orEmpty()
        }
    }

    suspend fun resetModelRouting() {
        setModelSelectionPolicy(ModelRoutingConfig())
    }

    suspend fun setVoiceSettings(config: VoiceSettingsConfig) {
        context.gravityDataStore.edit {
            it[Keys.VOICE_ENABLED] = config.voiceEnabled
            it[Keys.VOICE_AUTO_PLAYBACK] = config.autoPlaybackEnabled
            it[Keys.VOICE_AUTO_SUBMIT] = config.autoSubmitFinalTranscript
            it[Keys.VOICE_PUSH_TO_TALK] = config.pushToTalkEnabled
            it[Keys.VOICE_CLOUD_APPROVED] = config.cloudVoiceApproved
            it[Keys.VOICE_RETAIN_TRANSCRIPTS] = config.retainTranscripts
            it[Keys.VOICE_LANGUAGE_TAG] = config.recognitionLanguageTag
            it[Keys.VOICE_NAME] = config.selectedVoiceName
            it[Keys.VOICE_SPEECH_RATE] = config.speechRate
            it[Keys.VOICE_PITCH] = config.pitch
            it[Keys.VOICE_PROCESSING_MODE] = config.processingMode.name
        }
    }

    suspend fun resetVoiceSettings() {
        setVoiceSettings(VoiceSettingsConfig())
    }
}
