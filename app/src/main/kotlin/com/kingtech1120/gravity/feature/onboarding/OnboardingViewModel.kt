package com.kingtech1120.gravity.feature.onboarding

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.database.ProviderRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferences
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.AppThemeMode
import com.kingtech1120.gravity.core.model.ProviderConfig
import com.kingtech1120.gravity.core.model.ProviderHealth
import com.kingtech1120.gravity.core.model.WorkspaceConfig
import com.kingtech1120.gravity.core.security.AndroidKeystoreCredentialRepository
import com.kingtech1120.gravity.core.security.CredentialRepository
import com.kingtech1120.gravity.core.storage.WorkspaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val prefs: GravityPreferences = GravityPreferences(),
    val workspace: WorkspaceConfig = WorkspaceConfig(),
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferencesDataSource: GravityPreferencesDataSource,
    private val workspaceRepository: WorkspaceRepository,
    private val credentialRepository: CredentialRepository,
    private val providerRepository: ProviderRepository,
) : ViewModel() {

    val uiState: StateFlow<OnboardingUiState> = combine(
        preferencesDataSource.preferences,
        workspaceRepository.workspaceConfig,
    ) { prefs, workspace ->
        OnboardingUiState(prefs = prefs, workspace = workspace)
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

    fun saveOptionalProviderKey(providerName: String, rawKey: String) {
        if (rawKey.isBlank()) return
        viewModelScope.launch {
            val id = providerName.lowercase().replace(" ", "_")
            credentialRepository.saveApiKey(id, rawKey)
            providerRepository.saveProvider(
                ProviderConfig(
                    id = id,
                    name = providerName,
                    keyLabel = "Primary Key",
                    maskedKey = AndroidKeystoreCredentialRepository.maskKey(rawKey.trim()),
                    health = ProviderHealth.READY,
                ),
            )
        }
    }

    fun setVoiceName(name: String) {
        viewModelScope.launch { preferencesDataSource.setVoiceName(name) }
    }

    fun completeOnboarding(onDone: () -> Unit) {
        viewModelScope.launch {
            preferencesDataSource.setOnboardingCompleted(true)
            onDone()
        }
    }
}
