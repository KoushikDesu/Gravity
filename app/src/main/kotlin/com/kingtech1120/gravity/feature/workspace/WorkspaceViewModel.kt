package com.kingtech1120.gravity.feature.workspace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.database.ProjectRepository
import com.kingtech1120.gravity.core.model.FileSearchMatch
import com.kingtech1120.gravity.core.model.GitCommitEntry
import com.kingtech1120.gravity.core.model.GitStatusSummary
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.Project
import com.kingtech1120.gravity.core.model.TerminalCommandRequest
import com.kingtech1120.gravity.core.model.TerminalExecutionResult
import com.kingtech1120.gravity.core.model.TerminalTarget
import com.kingtech1120.gravity.core.model.WorkspaceFileNode
import com.kingtech1120.gravity.core.storage.GitEngine
import com.kingtech1120.gravity.core.storage.ProjectWorkspaceEngine
import com.kingtech1120.gravity.core.storage.TerminalEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class WorkspaceEditorUiState(
    val projects: List<Project> = emptyList(),
    val selectedProjectId: String = "default",
    val useTempWorkspace: Boolean = false,
    val currentRelativeDir: String = "",
    val includeHidden: Boolean = false,
    val files: List<WorkspaceFileNode> = emptyList(),
    val searchResults: List<FileSearchMatch> = emptyList(),
    val openFilePath: String? = null,
    val originalContent: String = "",
    val editorContent: String = "",
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
    val hasUnsavedChanges: Boolean = false,
    val unifiedDiff: String = "",
    val terminalTarget: TerminalTarget = TerminalTarget.APP_SANDBOX,
    val terminalHistory: List<TerminalExecutionResult> = emptyList(),
    val gitStatus: GitStatusSummary = GitStatusSummary(isRepository = false),
    val gitCommits: List<GitCommitEntry> = emptyList(),
    val gitDiff: String = "",
    val statusMessage: String? = null,
)

