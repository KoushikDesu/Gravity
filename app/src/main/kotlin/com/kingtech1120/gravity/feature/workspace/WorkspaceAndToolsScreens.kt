package com.kingtech1120.gravity.feature.workspace

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravityIconButton
import com.kingtech1120.gravity.core.designsystem.components.GravityKsBrandMark
import com.kingtech1120.gravity.core.designsystem.components.GravityTextField
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityShapes
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.TerminalTarget

@Composable
fun WorkspaceEditorScreen(
    workspaceName: String,
    workspaceConnected: Boolean,
    initialTab: String = "Files",
    onBack: () -> Unit,
    onOpenWorkspaceSettings: () -> Unit,
    viewModel: WorkspaceViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    var selectedTab by remember { mutableStateOf(initialTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = if (uiState.useTempWorkspace) "temp_workspace" else "Project: ${uiState.selectedProjectId}",
            subtitle = if (uiState.gitStatus.isRepository) "git: ${uiState.gitStatus.currentBranch}" else workspaceName,
            onBack = onBack,
            actions = {
                GravityButton(
                    text = if (uiState.useTempWorkspace) "Projects" else "Temp",
                    isPrimary = false,
                    onClick = { viewModel.selectProject(uiState.selectedProjectId, !uiState.useTempWorkspace) },
                )
            },
        )

        uiState.statusMessage?.let { msg ->
            Text(
                text = msg,
                style = GravityTypography.monoSmall,
                color = colors.electricBlue,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val isTablet = maxWidth >= 720.dp
            if (isTablet) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(modifier = Modifier.width(280.dp).fillMaxHeight()) {
                        FilesExplorerPane(uiState = uiState, viewModel = viewModel, onFileOpened = {})
                    }
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Editor", "Diff", "Terminal", "Git").forEach { tab ->
                                GravityButton(
                                    text = tab,
                                    isPrimary = selectedTab == tab,
                                    onClick = { selectedTab = tab },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        when (selectedTab) {
                            "Diff" -> DiffViewerPane(uiState = uiState)
                            "Terminal" -> TerminalPane(uiState = uiState, viewModel = viewModel)
                            "Git" -> GitPane(uiState = uiState, viewModel = viewModel)
                            else -> CodeEditorPane(uiState = uiState, viewModel = viewModel)
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("Files", "Editor", "Diff", "Terminal", "Git").forEach { tab ->
                            GravityButton(
                                text = tab,
                                isPrimary = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                        when (selectedTab) {
                            "Files" -> FilesExplorerPane(
                                uiState = uiState,
                                viewModel = viewModel,
                                onFileOpened = { selectedTab = "Editor" },
                            )
                            "Editor" -> CodeEditorPane(uiState = uiState, viewModel = viewModel)
                            "Diff" -> DiffViewerPane(uiState = uiState)
                            "Terminal" -> TerminalPane(uiState = uiState, viewModel = viewModel)
                            "Git" -> GitPane(uiState = uiState, viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilesExplorerPane(
    uiState: WorkspaceEditorUiState,
    viewModel: WorkspaceViewModel,
    onFileOpened: () -> Unit,
) {
    val colors = GravityTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (uiState.currentRelativeDir.isNotBlank()) {
                IconButton(onClick = viewModel::navigateUp) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Up directory", tint = colors.onSurface)
                }
            }
            Text(
                text = "/${uiState.currentRelativeDir}",
                style = GravityTypography.monoSmall,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showNewFolderDialog = true }) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = "New folder", tint = colors.electricBlue)
            }
            IconButton(onClick = { showNewFileDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "New file", tint = colors.electricBlue)
            }
        }

        GravityTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                viewModel.searchInProject(it)
            },
            placeholder = "Search file contents...",
            leadingIcon = Icons.Default.Search,
        )

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (searchQuery.isNotBlank()) {
                items(uiState.searchResults) { match ->
                    GravityCard(
                        onClick = {
                            viewModel.openFile(match.relativePath)
                            onFileOpened()
                        },
                    ) {
                        Text("${match.relativePath}:${match.lineNumber}", style = GravityTypography.monoSmall, color = colors.electricBlue)
                        Text(match.linePreview, style = GravityTypography.bodySmall, color = colors.textSecondary)
                    }
                }
            } else {
                items(uiState.files, key = { it.relativePath }) { node ->
                    GravityCard(
                        onClick = {
                            if (node.isDirectory) {
                                viewModel.navigateToDir(node.relativePath)
                            } else {
                                viewModel.openFile(node.relativePath)
                                onFileOpened()
                            }
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (node.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                    contentDescription = null,
                                    tint = if (node.isDirectory) colors.electricBlue else colors.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(node.name, style = GravityTypography.bodyMedium, color = colors.onSurface)
                            }
                            IconButton(onClick = { viewModel.deleteFile(node.relativePath) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colors.error, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewFileDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("New file", style = GravityTypography.headlineSmall, color = colors.onSurface) },
            text = { GravityTextField(value = name, onValueChange = { name = it }, placeholder = "e.g. Main.kt or index.html") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createFile(name)
                        showNewFileDialog = false
                        onFileOpened()
                    },
                ) { Text("Create", color = colors.electricBlue) }
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel", color = colors.textSecondary) } },
        )
    }

    if (showNewFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("New folder", style = GravityTypography.headlineSmall, color = colors.onSurface) },
            text = { GravityTextField(value = name, onValueChange = { name = it }, placeholder = "Folder name") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createFolder(name)
                        showNewFolderDialog = false
                    },
                ) { Text("Create", color = colors.electricBlue) }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel", color = colors.textSecondary) } },
        )
    }
}

@Composable
private fun CodeEditorPane(
    uiState: WorkspaceEditorUiState,
    viewModel: WorkspaceViewModel,
) {
    val colors = GravityTheme.colors
    if (uiState.openFilePath == null) {
        GravityCard {
            Text("Open or create a file from Files to edit code.", style = GravityTypography.bodyMedium, color = colors.textSecondary)
        }
        return
    }

    var showReplace by remember { mutableStateOf(false) }
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = uiState.openFilePath + if (uiState.hasUnsavedChanges) " •" else "",
                style = GravityTypography.monoSmall,
                color = if (uiState.hasUnsavedChanges) colors.warning else colors.electricBlue,
                modifier = Modifier.weight(1f),
            )
            Row {
                IconButton(onClick = viewModel::undo, enabled = uiState.undoStack.isNotEmpty()) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = colors.textSecondary)
                }
                IconButton(onClick = viewModel::redo, enabled = uiState.redoStack.isNotEmpty()) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = colors.textSecondary)
                }
                IconButton(onClick = { showReplace = !showReplace }) {
                    Icon(Icons.Default.Search, contentDescription = "Find & replace", tint = colors.textSecondary)
                }
                IconButton(onClick = viewModel::saveOpenFile, enabled = uiState.hasUnsavedChanges) {
                    Icon(Icons.Default.Save, contentDescription = "Save", tint = colors.electricBlue)
                }
            }
        }

        if (showReplace) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                GravityTextField(value = findText, onValueChange = { findText = it }, placeholder = "Find", modifier = Modifier.weight(1f))
                GravityTextField(value = replaceText, onValueChange = { replaceText = it }, placeholder = "Replace", modifier = Modifier.weight(1f))
                GravityButton(text = "All", onClick = { viewModel.replaceAll(findText, replaceText) })
            }
        }

        val lines = uiState.editorContent.lines()
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = GravityShapes.md,
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
            ) {
                Column(modifier = Modifier.padding(end = 10.dp)) {
                    lines.indices.forEach { idx ->
                        Text(
                            text = "${idx + 1}",
                            style = GravityTypography.monoSmall,
                            color = colors.textMuted,
                        )
                    }
                }
                BasicTextField(
                    value = uiState.editorContent,
                    onValueChange = viewModel::updateEditorContent,
                    textStyle = GravityTypography.monoSmall.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.electricBlue),
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                )
            }
        }

        if (uiState.hasUnsavedChanges) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GravityButton(text = "Discard", isPrimary = false, onClick = viewModel::discardChanges, modifier = Modifier.weight(1f))
                GravityButton(text = "Save", onClick = viewModel::saveOpenFile, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DiffViewerPane(uiState: WorkspaceEditorUiState) {
    val colors = GravityTheme.colors
    val diffText = uiState.unifiedDiff.ifBlank { uiState.gitDiff }
    if (diffText.isBlank()) {
        GravityCard {
            Text("No pending file or Git diffs.", style = GravityTypography.bodyMedium, color = colors.textSecondary)
        }
        return
    }
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = GravityShapes.md,
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
        ) {
            diffText.lines().forEach { line ->
                val lineColor = when {
                    line.startsWith("+") && !line.startsWith("+++") -> colors.success
                    line.startsWith("-") && !line.startsWith("---") -> colors.error
                    line.startsWith("@@") -> colors.electricBlue
                    else -> colors.textSecondary
                }
                Text(line, style = GravityTypography.monoSmall, color = lineColor)
            }
        }
    }
}

