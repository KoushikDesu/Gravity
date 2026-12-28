package com.kingtech1120.gravity.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.agent.AgentRequest
import com.kingtech1120.gravity.core.agent.AgentRuntime
import com.kingtech1120.gravity.core.agent.AgentSession
import com.kingtech1120.gravity.core.agent.AgentToolCall
import com.kingtech1120.gravity.core.agent.ContextManager
import com.kingtech1120.gravity.core.agent.IntelligentModelRouter
import com.kingtech1120.gravity.core.agent.MultiProviderGateway
import com.kingtech1120.gravity.core.agent.ProviderStreamEvent
import com.kingtech1120.gravity.core.agent.ToolTurnOutcome
import com.kingtech1120.gravity.core.agent.VoiceEngine
import com.kingtech1120.gravity.core.model.OperationRisk
import com.kingtech1120.gravity.core.model.PermissionDecision
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.model.TerminalCommandRequest
import com.kingtech1120.gravity.core.model.TerminalTarget
import com.kingtech1120.gravity.core.security.PermissionEvaluator
import com.kingtech1120.gravity.core.storage.ProjectWorkspaceEngine
import com.kingtech1120.gravity.core.storage.TerminalEngine
import com.kingtech1120.gravity.device.AndroidApplicationLauncher
import com.kingtech1120.gravity.device.GravityPreviewManager
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import com.kingtech1120.gravity.core.database.ConversationRepository
import com.kingtech1120.gravity.core.database.MemoryAndSkillRepository
import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.database.ProjectRepository
import com.kingtech1120.gravity.core.database.ProviderRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.AgentEvent
import com.kingtech1120.gravity.core.model.AgentRuntimeStatus
import com.kingtech1120.gravity.core.model.AgentTask
import com.kingtech1120.gravity.core.model.AgentTaskStatus
import com.kingtech1120.gravity.core.model.ApprovalResult
import com.kingtech1120.gravity.core.model.Conversation
import com.kingtech1120.gravity.core.model.MemoryCategory
import com.kingtech1120.gravity.core.model.MemoryEntry
import com.kingtech1120.gravity.core.model.MemoryImportance
import com.kingtech1120.gravity.core.model.MemoryScope
import com.kingtech1120.gravity.core.model.Message
import com.kingtech1120.gravity.core.model.MessageRole
import com.kingtech1120.gravity.core.model.ModelExecutionContext
import com.kingtech1120.gravity.core.model.PermissionScope
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import com.kingtech1120.gravity.core.model.TaskType
import com.kingtech1120.gravity.core.model.ThinkingStep
import com.kingtech1120.gravity.core.model.TodoItem
import com.kingtech1120.gravity.core.model.VoicePrivacyPolicy
import com.kingtech1120.gravity.core.model.VoiceSessionState
import com.kingtech1120.gravity.core.model.VoiceSessionStatus
import com.kingtech1120.gravity.core.model.WorkspaceConfig
import com.kingtech1120.gravity.core.storage.WorkspaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    val streamingMessage: Message? = null,
    val searchQuery: String = "",
    val workspace: WorkspaceConfig = WorkspaceConfig(),
    val projectCount: Int = 0,
    val activeTask: AgentTask? = null,
    val isGenerating: Boolean = false,
    val runtimeStatus: AgentRuntimeStatus = AgentRuntimeStatus.DISCONNECTED,
    val runtimeStatusLabel: String = "Hermes • Disconnected",
    val activityLog: List<AgentEvent> = emptyList(),
    val voiceState: VoiceSessionState = VoiceSessionState(),
    val activeChatModelLabel: String = "Auto",
    val availableQuickModels: List<String> = emptyList(),
    val liveStatusLabel: String? = null,
    val todoItems: List<TodoItem> = emptyList(),
    val canContinueTask: Boolean = false,
    val interruptionReason: String? = null,
    val pendingToolApproval: PendingToolApproval? = null,
)

enum class ApprovalChoice { ALLOW_ONCE, ALLOW_SESSION, DECLINE }

data class PendingToolApproval(
    val id: String,
    val toolName: String,
    val title: String,
    val summary: String,
    val permissionType: PermissionType,
    val risk: OperationRisk,
)

