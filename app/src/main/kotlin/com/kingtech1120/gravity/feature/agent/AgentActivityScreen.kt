package com.kingtech1120.gravity.feature.agent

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravityEmptyState
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.AgentTask
import com.kingtech1120.gravity.core.model.AgentTaskStatus

@Composable
fun AgentActivityScreen(
    activeTask: AgentTask?,
    onBack: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
) {
    val colors = GravityTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = "Agent activity",
            subtitle = activeTask?.let { "Gravity Agent • ${it.status.displayName}" } ?: "Idle",
            onBack = onBack,
        )

        if (activeTask == null) {
            GravityEmptyState(
                title = "No active agent task",
                subtitle = "When Gravity executes plans, edits files, or delegates to subagents, live structured events appear here.",
                icon = Icons.Default.Bolt,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    GravityCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Current objective", style = GravityTypography.labelMedium, color = colors.textMuted)
                            Text(
                                "Step ${activeTask.currentStepIndex} of ${activeTask.totalSteps}",
                                style = GravityTypography.monoSmall,
                                color = colors.electricBlue,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(activeTask.objective, style = GravityTypography.headlineSmall, color = colors.onSurface)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Model: ${activeTask.modelName}", style = GravityTypography.monoSmall, color = colors.textSecondary)
                            Text("Tokens: ${activeTask.tokenCount}", style = GravityTypography.monoSmall, color = colors.textSecondary)
                        }
                    }
                }

                items(activeTask.steps, key = { it.id }) { step ->
                    GravityCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(step.label, style = GravityTypography.bodyMedium, color = colors.onSurface)
                            GravityBadge(text = step.status.displayName)
                        }
                        if (step.detail.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(step.detail, style = GravityTypography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GravityButton(
                    text = if (activeTask.status == AgentTaskStatus.PAUSED) "Resume" else "Pause",
                    isPrimary = false,
                    onClick = if (activeTask.status == AgentTaskStatus.PAUSED) onResume else onPause,
                    modifier = Modifier.weight(1f),
                )
                GravityButton(
                    text = "Stop",
                    isDestructive = true,
                    onClick = onStop,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
