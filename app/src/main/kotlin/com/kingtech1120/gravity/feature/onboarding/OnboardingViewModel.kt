package com.kingtech1120.gravity.feature.onboarding

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.R
import com.kingtech1120.gravity.core.agent.ProviderModelCatalogService
import com.kingtech1120.gravity.core.agent.VoiceEngine
import com.kingtech1120.gravity.core.database.ProviderRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferences
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.AppThemeMode
import com.kingtech1120.gravity.core.model.ModelConfig
import com.kingtech1120.gravity.core.model.ProviderConfig
import com.kingtech1120.gravity.core.model.ProviderHealth
import com.kingtech1120.gravity.core.model.ProviderKind
import com.kingtech1120.gravity.core.model.VoiceSettingsConfig
import com.kingtech1120.gravity.core.model.WorkspaceConfig
import com.kingtech1120.gravity.core.security.AndroidKeystoreCredentialRepository
import com.kingtech1120.gravity.core.security.CredentialRepository
import com.kingtech1120.gravity.core.storage.WorkspaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val prefs: GravityPreferences = GravityPreferences(),
    val workspace: WorkspaceConfig = WorkspaceConfig(),
    val catalogModels: List<String> = emptyList(),
    val isLoadingCatalog: Boolean = false,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataSource: GravityPreferencesDataSource,
    private val workspaceRepository: WorkspaceRepository,
    private val credentialRepository: CredentialRepository,
    private val providerRepository: ProviderRepository,
    private val modelCatalogService: ProviderModelCatalogService,
    private val voiceEngine: VoiceEngine,
) : ViewModel() {

    private val _catalogModels = kotlinx.coroutines.flow.MutableStateFlow<List<String>>(emptyList())
    private val _isLoadingCatalog = kotlinx.coroutines.flow.MutableStateFlow(false)

    val uiState: StateFlow<OnboardingUiState> = combine(
        preferencesDataSource.preferences,
        workspaceRepository.workspaceConfig,
        _catalogModels,
        _isLoadingCatalog,
    ) { prefs, workspace, catalog, loading ->
        OnboardingUiState(
            prefs = prefs,
            workspace = workspace,
            catalogModels = catalog,
            isLoadingCatalog = loading,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OnboardingUiState(),
    )

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferencesDataSource.setThemeMode(mode) }
    }

    fun setLanguageCode(code: String) {
        viewModelScope.launch { preferencesDataSource.setLanguageCode(code) }
    }

    fun connectWorkspace(uri: Uri) {
        viewModelScope.launch { workspaceRepository.connectWorkspaceUri(uri) }
    }

    fun loadModelsForProvider(kind: ProviderKind, rawKey: String?) {
        viewModelScope.launch {
            _isLoadingCatalog.value = true
            _catalogModels.value = modelCatalogService.fetchAvailableModels(
                kind = kind,
                endpointUrl = kind.defaultBaseUrl,
                rawApiKey = rawKey,
            )
            _isLoadingCatalog.value = false
        }
    }

    fun saveOptionalProviderKey(
        providerName: String,
        rawKey: String,
        defaultModelId: String = "",
    ) {
        if (rawKey.isBlank()) return
        viewModelScope.launch {
            val kind = ProviderKind.entries.firstOrNull {
                it.displayName.equals(providerName, ignoreCase = true)
            } ?: ProviderKind.OPENROUTER
            val id = kind.name.lowercase()
            credentialRepository.saveApiKey(id, rawKey)
            providerRepository.saveProvider(
                ProviderConfig(
                    id = id,
                    name = kind.displayName,
                    providerKind = kind,
                    endpointUrl = kind.defaultBaseUrl,
                    keyLabel = "Primary Key",
                    maskedKey = AndroidKeystoreCredentialRepository.maskKey(rawKey.trim()),
                    health = ProviderHealth.READY,
                ),
            )
            val chosenModel = defaultModelId.trim().ifBlank { kind.suggestedModels().firstOrNull().orEmpty() }
            if (chosenModel.isNotBlank()) {
                providerRepository.saveModel(
                    ModelConfig(
                        id = "${id}::$chosenModel",
                        providerId = id,
                        displayName = chosenModel,
                        contextWindowLabel = "128k",
                        supportsTools = true,
                        supportsVision = chosenModel.contains("vision", ignoreCase = true) ||
                            chosenModel.contains("gemini", ignoreCase = true) ||
                            chosenModel.contains("4o", ignoreCase = true) ||
                            chosenModel.contains("claude", ignoreCase = true),
                        priorityOrder = 0,
                        health = ProviderHealth.READY,
                    ),
                )
            }
        }
    }

    fun setVoiceName(name: String) {
        viewModelScope.launch { preferencesDataSource.setVoiceName(name) }
        if (name.contains("ultron", ignoreCase = true)) {
            runCatching {
                MediaPlayer.create(context, R.raw.gravity_neural_fx_sample)?.apply {
                    setOnCompletionListener { release() }
                    start()
                }
            }
            return
        }
        val pitch = when {
            name.equals("atlas", ignoreCase = true) -> 0.92f
            name.equals("nova", ignoreCase = true) -> 1.12f
            else -> 1.02f
        }
        voiceEngine.speakResponse(
            "Hello, I am $name, ready to build with Gravity.",
            VoiceSettingsConfig(selectedVoiceName = name, pitch = pitch),
        )
    }

    fun completeOnboarding(onDone: () -> Unit) {
        viewModelScope.launch {
            preferencesDataSource.setOnboardingCompleted(true)
            onDone()
        }
    }
}
