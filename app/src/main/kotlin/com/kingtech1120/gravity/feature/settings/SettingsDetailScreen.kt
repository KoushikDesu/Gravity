package com.kingtech1120.gravity.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravityStatusIndicator
import com.kingtech1120.gravity.core.designsystem.components.GravitySwitch
import com.kingtech1120.gravity.core.designsystem.components.GravityTextField
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.AgentRuntimeStatus
import com.kingtech1120.gravity.core.model.AgentVerbosity
import com.kingtech1120.gravity.core.model.AppLanguage
import com.kingtech1120.gravity.core.model.AppThemeMode
import com.kingtech1120.gravity.core.model.AutonomyMode
import com.kingtech1120.gravity.core.model.ReasoningEffort
import com.kingtech1120.gravity.core.model.SpeechProcessingMode

@Composable
fun SettingsDetailScreen(
    categoryId: String,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val catalogModels by viewModel.catalogModels.collectAsStateWithLifecycle()
    val isLoadingCatalog by viewModel.isLoadingCatalog.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    val category = remember(categoryId) {
        AllSettingsCategories.find { it.id == categoryId }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) viewModel.connectWorkspace(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = category?.title ?: "Settings",
            subtitle = category?.section,
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (categoryId) {
                "general" -> {
                    GravityCard {
                        Text("Language", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(8.dp))
                        AppLanguage.Supported.forEach { lang ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(lang.displayName, style = GravityTypography.bodyMedium, color = colors.onSurface)
                                GravityButton(
                                    text = if (uiState.prefs.selectedLanguageCode == lang.code) "Active" else "Select",
                                    isPrimary = uiState.prefs.selectedLanguageCode == lang.code,
                                    onClick = { viewModel.setLanguageCode(lang.code) },
                                )
                            }
                        }
                    }
                    ToggleCard(
                        title = "Startup electronic chime",
                        subtitle = "Play the short original King Tech 1120 synth chime on cold launch.",
                        checked = uiState.prefs.startupSoundEnabled,
                        onCheckedChange = viewModel::setStartupSound,
                    )
                    ToggleCard(
                        title = "Reduced motion override",
                        subtitle = "Use simple fades instead of particle convergence and sweep animations.",
                        checked = uiState.prefs.reducedMotionOverride,
                        onCheckedChange = viewModel::setReducedMotion,
                    )
                }

                "appearance" -> {
                    GravityCard {
                        Text("Theme mode", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppThemeMode.entries.forEach { mode ->
                                GravityButton(
                                    text = mode.displayName,
                                    isPrimary = uiState.prefs.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                "notifications" -> {
                    ToggleCard(
                        title = "Agent task & approval alerts",
                        subtitle = "Show notifications when an active task pauses for approval.",
                        checked = uiState.prefs.notificationsEnabled,
                        onCheckedChange = viewModel::setNotifications,
                    )
                }

                "providers" -> {
                    var hermesUrl by remember(uiState.prefs.hermesServerUrl) { mutableStateOf(uiState.prefs.hermesServerUrl) }
                    var hermesProfile by remember(uiState.prefs.hermesProfileName) { mutableStateOf(uiState.prefs.hermesProfileName) }
                    var hermesToken by remember { mutableStateOf("") }
                    var hermesTrustedPrivate by remember(uiState.prefs.hermesTrustedForPrivate) {
                        mutableStateOf(uiState.prefs.hermesTrustedForPrivate)
                    }

                    GravityCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Hermes Agent Gateway", style = GravityTypography.labelLarge, color = colors.onSurface)
                            GravityStatusIndicator(
                                label = uiState.runtimeStatus.displayName,
                                dotColor = when (uiState.runtimeStatus) {
                                    AgentRuntimeStatus.CONNECTED -> colors.success
                                    AgentRuntimeStatus.ERROR -> colors.error
                                    AgentRuntimeStatus.CONNECTING, AgentRuntimeStatus.RECONNECTING -> colors.warning
                                    AgentRuntimeStatus.DISCONNECTED -> colors.textMuted
                                },
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Connect to your Hermes api_server (`hermes gateway`, default port 8642). Remote hosts require HTTPS; localhost allows HTTP for dev.",
                            style = GravityTypography.bodySmall,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(10.dp))
                        GravityTextField(
                            value = hermesProfile,
                            onValueChange = { hermesProfile = it },
                            placeholder = "Gateway profile name",
                            leadingIcon = Icons.Default.Hub,
                        )
                        Spacer(Modifier.height(8.dp))
                        GravityTextField(
                            value = hermesUrl,
                            onValueChange = { hermesUrl = it },
                            placeholder = "https://hermes.example.com or http://10.0.2.2:8642",
                            leadingIcon = Icons.Default.Hub,
                        )
                        Spacer(Modifier.height(8.dp))
                        GravityTextField(
                            value = hermesToken,
                            onValueChange = { hermesToken = it },
                            placeholder = if (uiState.hermesHasStoredToken) "Token stored in Keystore (enter to replace)" else "API_SERVER_KEY (stored in Android Keystore)",
                            leadingIcon = Icons.Default.Key,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Trusted for Private projects", style = GravityTypography.bodySmall, color = colors.textSecondary)
                            GravitySwitch(checked = hermesTrustedPrivate, onCheckedChange = { hermesTrustedPrivate = it })
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GravityButton(
                                text = "Save",
                                onClick = {
                                    viewModel.saveHermesGateway(hermesUrl, hermesProfile, hermesToken, hermesTrustedPrivate)
                                    hermesToken = ""
                                },
                                modifier = Modifier.weight(1f),
                            )
                            GravityButton(
                                text = "Test",
                                isPrimary = false,
                                onClick = {
                                    viewModel.saveHermesGateway(hermesUrl, hermesProfile, hermesToken, hermesTrustedPrivate)
                                    viewModel.testHermesConnection(hermesUrl, hermesProfile, hermesTrustedPrivate)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (uiState.runtimeStatus == AgentRuntimeStatus.CONNECTED || uiState.hermesHasStoredToken) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (uiState.runtimeStatus == AgentRuntimeStatus.CONNECTED) {
                                    GravityButton(
                                        text = "Disconnect",
                                        isPrimary = false,
                                        onClick = viewModel::disconnectHermes,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (uiState.hermesHasStoredToken) {
                                    GravityButton(
                                        text = "Clear token",
                                        isPrimary = false,
                                        isDestructive = true,
                                        onClick = viewModel::clearHermesToken,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        uiState.hermesHealthMessage?.let { msg ->
                            Spacer(Modifier.height(8.dp))
                            Text(msg, style = GravityTypography.monoSmall, color = colors.electricBlue)
                        }
                    }

                    var providerName by remember { mutableStateOf("Anthropic") }
                    var rawKey by remember { mutableStateOf("") }
                    var approvedPrivate by remember { mutableStateOf(false) }

                    GravityCard {
                        val uriHandler = LocalUriHandler.current
                        Text("Direct provider keys (Android Keystore)", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(8.dp))
                        var selectedKind by remember { mutableStateOf(com.kingtech1120.gravity.core.model.ProviderKind.OPENROUTER) }
                        var selectedModel by remember { mutableStateOf(selectedKind.suggestedModels().first()) }
                        val catalogList = remember(catalogModels, selectedKind) {
                            (catalogModels + selectedKind.suggestedModels()).distinct()
                        }
                        com.kingtech1120.gravity.core.designsystem.components.GravityDropdownSelector(
                            label = "Hermes Provider",
                            selectedText = selectedKind.displayName,
                            options = com.kingtech1120.gravity.core.model.ProviderKind.entries.map { it.displayName },
                            onOptionSelected = { idx, _ ->
                                val kind = com.kingtech1120.gravity.core.model.ProviderKind.entries[idx]
                                selectedKind = kind
                                providerName = kind.displayName
                                selectedModel = kind.suggestedModels().firstOrNull().orEmpty()
                                viewModel.loadCatalogForProvider(kind, kind.defaultBaseUrl, rawApiKey = rawKey)
                            },
                        )
                        if (selectedKind.apiKeyUrl.isNotBlank()) {
                            androidx.compose.material3.TextButton(
                                onClick = { runCatching { uriHandler.openUri(selectedKind.apiKeyUrl) } },
                            ) {
                                Text(
                                    text = "Get ${selectedKind.displayName} API key →",
                                    style = GravityTypography.labelLarge,
                                    color = colors.electricBlue,
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        GravityTextField(
                            value = rawKey,
                            onValueChange = { rawKey = it },
                            placeholder = "Paste ${selectedKind.displayName} API key",
                            leadingIcon = Icons.Default.Key,
                        )
                        Spacer(Modifier.height(8.dp))
                        GravityButton(
                            text = if (isLoadingCatalog) "Fetching live models..." else "Fetch live models from ${selectedKind.displayName}",
                            isPrimary = false,
                            enabled = !isLoadingCatalog,
                            onClick = {
                                viewModel.loadCatalogForProvider(
                                    kind = selectedKind,
                                    endpointUrl = selectedKind.defaultBaseUrl,
                                    rawApiKey = rawKey,
                                )
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                        com.kingtech1120.gravity.core.designsystem.components.GravityDropdownSelector(
                            label = "Default Model (${selectedKind.displayName})",
                            selectedText = selectedModel.ifBlank { "Auto (Best)" },
                            options = listOf("Auto (Best)") + catalogList,
                            onOptionSelected = { _, opt ->
                                selectedModel = if (opt == "Auto (Best)") "" else opt
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Approved for Private projects", style = GravityTypography.bodySmall, color = colors.textSecondary)
                            GravitySwitch(checked = approvedPrivate, onCheckedChange = { approvedPrivate = it })
                        }
                        Spacer(Modifier.height(10.dp))
                        GravityButton(
                            text = "Encrypt & save key",
                            enabled = rawKey.isNotBlank() || selectedKind == com.kingtech1120.gravity.core.model.ProviderKind.OLLAMA,
                            onClick = {
                                viewModel.addProviderAccount(
                                    name = selectedKind.displayName,
                                    kind = selectedKind,
                                    endpointUrl = selectedKind.defaultBaseUrl,
                                    keyLabel = "Primary Key",
                                    rawKey = rawKey,
                                    priority = 0,
                                    approvedForPrivate = approvedPrivate,
                                    monthlyLimitUsd = null,
                                    defaultModelId = selectedModel,
                                )
                                if (selectedModel.isNotBlank()) {
                                    viewModel.saveModelSelectionPolicy(
                                        uiState.prefs.toModelRoutingConfig().copy(defaultModelId = selectedModel),
                                    )
                                }
                                rawKey = ""
                            },
                        )
                    }

                    uiState.providers.forEach { provider ->
                        GravityCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(provider.name, style = GravityTypography.labelLarge, color = colors.onSurface)
                                    Text(provider.maskedKey, style = GravityTypography.monoSmall, color = colors.textSecondary)
                                }
                                IconButton(onClick = { viewModel.deleteProvider(provider.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete key", tint = colors.error)
                                }
                            }
                        }
                    }
                }

                "agent_behavior" -> {
                    val currentConfig = uiState.prefs.toAgentConfiguration()
                    var instructions by remember(currentConfig.systemInstructions) {
                        mutableStateOf(currentConfig.systemInstructions)
                    }

                    GravityCard {
                        Text("System instructions (Local -> Hermes)", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(8.dp))
                        GravityTextField(
                            value = instructions,
                            onValueChange = { instructions = it },
                            placeholder = "Optional developer instructions sent with requests...",
                            singleLine = false,
                        )
                        Spacer(Modifier.height(8.dp))
                        GravityButton(
                            text = "Save instructions",
                            onClick = { viewModel.saveAgentConfiguration(currentConfig.copy(systemInstructions = instructions)) },
                        )
                    }

                    ToggleCard(
                        title = "SSE response streaming",
                        subtitle = "Stream assistant tokens incrementally from Hermes /v1/chat/completions.",
                        checked = currentConfig.streamingEnabled,
                        onCheckedChange = { viewModel.saveAgentConfiguration(currentConfig.copy(streamingEnabled = it)) },
                    )

                    GravityCard {
                        Text("Response verbosity", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AgentVerbosity.entries.forEach { v ->
                                GravityButton(
                                    text = v.displayName,
                                    isPrimary = currentConfig.verbosity == v,
                                    onClick = { viewModel.saveAgentConfiguration(currentConfig.copy(verbosity = v)) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    GravityCard {
                        Text("Reasoning effort", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReasoningEffort.entries.forEach { effort ->
                                GravityButton(
                                    text = effort.displayName,
                                    isPrimary = currentConfig.reasoningEffort == effort,
                                    onClick = { viewModel.saveAgentConfiguration(currentConfig.copy(reasoningEffort = effort)) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                "autonomy" -> {
                    GravityCard {
                        Text("Global autonomy security cap", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Project permissions may narrow this boundary, but cannot exceed it.",
                            style = GravityTypography.bodySmall,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(12.dp))
                        AutonomyMode.entries.forEach { mode ->
                            GravityCard(
                                modifier = Modifier.padding(vertical = 4.dp),
                                borderColor = if (uiState.prefs.globalAutonomyCap == mode) colors.electricBlue else colors.border,
                                onClick = { viewModel.setGlobalAutonomyCap(mode) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(mode.displayName, style = GravityTypography.labelLarge, color = colors.onSurface)
                                    if (uiState.prefs.globalAutonomyCap == mode) {
                                        GravityBadge(text = "Active cap")
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(mode.subtitle, style = GravityTypography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    }
                }

                "workspace" -> {
                    GravityCard {
                        Text("Shared AI_Workspace (SAF)", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(6.dp))
                        Text("Status: ${uiState.workspace.status.name}", style = GravityTypography.monoSmall, color = colors.electricBlue)
                        Text("Folder: ${uiState.workspace.displayName}", style = GravityTypography.bodyMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GravityButton(
                                text = "Select / Reconnect",
                                icon = Icons.Default.FolderOpen,
                                onClick = { folderPicker.launch(null) },
                                modifier = Modifier.weight(1f),
                            )
                            GravityButton(
                                text = "Disconnect",
                                isPrimary = false,
                                isDestructive = true,
                                onClick = viewModel::disconnectWorkspace,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                "voice" -> {
                    val voiceConfig = uiState.prefs.toVoiceSettingsConfig()
                    ToggleCard(
                        title = "Voice features enabled",
                        subtitle = "Allow push-to-talk dictation, Jarvis Live mode, and TextToSpeech.",
                        checked = voiceConfig.voiceEnabled,
                        onCheckedChange = { viewModel.saveVoiceSettings(voiceConfig.copy(voiceEnabled = it)) },
                    )
                    ToggleCard(
                        title = "Automatic response playback",
                        subtitle = "Speak concise summaries of assistant replies (code blocks and secrets are omitted).",
                        checked = voiceConfig.autoPlaybackEnabled,
                        onCheckedChange = { viewModel.saveVoiceSettings(voiceConfig.copy(autoPlaybackEnabled = it)) },
                    )
                    ToggleCard(
                        title = "Auto-submit final transcript",
                        subtitle = "When disabled, recognized speech populates the composer for review before sending.",
                        checked = voiceConfig.autoSubmitFinalTranscript,
                        onCheckedChange = { viewModel.saveVoiceSettings(voiceConfig.copy(autoSubmitFinalTranscript = it)) },
                    )
                    ToggleCard(
                        title = "Cloud voice recognition approval",
                        subtitle = "Required if on-device recognition is unavailable. Private projects block cloud voice unless approved.",
                        checked = voiceConfig.cloudVoiceApproved,
                        onCheckedChange = { viewModel.saveVoiceSettings(voiceConfig.copy(cloudVoiceApproved = it)) },
                    )
                    GravityCard {
                        Text("Processing mode", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(8.dp))
                        SpeechProcessingMode.entries.forEach { mode ->
                            GravityButton(
                                text = mode.displayName,
                                isPrimary = voiceConfig.processingMode == mode,
                                onClick = { viewModel.saveVoiceSettings(voiceConfig.copy(processingMode = mode)) },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            )
                        }
                    }
                    GravityCard {
                        Text("Speech rate: ${String.format("%.1fx", voiceConfig.speechRate)}", style = GravityTypography.monoSmall, color = colors.onSurface)
                        Slider(
                            value = voiceConfig.speechRate,
                            onValueChange = { viewModel.saveVoiceSettings(voiceConfig.copy(speechRate = it)) },
                            valueRange = 0.5f..2.0f,
                            colors = SliderDefaults.colors(thumbColor = colors.electricBlue, activeTrackColor = colors.electricBlue),
                        )
                        Text("Pitch: ${String.format("%.1fx", voiceConfig.pitch)}", style = GravityTypography.monoSmall, color = colors.onSurface)
                        Slider(
                            value = voiceConfig.pitch,
                            onValueChange = { viewModel.saveVoiceSettings(voiceConfig.copy(pitch = it)) },
                            valueRange = 0.5f..2.0f,
                            colors = SliderDefaults.colors(thumbColor = colors.electricBlue, activeTrackColor = colors.electricBlue),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GravityButton(text = "Test voice", onClick = viewModel::testVoiceSynthesis, modifier = Modifier.weight(1f))
                            GravityButton(text = "Reset", isPrimary = false, isDestructive = true, onClick = viewModel::resetVoiceSettings, modifier = Modifier.weight(1f))
                        }
                    }
                    ToggleCard(
                        title = "Startup sound",
                        subtitle = "Original synthesized chime during King Tech 1120 launch sequence.",
                        checked = uiState.prefs.startupSoundEnabled,
                        onCheckedChange = viewModel::setStartupSound,
                    )
                }

                "developer_options" -> {
                    ToggleCard(
                        title = "Verbose diagnostic logs",
                        subtitle = "Never logs plaintext API keys or credentials.",
                        checked = uiState.prefs.developerVerboseLogs,
                        onCheckedChange = viewModel::setDeveloperVerboseLogs,
                    )
                }

                "about" -> {
                    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
                    GravityCard {
                        Text("Gravity by King Tech 1120", style = GravityTypography.headlineSmall, color = colors.onSurface)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Version: v${com.kingtech1120.gravity.BuildConfig.VERSION_NAME} (Build ${com.kingtech1120.gravity.BuildConfig.VERSION_CODE})",
                            style = GravityTypography.monoSmall,
                            color = colors.electricBlue,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "GitHub: ${com.kingtech1120.gravity.update.GitHubUpdateManager.GITHUB_REPO_URL}",
                            style = GravityTypography.monoSmall,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Android-native autonomous AI coding agent. Built with Kotlin, Jetpack Compose, Room, DataStore, Android Keystore, Storage Access Framework, JGit, MCP, and Hermes Gateway.",
                            style = GravityTypography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                    ToggleCard(
                        title = "Auto-check updates every Wednesday",
                        subtitle = "Checks GitHub Releases every Wednesday and notifies with Update or Cancel.",
                        checked = uiState.prefs.wednesdayAutoUpdateEnabled,
                        onCheckedChange = viewModel::setWednesdayAutoUpdate,
                    )
                    GravityCard {
                        Text("Software Updates", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(6.dp))
                        updateState.statusMessage?.let { msg ->
                            Text(msg, style = GravityTypography.bodySmall, color = colors.electricBlue)
                            Spacer(Modifier.height(8.dp))
                        }
                        if (updateState.isDownloading) {
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { (updateState.downloadProgress / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.electricBlue,
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        val release = updateState.availableRelease
                        if (release != null && !updateState.isDownloading) {
                            Text(
                                "New release ${release.tagName} is ready to install.",
                                style = GravityTypography.bodySmall,
                                color = colors.onSurface,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                androidx.compose.material3.Button(
                                    onClick = viewModel::downloadAndInstallUpdate,
                                    modifier = Modifier.weight(1f),
                                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                        containerColor = colors.electricBlue,
                                        contentColor = colors.absoluteBlack,
                                    ),
                                ) {
                                    Text("Update")
                                }
                                androidx.compose.material3.OutlinedButton(
                                    onClick = viewModel::dismissAvailableUpdate,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Cancel", color = colors.onSurface)
                                }
                            }
                        } else {
                            androidx.compose.material3.Button(
                                onClick = { if (!updateState.isChecking) viewModel.checkForUpdates() },
                                modifier = Modifier.fillMaxWidth(),
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                    containerColor = colors.electricBlue,
                                    contentColor = colors.absoluteBlack,
                                ),
                            ) {
                                Text(if (updateState.isChecking) "Checking..." else "Check for Updates")
                            }
                        }
                    }
                }

                else -> {
                    GravityCard {
                        GravityBadge(text = "Active", color = colors.electricBlue)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = category?.title ?: "System Configuration",
                            style = GravityTypography.labelLarge,
                            color = colors.onSurface,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = category?.subtitle ?: "All core Gravity runtime settings are operational.",
                            style = GravityTypography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Connected Providers: ${uiState.providers.size}  •  Runtime: ${uiState.runtimeStatus.displayName}  •  Voice: ${uiState.prefs.voiceName}",
                            style = GravityTypography.monoSmall,
                            color = colors.electricBlue,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = GravityTheme.colors
    GravityCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = GravityTypography.labelLarge, color = colors.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = GravityTypography.bodySmall, color = colors.textSecondary)
            }
            GravitySwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
