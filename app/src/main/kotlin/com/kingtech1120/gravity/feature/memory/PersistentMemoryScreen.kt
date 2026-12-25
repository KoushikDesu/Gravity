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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PushPin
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
import com.kingtech1120.gravity.core.agent.MemoryCompactionManager
import com.kingtech1120.gravity.core.database.MemoryAndSkillRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravityDialog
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
    private val memoryManager: MemoryCompactionManager,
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
            memoryManager.storeMemory(
                MemoryEntry(
                    id = UUID.randomUUID().toString(),
                    title = title.trim(),
                    content = content.trim(),
                    scope = scope,
                    importance = if (scope == MemoryScope.PROJECT) MemoryImportance.ISOLATED else MemoryImportance.NORMAL,
                    category = "Developer note",
                    projectId = if (scope == MemoryScope.PROJECT) "default" else null,
                    isPrivateIsolated = scope == MemoryScope.PROJECT,
                    createdAtLabel = "Today",
                    createdAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun updateMemory(entry: MemoryEntry, newTitle: String, newContent: String) {
        viewModelScope.launch {
            memoryManager.storeMemory(
                entry.copy(
                    title = newTitle.trim().ifEmpty { entry.title },
                    content = newContent.trim().ifEmpty { entry.content },
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun togglePin(entry: MemoryEntry) {
        viewModelScope.launch { repository.setMemoryPinned(entry.id, !entry.isPinned) }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch { repository.deleteMemory(id) }
    }

    fun clearScope(scope: MemoryScope) {
        viewModelScope.launch {
            when (scope) {
                MemoryScope.GLOBAL -> repository.clearGlobalMemories()
                MemoryScope.PROJECT -> repository.clearProjectMemories("default")
                MemoryScope.SESSION -> uiState.value.memories.filter { it.scope == MemoryScope.SESSION }
                    .forEach { repository.deleteMemory(it.id) }
            }
        }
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
    var editingEntry by remember { mutableStateOf<MemoryEntry?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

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
            subtitle = "${uiState.memories.size} entries • Secret-filtered",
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
                            "Private project memories stay isolated. Secrets & tokens are automatically redacted.",
                            style = GravityTypography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    GravitySwitch(checked = uiState.autoCreate, onCheckedChange = viewModel::setAutoCreate)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GravityTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = "Search ${selectedScope.displayName.lowercase()} memories...",
                    leadingIcon = Icons.Default.Search,
                    modifier = Modifier.weight(1f),
                )
                if (visibleMemories.isNotEmpty()) {
                    TextButton(onClick = { showClearConfirm = true }) {
                        Text("Clear", color = colors.error)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (visibleMemories.isEmpty()) {
            GravityEmptyState(
                title = "No ${selectedScope.displayName.lowercase()} memories",
                subtitle = "Store coding conventions, technical decisions, or project notes.",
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
                            Text(entry.title, style = GravityTypography.labelLarge, color = colors.onSurface, modifier = Modifier.weight(1f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                GravityBadge(text = if (entry.isPinned) "Pinned" else entry.importance.displayName)
                                IconButton(onClick = { viewModel.togglePin(entry) }) {
                                    Icon(
                                        Icons.Default.PushPin,
                                        contentDescription = "Pin memory",
                                        tint = if (entry.isPinned) colors.electricBlue else colors.textMuted,
                                    )
                                }
                                IconButton(onClick = { editingEntry = entry }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit memory", tint = colors.textSecondary)
                                }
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

    editingEntry?.let { entry ->
        var title by remember(entry.id) { mutableStateOf(entry.title) }
        var content by remember(entry.id) { mutableStateOf(entry.content) }
        AlertDialog(
            onDismissRequest = { editingEntry = null },
            containerColor = colors.surfaceElevated,
            title = { Text("Edit memory", style = GravityTypography.headlineSmall, color = colors.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GravityTextField(value = title, onValueChange = { title = it }, placeholder = "Title")
                    GravityTextField(value = content, onValueChange = { content = it }, placeholder = "Content", singleLine = false)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateMemory(entry, title, content)
                        editingEntry = null
                    },
                ) {
                    Text("Update", color = colors.electricBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingEntry = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }

    if (showClearConfirm) {
        GravityDialog(
            title = "Clear ${selectedScope.displayName} memories?",
            message = "Delete all ${selectedScope.displayName.lowercase()} memories? This cannot be undone.",
            confirmLabel = "Clear",
            isDestructive = true,
            onConfirm = {
                viewModel.clearScope(selectedScope)
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false },
        )
    }
}