@HiltViewModel
class WorkspaceViewModel @Inject constructor(
    private val workspaceEngine: ProjectWorkspaceEngine,
    private val terminalEngine: TerminalEngine,
    private val gitEngine: GitEngine,
    private val projectRepository: ProjectRepository,
    private val permissionRepository: PermissionRepository,
) : ViewModel() {

    private val internalState = MutableStateFlow(WorkspaceEditorUiState())

    val uiState: StateFlow<WorkspaceEditorUiState> = combine(
        internalState,
        projectRepository.observeProjects(),
    ) { state, projects ->
        state.copy(projects = projects)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkspaceEditorUiState())

    init {
        refreshAll()
    }

    private fun currentRoot(): File {
        val st = internalState.value
        return if (st.useTempWorkspace) {
            workspaceEngine.getTempWorkspaceDir()
        } else {
            workspaceEngine.getProjectRoot(st.selectedProjectId)
        }
    }

    fun selectProject(projectId: String, tempWorkspace: Boolean = false) {
        internalState.value = internalState.value.copy(
            selectedProjectId = projectId,
            useTempWorkspace = tempWorkspace,
            currentRelativeDir = "",
            openFilePath = null,
            editorContent = "",
            originalContent = "",
            hasUnsavedChanges = false,
        )
        refreshAll()
    }

    fun toggleHiddenFiles() {
        internalState.value = internalState.value.copy(includeHidden = !internalState.value.includeHidden)
        refreshFiles()
    }

    fun navigateToDir(relativeDir: String) {
        internalState.value = internalState.value.copy(currentRelativeDir = relativeDir)
        refreshFiles()
    }

    fun navigateUp() {
        val current = internalState.value.currentRelativeDir
        val parent = if (current.contains('/')) current.substringBeforeLast('/') else ""
        navigateToDir(parent)
    }

    fun refreshAll() {
        refreshFiles()
        refreshGit()
    }

    fun refreshFiles() {
        viewModelScope.launch {
            val st = internalState.value
            val result = workspaceEngine.listDirectory(currentRoot(), st.currentRelativeDir, st.includeHidden)
            internalState.value = internalState.value.copy(
                files = result.getOrDefault(emptyList()),
                statusMessage = result.exceptionOrNull()?.message,
            )
        }
    }

    fun searchInProject(query: String) {
        viewModelScope.launch {
            val res = workspaceEngine.searchFiles(currentRoot(), query)
            internalState.value = internalState.value.copy(searchResults = res.getOrDefault(emptyList()))
        }
    }

    fun openFile(relativePath: String) {
        viewModelScope.launch {
            val res = workspaceEngine.readFile(currentRoot(), relativePath)
            res.onSuccess { text ->
                internalState.value = internalState.value.copy(
                    openFilePath = relativePath,
                    originalContent = text,
                    editorContent = text,
                    undoStack = emptyList(),
                    redoStack = emptyList(),
                    hasUnsavedChanges = false,
                    unifiedDiff = "",
                    statusMessage = null,
                )
            }.onFailure { err ->
                internalState.value = internalState.value.copy(statusMessage = err.message)
            }
        }
    }

    fun updateEditorContent(newText: String) {
        val st = internalState.value
        if (newText == st.editorContent) return
        val diff = st.openFilePath?.let { ProjectWorkspaceEngine.generateUnifiedDiff(it, st.originalContent, newText) }.orEmpty()
        internalState.value = st.copy(
            undoStack = (st.undoStack + st.editorContent).takeLast(30),
            redoStack = emptyList(),
            editorContent = newText,
            hasUnsavedChanges = newText != st.originalContent,
            unifiedDiff = diff,
        )
    }

    fun undo() {
        val st = internalState.value
        val prev = st.undoStack.lastOrNull() ?: return
        internalState.value = st.copy(
            undoStack = st.undoStack.dropLast(1),
            redoStack = st.redoStack + st.editorContent,
            editorContent = prev,
            hasUnsavedChanges = prev != st.originalContent,
        )
    }

    fun redo() {
        val st = internalState.value
        val next = st.redoStack.lastOrNull() ?: return
        internalState.value = st.copy(
            undoStack = st.undoStack + st.editorContent,
            redoStack = st.redoStack.dropLast(1),
            editorContent = next,
            hasUnsavedChanges = next != st.originalContent,
        )
    }

    fun replaceAll(find: String, replace: String) {
        if (find.isEmpty()) return
        val updated = internalState.value.editorContent.replace(find, replace)
        updateEditorContent(updated)
    }

    fun saveOpenFile() {
        val st = internalState.value
        val path = st.openFilePath ?: return
        viewModelScope.launch {
            val res = workspaceEngine.writeFileAtomic(currentRoot(), path, st.editorContent)
            res.onSuccess {
                internalState.value = internalState.value.copy(
                    originalContent = st.editorContent,
                    hasUnsavedChanges = false,
                    unifiedDiff = "",
                    statusMessage = "Saved $path",
                )
                refreshAll()
            }.onFailure { err ->
                internalState.value = internalState.value.copy(statusMessage = err.message)
            }
        }
    }

    fun discardChanges() {
        val st = internalState.value
        internalState.value = st.copy(
            editorContent = st.originalContent,
            hasUnsavedChanges = false,
            unifiedDiff = "",
        )
    }

    fun createFile(name: String) {
        if (name.isBlank()) return
        val st = internalState.value
        val rel = if (st.currentRelativeDir.isBlank()) name.trim() else "${st.currentRelativeDir}/${name.trim()}"
        viewModelScope.launch {
            workspaceEngine.writeFileAtomic(currentRoot(), rel, "")
            refreshFiles()
            openFile(rel)
        }
    }

    fun createFolder(name: String) {
        if (name.isBlank()) return
        val st = internalState.value
        val rel = if (st.currentRelativeDir.isBlank()) name.trim() else "${st.currentRelativeDir}/${name.trim()}"
        viewModelScope.launch {
            workspaceEngine.createFolder(currentRoot(), rel)
            refreshFiles()
        }
    }

    fun deleteFile(relativePath: String) {
        viewModelScope.launch {
            workspaceEngine.deletePath(currentRoot(), relativePath)
            if (internalState.value.openFilePath == relativePath) {
                internalState.value = internalState.value.copy(openFilePath = null, editorContent = "", hasUnsavedChanges = false)
            }
            refreshAll()
        }
    }

    fun setTerminalTarget(target: TerminalTarget) {
        internalState.value = internalState.value.copy(terminalTarget = target)
    }

    fun runTerminalCommand(command: String) {
        if (command.isBlank()) return
        viewModelScope.launch {
            val st = internalState.value
            val policy = permissionRepository.observePolicy(st.selectedProjectId).first()
            val result = terminalEngine.execute(
                request = TerminalCommandRequest(
                    command = command.trim(),
                    workingDirectory = st.currentRelativeDir,
                    target = st.terminalTarget,
                ),
                policy = policy,
                authorizedProjectRoot = currentRoot(),
            )
            internalState.value = internalState.value.copy(
                terminalHistory = (listOf(result) + internalState.value.terminalHistory).take(25),
            )
            refreshAll()
        }
    }

    fun refreshGit() {
        viewModelScope.launch {
            val root = currentRoot()
            val status = gitEngine.status(root).getOrDefault(GitStatusSummary(isRepository = false))
            val commits = gitEngine.log(root).getOrDefault(emptyList())
            val diff = gitEngine.diff(root).getOrDefault("")
            internalState.value = internalState.value.copy(
                gitStatus = status,
                gitCommits = commits,
                gitDiff = diff,
            )
        }
    }

    fun initGitRepo() {
        viewModelScope.launch {
            gitEngine.initRepository(currentRoot())
            refreshGit()
        }
    }

    fun stageAllAndCommit(message: String) {
        if (message.isBlank()) return
        viewModelScope.launch {
            val root = currentRoot()
            gitEngine.stageAll(root)
            val res = gitEngine.commit(root, message)
            internalState.value = internalState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { hash -> "Committed $hash" },
                    onFailure = { it.message },
                ),
            )
            refreshGit()
        }
    }
}
