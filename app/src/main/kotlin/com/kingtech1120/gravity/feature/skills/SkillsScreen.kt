package com.kingtech1120.gravity.feature.skills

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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.agent.BuiltInSkillsCatalog
import com.kingtech1120.gravity.core.agent.SkillParser
import com.kingtech1120.gravity.core.database.MemoryAndSkillRepository
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravitySwitch
import com.kingtech1120.gravity.core.designsystem.components.GravityTextField
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.SkillCategory
import com.kingtech1120.gravity.core.model.SkillMetadata
import com.kingtech1120.gravity.core.model.SkillSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class SkillsViewModel @Inject constructor(
    private val repository: MemoryAndSkillRepository,
) : ViewModel() {

    val skills: StateFlow<List<SkillMetadata>> = repository.observeSkills()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repository.observeSkills().collect { existing ->
                if (existing.isEmpty()) {
                    BuiltInSkillsCatalog.starterSkills.forEach { repository.saveSkill(it) }
                }
                return@collect
            }
        }
    }

    fun toggleSkill(skill: SkillMetadata) {
        viewModelScope.launch { repository.saveSkill(skill.copy(isEnabled = !skill.isEnabled)) }
    }

    fun createCustomSkill(name: String, description: String, instructions: String) {
        if (name.isBlank() || instructions.isBlank()) return
        viewModelScope.launch {
            repository.saveSkill(
                SkillMetadata(
                    id = "custom-${UUID.randomUUID()}",
                    name = name.trim(),
                    description = description.trim().ifBlank { "Custom skill" },
                    instructions = instructions.trim(),
                    version = "1.0.0",
                    category = SkillCategory.GENERAL,
                    source = SkillSource.CUSTOM,
                    isEnabled = true,
                    isBuiltIn = false,
                ),
            )
        }
    }

    fun importSkillMarkdown(rawMarkdown: String): String? {
        val parsed = SkillParser.parseMarkdownSkill(rawMarkdown, source = SkillSource.IMPORTED_UNTRUSTED)
        return parsed.fold(
            onSuccess = { skill ->
                viewModelScope.launch { repository.saveSkill(skill) }
                null
            },
            onFailure = { it.message ?: "Invalid SKILL.md format" },
        )
    }

    fun deleteSkill(id: String) {
        viewModelScope.launch { repository.deleteSkill(id) }
    }
}

@Composable
fun SkillsLibraryScreen(
    onBack: () -> Unit,
    viewModel: SkillsViewModel = hiltViewModel(),
) {
    val skills by viewModel.skills.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    val clipboard = LocalClipboardManager.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = "Skills library",
            subtitle = "${skills.count { it.isEnabled }} active • SKILL.md compatible",
            onBack = onBack,
            actions = {
                GravityButton(text = "Import", icon = Icons.Default.UploadFile, isPrimary = false, onClick = { showImportDialog = true })
                GravityButton(text = "New", icon = Icons.Default.Add, onClick = { showCreateDialog = true })
            },
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(skills, key = { it.id }) { skill ->
                val sourceColor = when (skill.source) {
                    SkillSource.BUILT_IN -> colors.electricBlue
                    SkillSource.CUSTOM -> colors.success
                    SkillSource.IMPORTED_UNTRUSTED -> colors.warning
                }
                GravityCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(skill.name, style = GravityTypography.labelLarge, color = colors.onSurface)
                            Text("${skill.category.displayName} • v${skill.version}", style = GravityTypography.monoSmall, color = colors.textMuted)
                        }
                        GravitySwitch(checked = skill.isEnabled, onCheckedChange = { viewModel.toggleSkill(skill) })
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(skill.description, style = GravityTypography.bodySmall, color = colors.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GravityBadge(text = skill.source.displayName, color = sourceColor)
                        Row {
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(SkillParser.exportToMarkdown(skill))) },
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Export SKILL.md", tint = colors.textSecondary)
                            }
                            if (!skill.isBuiltIn) {
                                IconButton(onClick = { viewModel.deleteSkill(skill.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete skill", tint = colors.error)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var instructions by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Create custom skill", style = GravityTypography.headlineSmall, color = colors.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GravityTextField(value = name, onValueChange = { name = it }, placeholder = "Skill name")
                    GravityTextField(value = desc, onValueChange = { desc = it }, placeholder = "Short description")
                    GravityTextField(value = instructions, onValueChange = { instructions = it }, placeholder = "Markdown instructions", singleLine = false)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createCustomSkill(name, desc, instructions)
                        showCreateDialog = false
                    },
                ) { Text("Create", color = colors.electricBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            },
        )
    }

    if (showImportDialog) {
        var markdown by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Import SKILL.md", style = GravityTypography.headlineSmall, color = colors.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Imported skills are marked untrusted and cannot grant permissions.",
                        style = GravityTypography.bodySmall,
                        color = colors.warning,
                    )
                    GravityTextField(value = markdown, onValueChange = { markdown = it }, placeholder = "Paste SKILL.md contents...", singleLine = false)
                    importError?.let { Text(it, style = GravityTypography.bodySmall, color = colors.error) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val err = viewModel.importSkillMarkdown(markdown)
                        if (err == null) {
                            importError = null
                            showImportDialog = false
                        } else {
                            importError = err
                        }
                    },
                ) { Text("Import", color = colors.electricBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            },
        )
    }
}
