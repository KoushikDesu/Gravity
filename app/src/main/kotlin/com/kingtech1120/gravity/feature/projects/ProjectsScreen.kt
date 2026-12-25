package com.kingtech1120.gravity.feature.projects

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.database.ProjectRepository
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravityEmptyState
import com.kingtech1120.gravity.core.designsystem.components.GravityTextField
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.AutonomyMode
import com.kingtech1120.gravity.core.model.Project
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
) : ViewModel() {
    val projects: StateFlow<List<Project>> = projectRepository.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun createProject(name: String, description: String, isPrivate: Boolean) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val clean = name.trim()
            projectRepository.saveProject(
                Project(
                    id = UUID.randomUUID().toString(),
                    name = clean,
                    description = description.trim().ifBlank { "Local project in AI_Workspace" },
                    relativePath = "AI_Workspace/Projects/${clean.lowercase().replace(" ", "-")}",
                    privacyMode = if (isPrivate) ProjectPrivacyMode.PRIVATE else ProjectPrivacyMode.STANDARD,
                    autonomyMode = if (isPrivate) AutonomyMode.PRIVATE else AutonomyMode.STANDARD,
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }
}

@Composable
fun ProjectsDashboardScreen(
    onBack: () -> Unit,
    onOpenProjectPermissions: (String) -> Unit,
    viewModel: ProjectsViewModel = hiltViewModel(),
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = "Projects",
            onBack = onBack,
            actions = {
                GravityButton(
                    text = "New project",
                    icon = Icons.Default.Add,
                    onClick = { showCreateDialog = true },
                )
            },
        )

        if (projects.isEmpty()) {
            GravityEmptyState(
                title = "No projects yet",
                subtitle = "Create a project inside AI_Workspace to configure per-project autonomy and permissions.",
                icon = Icons.Default.Folder,
                actionLabel = "Create project",
                onAction = { showCreateDialog = true },
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(projects, key = { it.id }) { project ->
                    GravityCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(project.name, style = GravityTypography.headlineSmall, color = colors.onSurface)
                            val badgeColor = when (project.autonomyMode) {
                                AutonomyMode.PRIVATE -> colors.electricBlue
                                AutonomyMode.TURBO -> colors.warning
                                AutonomyMode.STANDARD -> colors.success
                            }
                            GravityBadge(text = project.autonomyMode.displayName, color = badgeColor)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(project.relativePath, style = GravityTypography.monoSmall, color = colors.textMuted)
                        Spacer(Modifier.height(8.dp))
                        Text(project.description, style = GravityTypography.bodyMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = colors.border)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${project.currentBranch} • ${project.activeAgentStatus}",
                                style = GravityTypography.monoSmall,
                                color = colors.textSecondary,
                            )
                            GravityButton(
                                text = "Permissions",
                                icon = Icons.Default.Security,
                                isPrimary = false,
                                onClick = { onOpenProjectPermissions(project.id) },
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var isPrivate by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("New project", style = GravityTypography.headlineSmall, color = colors.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GravityTextField(value = name, onValueChange = { name = it }, placeholder = "Project name")
                    GravityTextField(value = desc, onValueChange = { desc = it }, placeholder = "Short description")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GravityButton(
                            text = "Standard",
                            isPrimary = !isPrivate,
                            onClick = { isPrivate = false },
                            modifier = Modifier.weight(1f),
                        )
                        GravityButton(
                            text = "Private",
                            isPrimary = isPrivate,
                            onClick = { isPrivate = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createProject(name, desc, isPrivate)
                        showCreateDialog = false
                    },
                ) {
                    Text("Create", color = colors.electricBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}