@Composable
private fun TerminalPane(
    uiState: WorkspaceEditorUiState,
    viewModel: WorkspaceViewModel,
) {
    val colors = GravityTheme.colors
    var commandInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TerminalTarget.entries.take(3).forEach { target ->
                GravityButton(
                    text = target.name.substringBefore("_"),
                    isPrimary = uiState.terminalTarget == target,
                    onClick = { viewModel.setTerminalTarget(target) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GravityTextField(
                value = commandInput,
                onValueChange = { commandInput = it },
                placeholder = "Enter permitted command...",
                modifier = Modifier.weight(1f),
            )
            GravityIconButton(
                icon = Icons.Default.PlayArrow,
                contentDescription = "Run command",
                onClick = {
                    viewModel.runTerminalCommand(commandInput)
                    commandInput = ""
                },
            )
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(uiState.terminalHistory) { res ->
                GravityCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$ ${res.command}", style = GravityTypography.monoSmall, color = colors.electricBlue)
                        GravityBadge(
                            text = "exit ${res.exitCode}",
                            color = if (res.exitCode == 0) colors.success else colors.error,
                        )
                    }
                    if (res.stdout.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(res.stdout, style = GravityTypography.monoSmall, color = colors.onSurface)
                    }
                    if (res.stderr.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(res.stderr, style = GravityTypography.monoSmall, color = colors.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun GitPane(
    uiState: WorkspaceEditorUiState,
    viewModel: WorkspaceViewModel,
) {
    val colors = GravityTheme.colors
    var commitMessage by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!uiState.gitStatus.isRepository) {
            GravityCard {
                Text("This project is not a Git repository yet.", style = GravityTypography.bodyMedium, color = colors.textSecondary)
                Spacer(Modifier.height(10.dp))
                GravityButton(text = "Initialize Git repository", onClick = viewModel::initGitRepo)
            }
        } else {
            GravityCard {
                Text("Branch: ${uiState.gitStatus.currentBranch}", style = GravityTypography.labelLarge, color = colors.electricBlue)
                Text(
                    "Modified: ${uiState.gitStatus.modifiedFiles.size} • Untracked: ${uiState.gitStatus.untrackedFiles.size}",
                    style = GravityTypography.monoSmall,
                    color = colors.textSecondary,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GravityTextField(
                    value = commitMessage,
                    onValueChange = { commitMessage = it },
                    placeholder = "Commit message...",
                    modifier = Modifier.weight(1f),
                )
                GravityButton(
                    text = "Commit",
                    enabled = commitMessage.isNotBlank(),
                    onClick = {
                        viewModel.stageAllAndCommit(commitMessage)
                        commitMessage = ""
                    },
                )
            }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(uiState.gitCommits) { commit ->
                    GravityCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(commit.message, style = GravityTypography.bodyMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
                            Text(commit.hashShort, style = GravityTypography.monoSmall, color = colors.electricBlue)
                        }
                        Text(commit.author, style = GravityTypography.bodySmall, color = colors.textMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun GravityLiveScreen(
    onBack: () -> Unit,
) {
    val colors = GravityTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.absoluteBlack)
            .safeDrawingPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GravityKsBrandMark(size = 34.dp, isAccentActive = true)
                Column {
                    Text("Gravity Live", style = GravityTypography.labelLarge, color = Color.White)
                    Text("UI Foundation", style = GravityTypography.monoSmall, color = colors.electricBlue)
                }
            }
            GravityBadge(text = "Atlas Voice")
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = colors.electricBlue.copy(alpha = 0.25f),
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(
                    color = colors.electricBlue.copy(alpha = 0.55f),
                    radius = size.minDimension * 0.36f,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            Text("00:00", style = GravityTypography.monoMedium, color = Color.White)
        }

        GravityCard(containerColor = colors.surfaceElevated) {
            Text(
                "Real-time voice streaming and hands-free tool approval are scheduled for a future phase.",
                style = GravityTypography.bodySmall,
                color = colors.textSecondary,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            GravityIconButton(
                icon = Icons.Default.MicOff,
                contentDescription = "Mute placeholder",
                onClick = {},
            )
            GravityIconButton(
                icon = Icons.Default.CallEnd,
                contentDescription = "Exit Gravity Live",
                tint = Color.White,
                containerColor = colors.error,
                borderColor = colors.error,
                onClick = onBack,
            )
        }
    }
}
