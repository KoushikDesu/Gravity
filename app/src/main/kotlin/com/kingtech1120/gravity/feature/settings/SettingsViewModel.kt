package com.kingtech1120.gravity.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.agent.AgentConnection
import com.kingtech1120.gravity.core.agent.HermesGatewayRuntime
import com.kingtech1120.gravity.core.agent.ProviderModelCatalogService
import com.kingtech1120.gravity.core.agent.VoiceEngine
import com.kingtech1120.gravity.core.database.ProviderRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferences
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.AgentConfiguration
import com.kingtech1120.gravity.core.model.AgentRuntimeStatus
import com.kingtech1120.gravity.core.model.AppThemeMode
import com.kingtech1120.gravity.core.model.AutonomyMode
import com.kingtech1120.gravity.core.model.ModelConfig
import com.kingtech1120.gravity.core.model.ModelRoutingConfig
import com.kingtech1120.gravity.core.model.ProviderConfig
import com.kingtech1120.gravity.core.model.ProviderHealth
import com.kingtech1120.gravity.core.model.ProviderKind
import com.kingtech1120.gravity.core.model.RuntimeProfile
import com.kingtech1120.gravity.core.model.VoiceSettingsConfig
import com.kingtech1120.gravity.core.model.WorkspaceConfig
import com.kingtech1120.gravity.core.security.AndroidKeystoreCredentialRepository
import com.kingtech1120.gravity.core.security.CredentialRepository
import com.kingtech1120.gravity.core.storage.WorkspaceRepository
import com.kingtech1120.gravity.update.GitHubUpdateManager
import com.kingtech1120.gravity.update.UpdateCheckResult
import com.kingtech1120.gravity.update.UpdateReleaseInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UpdateUiState(
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Int = 0,
    val statusMessage: String? = null,
    val availableRelease: UpdateReleaseInfo? = null,
)

