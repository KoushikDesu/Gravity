package com.kingtech1120.gravity.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.database.ProviderRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferences
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.AppThemeMode
import com.kingtech1120.gravity.core.model.AutonomyMode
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

data class SettingsUiState(
    val prefs: GravityPreferences = GravityPreferences(),
    val workspace: WorkspaceConfig = WorkspaceConfig(),
    val providers: List<ProviderConfig> = emptyList(),
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesDataSource: GravityPreferencesDataSource,
    private val workspaceRepository: WorkspaceRepository,
    private val providerRepository: ProviderRepository,
    private val credentialRepository: CredentialRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesDataSource.preferences,
        workspaceRepository.workspaceConfig,
        providerRepository.observeProviders(),
    ) { prefs, workspace, providers ->
        SettingsUiState(
            prefs = prefs,
            workspace = workspace,
            providers = providers,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { preferencesDataSource.setThemeMode(mode) }
    fun setLanguageCode(code: String) = viewModelScope.launch { preferencesDataSource.setLanguageCode(code) }
    fun setStartupSound(enabled: Boolean) = viewModelScope.launch { preferencesDataSource.setStartupSoundEnabled(enabled) }
    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch { preferencesDataSource.setReducedMotionOverride(enabled) }
    fun setNotifications(enabled: Boolean) = viewModelScope.launch { preferencesDataSource.setNotificationsEnabled(enabled) }
    fun setGlobalAutonomyCap(mode: AutonomyMode) = viewModelScope.launch { preferencesDataSource.setGlobalAutonomyCap(mode) }
    fun setAutoMemoryCreation(enabled: Boolean) = viewModelScope.launch { preferencesDataSource.setAutoMemoryCreation(enabled) }
    fun setAutoModelRouting(enabled: Boolean) = viewModelScope.launch { preferencesDataSource.setAutoModelRouting(enabled) }
    fun setPrivateProviderLock(enabled: Boolean) = viewModelScope.launch { preferencesDataSource.setPrivateProviderLock(enabled) }
    fun setLocalOnlyPreferred(enabled: Boolean) = viewModelScope.launch { preferencesDataSource.setLocalOnlyPreferred(enabled) }
    fun setVoiceName(name: String) = viewModelScope.launch { preferencesDataSource.setVoiceName(name) }
    fun setDeveloperVerboseLogs(enabled: Boolean) = viewModelScope.launch { preferencesDataSource.setDeveloperVerboseLogs(enabled) }

    fun connectWorkspace(uri: Uri) = viewModelScope.launch { workspaceRepository.connectWorkspaceUri(uri) }
    fun disconnectWorkspace() = viewModelScope.launch { workspaceRepository.disconnectWorkspace() }

    fun saveProviderKey(name: String, rawKey: String, approvedForPrivate: Boolean) {
        if (name.isBlank() || rawKey.isBlank()) return
        viewModelScope.launch {
            val id = name.trim().lowercase().replace(" ", "_")
            credentialRepository.saveApiKey(id, rawKey)
            providerRepository.saveProvider(
                ProviderConfig(
                    id = id,
                    name = name.trim(),
                    keyLabel = "Primary Key",
                    maskedKey = AndroidKeystoreCredentialRepository.maskKey(rawKey.trim()),
                    health = ProviderHealth.READY,
                    approvedForPrivateProjects = approvedForPrivate,
                ),
            )
        }
    }

    fun deleteProvider(id: String) {
        viewModelScope.launch {
            credentialRepository.deleteApiKey(id)
            providerRepository.deleteProvider(id)
        }
    }
}
