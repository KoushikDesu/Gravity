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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.database.TaskBoardRepository
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravitySwitch
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.AgentExecutionPolicy
import com.kingtech1120.gravity.core.model.AgentRole
import com.kingtech1120.gravity.core.model.BoardTaskItem
import com.kingtech1120.gravity.core.model.BoardTaskStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TaskBoardViewModel @Inject constructor(
    private val repository: TaskBoardRepository,
) : ViewModel() {
    val tasks: StateFlow<List<BoardTaskItem>> = repository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun clearFinished() {
        viewModelScope.launch { repository.clearFinished() }
    }
}

@Composable
fun AgentIntelligenceScreen(
    onBack: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenGlobalInstructions: () -> Unit,
    viewModel: TaskBoardViewModel = hiltViewModel(),
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    var multiAgentMode by remember { mutableStateOf(false) }
    val policy = remember { AgentExecutionPolicy() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = "Agent Intelligence",
            subtitle = "Orchestration, roles & task board",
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
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text("Multi-agent delegation", style = GravityTypography.labelLarge, color = colors.onSurface)
                            Text(
                                "Bounded to ${policy.maxConcurrentAgents} concurrent agents, depth ${policy.maxDelegationDepth}, ${policy.tokenBudget} tok budget.",
                                style = GravityTypography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        GravitySwitch(checked = multiAgentMode, onCheckedChange = { multiAgentMode = it })
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GravityButton(text = "Memory", isPrimary = false, onClick = onOpenMemory)
                    GravityButton(text = "Skills", isPrimary = false, onClick = onOpenSkills)
                    GravityButton(text = "Instructions", isPrimary = false, onClick = onOpenGlobalInstructions)
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Shared task board (${tasks.size})", style = GravityTypography.labelLarge, color = colors.onSurface)
                    if (tasks.isNotEmpty()) {
                        TextButton(onClick = viewModel::clearFinished) {
                            Text("Clear finished", color = colors.electricBlue)
                        }
                    }
                }
            }

            if (tasks.isEmpty()) {
                item {
                    GravityCard {
                        Text(
                            "No delegated tasks on the board. Single-model chat requests run directly without fabricating multi-agent activity.",
                            style = GravityTypography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            } else {
                items(tasks, key = { it.id }) { task ->
                    val statusColor = when (task.status) {
                        BoardTaskStatus.COMPLETED -> colors.success
                        BoardTaskStatus.FAILED, BoardTaskStatus.CANCELLED -> colors.error
                        BoardTaskStatus.WAITING_FOR_APPROVAL -> colors.warning
                        else -> colors.electricBlue
                    }
                    GravityCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(task.title, style = GravityTypography.labelLarge, color = colors.onSurface, modifier = Modifier.weight(1f))
                            GravityBadge(text = task.status.displayName, color = statusColor)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Role: ${task.assignedRole.displayName} • Depth ${task.depth}", style = GravityTypography.monoSmall, color = colors.textMuted)
                        if (task.progressSummary.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(task.progressSummary, style = GravityTypography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }
            }

            item {
                Text("Specialist agent roles", style = GravityTypography.labelLarge, color = colors.onSurface)
            }

            items(AgentRole.entries, key = { it.name }) { role ->
                GravityCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(role.displayName, style = GravityTypography.labelLarge, color = colors.onSurface)
                        GravityBadge(text = role.preferredTaskType.displayName)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(role.summary, style = GravityTypography.bodySmall, color = colors.textSecondary)
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