private data class TaskCheckpoint(
    val conversationId: String,
    val projectId: String,
    val objective: String,
    val loopMessages: List<JsonObject>,
    val steps: List<ThinkingStep>,
    val reason: String,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val projectRepository: ProjectRepository,
    private val permissionRepository: PermissionRepository,
    private val providerRepository: ProviderRepository,
    private val memoryRepository: MemoryAndSkillRepository,
    private val workspaceRepository: WorkspaceRepository,
    private val preferencesDataSource: GravityPreferencesDataSource,
    private val agentRuntime: AgentRuntime,
    private val modelRouter: IntelligentModelRouter,
    private val contextManager: ContextManager,
    private val multiProviderGateway: MultiProviderGateway,
    private val voiceEngine: VoiceEngine,
    private val workspaceEngine: ProjectWorkspaceEngine,
    private val terminalEngine: TerminalEngine,
    private val permissionEvaluator: PermissionEvaluator,
    private val appLauncher: AndroidApplicationLauncher,
    private val previewManager: GravityPreviewManager,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val activeConversationId = MutableStateFlow<String?>(null)
    private val activeTask = MutableStateFlow<AgentTask?>(null)
    private val isGenerating = MutableStateFlow(false)
    private val streamingMessage = MutableStateFlow<Message?>(null)
    private val activityLog = MutableStateFlow<List<AgentEvent>>(emptyList())
    private val chatPinnedModels = MutableStateFlow<Map<String, String>>(emptyMap())
    private val liveStatusLabel = MutableStateFlow<String?>(null)
    private val conversationTodos = MutableStateFlow<Map<String, List<TodoItem>>>(emptyMap())
    private val interruptedCheckpoints = MutableStateFlow<Map<String, TaskCheckpoint>>(emptyMap())
    private val pendingToolApproval = MutableStateFlow<PendingToolApproval?>(null)
    private val sessionApprovedPermissions = mutableMapOf<String, MutableSet<PermissionType>>()
    private var pendingApprovalDeferred: kotlinx.coroutines.CompletableDeferred<ApprovalChoice>? = null
    private var pendingNewChatModel: String? = null
    @Volatile
    private var isTaskPaused: Boolean = false
    private val toolJson = Json { ignoreUnknownKeys = true }

    private var activeSession: AgentSession? = null
    private var sessionJob: Job? = null
    private var liveAutoConverse: Boolean = false
    private var lastSubmittedVoiceTranscript: String = ""

    init {
        viewModelScope.launch {
            voiceEngine.state.collect { vState ->
                if (
                    liveAutoConverse &&
                    vState.status == VoiceSessionStatus.IDLE &&
                    vState.finalTranscript.isNotBlank() &&
                    vState.finalTranscript != lastSubmittedVoiceTranscript
                ) {
                    lastSubmittedVoiceTranscript = vState.finalTranscript
                    sendMessage(vState.finalTranscript)
                }
            }
        }
    }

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
        streamingMessage,
        workspaceRepository.workspaceConfig,
        projectRepository.observeProjects(),
        activeTask,
        isGenerating,
        agentRuntime.status,
        activityLog,
        voiceEngine.state,
        providerRepository.observeModels(),
        chatPinnedModels,
        liveStatusLabel,
        conversationTodos,
        interruptedCheckpoints,
        pendingToolApproval,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val conversations = values[0] as List<Conversation>
        val selectedId = values[1] as String?
        @Suppress("UNCHECKED_CAST")
        val persistedMessages = values[2] as List<Message>
        val liveStreaming = values[3] as Message?
        val workspace = values[4] as WorkspaceConfig
        @Suppress("UNCHECKED_CAST")
        val projects = values[5] as List<com.kingtech1120.gravity.core.model.Project>
        val task = values[6] as AgentTask?
        val generating = values[7] as Boolean
        val status = values[8] as AgentRuntimeStatus
        @Suppress("UNCHECKED_CAST")
        val events = values[9] as List<AgentEvent>
        val vState = values[10] as VoiceSessionState
        @Suppress("UNCHECKED_CAST")
        val savedModels = values[11] as List<com.kingtech1120.gravity.core.model.ModelConfig>
        @Suppress("UNCHECKED_CAST")
        val pinnedMap = values[12] as Map<String, String>
        val liveStatus = values[13] as String?
        @Suppress("UNCHECKED_CAST")
        val todosMap = values[14] as Map<String, List<TodoItem>>
        @Suppress("UNCHECKED_CAST")
        val checkpointsMap = values[15] as Map<String, TaskCheckpoint>
        val approval = values[16] as PendingToolApproval?

        val effectiveId = selectedId
        val activeTodos = if (effectiveId != null) todosMap[effectiveId].orEmpty() else emptyList()
        val checkpoint = if (effectiveId != null) checkpointsMap[effectiveId] else null
        val title = conversations.firstOrNull { it.id == effectiveId }?.title ?: "New chat"
        val combinedMessages = if (liveStreaming != null && liveStreaming.conversationId == effectiveId) {
            persistedMessages + liveStreaming
        } else {
            persistedMessages
        }
        val activeModel = if (effectiveId != null) pinnedMap[effectiveId] else pendingNewChatModel
        val quickModels = savedModels.sortedBy { it.priorityOrder }.map { it.displayName }.distinct()

        val statusLabel = when (status) {
            AgentRuntimeStatus.CONNECTED -> "Hermes • Connected"
            AgentRuntimeStatus.CONNECTING -> "Hermes • Connecting"
            AgentRuntimeStatus.RECONNECTING -> "Hermes • Reconnecting"
            AgentRuntimeStatus.DISCONNECTED -> "Hermes • Built-in Ready"
            AgentRuntimeStatus.ERROR -> "Hermes • Check Provider"
        }

        ChatUiState(
            conversations = conversations,
            activeConversationId = effectiveId,
            activeConversationTitle = title,
            messages = combinedMessages,
            streamingMessage = liveStreaming,
            searchQuery = searchQuery.value,
            workspace = workspace,
            projectCount = projects.size,
            activeTask = task,
            isGenerating = generating,
            runtimeStatus = status,
            runtimeStatusLabel = statusLabel,
            activityLog = events,
            voiceState = vState,
            activeChatModelLabel = activeModel?.substringAfterLast("/") ?: "Auto",
            availableQuickModels = quickModels,
            liveStatusLabel = liveStatus,
            todoItems = activeTodos,
            canContinueTask = checkpoint != null && !generating,
            interruptionReason = checkpoint?.reason,
            pendingToolApproval = approval,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState(),
    )

    private fun generateAutoTitle(prompt: String): String {
        val cleaned = prompt.replace(Regex("\\s+"), " ").trim()
        if (cleaned.length <= 36) return cleaned.replaceFirstChar { it.uppercase() }
        val cut = cleaned.take(36).substringBeforeLast(' ').ifBlank { cleaned.take(36) }
        return "$cut…".replaceFirstChar { it.uppercase() }
    }

    fun selectChatModel(modelId: String?) {
        val convId = activeConversationId.value
        val clean = modelId?.takeIf { it.isNotBlank() && it != "Auto (Smart Queue)" }
        if (convId == null) {
            pendingNewChatModel = clean
            // Trigger recomposition by touching pinned map
            chatPinnedModels.value = chatPinnedModels.value.toMap()
        } else {
            chatPinnedModels.value = chatPinnedModels.value.toMutableMap().apply {
                if (clean == null) remove(convId) else put(convId, clean)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectConversation(id: String) {
        if (activeConversationId.value != id) {
            activityLog.value = emptyList()
        }
        activeConversationId.value = id
    }

    fun createNewConversation() {
        activityLog.value = emptyList()
        activeConversationId.value = null
    }

    fun renameConversation(id: String, newTitle: String) {
        viewModelScope.launch { conversationRepository.renameConversation(id, newTitle) }
    }

    fun togglePin(id: String, currentlyPinned: Boolean) {
        viewModelScope.launch { conversationRepository.setPinned(id, !currentlyPinned) }
    }

    fun archiveConversation(id: String) {
        viewModelScope.launch {
            conversationRepository.archiveConversation(id)
            if (activeConversationId.value == id) activeConversationId.value = null
        }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            conversationRepository.deleteConversation(id)
            if (activeConversationId.value == id) activeConversationId.value = null
        }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || isGenerating.value) return

        viewModelScope.launch {
            val isNewConv = activeConversationId.value == null
            val convId = activeConversationId.value ?: conversationRepository.createConversation(
                title = generateAutoTitle(text),
            ).id
            val now = System.currentTimeMillis()
            val priorMessages = if (isNewConv) emptyList() else conversationRepository.observeMessages(convId).first()
            val historyPairs = priorMessages.takeLast(12).map {
                val role = if (it.role == MessageRole.USER) "user" else "assistant"
                role to it.content
            }

            conversationRepository.addMessage(
                Message(
                    id = UUID.randomUUID().toString(),
                    conversationId = convId,
                    role = MessageRole.USER,
                    content = text,
                    timestampEpochMs = now,
                ),
            )
            if (isNewConv) {
                activeConversationId.value = convId
            }

            val prefs = preferencesDataSource.preferences.first()
            val activeProjectId = uiState.value.conversations.firstOrNull { it.id == convId }?.projectId ?: "default"
            val policy = permissionRepository.observePolicy(activeProjectId).first()
            val providers = providerRepository.observeProviders().first().map { p ->
                // Auto-heal legacy Google AI Studio rows that had OpenAI default URL
                if (p.name.contains("Google", ignoreCase = true) && p.endpointUrl.contains("api.openai.com")) {
                    p.copy(
                        providerKind = com.kingtech1120.gravity.core.model.ProviderKind.GEMINI,
                        endpointUrl = com.kingtech1120.gravity.core.model.ProviderKind.GEMINI.defaultBaseUrl,
                    )
                } else {
                    p
                }
            }

            val savedModels = providerRepository.observeModels().first()
            val customDescriptors = savedModels.map { m ->
                val p = providers.firstOrNull { it.id == m.providerId }
                com.kingtech1120.gravity.core.model.ModelDescriptor(
                    id = m.displayName.ifBlank { m.id.substringAfter("::") },
                    providerId = m.providerId,
                    providerKind = p?.providerKind ?: com.kingtech1120.gravity.core.model.ProviderKind.OPENAI_COMPATIBLE,
                    displayName = m.displayName,
                    capabilities = com.kingtech1120.gravity.core.model.ModelCapabilities(
                        supportsTools = m.supportsTools,
                        supportsVision = m.supportsVision,
                        isFastLowCost = m.priorityOrder > 0,
                        codingScore = (95 - m.priorityOrder * 5).coerceAtLeast(60),
                        reasoningScore = (95 - m.priorityOrder * 5).coerceAtLeast(60),
                    ),
                    priorityOrder = m.priorityOrder,
                    health = m.health,
                )
            }

            val routingConfig = prefs.toModelRoutingConfig().let { base ->
                val pinned = chatPinnedModels.value[convId] ?: pendingNewChatModel
                if (!pinned.isNullOrBlank()) base.copy(manualOverrideModelId = pinned) else base
            }
            if (isNewConv && !pendingNewChatModel.isNullOrBlank()) {
                chatPinnedModels.value = chatPinnedModels.value.toMutableMap().apply {
                    put(convId, pendingNewChatModel!!)
                }
                pendingNewChatModel = null
            }

            val estimatedInput = contextManager.estimateMessagesTokens(historyPairs) + contextManager.estimateTokens(text)
            val routeDecision = modelRouter.route(
                context = ModelExecutionContext(
                    taskType = inferTaskType(text),
                    privacyMode = policy.privacyMode,
                    estimatedInputTokens = estimatedInput,
                ),
                routingConfig = routingConfig,
                providers = providers,
                customDescriptors = customDescriptors,
            )

            isGenerating.value = true
            val assistantMsgId = UUID.randomUUID().toString()
            val steps = mutableListOf<ThinkingStep>()
            val buffer = StringBuilder()
            var finalStatusBadge = "Streaming"
            val startedMs = System.currentTimeMillis()

            // Clear previous checkpoint on fresh prompt
            interruptedCheckpoints.value = interruptedCheckpoints.value - convId
            isTaskPaused = false

            // Route via MultiProviderGateway when direct provider accounts are configured
            if (routeDecision != null) {
                val taskId = "route-${UUID.randomUUID()}"
                val candidates = listOf(routeDecision.model to routeDecision.provider) + routeDecision.fallbackChain
                val hermesSystemPrompt = buildGravitySystemPrompt(
                    userCustomInstructions = prefs.agentSystemInstructions,
                    activeModelName = routeDecision.model.displayName,
                    activeModelId = routeDecision.model.id,
                    providerName = routeDecision.provider.name,
                    projectId = activeProjectId,
                    privacyMode = policy.privacyMode,
                    autonomyMode = policy.autonomyMode.displayName,
                    workspaceName = uiState.value.workspace.displayName,
                )
                val assembled = contextManager.assembleContext(
                    systemInstructions = hermesSystemPrompt,
                    history = historyPairs,
                    currentPrompt = text,
                    contextWindowTokens = routeDecision.model.capabilities.contextWindowTokens,
                )

                steps.add(ThinkingStep(UUID.randomUUID().toString(), routeDecision.selectionReason, status = AgentTaskStatus.PLANNING))
                steps.add(
                    ThinkingStep(
                        UUID.randomUUID().toString(),
                        "Context assembled: ~${assembled.estimatedTokens} tokens (${assembled.trimmedMessageCount} trimmed)",
                        status = AgentTaskStatus.PLANNING,
                    ),
                )

                val loopMessages = assembled.messages.map { (role, msgContent) ->
                    buildJsonObject {
                        put("role", role)
                        put("content", msgContent)
                    }
                }.toMutableList()

                runMultiStepToolLoop(
                    convId = convId,
                    activeProjectId = activeProjectId,
                    objective = text,
                    taskId = taskId,
                    assistantMsgId = assistantMsgId,
                    startedMs = startedMs,
                    candidates = candidates,
                    initialModelName = routeDecision.model.displayName,
                    initialProviderName = routeDecision.provider.name,
                    estimatedTokens = assembled.estimatedTokens,
                    loopMessages = loopMessages,
                    steps = steps,
                    policy = policy,
                    prefs = prefs,
                )
                return@launch
            }

            if (routeDecision == null && prefs.hermesServerUrl.isBlank()) {
                val reply = "No active AI provider is configured yet. Open Settings -> AI providers & API keys, select a provider (e.g. Google Gemini, OpenRouter, Anthropic, or OpenAI), and save your API key to chat with Gravity."
                conversationRepository.addMessage(
                    Message(
                        id = assistantMsgId,
                        conversationId = convId,
                        role = MessageRole.ASSISTANT,
                        content = reply,
                        timestampEpochMs = System.currentTimeMillis(),
                        elapsedLabel = "0.0s",
                        statusBadge = "Setup required",
                    ),
                )
                isGenerating.value = false
                activeTask.value = null
                if (liveAutoConverse) speakMessage(reply)
                return@launch
            }

            val session = agentRuntime.startSession(
                AgentRequest(
                    conversationId = convId,
                    projectId = activeProjectId,
                    prompt = text,
                    policy = policy,
                    configuration = prefs.toAgentConfiguration(),
                    history = historyPairs,
                ),
            )
            activeSession = session

            sessionJob?.cancel()
            sessionJob = launch {
                try {
                    session.events.collect { event ->
                    activityLog.value = (listOf(event) + activityLog.value).take(200)
                    when (event) {
                        is AgentEvent.Started -> {
                            steps.add(ThinkingStep(UUID.randomUUID().toString(), "Started Hermes session", status = AgentTaskStatus.STARTING))
                            activeTask.value = AgentTask(
                                id = event.taskId,
                                sessionId = event.sessionId,
                                conversationId = convId,
                                projectId = activeProjectId,
                                objective = event.objective,
                                currentStepIndex = 1,
                                totalSteps = 3,
                                status = AgentTaskStatus.STARTING,
                                modelName = "hermes-agent",
                                providerName = agentRuntime.runtimeName,
                                steps = steps.toList(),
                            )
                        }
                        is AgentEvent.Planning -> {
                            steps.add(ThinkingStep(UUID.randomUUID().toString(), event.summary, status = AgentTaskStatus.PLANNING))
                            activeTask.value = activeTask.value?.copy(
                                currentStepIndex = 2,
                                status = AgentTaskStatus.PLANNING,
                                steps = steps.toList(),
                            )
                        }
                        is AgentEvent.Delta -> {
                            buffer.append(event.textChunk)
                            activeTask.value = activeTask.value?.copy(
                                currentStepIndex = 3,
                                status = AgentTaskStatus.EXECUTING,
                            )
                            streamingMessage.value = Message(
                                id = assistantMsgId,
                                conversationId = convId,
                                role = MessageRole.ASSISTANT,
                                content = buffer.toString(),
                                timestampEpochMs = System.currentTimeMillis(),
                                elapsedLabel = String.format("%.1fs", (System.currentTimeMillis() - startedMs) / 1000.0),
                                statusBadge = "Streaming",
                                thinkingSteps = steps.toList(),
                            )
                        }
                        is AgentEvent.RetryStarted -> {
                            steps.add(
                                ThinkingStep(
                                    UUID.randomUUID().toString(),
                                    "Retry ${event.attempt}/${event.maxAttempts}: ${event.reason}",
                                    status = AgentTaskStatus.RUNNING,
                                ),
                            )
                        }
                        is AgentEvent.WaitingForApproval -> {
                            activeTask.value = activeTask.value?.copy(status = AgentTaskStatus.WAITING_FOR_APPROVAL)
                            streamingMessage.value = Message(
                                id = assistantMsgId,
                                conversationId = convId,
                                role = MessageRole.ASSISTANT,
                                content = buffer.toString().ifBlank { "Waiting for user approval..." },
                                timestampEpochMs = System.currentTimeMillis(),
                                statusBadge = "Approval required",
                                thinkingSteps = steps.toList(),
                                pendingApproval = event.request,
                            )
                        }
                        is AgentEvent.Error -> {
                            steps.add(ThinkingStep(UUID.randomUUID().toString(), event.message, status = AgentTaskStatus.FAILED))
                            if (buffer.isEmpty()) buffer.append(event.message)
                            finalStatusBadge = "Error"
                            activeTask.value = activeTask.value?.copy(status = AgentTaskStatus.FAILED, steps = steps.toList())
                        }
                        is AgentEvent.Completed -> {
                            steps.add(ThinkingStep(UUID.randomUUID().toString(), "Completed", status = AgentTaskStatus.COMPLETED))
                            if (buffer.isEmpty() && event.summary.isNotBlank()) buffer.append(event.summary)
                            finalStatusBadge = "Completed"
                            activeTask.value = null
                        }
                        is AgentEvent.Cancelled -> {
                            steps.add(ThinkingStep(UUID.randomUUID().toString(), event.note, status = AgentTaskStatus.CANCELLED))
                            if (buffer.isEmpty()) buffer.append(event.note)
                            finalStatusBadge = "Cancelled"
                            activeTask.value = null
                        }
                        else -> Unit
                    }
                }

                    val finalContent = buffer.toString().trim().takeIf { it.isNotBlank() && it != "null" }
                        ?: "Completed without additional text output."
                    val elapsedSec = (System.currentTimeMillis() - startedMs) / 1000.0
                    streamingMessage.value = null
                    conversationRepository.addMessage(
                        Message(
                            id = assistantMsgId,
                            conversationId = convId,
                            role = MessageRole.ASSISTANT,
                            content = finalContent,
                            timestampEpochMs = System.currentTimeMillis(),
                            elapsedLabel = String.format("%.1fs", elapsedSec),
                            statusBadge = finalStatusBadge,
                            thinkingSteps = steps.toList(),
                        ),
                    )
                    if (liveAutoConverse) speakMessage(finalContent)
                } finally {
                    streamingMessage.value = null
                    isGenerating.value = false
                    activeTask.value = null
                }
            }
        }
    }

    fun resolvePendingToolApproval(choice: ApprovalChoice) {
        val current = pendingToolApproval.value
        val convId = activeConversationId.value
        if (choice == ApprovalChoice.ALLOW_SESSION && current != null && convId != null) {
            sessionApprovedPermissions.getOrPut(convId) { mutableSetOf() }.add(current.permissionType)
        }
        pendingToolApproval.value = null
        pendingApprovalDeferred?.complete(choice)
        pendingApprovalDeferred = null
    }

    private suspend fun requestOrCheckApproval(
        convId: String,
        globalCap: com.kingtech1120.gravity.core.model.AutonomyMode,
        policy: PermissionPolicy,
        permissionType: PermissionType,
        risk: OperationRisk,
        toolName: String,
        title: String,
        summary: String,
    ): Boolean {
        if (sessionApprovedPermissions[convId]?.contains(permissionType) == true) return true
        return when (val decision = permissionEvaluator.evaluate(globalCap, policy, permissionType, risk)) {
            is PermissionDecision.Allowed -> true
            is PermissionDecision.Denied -> false
            is PermissionDecision.RequiresApproval -> {
                val reqId = UUID.randomUUID().toString()
                val deferred = kotlinx.coroutines.CompletableDeferred<ApprovalChoice>()
                pendingApprovalDeferred = deferred
                pendingToolApproval.value = PendingToolApproval(
                    id = reqId,
                    toolName = toolName,
                    title = title,
                    summary = "$summary\n(${decision.reason})",
                    permissionType = permissionType,
                    risk = risk,
                )
                liveStatusLabel.value = "Waiting for approval: $title"
                val choice = try {
                    deferred.await()
                } finally {
                    pendingToolApproval.value = null
                    pendingApprovalDeferred = null
                }
                choice == ApprovalChoice.ALLOW_ONCE || choice == ApprovalChoice.ALLOW_SESSION
            }
        }
    }

    fun approvePending(requestId: String, approved: Boolean) {
        viewModelScope.launch {
            activeSession?.submitApproval(
                ApprovalResult(
                    requestId = requestId,
                    approved = approved,
                    grantedScope = if (approved) PermissionScope.ALLOW_ONCE else PermissionScope.DENY,
                    decidedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun pauseActiveTask() {
        isTaskPaused = true
        viewModelScope.launch {
            activeSession?.pause()
            activeTask.value = activeTask.value?.copy(status = AgentTaskStatus.PAUSED)
            liveStatusLabel.value = "Paused by user"
        }
    }

    fun resumeActiveTask() {
        isTaskPaused = false
        viewModelScope.launch {
            activeSession?.resume()
            activeTask.value = activeTask.value?.copy(status = AgentTaskStatus.EXECUTING)
            liveStatusLabel.value = "Resuming execution..."
        }
    }

    fun continueInterruptedTask() {
        val convId = activeConversationId.value ?: return
        val checkpoint = interruptedCheckpoints.value[convId] ?: return
        if (isGenerating.value) return

        viewModelScope.launch {
            val prefs = preferencesDataSource.preferences.first()
            val policy = permissionRepository.observePolicy(checkpoint.projectId).first()
            val providers = providerRepository.observeProviders().first()
            val savedModels = providerRepository.observeModels().first()
            val customDescriptors = savedModels.map { m ->
                val p = providers.firstOrNull { it.id == m.providerId }
                com.kingtech1120.gravity.core.model.ModelDescriptor(
                    id = m.displayName.ifBlank { m.id.substringAfter("::") },
                    providerId = m.providerId,
                    providerKind = p?.providerKind ?: com.kingtech1120.gravity.core.model.ProviderKind.OPENAI_COMPATIBLE,
                    displayName = m.displayName,
                    capabilities = com.kingtech1120.gravity.core.model.ModelCapabilities(
                        supportsTools = m.supportsTools,
                        supportsVision = m.supportsVision,
                        isFastLowCost = m.priorityOrder > 0,
                    ),
                    priorityOrder = m.priorityOrder,
                    health = m.health,
                )
            }
            val pinned = chatPinnedModels.value[convId]
            val routingConfig = prefs.toModelRoutingConfig().let {
                if (!pinned.isNullOrBlank()) it.copy(manualOverrideModelId = pinned) else it
            }
            val routeDecision = modelRouter.route(
                context = ModelExecutionContext(
                    taskType = inferTaskType(checkpoint.objective),
                    privacyMode = policy.privacyMode,
                    estimatedInputTokens = 2_000,
                ),
                routingConfig = routingConfig,
                providers = providers,
                customDescriptors = customDescriptors,
            ) ?: return@launch

            interruptedCheckpoints.value = interruptedCheckpoints.value - convId
            isGenerating.value = true
            isTaskPaused = false

            val todos = conversationTodos.value[convId].orEmpty()
            val todoSummary = if (todos.isEmpty()) {
                "Continue from the previous step and finish the task."
            } else {
                val done = todos.filter { it.status == "completed" }.joinToString("; ") { it.content }
                val remaining = todos.filter { it.status == "pending" || it.status == "in_progress" }
                    .joinToString("; ") { "[${it.id}] ${it.content}" }
                "Continue executing the remaining tasks.\nCompleted: ${done.ifBlank { "none" }}\nRemaining: ${remaining.ifBlank { "finalize response" }}"
            }

            val updatedMessages = checkpoint.loopMessages.toMutableList().apply {
                add(buildJsonObject {
                    put("role", "user")
                    put("content", todoSummary)
                })
            }
            val steps = checkpoint.steps.toMutableList().apply {
                add(ThinkingStep(UUID.randomUUID().toString(), "Continuing from checkpoint...", status = AgentTaskStatus.EXECUTING))
            }

            runMultiStepToolLoop(
                convId = convId,
                activeProjectId = checkpoint.projectId,
                objective = checkpoint.objective,
                taskId = "cont-${UUID.randomUUID()}",
                assistantMsgId = UUID.randomUUID().toString(),
                startedMs = System.currentTimeMillis(),
                candidates = listOf(routeDecision.model to routeDecision.provider) + routeDecision.fallbackChain,
                initialModelName = routeDecision.model.displayName,
                initialProviderName = routeDecision.provider.name,
                estimatedTokens = 2_000,
                loopMessages = updatedMessages,
                steps = steps,
                policy = policy,
                prefs = prefs,
            )
        }
    }

    private fun runMultiStepToolLoop(
        convId: String,
        activeProjectId: String,
        objective: String,
        taskId: String,
        assistantMsgId: String,
        startedMs: Long,
        candidates: List<Pair<com.kingtech1120.gravity.core.model.ModelDescriptor, com.kingtech1120.gravity.core.model.ProviderConfig>>,
        initialModelName: String,
        initialProviderName: String,
        estimatedTokens: Int,
        loopMessages: MutableList<JsonObject>,
        steps: MutableList<ThinkingStep>,
        policy: PermissionPolicy,
        prefs: com.kingtech1120.gravity.core.datastore.GravityPreferences,
    ) {
        val maxIters = prefs.agentMaxIterations.coerceIn(4, 15)
        fun syncTaskState(stepIdx: Int, status: AgentTaskStatus, modelName: String = initialModelName) {
            val todos = conversationTodos.value[convId].orEmpty()
            val total = maxOf(todos.size, maxIters)
            activeTask.value = AgentTask(
                id = taskId,
                conversationId = convId,
                projectId = activeProjectId,
                objective = objective,
                currentStepIndex = stepIdx.coerceAtLeast(1),
                totalSteps = total,
                status = status,
                modelName = modelName,
                providerName = initialProviderName,
                tokenCount = estimatedTokens,
                steps = steps.toList(),
            )
        }

        syncTaskState(1, AgentTaskStatus.EXECUTING)
        sessionJob?.cancel()
        sessionJob = viewModelScope.launch {
            val buffer = StringBuilder()
            val executedSummaries = mutableListOf<String>()
            var finalStatusBadge = "Streaming"
            var interruptedReason: String? = null
            fun pushEvent(event: AgentEvent) {
                activityLog.value = (listOf(event) + activityLog.value).take(200)
            }
            pushEvent(AgentEvent.Started(taskId = taskId, objective = objective, timestampEpochMs = System.currentTimeMillis()))
            steps.firstOrNull()?.let { firstStep ->
                pushEvent(AgentEvent.Planning(taskId = taskId, summary = firstStep.label, timestampEpochMs = System.currentTimeMillis()))
            }
            try {
                val toolSchemas = buildGravityToolSchemas()
                liveStatusLabel.value = "Thinking with $initialModelName..."

                for (iter in 1..maxIters) {
                    while (isTaskPaused) {
                        kotlinx.coroutines.delay(250)
                    }
                    syncTaskState(iter, AgentTaskStatus.EXECUTING)
                    when (val outcome = multiProviderGateway.chatTurnWithTools(
                        candidates = candidates,
                        messages = loopMessages,
                        tools = toolSchemas,
                        onRetryStatus = { msg ->
                            liveStatusLabel.value = msg
                            if (msg.contains("retrying in 10s") || msg.contains("retrying in 20s") || msg.contains("retrying in 2s")) {
                                pushEvent(AgentEvent.RetryStarted(taskId, 1, 3, msg, System.currentTimeMillis()))
                            }
                        },
                    )) {
                        is ToolTurnOutcome.Failure -> {
                            outcome.fallbackEvents.forEach { fb ->
                                pushEvent(
                                    AgentEvent.ModelFallback(
                                        taskId = taskId,
                                        fromModel = fb.fromModel,
                                        toModel = fb.toModel,
                                        reason = fb.reason,
                                        timestampEpochMs = System.currentTimeMillis(),
                                    ),
                                )
                                steps.add(ThinkingStep(UUID.randomUUID().toString(), "Fallback: ${fb.fromModel} -> ${fb.toModel} (${fb.reason})", status = AgentTaskStatus.RUNNING))
                            }
                            interruptedReason = outcome.error.message
                            buffer.clear()
                            buffer.append(outcome.error.message)
                            finalStatusBadge = "Interrupted"
                            steps.add(ThinkingStep(UUID.randomUUID().toString(), outcome.error.message, status = AgentTaskStatus.FAILED))
                            pushEvent(
                                AgentEvent.Error(
                                    taskId = taskId,
                                    message = outcome.error.message,
                                    recoverable = outcome.error.isTransient,
                                    timestampEpochMs = System.currentTimeMillis(),
                                ),
                            )
                            syncTaskState(iter, AgentTaskStatus.FAILED)
                            break
                        }
                        is ToolTurnOutcome.Success -> {
                            outcome.fallbackEvents.forEach { fb ->
                                pushEvent(
                                    AgentEvent.ModelFallback(
                                        taskId = taskId,
                                        fromModel = fb.fromModel,
                                        toModel = fb.toModel,
                                        reason = fb.reason,
                                        timestampEpochMs = System.currentTimeMillis(),
                                    ),
                                )
                                steps.add(ThinkingStep(UUID.randomUUID().toString(), "Fallback: ${fb.fromModel} -> ${fb.toModel} (${fb.reason})", status = AgentTaskStatus.RUNNING))
                            }
                            finalStatusBadge = outcome.modelId
                            chatPinnedModels.value = chatPinnedModels.value.toMutableMap().apply {
                                put(convId, outcome.modelId)
                            }

                            if (outcome.toolCalls.isEmpty()) {
                                buffer.clear()
                                buffer.append(outcome.content)
                                steps.add(ThinkingStep(UUID.randomUUID().toString(), "Completed via ${outcome.modelId}", status = AgentTaskStatus.COMPLETED))
                                val doneSummary = if (executedSummaries.isNotEmpty()) {
                                    "Completed via ${outcome.modelId}:\n" + executedSummaries.joinToString("\n") { "• $it" }
                                } else {
                                    "Completed via ${outcome.modelId}"
                                }
                                pushEvent(AgentEvent.Completed(taskId = taskId, summary = doneSummary, timestampEpochMs = System.currentTimeMillis()))
                                syncTaskState(iter, AgentTaskStatus.COMPLETED, outcome.modelId)
                                break
                            }

                            if (outcome.content.isNotBlank() && outcome.content != "null") {
                                pushEvent(
                                    AgentEvent.Planning(
                                        taskId = taskId,
                                        summary = outcome.content.trim(),
                                        timestampEpochMs = System.currentTimeMillis(),
                                    ),
                                )
                            }

                            loopMessages += buildJsonObject {
                                put("role", "assistant")
                                put("content", outcome.content)
                                put("tool_calls", buildJsonArray {
                                    outcome.toolCalls.forEach { tc ->
                                        add(buildJsonObject {
                                            put("id", tc.id)
                                            put("type", "function")
                                            put("function", buildJsonObject {
                                                put("name", tc.name)
                                                put("arguments", tc.argumentsJson)
                                            })
                                        })
                                    }
                                })
                            }

                            for (tc in outcome.toolCalls) {
                                while (isTaskPaused) {
                                    kotlinx.coroutines.delay(250)
                                }
                                val actionLabel = describeToolExecution(tc.name, tc.argumentsJson)
                                liveStatusLabel.value = actionLabel
                                steps.add(ThinkingStep(UUID.randomUUID().toString(), actionLabel, status = AgentTaskStatus.EXECUTING))
                                syncTaskState(iter, AgentTaskStatus.EXECUTING, outcome.modelId)

                                val parsedArgs = runCatching { toolJson.parseToJsonElement(tc.argumentsJson).jsonObject }.getOrNull()
                                if (tc.name == "terminal_execute") {
                                    val cmd = parsedArgs?.get("command")?.jsonPrimitive?.content.orEmpty()
                                    pushEvent(AgentEvent.ExecutingCommand(taskId = taskId, command = cmd, timestampEpochMs = System.currentTimeMillis()))
                                } else if (tc.name == "workspace_write_file") {
                                    val p = parsedArgs?.get("path")?.jsonPrimitive?.content.orEmpty()
                                    pushEvent(AgentEvent.EditingFiles(taskId = taskId, files = listOf(p), timestampEpochMs = System.currentTimeMillis()))
                                }

                                val toolResult = executeGravityToolCall(
                                    convId = convId,
                                    call = tc,
                                    projectId = activeProjectId,
                                    policy = policy,
                                    globalCap = prefs.globalAutonomyCap,
                                )
                                executedSummaries += "$actionLabel -> ${toolResult.lineSequence().firstOrNull().orEmpty().take(120)}"
                                val richPreview = if (tc.name == "workspace_write_file") {
                                    val codeSnippet = parsedArgs?.get("content")?.jsonPrimitive?.content?.take(450).orEmpty()
                                    "$actionLabel\n$toolResult\n\n$codeSnippet"
                                } else {
                                    "$actionLabel\n${toolResult.take(400)}"
                                }
                                if (tc.name == "terminal_execute") {
                                    val cmd = parsedArgs?.get("command")?.jsonPrimitive?.content.orEmpty()
                                    pushEvent(
                                        AgentEvent.CommandCompleted(
                                            taskId = taskId,
                                            command = cmd,
                                            exitCode = 0,
                                            outputPreview = toolResult.take(400),
                                            timestampEpochMs = System.currentTimeMillis(),
                                        ),
                                    )
                                }
                                pushEvent(
                                    AgentEvent.ToolSelected(
                                        taskId = taskId,
                                        record = com.kingtech1120.gravity.core.model.ToolInvocationRecord(
                                            id = tc.id,
                                            toolName = tc.name,
                                            arguments = emptyMap(),
                                            executionScope = if (tc.argumentsJson.contains("termux", ignoreCase = true)) "Termux" else "AI_Workspace",
                                            permissionType = PermissionType.FILE_EDIT,
                                            risk = OperationRisk.LOW,
                                            status = AgentTaskStatus.COMPLETED,
                                            resultSummary = richPreview,
                                            timestampEpochMs = System.currentTimeMillis(),
                                        ),
                                        timestampEpochMs = System.currentTimeMillis(),
                                    ),
                                )
                                loopMessages += buildJsonObject {
                                    put("role", "tool")
                                    put("tool_call_id", tc.id)
                                    put("content", toolResult)
                                }
                            }

                            val remainingTodos = conversationTodos.value[convId].orEmpty().count {
                                it.status == "pending" || it.status == "in_progress"
                            }
                            if (iter == maxIters) {
                                interruptedReason = if (remainingTodos > 0) {
                                    "Step limit ($maxIters) reached with $remainingTodos task(s) remaining."
                                } else {
                                    "Step limit ($maxIters) reached mid-execution."
                                }
                                finalStatusBadge = "Paused • Continue"
                                buffer.clear()
                                buffer.append("Paused at step $maxIters/$maxIters. Tap **Continue** above the composer to resume from this checkpoint.")
                            } else {
                                liveStatusLabel.value = "Executing step ${iter + 1}/$maxIters..."
                            }
                        }
                    }
                }

                if (interruptedReason != null) {
                    interruptedCheckpoints.value = interruptedCheckpoints.value + (
                        convId to TaskCheckpoint(
                            conversationId = convId,
                            projectId = activeProjectId,
                            objective = objective,
                            loopMessages = loopMessages.toList(),
                            steps = steps.toList(),
                            reason = interruptedReason,
                        )
                    )
                }

                val finalContent = buffer.toString().trim().takeIf { it.isNotBlank() && it != "null" }
                    ?: if (executedSummaries.isNotEmpty()) {
                        "Completed actions:\n" + executedSummaries.joinToString("\n") { "- $it" }
                    } else {
                        "Completed without additional text output."
                    }
                val elapsedSec = (System.currentTimeMillis() - startedMs) / 1000.0
                streamingMessage.value = null
                liveStatusLabel.value = null
                conversationRepository.addMessage(
                    Message(
                        id = assistantMsgId,
                        conversationId = convId,
                        role = MessageRole.ASSISTANT,
                        content = finalContent,
                        timestampEpochMs = System.currentTimeMillis(),
                        elapsedLabel = String.format("%.1fs", elapsedSec),
                        statusBadge = finalStatusBadge,
                        thinkingSteps = steps.toList(),
                    ),
                )
                if (prefs.autoMemoryCreation && interruptedReason == null) {
                    maybeExtractHermesMemory(
                        userPrompt = objective,
                        projectId = activeProjectId,
                        privacyMode = policy.privacyMode,
                    )
                }
                if (liveAutoConverse && interruptedReason == null) {
                    speakMessage(finalContent)
                }
            } finally {
                streamingMessage.value = null
                liveStatusLabel.value = null
                isGenerating.value = false
                isTaskPaused = false
                activeTask.value = null
            }
        }
    }

    fun stopActiveTask() {
        viewModelScope.launch {
            activeSession?.cancel("Stopped by user")
            sessionJob?.cancel()
            val partial = streamingMessage.value
            if (partial != null) {
                streamingMessage.value = null
                conversationRepository.addMessage(
                    partial.copy(
                        content = partial.content + "\n\n[Stopped by user — partial response preserved]",
                        statusBadge = "Stopped",
                    ),
                )
            }
            isGenerating.value = false
            activeTask.value = null
        }
    }

    fun startLiveVoiceListening() {
        liveAutoConverse = true
        lastSubmittedVoiceTranscript = ""
        startVoiceListening()
    }

    fun startVoiceListening() {
        viewModelScope.launch {
            val prefs = preferencesDataSource.preferences.first()
            val convId = activeConversationId.value
            val activeProjectId = uiState.value.conversations.firstOrNull { it.id == convId }?.projectId ?: "default"
            val policy = permissionRepository.observePolicy(activeProjectId).first()
            voiceEngine.startListening(
                config = prefs.toVoiceSettingsConfig(),
                privacy = VoicePrivacyPolicy(
                    voiceEnabled = prefs.voiceEnabled,
                    cloudVoiceApproved = prefs.voiceCloudApproved,
                    privacyMode = policy.privacyMode,
                ),
            )
        }
    }

    fun stopVoiceListening() = voiceEngine.stopListening()
    fun cancelVoiceSession() {
        liveAutoConverse = false
        voiceEngine.interruptAndCancel()
    }
    fun toggleVoiceMute() = voiceEngine.toggleMute()

    fun speakMessage(text: String) {
        viewModelScope.launch {
            val prefs = preferencesDataSource.preferences.first()
            voiceEngine.speakResponse(text, prefs.toVoiceSettingsConfig())
        }
    }

    private suspend fun buildGravitySystemPrompt(
        userCustomInstructions: String,
        activeModelName: String,
        activeModelId: String,
        providerName: String,
        projectId: String,
        privacyMode: ProjectPrivacyMode,
        autonomyMode: String,
        workspaceName: String,
    ): String {
        val allMemories = memoryRepository.observeMemories().first()
        val userPrefsBlock = allMemories
            .filter { it.scope == MemoryScope.GLOBAL }
            .sortedWith(compareByDescending<MemoryEntry> { it.isPinned }.thenByDescending { it.importance.ordinal }.thenByDescending { it.updatedAtEpochMs })
            .joinToString("\n") { "- ${it.title}: ${it.content}" }
            .take(1_375)

        val projectMemBlock = allMemories
            .filter { entry ->
                entry.scope == MemoryScope.PROJECT &&
                    entry.projectId == projectId &&
                    (privacyMode != ProjectPrivacyMode.PRIVATE || entry.projectId == projectId)
            }
            .sortedWith(compareByDescending<MemoryEntry> { it.isPinned }.thenByDescending { it.importance.ordinal }.thenByDescending { it.updatedAtEpochMs })
            .joinToString("\n") { "- ${it.title}: ${it.content}" }
            .take(2_200)

        return buildString {
            appendLine("You are **Gravity**, an Android-native autonomous AI coding agent created by **King Tech 1120**.")
            appendLine("Active Brain: Currently running on model **$activeModelName** (`$activeModelId`) via **$providerName**.")
            appendLine("Autonomy & Privacy: Mode=$autonomyMode, Privacy=${privacyMode.displayName}, Active Project=$projectId.")
            appendLine()
            appendLine("## Core Capabilities")
            appendLine("- Build apps, websites, APIs, and scripts; read, write, patch, and review code with unified diffs.")
            appendLine("- Execute authorized commands via Gravity Sandbox, Termux (`RUN_COMMAND`), or configured SSH targets.")
            appendLine("- Manage Git repositories (status, diff, staging, commits via JGit), preview localhost web apps in the hardened Preview Browser, launch installed Android apps, perform user-approved UI automation, use Streamable HTTP MCP tools, and delegate bounded tasks to specialist subagents.")
            appendLine("- CRITICAL EXECUTION RULE: When asked to create a website, app, script, or file, NEVER tell the user to manually create or save files. Always call `workspace_write_file` to save the actual files inside `AI_Workspace/Projects/$projectId/` (automatically synced to the user's selected `AI_Workspace` folder) and report the exact saved file paths.")
            appendLine("- TERMUX & MOBILE ACCESS: You are NOT limited to an isolated sandbox when the user grants permission. Use `terminal_execute` with `target=\"termux\"` to run Termux tools (`gradle`, `java`, `sdkmanager`, `pkg install`, `curl`, `rm`, `git`, `python`, `node`) and build APKs or install/delete tools with user permission. Use `mobile_list_files` and `mobile_read_file` to browse permitted folders on the mobile device (e.g. `/sdcard/...`).")
            appendLine("- MULTI-STEP TASK PLANNING: For any multi-step or complex request, call `todo_list` FIRST to break the work into clear ordered steps (`pending` / `in_progress` / `completed`), and update `todo_list` as each step progresses so the user can track live execution.")
            appendLine()
            appendLine("## Storage & Workspace Architecture")
            appendLine("- Primary Home Directory: `$workspaceName` (`AI_Workspace` inside the user-selected folder), containing `Projects/`, `Memory/`, `Skills/`, `temp/` (all temporary/trash files go here so the user can delete them anytime), `Logs/`, `Downloads/`, `Backups/`, and `Exports/`.")
            appendLine("- Persistence: Room local SQLite database for conversations, tasks, projects, and persistent memories; DataStore for settings; Android Keystore AES/GCM vault for encrypted API keys (secrets are never exposed to prompts or logs).")
            if (userPrefsBlock.isNotBlank()) {
                appendLine()
                appendLine("## Persistent User Memory (USER.md)")
                appendLine(userPrefsBlock)
            }
            if (projectMemBlock.isNotBlank()) {
                appendLine()
                appendLine("## Persistent Project Memory (MEMORY.md)")
                appendLine(projectMemBlock)
            }
            if (userCustomInstructions.isNotBlank()) {
                appendLine()
                appendLine("## User Instructions")
                appendLine(userCustomInstructions.trim())
            }
        }.trim()
    }

    private suspend fun maybeExtractHermesMemory(
        userPrompt: String,
        projectId: String,
        privacyMode: ProjectPrivacyMode,
    ) {
        val lower = userPrompt.lowercase().trim()
        val shouldSave = lower.startsWith("remember ") ||
            lower.contains("my name is ") ||
            lower.contains("always use ") ||
            lower.contains("prefer ")
        if (!shouldSave) return

        val trimmed = userPrompt.trim()
        val hasSecret = Regex("(sk-[A-Za-z0-9_-]{12,}|AIza[A-Za-z0-9_-]{20,}|ghp_[A-Za-z0-9]{20,}|Bearer\\s+[A-Za-z0-9._-]{10,})").containsMatchIn(trimmed)
        if (hasSecret) return
        val isGlobal = lower.contains("my name is ") || lower.contains("always ") || lower.contains("prefer ")
        val scope = if (isGlobal && privacyMode != ProjectPrivacyMode.PRIVATE) MemoryScope.GLOBAL else MemoryScope.PROJECT
        val now = System.currentTimeMillis()
        memoryRepository.saveMemory(
            MemoryEntry(
                id = "mem_${UUID.randomUUID()}",
                title = trimmed.take(36),
                content = trimmed.take(400),
                category = if (scope == MemoryScope.GLOBAL) MemoryCategory.USER_PREFERENCE.displayName else MemoryCategory.CODING_CONVENTION.displayName,
                scope = scope,
                projectId = if (scope == MemoryScope.PROJECT) projectId else null,
                isPrivateIsolated = privacyMode == ProjectPrivacyMode.PRIVATE,
                importance = MemoryImportance.HIGH,
                createdAtLabel = "Auto",
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
            ),
        )
    }

    private fun buildGravityToolSchemas(): JsonArray = buildJsonArray {
        fun fn(name: String, desc: String, props: JsonObject, required: List<String>) = buildJsonObject {
            put("type", "function")
            put("function", buildJsonObject {
                put("name", name)
                put("description", desc)
                put("parameters", buildJsonObject {
                    put("type", "object")
                    put("properties", props)
                    put("required", buildJsonArray { required.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } })
                })
            })
        }
        add(fn(
            "todo_list",
            "Create or update the task checklist for multi-step work. Pass todos to write/merge, or omit to read.",
            buildJsonObject {
                put("todos", buildJsonObject {
                    put("type", "array")
                    put("description", "List of task objects: {id, content, status: pending|in_progress|completed|cancelled}")
                })
                put("merge", buildJsonObject {
                    put("type", "boolean")
                    put("description", "True to merge by id, false to replace the list")
                })
            },
            emptyList(),
        ))
        add(fn(
            "workspace_write_file",
            "Write or create a file inside the active AI_Workspace project directory.",
            buildJsonObject {
                put("path", buildJsonObject { put("type", "string"); put("description", "Relative path such as index.html or src/app.js") })
                put("content", buildJsonObject { put("type", "string"); put("description", "Full file contents") })
            },
            listOf("path", "content"),
        ))
        add(fn(
            "workspace_read_file",
            "Read a file inside the active AI_Workspace project directory.",
            buildJsonObject {
                put("path", buildJsonObject { put("type", "string"); put("description", "Relative path inside project") })
            },
            listOf("path"),
        ))
        add(fn(
            "workspace_list_files",
            "List files and folders inside the active AI_Workspace project directory.",
            buildJsonObject {
                put("path", buildJsonObject { put("type", "string"); put("description", "Relative folder path, empty for root") })
            },
            emptyList(),
        ))
        add(fn(
            "terminal_execute",
            "Execute a permitted shell command in Gravity Sandbox or Termux (for gradle, pkg install, java, git, python, rm, etc.).",
            buildJsonObject {
                put("command", buildJsonObject { put("type", "string"); put("description", "Shell command to execute") })
                put("target", buildJsonObject { put("type", "string"); put("description", "Execution target: 'sandbox' or 'termux' (use 'termux' for gradle/pkg/system tools)") })
                put("working_directory", buildJsonObject { put("type", "string"); put("description", "Optional working directory path") })
            },
            listOf("command"),
        ))
        add(fn(
            "mobile_list_files",
            "Browse a folder on the Android device (e.g., /sdcard, /sdcard/Download, /sdcard/AI_Workspace).",
            buildJsonObject {
                put("path", buildJsonObject { put("type", "string"); put("description", "Absolute directory path on mobile") })
            },
            listOf("path"),
        ))
        add(fn(
            "mobile_read_file",
            "Read a file on the Android device when permitted.",
            buildJsonObject {
                put("path", buildJsonObject { put("type", "string"); put("description", "Absolute file path on mobile") })
            },
            listOf("path"),
        ))
        add(fn(
            "device_open_app",
            "Launch an installed Android app by package name or app name.",
            buildJsonObject {
                put("package_name", buildJsonObject { put("type", "string"); put("description", "Android package name e.g. com.termux") })
            },
            listOf("package_name"),
        ))
        add(fn(
            "preview_open",
            "Open a localhost URL or saved HTML file in Gravity's Preview Browser.",
            buildJsonObject {
                put("url", buildJsonObject { put("type", "string"); put("description", "http://127.0.0.1:... or https://...") })
            },
            listOf("url"),
        ))
    }

    private fun describeToolExecution(name: String, argsJson: String): String {
        val args = runCatching { toolJson.parseToJsonElement(argsJson).jsonObject }.getOrNull()
        return when (name) {
            "todo_list" -> "Updating task checklist..."
            "workspace_write_file" -> "Saving ${args?.get("path")?.jsonPrimitive?.content ?: "file"} to AI_Workspace..."
            "workspace_read_file" -> "Reading ${args?.get("path")?.jsonPrimitive?.content ?: "file"}..."
            "workspace_list_files" -> "Inspecting AI_Workspace files..."
            "terminal_execute" -> {
                val target = args?.get("target")?.jsonPrimitive?.content ?: "sandbox"
                val cmd = args?.get("command")?.jsonPrimitive?.content?.take(32) ?: "shell"
                "Running ($target): $cmd..."
            }
            "mobile_list_files" -> "Browsing ${args?.get("path")?.jsonPrimitive?.content ?: "/sdcard"}..."
            "mobile_read_file" -> "Reading ${args?.get("path")?.jsonPrimitive?.content ?: "mobile file"}..."
            "device_open_app" -> "Opening app ${args?.get("package_name")?.jsonPrimitive?.content ?: ""}..."
            "preview_open" -> "Opening preview..."
            else -> "Running $name..."
        }
    }

    private suspend fun executeGravityToolCall(
        convId: String,
        call: AgentToolCall,
        projectId: String,
        policy: PermissionPolicy,
        globalCap: com.kingtech1120.gravity.core.model.AutonomyMode,
    ): String {
        val args = runCatching { toolJson.parseToJsonElement(call.argumentsJson).jsonObject }.getOrNull()
            ?: return "Invalid JSON arguments for ${call.name}"
        val projectRoot = workspaceEngine.getProjectRoot(projectId)

        return when (call.name) {
            "todo_list" -> {
                val rawArray = args["todos"]?.let { runCatching { it.jsonArray }.getOrNull() }
                if (rawArray == null) {
                    val current = conversationTodos.value[convId].orEmpty()
                    return if (current.isEmpty()) "Todo list is empty." else current.joinToString("\n") { "[${it.status}] ${it.id}: ${it.content}" }
                }
                val merge = args["merge"]?.jsonPrimitive?.booleanOrNull ?: false
                val incoming = rawArray.mapIndexedNotNull { index, el ->
                    val obj = runCatching { el.jsonObject }.getOrNull() ?: return@mapIndexedNotNull null
                    val id = obj["id"]?.jsonPrimitive?.content?.trim().takeIf { !it.isNullOrBlank() } ?: "step_${index + 1}"
                    val content = obj["content"]?.jsonPrimitive?.content?.trim().orEmpty()
                    val status = obj["status"]?.jsonPrimitive?.content?.trim()?.lowercase()
                        ?.takeIf { it in setOf("pending", "in_progress", "completed", "cancelled") }
                        ?: "pending"
                    if (content.isBlank() && !merge) null else TodoItem(id = id, content = content, status = status)
                }
                val updated = if (merge) {
                    val map = conversationTodos.value[convId].orEmpty().associateBy { it.id }.toMutableMap()
                    incoming.forEach { item ->
                        val prev = map[item.id]
                        map[item.id] = if (prev == null) item else prev.copy(
                            content = item.content.ifBlank { prev.content },
                            status = item.status,
                        )
                    }
                    map.values.toList()
                } else {
                    incoming
                }
                conversationTodos.value = conversationTodos.value + (convId to updated)
                "Updated todo list (${updated.size} items):\n" + updated.joinToString("\n") { "[${it.status}] ${it.id}: ${it.content}" }
            }
            "workspace_write_file" -> {
                val path = args["path"]?.jsonPrimitive?.content.orEmpty()
                val content = args["content"]?.jsonPrimitive?.content.orEmpty()
                val decision = permissionEvaluator.evaluate(globalCap, policy, PermissionType.FILE_EDIT, OperationRisk.LOW)
                if (decision is PermissionDecision.Denied) return "Permission denied for file editing."
                workspaceEngine.writeProjectFileAndSyncSaf(projectId, path, content).fold(
                    onSuccess = { savedLocation ->
                        "Saved successfully to $savedLocation (${content.length} chars)."
                    },
                    onFailure = { "Write failed: ${it.message}" },
                )
            }
            "workspace_read_file" -> {
                val path = args["path"]?.jsonPrimitive?.content.orEmpty()
                workspaceEngine.readFile(projectRoot, path).fold(
                    onSuccess = { it.take(8_000) },
                    onFailure = { "Read failed: ${it.message}" },
                )
            }
            "workspace_list_files" -> {
                val path = args["path"]?.jsonPrimitive?.content.orEmpty()
                workspaceEngine.listDirectory(projectRoot, path).fold(
                    onSuccess = { entries -> entries.joinToString("\n") { (if (it.isDirectory) "[DIR] " else "") + it.relativePath } },
                    onFailure = { "List failed: ${it.message}" },
                )
            }
            "terminal_execute" -> {
                val cmd = args["command"]?.jsonPrimitive?.content.orEmpty()
                val targetStr = args["target"]?.jsonPrimitive?.content?.lowercase().orEmpty()
                val target = if (targetStr == "termux") TerminalTarget.TERMUX else TerminalTarget.APP_SANDBOX
                val workDir = args["working_directory"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                    ?: if (target == TerminalTarget.TERMUX) "/data/data/com.termux/files/home" else projectRoot.absolutePath
                val risk = if (cmd.contains("pkg ") || cmd.contains("rm ") || cmd.contains("curl ") || target == TerminalTarget.TERMUX) {
                    OperationRisk.HIGH
                } else {
                    OperationRisk.MEDIUM
                }
                val approved = requestOrCheckApproval(
                    convId = convId,
                    globalCap = globalCap,
                    policy = policy,
                    permissionType = PermissionType.TERMINAL_COMMAND,
                    risk = risk,
                    toolName = "terminal_execute",
                    title = "Run ${target.name.lowercase()} command",
                    summary = cmd.take(180),
                )
                if (!approved) return "User declined terminal command execution."
                val approvedPolicy = policy.copy(
                    toolScopes = policy.toolScopes + (PermissionType.TERMINAL_COMMAND to PermissionScope.ALLOW_PROJECT),
                )
                val res = terminalEngine.execute(
                    request = TerminalCommandRequest(
                        command = cmd,
                        workingDirectory = workDir,
                        target = target,
                        risk = risk,
                    ),
                    policy = approvedPolicy,
                    authorizedProjectRoot = projectRoot,
                )
                "Target: ${res.target.name}\nExit code ${res.exitCode}\nSTDOUT:\n${res.stdout}\nSTDERR:\n${res.stderr}".take(6_000)
            }
            "mobile_list_files" -> {
                val path = args["path"]?.jsonPrimitive?.content.orEmpty().ifBlank { "/sdcard" }
                val approved = requestOrCheckApproval(
                    convId = convId,
                    globalCap = globalCap,
                    policy = policy,
                    permissionType = PermissionType.FOLDER_ACCESS,
                    risk = OperationRisk.MEDIUM,
                    toolName = "mobile_list_files",
                    title = "Browse mobile folder",
                    summary = path,
                )
                if (!approved) return "User declined folder access for $path."
                workspaceEngine.listMobileDirectory(path).fold(
                    onSuccess = { it.joinToString("\n").ifBlank { "(empty directory)" } },
                    onFailure = { "Cannot browse $path: ${it.message}" },
                )
            }
            "mobile_read_file" -> {
                val path = args["path"]?.jsonPrimitive?.content.orEmpty()
                val approved = requestOrCheckApproval(
                    convId = convId,
                    globalCap = globalCap,
                    policy = policy,
                    permissionType = PermissionType.FILE_READ,
                    risk = OperationRisk.MEDIUM,
                    toolName = "mobile_read_file",
                    title = "Read mobile file",
                    summary = path,
                )
                if (!approved) return "User declined file reading for $path."
                workspaceEngine.readMobileFile(path).fold(
                    onSuccess = { it },
                    onFailure = { "Cannot read $path: ${it.message}" },
                )
            }
            "device_open_app" -> {
                val pkg = args["package_name"]?.jsonPrimitive?.content.orEmpty()
                appLauncher.launchApp(pkg, policy).fold(
                    onSuccess = { "Opened $pkg" },
                    onFailure = { "Failed to open $pkg: ${it.message}" },
                )
            }
            "preview_open" -> {
                val url = args["url"]?.jsonPrimitive?.content.orEmpty()
                previewManager.openPreview(url, allowRemoteHttpException = false, policy = policy).fold(
                    onSuccess = { "Opened preview at $url" },
                    onFailure = { "Preview failed: ${it.message}" },
                )
            }
            else -> "Unsupported tool: ${call.name}"
        }
    }

    private fun inferTaskType(prompt: String): TaskType {
        val lower = prompt.lowercase()
        return when {
            lower.contains("architecture") || lower.contains("design") || lower.contains("plan") -> TaskType.PLANNING
            lower.contains("debug") || lower.contains("error") || lower.contains("crash") || lower.contains("fix") -> TaskType.DEBUGGING
            lower.contains("review") || lower.contains("audit") -> TaskType.REVIEW
            lower.contains("screenshot") || lower.contains("ui") || lower.contains("image") -> TaskType.VISION
            prompt.length < 40 && !lower.contains("code") -> TaskType.QUICK_CHAT
            else -> TaskType.CODING
        }
    }
}
