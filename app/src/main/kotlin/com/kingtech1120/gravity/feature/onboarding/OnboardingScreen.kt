package com.kingtech1120.gravity.feature.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.kingtech1120.gravity.core.designsystem.components.GravityKsBrandMark
import com.kingtech1120.gravity.core.designsystem.components.GravityTextField
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.AppLanguage
import com.kingtech1120.gravity.core.model.AppThemeMode
import com.kingtech1120.gravity.core.model.WorkspaceFolderStatus

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 7

    var selectedProvider by remember { mutableStateOf(com.kingtech1120.gravity.core.model.ProviderKind.OPENROUTER.displayName) }
    var selectedDefaultModel by remember {
        mutableStateOf(com.kingtech1120.gravity.core.model.ProviderKind.OPENROUTER.suggestedModels().firstOrNull().orEmpty())
    }
    var apiKeyInput by remember { mutableStateOf("") }
    var keySavedFeedback by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            viewModel.connectWorkspace(uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding()
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GravityBadge(text = "Step ${step + 1} of $totalSteps")
            if (step in 1..5) {
                TextButton(onClick = { step += 1 }) {
                    Text("Skip", style = GravityTypography.labelLarge, color = colors.textSecondary)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { (step + 1).toFloat() / totalSteps },
            modifier = Modifier.fillMaxWidth(),
            color = colors.electricBlue,
            trackColor = colors.surfaceSecondary,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (step) {
                0 -> {
                    GravityKsBrandMark(size = 56.dp, isAccentActive = true)
                    Text("Welcome to Gravity", style = GravityTypography.displayLarge, color = colors.onSurface)
                    Text(
                        "An Android-native autonomous AI coding agent by King Tech 1120. Designed for transparent execution, strict project permissions, and local AI_Workspace ownership.",
                        style = GravityTypography.bodyLarge,
                        color = colors.textSecondary,
                    )
                    GravityCard {
                        Text("What this foundation includes", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "• Local Room persistence & encrypted Keystore vault\n• Storage Access Framework AI_Workspace\n• Granular Private / Standard / Turbo permissions\n• Hermes-ready runtime interfaces (Phase 2)",
                            style = GravityTypography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }

                1 -> {
                    GravityBadge(text = "Appearance & Language", color = colors.electricBlue)
                    Text("Theme & language", style = GravityTypography.headlineLarge, color = colors.onSurface)
                    GravityCard {
                        Text("Theme", style = GravityTypography.labelLarge, color = colors.onSurface)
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
                    GravityCard {
                        Text("Language", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(10.dp))
                        AppLanguage.Supported.take(3).forEach { lang ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(lang.displayName, style = GravityTypography.bodyMedium, color = colors.onSurface)
                                GravityButton(
                                    text = if (uiState.prefs.selectedLanguageCode == lang.code) "Selected" else "Select",
                                    isPrimary = uiState.prefs.selectedLanguageCode == lang.code,
                                    onClick = { viewModel.setLanguageCode(lang.code) },
                                )
                            }
                        }
                    }
                }

                2 -> {
                    GravityBadge(text = "Shared Storage", color = colors.electricBlue)
                    Text("Select AI_Workspace", style = GravityTypography.headlineLarge, color = colors.onSurface)
                    Text(
                        "Choose or create a shared AI_Workspace folder using Android Storage Access Framework. Gravity keeps Projects, Memory, Skills, Logs, and Backups organized here.",
                        style = GravityTypography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    GravityCard {
                        Text(
                            text = "Status: ${uiState.workspace.status.name.replace('_', ' ')}",
                            style = GravityTypography.monoSmall,
                            color = if (uiState.workspace.status == WorkspaceFolderStatus.CONNECTED) colors.success else colors.warning,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Folder: ${uiState.workspace.displayName}",
                            style = GravityTypography.bodyMedium,
                            color = colors.onSurface,
                        )
                        Spacer(Modifier.height(12.dp))
                        GravityButton(
                            text = if (uiState.workspace.status == WorkspaceFolderStatus.CONNECTED) "Change AI_Workspace" else "Choose AI_Workspace folder",
                            icon = Icons.Default.FolderOpen,
                            onClick = { folderPicker.launch(null) },
                        )
                    }
                }

                3 -> {
                    val uriHandler = LocalUriHandler.current
                    val selectedKind = com.kingtech1120.gravity.core.model.ProviderKind.entries.firstOrNull {
                        it.displayName == selectedProvider
                    } ?: com.kingtech1120.gravity.core.model.ProviderKind.OPENROUTER
                    val modelOptions = remember(uiState.catalogModels, selectedKind) {
                        val merged = (uiState.catalogModels + selectedKind.suggestedModels()).distinct()
                        listOf("Auto (Best)") + merged
                    }

                    GravityBadge(text = "Optional Setup", color = colors.electricBlue)
                    Text("Connect an AI provider", style = GravityTypography.headlineLarge, color = colors.onSurface)
                    Text(
                        "API keys are encrypted using Android Keystore and never written to AI_Workspace.",
                        style = GravityTypography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    com.kingtech1120.gravity.core.designsystem.components.GravityDropdownSelector(
                        label = "Hermes AI Provider",
                        selectedText = selectedKind.displayName,
                        options = com.kingtech1120.gravity.core.model.ProviderKind.entries.map { it.displayName },
                        onOptionSelected = { idx, _ ->
                            val nextKind = com.kingtech1120.gravity.core.model.ProviderKind.entries[idx]
                            selectedProvider = nextKind.displayName
                            selectedDefaultModel = nextKind.suggestedModels().firstOrNull().orEmpty()
                            keySavedFeedback = false
                            viewModel.loadModelsForProvider(nextKind, apiKeyInput)
                        },
                    )
                    if (selectedKind.apiKeyUrl.isNotBlank()) {
                        TextButton(
                            onClick = { runCatching { uriHandler.openUri(selectedKind.apiKeyUrl) } },
                        ) {
                            Text(
                                text = "Get ${selectedKind.displayName} API key →",
                                style = GravityTypography.labelLarge,
                                color = colors.electricBlue,
                            )
                        }
                    }
                    GravityTextField(
                        value = apiKeyInput,
                        onValueChange = {
                            apiKeyInput = it
                            keySavedFeedback = false
                        },
                        placeholder = "Paste ${selectedKind.displayName} API key (optional)",
                        leadingIcon = Icons.Default.Key,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GravityButton(
                            text = if (uiState.isLoadingCatalog) "Loading models..." else "Fetch live models",
                            isPrimary = false,
                            enabled = !uiState.isLoadingCatalog,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.loadModelsForProvider(selectedKind, apiKeyInput) },
                        )
                    }
                    com.kingtech1120.gravity.core.designsystem.components.GravityDropdownSelector(
                        label = "Default Model (${selectedKind.displayName})",
                        selectedText = selectedDefaultModel.ifBlank { "Auto (Best)" },
                        options = modelOptions,
                        onOptionSelected = { _, opt ->
                            selectedDefaultModel = if (opt == "Auto (Best)") "" else opt
                        },
                    )
                    GravityButton(
                        text = if (keySavedFeedback) "Saved to Keystore" else "Save key & default model",
                        enabled = apiKeyInput.isNotBlank(),
                        isPrimary = false,
                        onClick = {
                            viewModel.saveOptionalProviderKey(
                                providerName = selectedKind.displayName,
                                rawKey = apiKeyInput,
                                defaultModelId = selectedDefaultModel,
                            )
                            apiKeyInput = ""
                            keySavedFeedback = true
                        },
                    )
                }

                4 -> {
                    GravityBadge(text = "Safety & Boundaries", color = colors.electricBlue)
                    Text("Autonomy & permissions", style = GravityTypography.headlineLarge, color = colors.onSurface)
                    GravityCard {
                        Text("Three clear autonomy profiles", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "• Private: Isolates memory and blocks unapproved external data.\n• Standard: Routine edits allowed; asks before risky commands.\n• Turbo: High-autonomy dev mode, while critical operations (credentials, destructive resets, protected branch pushes) always require approval.",
                            style = GravityTypography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }

                5 -> {
                    GravityBadge(text = "Optional Voice", color = colors.electricBlue)
                    Text("Voice & Gravity Live", style = GravityTypography.headlineLarge, color = colors.onSurface)
                    Text(
                        "Tap a voice profile to hear a sample and set your preferred Gravity Live voice.",
                        style = GravityTypography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    GravityCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("Ultron FX", "Atlas", "Nova", "Echo").forEach { voice ->
                                GravityButton(
                                    text = voice,
                                    isPrimary = uiState.prefs.voiceName == voice,
                                    icon = Icons.Default.Mic,
                                    onClick = { viewModel.setVoiceName(voice) },
                                )
                            }
                        }
                    }
                }

                6 -> {
                    GravityBadge(text = "Ready", color = colors.success)
                    Text("You're ready to build", style = GravityTypography.headlineLarge, color = colors.onSurface)
                    Text(
                        "Gravity v0.1.0-alpha is configured. You can adjust any workspace, provider, or permission setting anytime from Settings.",
                        style = GravityTypography.bodyLarge,
                        color = colors.textSecondary,
                    )
                    GravityCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            androidx.compose.material3.Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.success)
                            Text("Onboarding will not replay on future launches.", style = GravityTypography.bodyMedium, color = colors.onSurface)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (step > 0) {
                GravityButton(
                    text = "Back",
                    isPrimary = false,
                    onClick = { step -= 1 },
                    modifier = Modifier.weight(1f),
                )
            }
            GravityButton(
                text = if (step < totalSteps - 1) "Continue" else "Enter Gravity",
                onClick = {
                    if (step < totalSteps - 1) {
                        step += 1
                    } else {
                        viewModel.completeOnboarding(onFinished)
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
