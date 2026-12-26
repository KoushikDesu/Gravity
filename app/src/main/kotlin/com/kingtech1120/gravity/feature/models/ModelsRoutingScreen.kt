package com.kingtech1120.gravity.feature.models

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravitySwitch
import com.kingtech1120.gravity.core.designsystem.components.GravityTextField
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.ProviderHealth
import com.kingtech1120.gravity.core.model.ProviderKind
import com.kingtech1120.gravity.feature.settings.SettingsViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelsRoutingScreen(
    onBack: () -> Unit,
    onOpenProviders: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    var advancedExpanded by remember { mutableStateOf(false) }
    var showAddProviderDialog by remember { mutableStateOf(false) }

    val policy = uiState.prefs.toModelRoutingConfig()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = "Model Intelligence",
            subtitle = if (policy.automaticRoutingEnabled) "Automatic routing" else "Manual / Default",
            onBack = onBack,
            actions = {
                TextButton(onClick = viewModel::resetModelRouting) {
                    Text("Reset", style = GravityTypography.labelLarge, color = colors.error)
                }
            },
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GravityCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Automatic model selection", style = GravityTypography.labelLarge, color = colors.onSurface)
                            Text(
                                "Routes tasks (chat, coding, reasoning, vision, large context) and falls back on rate limits.",
                                style = GravityTypography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        GravitySwitch(
                            checked = uiState.prefs.autoModelRouting,
                            onCheckedChange = viewModel::setAutoModelRouting,
                        )
                    }
                }
            }

            item {
                GravityCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Private-project provider lock", style = GravityTypography.labelLarge, color = colors.onSurface)
                            Text(
                                "Never route private project data to unapproved external providers.",
                                style = GravityTypography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        GravitySwitch(
                            checked = uiState.prefs.privateProviderLock,
                            onCheckedChange = viewModel::setPrivateProviderLock,
                        )
                    }
                }
            }

            item {
                GravityCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Local-only model preference", style = GravityTypography.labelLarge, color = colors.onSurface)
                            Text(
                                "Prefer Ollama or local Hermes gateways before cloud APIs.",
                                style = GravityTypography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        GravitySwitch(
                            checked = uiState.prefs.localOnlyPreferred,
                            onCheckedChange = viewModel::setLocalOnlyPreferred,
                        )
                    }
                }
            }

            // Advanced Model Role Overrides & Fallback Configuration (Expandable)
            item {
                GravityCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { advancedExpanded = !advancedExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Advanced model roles & overrides", style = GravityTypography.labelLarge, color = colors.onSurface)
                            Text("Default, Fast, Coding, Reasoning, Vision", style = GravityTypography.bodySmall, color = colors.textSecondary)
                        }
                        Icon(
                            imageVector = if (advancedExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle advanced",
                            tint = colors.textSecondary,
                        )
                    }

                    AnimatedVisibility(visible = advancedExpanded) {
                        var defaultModel by remember(policy.defaultModelId) { mutableStateOf(policy.defaultModelId.orEmpty()) }
                        var fastModel by remember(policy.fastModelId) { mutableStateOf(policy.fastModelId.orEmpty()) }
                        var codingModel by remember(policy.codingModelId) { mutableStateOf(policy.codingModelId.orEmpty()) }
                        var reasoningModel by remember(policy.reasoningModelId) { mutableStateOf(policy.reasoningModelId.orEmpty()) }
                        var visionModel by remember(policy.visionModelId) { mutableStateOf(policy.visionModelId.orEmpty()) }
                        var manualOverride by remember(policy.manualOverrideModelId) { mutableStateOf(policy.manualOverrideModelId.orEmpty()) }

                        val availableModels = remember(uiState.providers) {
                            val fromProviders = uiState.providers.flatMap { it.providerKind.suggestedModels() }
                            val fallbackAll = ProviderKind.entries.flatMap { it.suggestedModels() }
                            (if (fromProviders.isNotEmpty()) fromProviders else fallbackAll).distinct()
                        }

                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            com.kingtech1120.gravity.core.designsystem.components.GravityDropdownSelector(
                                label = "Manual Override Model",
                                selectedText = manualOverride.ifBlank { "Auto (Smart Routing)" },
                                options = listOf("Auto (Smart Routing)") + availableModels,
                                onOptionSelected = { _, opt ->
                                    manualOverride = if (opt == "Auto (Smart Routing)") "" else opt
                                },
                            )
                            com.kingtech1120.gravity.core.designsystem.components.GravityDropdownSelector(
                                label = "Default Model",
                                selectedText = defaultModel.ifBlank { "Auto (Best)" },
                                options = listOf("Auto (Best)") + availableModels,
                                onOptionSelected = { _, opt ->
                                    defaultModel = if (opt == "Auto (Best)") "" else opt
                                },
                            )
                            com.kingtech1120.gravity.core.designsystem.components.GravityDropdownSelector(
                                label = "Fast / Fallback Model",
                                selectedText = fastModel.ifBlank { "Auto (Fastest)" },
                                options = listOf("Auto (Fastest)") + availableModels,
                                onOptionSelected = { _, opt ->
                                    fastModel = if (opt == "Auto (Fastest)") "" else opt
                                },
                            )
                            com.kingtech1120.gravity.core.designsystem.components.GravityDropdownSelector(
                                label = "Coding Model",
                                selectedText = codingModel.ifBlank { "Auto (Best Coding)" },
                                options = listOf("Auto (Best Coding)") + availableModels,
                                onOptionSelected = { _, opt ->
                                    codingModel = if (opt == "Auto (Best Coding)") "" else opt
                                },
                            )
                            com.kingtech1120.gravity.core.designsystem.components.GravityDropdownSelector(
                                label = "Reasoning Model",
                                selectedText = reasoningModel.ifBlank { "Auto (Best Reasoning)" },
                                options = listOf("Auto (Best Reasoning)") + availableModels,
                                onOptionSelected = { _, opt ->
                                    reasoningModel = if (opt == "Auto (Best Reasoning)") "" else opt
                                },
                            )
                            GravityButton(
                                text = "Save role preferences",
                                onClick = {
                                    viewModel.saveModelSelectionPolicy(
                                        policy.copy(
                                            manualOverrideModelId = manualOverride.ifBlank { null },
                                            defaultModelId = defaultModel.ifBlank { null },
                                            fastModelId = fastModel.ifBlank { null },
                                            codingModelId = codingModel.ifBlank { null },
                                            reasoningModelId = reasoningModel.ifBlank { null },
                                            visionModelId = visionModel.ifBlank { null },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Provider accounts (${uiState.providers.size})", style = GravityTypography.labelLarge, color = colors.onSurface)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GravityButton(
                            text = "Add",
                            icon = Icons.Default.Add,
                            isPrimary = false,
                            onClick = { showAddProviderDialog = true },
                        )
                        GravityButton(text = "Keys", isPrimary = false, onClick = onOpenProviders)
                    }
                }
            }

            if (uiState.providers.isEmpty()) {
                item {
                    GravityCard {
                        Text(
                            "No direct provider accounts added yet. Tap Add to configure Gemini, OpenRouter, Anthropic, OpenAI, Ollama, or a custom endpoint.",
                            style = GravityTypography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            } else {
                items(uiState.providers, key = { it.id }) { provider ->
                    val healthColor = when (provider.health) {
                        ProviderHealth.ACTIVE, ProviderHealth.HEALTHY, ProviderHealth.READY -> colors.success
                        ProviderHealth.COOLDOWN -> colors.warning
                        ProviderHealth.AUTH_ERROR, ProviderHealth.QUOTA_EXHAUSTED -> colors.error
                        ProviderHealth.DISABLED -> colors.textMuted
                    }
                    GravityCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${provider.name} (${provider.providerKind.displayName})", style = GravityTypography.labelLarge, color = colors.onSurface)
                                Text("${provider.keyLabel} • ${provider.maskedKey}", style = GravityTypography.monoSmall, color = colors.textMuted)
                                Text("Priority ${provider.priority} • ${provider.endpointUrl}", style = GravityTypography.bodySmall, color = colors.textSecondary)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                GravityBadge(text = provider.health.displayName, color = healthColor)
                                GravitySwitch(
                                    checked = provider.isEnabled,
                                    onCheckedChange = { viewModel.toggleProviderEnabled(provider) },
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAddProviderDialog) {
        var selectedKind by remember { mutableStateOf(ProviderKind.OPENROUTER) }
        var name by remember { mutableStateOf(ProviderKind.OPENROUTER.displayName) }
        var endpoint by remember { mutableStateOf(ProviderKind.OPENROUTER.defaultBaseUrl) }
        var selectedDefaultModel by remember { mutableStateOf(ProviderKind.OPENROUTER.suggestedModels().first()) }
        var selectedFallbackModel by remember { mutableStateOf(ProviderKind.OPENROUTER.suggestedModels().getOrElse(1) { "" }) }
        var keyLabel by remember { mutableStateOf("Primary Key") }
        var rawKey by remember { mutableStateOf("") }
        var priority by remember { mutableIntStateOf(0) }
        var approvedPrivate by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddProviderDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Add provider account", style = GravityTypography.headlineSmall, color = colors.onSurface) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    com.kingtech1120.gravity.core.designsystem.components.GravityDropdownSelector(
                        label = "Hermes Provider",
                        selectedText = selectedKind.displayName,
                        options = ProviderKind.entries.map { it.displayName },
                        onOptionSelected = { idx, _ ->
                            val kind = ProviderKind.entries[idx]
                            selectedKind = kind
                            name = kind.displayName
                            endpoint = kind.defaultBaseUrl
                            val models = kind.suggestedModels()
                            selectedDefaultModel = models.firstOrNull().orEmpty()
                            selectedFallbackModel = models.getOrElse(1) { models.firstOrNull().orEmpty() }
                        },
                    )
                    com.kingtech1120.gravity.core.designsystem.components.GravityDropdownSelector(
                        label = "Default Model",
                        selectedText = selectedDefaultModel.ifBlank { "Auto (Best)" },
                        options = listOf("Auto (Best)") + selectedKind.suggestedModels(),
                        onOptionSelected = { _, opt ->
                            selectedDefaultModel = if (opt == "Auto (Best)") "" else opt
                        },
                    )
                    com.kingtech1120.gravity.core.designsystem.components.GravityDropdownSelector(
                        label = "Fallback Model",
                        selectedText = selectedFallbackModel.ifBlank { "Auto Fallback" },
                        options = listOf("Auto Fallback") + selectedKind.suggestedModels(),
                        onOptionSelected = { _, opt ->
                            selectedFallbackModel = if (opt == "Auto Fallback") "" else opt
                        },
                    )
                    GravityTextField(value = name, onValueChange = { name = it }, placeholder = "Account name")
                    GravityTextField(value = endpoint, onValueChange = { endpoint = it }, placeholder = "Base URL (https://...)")
                    GravityTextField(value = keyLabel, onValueChange = { keyLabel = it }, placeholder = "Key label (e.g. Work, Personal)")
                    if (selectedKind != ProviderKind.OLLAMA) {
                        GravityTextField(value = rawKey, onValueChange = { rawKey = it }, placeholder = "API key (stored in Keystore)")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Approved for Private projects", style = GravityTypography.bodySmall, color = colors.textSecondary)
                        GravitySwitch(checked = approvedPrivate, onCheckedChange = { approvedPrivate = it })
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addProviderAccount(
                            name = name,
                            kind = selectedKind,
                            endpointUrl = endpoint,
                            keyLabel = keyLabel,
                            rawKey = rawKey,
                            priority = priority,
                            approvedForPrivate = approvedPrivate,
                            monthlyLimitUsd = null,
                        )
                        showAddProviderDialog = false
                    },
                ) {
                    Text("Save", color = colors.electricBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddProviderDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}
