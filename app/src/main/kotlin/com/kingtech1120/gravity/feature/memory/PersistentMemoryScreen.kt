package com.kingtech1120.gravity.feature.memory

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.kingtech1120.gravity.core.database.MemoryAndSkillRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravityEmptyState
import com.kingtech1120.gravity.core.designsystem.components.GravitySwitch
import com.kingtech1120.gravity.core.designsystem.components.GravityTextField
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.MemoryEntry
import com.kingtech1120.gravity.core.model.MemoryImportance
import com.kingtech1120.gravity.core.model.MemoryScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class MemoryUiState(
    val memories: List<MemoryEntry> = emptyList(),
    val autoCreate: Boolean = true,
)

@HiltViewModel
class PersistentMemoryViewModel @Inject constructor(
    private val repository: MemoryAndSkillRepository,
    private val preferencesDataSource: GravityPreferencesDataSource,
) : ViewModel() {
    val uiState: StateFlow<MemoryUiState> = combine(
        repository.observeMemories(),
        preferencesDataSource.preferences,
    ) { memories, prefs ->
        MemoryUiState(memories = memories, autoCreate = prefs.autoMemoryCreation)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MemoryUiState())

    fun setAutoCreate(enabled: Boolean) {
        viewModelScope.launch { preferencesDataSource.setAutoMemoryCreation(enabled) }
    }

    fun addMemory(title: String, content: String, scope: MemoryScope) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            repository.saveMemory(
                MemoryEntry(
                    id = UUID.randomUUID().toString(),
                    title = title.trim(),
                    content = content.trim(),
                    scope = scope,
                    importance = if (scope == MemoryScope.PROJECT) MemoryImportance.ISOLATED else MemoryImportance.NORMAL,
                    category = "Developer note",
                    isPrivateIsolated = scope == MemoryScope.PROJECT,
                    createdAtLabel = "Today",
                    createdAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch { repository.deleteMemory(id) }
    }
}

@Composable
fun PersistentMemoryScreen(
    onBack: () -> Unit,
    viewModel: PersistentMemoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    var selectedScope by remember { mutableStateOf(MemoryScope.GLOBAL) }
    var search by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val visibleMemories = remember(uiState.memories, selectedScope, search) {
        uiState.memories.filter { entry ->
            entry.scope == selectedScope &&
                (search.isBlank() || entry.title.contains(search, ignoreCase = true) || entry.content.contains(search, ignoreCase = true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = "Persistent memory",
            subtitle = "${uiState.memories.size} entries",
            onBack = onBack,
            actions = {
                GravityButton(text = "Add", icon = Icons.Default.Add, onClick = { showAddDialog = true })
            },
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MemoryScope.entries.forEach { scope ->
                    GravityButton(
                        text = scope.displayName,
                        isPrimary = selectedScope == scope,
                        onClick = { selectedScope = scope },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            GravityCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Automatic memory creation", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Text(
                            "Private project memories stay strictly isolated from global memory.",
                            style = GravityTypography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    GravitySwitch(checked = uiState.autoCreate, onCheckedChange = viewModel::setAutoCreate)
                }
            }

            GravityTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = "Search ${selectedScope.displayName.lowercase()} memories...",
                leadingIcon = Icons.Default.Search,
            )
        }

        Spacer(Modifier.height(10.dp))

        if (visibleMemories.isEmpty()) {
            GravityEmptyState(
                title = "No ${selectedScope.displayName.lowercase()} memories",
                subtitle = "Add a note or let Gravity extract preferences once Phase 4 memory indexing is active.",
                icon = Icons.Default.Memory,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visibleMemories, key = { it.id }) { entry ->
                    GravityCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(entry.title, style = GravityTypography.labelLarge, color = colors.onSurface)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GravityBadge(text = entry.importance.displayName)
                                IconButton(onClick = { viewModel.deleteMemory(entry.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete memory", tint = colors.error)
                                }
                            }
                        }
                        Text(entry.content, style = GravityTypography.bodySmall, color = colors.textSecondary)
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Add ${selectedScope.displayName} memory", style = GravityTypography.headlineSmall, color = colors.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GravityTextField(value = title, onValueChange = { title = it }, placeholder = "Title")
                    GravityTextField(value = content, onValueChange = { content = it }, placeholder = "Memory content", singleLine = false)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addMemory(title, content, selectedScope)
                        showAddDialog = false
                    },
                ) {
                    Text("Save", color = colors.electricBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}
