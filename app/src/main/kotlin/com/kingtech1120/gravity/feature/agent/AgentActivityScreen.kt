package com.kingtech1120.gravity.feature.agent

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravityEmptyState
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.AgentEvent
import com.kingtech1120.gravity.core.model.AgentTask
import com.kingtech1120.gravity.core.model.AgentTaskStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AgentActivityScreen(
    activeTask: AgentTask?,
    activityLog: List<AgentEvent>,
    onBack: () -> Unit,
    onOpenAgentIntelligence: () -> Unit = {},
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
) {
    val colors = GravityTheme.colors
    var filter by remember { mutableStateOf("All") }

    val filteredEvents = remember(activityLog, filter) {
        when (filter) {
            "Errors" -> activityLog.filterIsInstance<AgentEvent.Error>()
            "Completed" -> activityLog.filterIsInstance<AgentEvent.Completed>()
            "Tools" -> activityLog.filter { it is AgentEvent.ToolSelected || it is AgentEvent.WaitingForApproval }
            else -> activityLog.filterNot { it is AgentEvent.Delta }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = "Agent activity",
            subtitle = activeTask?.let { "Hermes • ${it.status.displayName}" } ?: "${filteredEvents.size} recorded events",
            onBack = onBack,
            actions = {
                GravityButton(text = "Task board", isPrimary = false, onClick = onOpenAgentIntelligence)
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("All", "Errors", "Completed", "Tools").forEach { tab ->
                GravityButton(
                    text = tab,
                    isPrimary = filter == tab,
                    onClick = { filter = tab },
                )
            }
        }

        if (activeTask == null && filteredEvents.isEmpty()) {
            GravityEmptyState(
                title = "No agent activity yet",
                subtitle = "Send a message in chat to view live Hermes session events, tool calls, approvals, and diagnostics.",
                icon = Icons.Default.Bolt,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                activeTask?.let { task ->
                    item(key = "active_task") {
                        GravityCard(borderColor = colors.electricBlue) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Active task", style = GravityTypography.labelMedium, color = colors.electricBlue)
                                Text(
                                    "Step ${task.currentStepIndex}/${task.totalSteps}",
                                    style = GravityTypography.monoSmall,
                                    color = colors.electricBlue,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(task.objective, style = GravityTypography.headlineSmall, color = colors.onSurface)
                            Spacer(Modifier.height(6.dp))
                            Text("Session: ${task.sessionId}", style = GravityTypography.monoSmall, color = colors.textMuted)
                        }
                    }
                }

                items(filteredEvents, key = { "${it.taskId}_${it.timestampEpochMs}_${it::class.simpleName}" }) { event ->
                    val timeStr = remember(event.timestampEpochMs) {
                        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(event.timestampEpochMs))
                    }
                    val (label, summary, badgeColor) = when (event) {
                        is AgentEvent.Started -> Triple("Started", event.objective, colors.electricBlue)
                        is AgentEvent.Planning -> Triple("Planning", event.summary, colors.electricBlue)
                        is AgentEvent.Error -> Triple("Error", event.message, colors.error)
                        is AgentEvent.Completed -> Triple("Completed", event.summary.take(120), colors.success)
                        is AgentEvent.Cancelled -> Triple("Cancelled", event.note, colors.warning)
                        is AgentEvent.RetryStarted -> Triple("Retry ${event.attempt}", event.reason, colors.warning)
                        is AgentEvent.WaitingForApproval -> Triple("Approval", event.request.title, colors.warning)
                        is AgentEvent.ToolSelected -> Triple("Tool", event.record.toolName, colors.electricBlue)
                        else -> Triple(event::class.simpleName ?: "Event", event.taskId, colors.textSecondary)
                    }

                    GravityCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            GravityBadge(text = label, color = badgeColor)
                            Text(timeStr, style = GravityTypography.monoSmall, color = colors.textMuted)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(summary, style = GravityTypography.bodySmall, color = colors.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text("Task: ${event.taskId}", style = GravityTypography.monoSmall, color = colors.textMuted)
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }

            activeTask?.let { task ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GravityButton(
                        text = if (task.status == AgentTaskStatus.PAUSED) "Resume" else "Pause",
                        isPrimary = false,
                        onClick = if (task.status == AgentTaskStatus.PAUSED) onResume else onPause,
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
}
