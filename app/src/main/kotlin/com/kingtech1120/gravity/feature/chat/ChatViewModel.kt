package com.kingtech1120.gravity.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.agent.AgentRequest
import com.kingtech1120.gravity.core.agent.AgentRuntime
import com.kingtech1120.gravity.core.agent.AgentSession
import com.kingtech1120.gravity.core.database.ConversationRepository
import com.kingtech1120.gravity.core.database.ProjectRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.AgentEvent
import com.kingtech1120.gravity.core.model.AgentTask
import com.kingtech1120.gravity.core.model.AgentTaskStatus
import com.kingtech1120.gravity.core.model.Conversation
import com.kingtech1120.gravity.core.model.Message
import com.kingtech1120.gravity.core.model.MessageRole
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.ThinkingStep
import com.kingtech1120.gravity.core.model.WorkspaceConfig
import com.kingtech1120.gravity.core.storage.WorkspaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ChatUiState(
    val conversations: List<Conversation> = emptyList(),
    val activeConversationId: String? = null,
    val activeConversationTitle: String = "Gravity Agent",
    val messages: List<Message> = emptyList(),
    val searchQuery: String = "",
    val workspace: WorkspaceConfig = WorkspaceConfig(),
    val projectCount: Int = 0,
    val activeTask: AgentTask? = null,
    val isGenerating: Boolean = false,
    val runtimeStatusLabel: String = "Foundation • Hermes Pending",
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val projectRepository: ProjectRepository,
    private val workspaceRepository: WorkspaceRepository,
    private val preferencesDataSource: GravityPreferencesDataSource,
    private val agentRuntime: AgentRuntime,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val activeConversationId = MutableStateFlow<String?>(null)
    private val activeTask = MutableStateFlow<AgentTask?>(null)
    private val isGenerating = MutableStateFlow(false)

    private var activeSession: AgentSession? = null
    private var sessionJob: Job? = null

    private val conversationsFlow = searchQuery.flatMapLatest { q ->
        conversationRepository.observeConversations(q)
    }

    private val messagesFlow = activeConversationId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else conversationRepository.observeMessages(id)
    }

    val uiState: StateFlow<ChatUiState> = combine(
        conversationsFlow,
        activeConversationId,
        messagesFlow,
        workspaceRepository.workspaceConfig,
        projectRepository.observeProjects(),
        activeTask,
        isGenerating,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val conversations = values[0] as List<Conversation>
        val selectedId = values[1] as String?
        @Suppress("UNCHECKED_CAST")
        val messages = values[2] as List<Message>
        val workspace = values[3] as WorkspaceConfig
        @Suppress("UNCHECKED_CAST")
        val projects = values[4] as List<com.kingtech1120.gravity.core.model.Project>
        val task = values[5] as AgentTask?
        val generating = values[6] as Boolean

        val effectiveId = selectedId ?: conversations.firstOrNull()?.id
        val title = conversations.firstOrNull { it.id == effectiveId }?.title ?: "Gravity Agent"
        ChatUiState(
            conversations = conversations,
            activeConversationId = effectiveId,
            activeConversationTitle = title,
            messages = messages,
            searchQuery = searchQuery.value,
            workspace = workspace,
            projectCount = projects.size,
            activeTask = task,
            isGenerating = generating,
            runtimeStatusLabel = if (agentRuntime.isConnected) "Auto • Connected" else "Auto • Hermes Pending",
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState(),
    )

    init {
        viewModelScope.launch {
            conversationRepository.observeConversations().collect { list ->
                if (activeConversationId.value == null && list.isNotEmpty()) {
                    activeConversationId.value = list.first().id
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectConversation(id: String) {
        activeConversationId.value = id
    }

    fun createNewConversation() {
        viewModelScope.launch {
            val created = conversationRepository.createConversation("New conversation")
            activeConversationId.value = created.id
        }
    }

    fun renameConversation(id: String, newTitle: String) {
        viewModelScope.launch {
            conversationRepository.renameConversation(id, newTitle)
        }
    }

    fun togglePin(id: String, currentlyPinned: Boolean) {
        viewModelScope.launch {
            conversationRepository.setPinned(id, !currentlyPinned)
        }
    }

    fun archiveConversation(id: String) {
        viewModelScope.launch {
            conversationRepository.archiveConversation(id)
            if (activeConversationId.value == id) {
                activeConversationId.value = null
            }
        }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            conversationRepository.deleteConversation(id)
            if (activeConversationId.value == id) {
                activeConversationId.value = null
            }
        }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || isGenerating.value) return

        viewModelScope.launch {
            val convId = activeConversationId.value ?: conversationRepository.createConversation().id.also {
                activeConversationId.value = it
            }
            val now = System.currentTimeMillis()
            conversationRepository.addMessage(
                Message(
                    id = UUID.randomUUID().toString(),
                    conversationId = convId,
                    role = MessageRole.USER,
                    content = text,
                    timestampEpochMs = now,
                ),
            )

            isGenerating.value = true
            val session = agentRuntime.startSession(
                AgentRequest(
                    conversationId = convId,
                    projectId = null,
                    prompt = text,
                    policy = PermissionPolicy(projectId = "default"),
                ),
            )
            activeSession = session

            val steps = mutableListOf<ThinkingStep>()
            var responseBody = ""
            var statusBadge = "Runtime pending"

            sessionJob?.cancel()
            sessionJob = launch {
                session.events.collect { event ->
                    when (event) {
                        is AgentEvent.Started -> {
                            steps.add(
                                ThinkingStep(
                                    id = UUID.randomUUID().toString(),
                                    label = "Received prompt & checked runtime",
                                    status = AgentTaskStatus.RUNNING,
                                ),
                            )
                            activeTask.value = AgentTask(
                                id = event.taskId,
                                conversationId = convId,
                                projectId = null,
                                objective = event.objective,
                                currentStepIndex = 1,
                                totalSteps = 2,
                                status = AgentTaskStatus.RUNNING,
                                modelName = "Unconfigured",
                                providerName = "Hermes (Pending)",
                                steps = steps.toList(),
                            )
                        }
                        is AgentEvent.Error -> {
                            steps.add(
                                ThinkingStep(
                                    id = UUID.randomUUID().toString(),
                                    label = "Agent runtime not yet connected",
                                    detail = event.message,
                                    status = AgentTaskStatus.FAILED,
                                ),
                            )
                            responseBody = event.message
                            statusBadge = "Phase 2 pending"
                            activeTask.value = activeTask.value?.copy(
                                status = AgentTaskStatus.FAILED,
                                steps = steps.toList(),
                            )
                        }
                        is AgentEvent.Completed -> {
                            responseBody = event.summary
                            statusBadge = "Completed"
                            activeTask.value = null
                        }
                        is AgentEvent.Cancelled -> {
                            responseBody = event.note
                            statusBadge = "Cancelled"
                            activeTask.value = null
                        }
                        else -> Unit
                    }
                }

                conversationRepository.addMessage(
                    Message(
                        id = UUID.randomUUID().toString(),
                        conversationId = convId,
                        role = MessageRole.ASSISTANT,
                        content = responseBody.ifBlank { "Saved locally." },
                        timestampEpochMs = System.currentTimeMillis(),
                        elapsedLabel = "0.1s",
                        statusBadge = statusBadge,
                        thinkingSteps = steps.toList(),
                        isMockOrPlaceholder = !agentRuntime.isConnected,
                    ),
                )
                isGenerating.value = false
            }
        }
    }

    fun pauseActiveTask() {
        viewModelScope.launch {
            activeSession?.pause()
            activeTask.value = activeTask.value?.copy(status = AgentTaskStatus.PAUSED)
        }
    }

    fun resumeActiveTask() {
        viewModelScope.launch {
            activeSession?.resume()
            activeTask.value = activeTask.value?.copy(status = AgentTaskStatus.RUNNING)
        }
    }

    fun stopActiveTask() {
        viewModelScope.launch {
            activeSession?.cancel("Stopped by user")
            sessionJob?.cancel()
            isGenerating.value = false
            activeTask.value = null
        }
    }
}