data class SettingsUiState(
    val prefs: GravityPreferences = GravityPreferences(),
    val workspace: WorkspaceConfig = WorkspaceConfig(),
    val providers: List<ProviderConfig> = emptyList(),
    val runtimeStatus: AgentRuntimeStatus = AgentRuntimeStatus.DISCONNECTED,
    val hermesHealthMessage: String? = null,
    val hermesHasStoredToken: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesDataSource: GravityPreferencesDataSource,
    private val workspaceRepository: WorkspaceRepository,
    private val providerRepository: ProviderRepository,
    private val credentialRepository: CredentialRepository,
    private val agentConnection: AgentConnection,
    private val voiceEngine: VoiceEngine,
    private val updateManager: GitHubUpdateManager,
    private val modelCatalogService: ProviderModelCatalogService,
) : ViewModel() {

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    val savedModels: StateFlow<List<ModelConfig>> = providerRepository.observeModels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _catalogModels = MutableStateFlow<List<String>>(emptyList())
    val catalogModels: StateFlow<List<String>> = _catalogModels.asStateFlow()

    private val _isLoadingCatalog = MutableStateFlow(false)
    val isLoadingCatalog: StateFlow<Boolean> = _isLoadingCatalog.asStateFlow()

    private val hermesHealthMessage = MutableStateFlow<String?>(null)
    private val hermesHasStoredToken = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            hermesHasStoredToken.value = credentialRepository.hasApiKey(HermesGatewayRuntime.HERMES_KEY_ID)
        }
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesDataSource.preferences,
        workspaceRepository.workspaceConfig,
        providerRepository.observeProviders(),
        agentConnection.status,
        hermesHealthMessage,
        hermesHasStoredToken,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        SettingsUiState(
            prefs = values[0] as GravityPreferences,
            workspace = values[1] as WorkspaceConfig,
            providers = values[2] as List<ProviderConfig>,
            runtimeStatus = values[3] as AgentRuntimeStatus,
            hermesHealthMessage = values[4] as String?,
            hermesHasStoredToken = values[5] as Boolean,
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

    fun saveHermesGateway(url: String, profileName: String, token: String, trustedForPrivate: Boolean) {
        viewModelScope.launch {
            preferencesDataSource.setHermesConnection(url, profileName, trustedForPrivate)
            if (token.isNotBlank()) {
                credentialRepository.saveApiKey(HermesGatewayRuntime.HERMES_KEY_ID, token.trim())
                hermesHasStoredToken.value = true
            }
            hermesHealthMessage.value = "Saved Hermes gateway configuration."
        }
    }

    fun testHermesConnection(url: String, profileName: String, trustedForPrivate: Boolean) {
        viewModelScope.launch {
            hermesHealthMessage.value = "Checking Hermes gateway..."
            val result = agentConnection.connect(
                RuntimeProfile(
                    id = "primary",
                    name = profileName.ifBlank { "Primary Hermes Gateway" },
                    serverUrl = url.trim().trimEnd('/'),
                    isTrustedForPrivateProjects = trustedForPrivate,
                ),
            )
            hermesHealthMessage.value = result.fold(
                onSuccess = { "Connected to Hermes gateway successfully." },
                onFailure = { err -> err.message ?: "Connection failed." },
            )
        }
    }

    fun disconnectHermes() {
        viewModelScope.launch {
            agentConnection.disconnect()
            hermesHealthMessage.value = "Disconnected from Hermes gateway."
        }
    }

    fun clearHermesToken() {
        viewModelScope.launch {
            credentialRepository.deleteApiKey(HermesGatewayRuntime.HERMES_KEY_ID)
            hermesHasStoredToken.value = false
            hermesHealthMessage.value = "Removed Hermes Bearer token from Keystore."
        }
    }

    fun saveAgentConfiguration(config: AgentConfiguration) {
        viewModelScope.launch {
            preferencesDataSource.setAgentConfiguration(config)
        }
    }

    fun connectWorkspace(uri: Uri) = viewModelScope.launch { workspaceRepository.connectWorkspaceUri(uri) }
    fun disconnectWorkspace() = viewModelScope.launch { workspaceRepository.disconnectWorkspace() }

    fun saveProviderKey(name: String, rawKey: String, approvedForPrivate: Boolean) {
        addProviderAccount(
            name = name,
            kind = when {
                name.contains("Gemini", ignoreCase = true) -> ProviderKind.GEMINI
                name.contains("Anthropic", ignoreCase = true) -> ProviderKind.ANTHROPIC
                name.contains("OpenRouter", ignoreCase = true) -> ProviderKind.OPENROUTER
                name.contains("Ollama", ignoreCase = true) -> ProviderKind.OLLAMA
                else -> ProviderKind.OPENAI_COMPATIBLE
            },
            endpointUrl = "",
            keyLabel = "Primary Key",
            rawKey = rawKey,
            priority = 0,
            approvedForPrivate = approvedForPrivate,
            monthlyLimitUsd = null,
        )
    }

    fun addProviderAccount(
        name: String,
        kind: ProviderKind,
        endpointUrl: String,
        keyLabel: String,
        rawKey: String,
        priority: Int,
        approvedForPrivate: Boolean,
        monthlyLimitUsd: Double?,
        defaultModelId: String = "",
    ) {
        if (name.isBlank()) return
        if (kind != ProviderKind.OLLAMA && rawKey.isBlank()) return
        viewModelScope.launch {
            val id = "${kind.name.lowercase()}_${System.currentTimeMillis()}"
            val masked = if (rawKey.isNotBlank()) {
                credentialRepository.saveApiKey(id, rawKey)
                AndroidKeystoreCredentialRepository.maskKey(rawKey.trim())
            } else {
                "Local (no key)"
            }
            val effectivePriority = uiState.value.providers.size.coerceAtLeast(priority)
            providerRepository.saveProvider(
                ProviderConfig(
                    id = id,
                    name = name.trim(),
                    providerKind = kind,
                    endpointUrl = endpointUrl.trim().ifBlank { kind.defaultBaseUrl },
                    keyLabel = keyLabel.trim().ifBlank { "Key" },
                    maskedKey = masked,
                    priority = effectivePriority,
                    isEnabled = true,
                    health = ProviderHealth.READY,
                    isLocalOnly = kind.isLocalCapable && kind == ProviderKind.OLLAMA,
                    approvedForPrivateProjects = approvedForPrivate || kind == ProviderKind.OLLAMA,
                    monthlyLimitUsd = monthlyLimitUsd,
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
                        supportsVision = chosenModel.contains("vision", ignoreCase = true) || chosenModel.contains("gemini", ignoreCase = true) || chosenModel.contains("4o", ignoreCase = true) || chosenModel.contains("claude", ignoreCase = true),
                        priorityOrder = 0,
                        health = ProviderHealth.READY,
                    ),
                )
            }
        }
    }

    fun loadCatalogForProvider(
        kind: ProviderKind,
        endpointUrl: String,
        providerId: String? = null,
        rawApiKey: String? = null,
    ) {
        viewModelScope.launch {
            _isLoadingCatalog.value = true
            _catalogModels.value = modelCatalogService.fetchAvailableModels(
                kind = kind,
                endpointUrl = endpointUrl,
                providerId = providerId,
                rawApiKey = rawApiKey,
            )
            _isLoadingCatalog.value = false
        }
    }

    fun moveProvider(providerId: String, delta: Int) {
        val current = uiState.value.providers.sortedBy { it.priority }.toMutableList()
        val idx = current.indexOfFirst { it.id == providerId }
        val target = idx + delta
        if (idx < 0 || target !in current.indices) return
        val item = current.removeAt(idx)
        current.add(target, item)
        viewModelScope.launch { providerRepository.saveAllProviders(current) }
    }

    fun addModelToProviderQueue(providerId: String, modelId: String) {
        val cleanId = modelId.trim()
        if (cleanId.isBlank()) return
        viewModelScope.launch {
            val existingForProvider = savedModels.value
                .filter { it.providerId == providerId }
                .sortedBy { it.priorityOrder }
            if (existingForProvider.any { it.displayName == cleanId || it.id == "${providerId}::$cleanId" }) {
                return@launch
            }
            val newModel = ModelConfig(
                id = "${providerId}::$cleanId",
                providerId = providerId,
                displayName = cleanId,
                contextWindowLabel = "128k",
                supportsTools = !cleanId.contains("deepseek-r1", ignoreCase = true),
                supportsVision = cleanId.contains("vision", ignoreCase = true) || cleanId.contains("gemini", ignoreCase = true) || cleanId.contains("4o", ignoreCase = true) || cleanId.contains("claude", ignoreCase = true),
                priorityOrder = existingForProvider.size,
                health = ProviderHealth.READY,
            )
            providerRepository.saveModel(newModel)
        }
    }

    fun moveModelInQueue(providerId: String, modelRecordId: String, delta: Int) {
        val list = savedModels.value
            .filter { it.providerId == providerId }
            .sortedBy { it.priorityOrder }
            .toMutableList()
        val idx = list.indexOfFirst { it.id == modelRecordId }
        val target = idx + delta
        if (idx < 0 || target !in list.indices) return
        val item = list.removeAt(idx)
        list.add(target, item)
        viewModelScope.launch { providerRepository.saveAllModelsForProvider(list) }
    }

    fun removeModelFromQueue(modelRecordId: String) {
        viewModelScope.launch { providerRepository.deleteModel(modelRecordId) }
    }

    fun toggleProviderEnabled(provider: ProviderConfig) {
        viewModelScope.launch {
            providerRepository.saveProvider(provider.copy(isEnabled = !provider.isEnabled))
        }
    }

    fun saveModelSelectionPolicy(policy: ModelRoutingConfig) {
        viewModelScope.launch { preferencesDataSource.setModelSelectionPolicy(policy) }
    }

    fun resetModelRouting() {
        viewModelScope.launch { preferencesDataSource.resetModelRouting() }
    }

    fun saveVoiceSettings(config: VoiceSettingsConfig) {
        viewModelScope.launch { preferencesDataSource.setVoiceSettings(config) }
    }

    fun resetVoiceSettings() {
        viewModelScope.launch { preferencesDataSource.resetVoiceSettings() }
    }

    fun testVoiceSynthesis() {
        val current = uiState.value.prefs.toVoiceSettingsConfig()
        voiceEngine.speakResponse("Gravity voice synthesis is operational.", current)
    }

    fun deleteProvider(id: String) {
        viewModelScope.launch {
            credentialRepository.deleteApiKey(id)
            providerRepository.deleteProvider(id)
        }
    }

    fun setWednesdayAutoUpdate(enabled: Boolean) {
        viewModelScope.launch { preferencesDataSource.setWednesdayAutoUpdateEnabled(enabled) }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            _updateState.value = UpdateUiState(isChecking = true, statusMessage = "Checking GitHub releases...")
            preferencesDataSource.setLastUpdateCheckEpochMs(System.currentTimeMillis())
            when (val res = updateManager.checkForUpdates()) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _updateState.value = UpdateUiState(
                        statusMessage = "Update available: ${res.release.tagName}",
                        availableRelease = res.release,
                    )
                }
                is UpdateCheckResult.UpToDate -> {
                    _updateState.value = UpdateUiState(
                        statusMessage = "Gravity v${res.currentVersion} is up to date.",
                    )
                }
                is UpdateCheckResult.Error -> {
                    _updateState.value = UpdateUiState(
                        statusMessage = "Update check failed: ${res.message}",
                    )
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val release = _updateState.value.availableRelease ?: return
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isDownloading = true,
                downloadProgress = 0,
                statusMessage = "Downloading ${release.tagName}...",
            )
            val result = updateManager.downloadAndInstallApk(release) { pct ->
                _updateState.value = _updateState.value.copy(downloadProgress = pct)
            }
            _updateState.value = result.fold(
                onSuccess = {
                    _updateState.value.copy(
                        isDownloading = false,
                        downloadProgress = 100,
                        statusMessage = "Installer launched for ${release.tagName}.",
                    )
                },
                onFailure = { err ->
                    _updateState.value.copy(
                        isDownloading = false,
                        statusMessage = "Update failed: ${err.message}",
                    )
                },
            )
        }
    }

    fun dismissAvailableUpdate() {
        val tag = _updateState.value.availableRelease?.tagName.orEmpty()
        viewModelScope.launch {
            if (tag.isNotBlank()) preferencesDataSource.setDismissedUpdateTag(tag)
            _updateState.value = UpdateUiState(statusMessage = "Update postponed. You can update anytime here.")
        }
    }
}
