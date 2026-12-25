package com.kingtech1120.gravity.feature.models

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravitySwitch
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.feature.settings.SettingsViewModel

@Composable
fun ModelsRoutingScreen(
    onBack: () -> Unit,
    onOpenProviders: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = "Models & routing",
            onBack = onBack,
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
                            Text("Automatic model routing", style = GravityTypography.labelLarge, color = colors.onSurface)
                            Text(
                                "Selects best model per task and falls back on rate limits or quota errors.",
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
                                "Prefer on-device or local-network models when available.",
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

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Configured providers (${uiState.providers.size})", style = GravityTypography.labelLarge, color = colors.onSurface)
                    GravityButton(text = "Manage keys", isPrimary = false, onClick = onOpenProviders)
                }
            }

            if (uiState.providers.isEmpty()) {
                item {
                    GravityCard {
                        Text(
                            "No API keys stored yet. Add keys in AI providers & API keys (Android Keystore). Live model routing activates in Phase 2.",
                            style = GravityTypography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            } else {
                items(uiState.providers, key = { it.id }) { provider ->
                    GravityCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(provider.name, style = GravityTypography.labelLarge, color = colors.onSurface)
                                Text(provider.maskedKey, style = GravityTypography.monoSmall, color = colors.textMuted)
                            }
                            GravityBadge(
                                text = if (provider.approvedForPrivateProjects) "Private OK" else "Standard",
                                color = if (provider.approvedForPrivateProjects) colors.success else colors.electricBlue,
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
