package com.kingtech1120.gravity.feature.permissions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.AutonomyMode
import com.kingtech1120.gravity.core.model.PermissionPreset
import com.kingtech1120.gravity.core.model.PermissionScope
import com.kingtech1120.gravity.core.model.PermissionType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectPermissionsScreen(
    onBack: () -> Unit,
    viewModel: ProjectPermissionsViewModel = hiltViewModel(),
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
            title = "Project permissions",
            subtitle = uiState.projectId,
            onBack = onBack,
            actions = {
                TextButton(onClick = viewModel::resetToDefault) {
                    Text("Reset", style = GravityTypography.labelLarge, color = colors.error)
                }
            },
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Autonomy profile", style = GravityTypography.labelLarge, color = colors.onSurface)
                    Text(
                        "Global cap: ${uiState.globalAutonomyCap.displayName}",
                        style = GravityTypography.monoSmall,
                        color = colors.electricBlue,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AutonomyMode.entries.forEach { mode ->
                        GravityButton(
                            text = mode.displayName,
                            isPrimary = uiState.policy.autonomyMode == mode,
                            onClick = { viewModel.setAutonomyMode(mode) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                GravityCard {
                    Text(
                        text = "${uiState.policy.autonomyMode.displayName} development",
                        style = GravityTypography.labelLarge,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = uiState.policy.autonomyMode.subtitle,
                        style = GravityTypography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            item {
                Text("Presets", style = GravityTypography.labelLarge, color = colors.onSurface)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PermissionPreset.entries.forEach { preset ->
                        GravityButton(
                            text = preset.displayName,
                            isPrimary = uiState.policy.preset == preset,
                            onClick = { viewModel.applyPreset(preset) },
                        )
                    }
                }
            }

            item {
                Text("Granular tool permissions (17)", style = GravityTypography.labelLarge, color = colors.onSurface)
            }

            items(PermissionType.entries, key = { it.name }) { permType ->
                val currentScope = uiState.policy.toolScopes[permType] ?: PermissionScope.ALWAYS_ASK
                var expanded by remember { mutableStateOf(false) }
                val scopeColor = when (currentScope) {
                    PermissionScope.ALLOW_PROJECT, PermissionScope.ALLOW_TASK -> colors.success
                    PermissionScope.ALWAYS_ASK, PermissionScope.ALLOW_ONCE -> colors.warning
                    PermissionScope.DENY -> colors.error
                }

                GravityCard(onClick = { expanded = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(permType.displayName, style = GravityTypography.bodyMedium, color = colors.onSurface)
                            Text(permType.description, style = GravityTypography.bodySmall, color = colors.textSecondary)
                        }
                        Box {
                            GravityBadge(text = currentScope.displayName, color = scopeColor)
                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                containerColor = colors.surfaceElevated,
                            ) {
                                PermissionScope.entries.forEach { scope ->
                                    DropdownMenuItem(
                                        text = { Text(scope.displayName, color = colors.onSurface) },
                                        onClick = {
                                            expanded = false
                                            viewModel.setToolScope(permType, scope)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Approval audit log", style = GravityTypography.labelLarge, color = colors.onSurface)
                Spacer(Modifier.height(6.dp))
                GravityCard {
                    if (uiState.auditEvents.isEmpty()) {
                        Text("No permission events recorded yet.", style = GravityTypography.bodySmall, color = colors.textMuted)
                    } else {
                        uiState.auditEvents.take(10).forEachIndexed { idx, event ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(event.actionSummary, style = GravityTypography.monoSmall, color = colors.onSurface)
                                Text(event.decision, style = GravityTypography.monoSmall, color = colors.electricBlue)
                            }
                            if (idx < uiState.auditEvents.take(10).lastIndex) {
                                HorizontalDivider(color = colors.border)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
