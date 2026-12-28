package com.kingtech1120.gravity.feature.chat

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravityEmptyState
import com.kingtech1120.gravity.core.designsystem.components.GravityIconButton
import com.kingtech1120.gravity.core.designsystem.components.GravityKsBrandMark
import com.kingtech1120.gravity.core.designsystem.components.GravityStatusIndicator
import com.kingtech1120.gravity.core.designsystem.theme.GravityShapes
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.AgentTask
import com.kingtech1120.gravity.core.model.AgentTaskStatus
import com.kingtech1120.gravity.core.model.Message
import com.kingtech1120.gravity.core.model.MessageRole
import com.kingtech1120.gravity.core.model.VoiceSessionStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainChatScreen(
    uiState: ChatUiState,
    onOpenDrawer: () -> Unit,
    onOpenKsProfile: () -> Unit,
    onOpenLiveMode: () -> Unit,
    onOpenActivityDetails: () -> Unit,
    onSendMessage: (String) -> Unit,
    onPauseTask: () -> Unit,
    onResumeTask: () -> Unit,
    onStopTask: () -> Unit,
    onContinueTask: () -> Unit = {},
    onResolveApproval: (ApprovalChoice) -> Unit = {},
    onStartVoiceInput: () -> Unit = {},
    onStopVoiceInput: () -> Unit = {},
    onCancelVoiceInput: () -> Unit = {},
    onSelectModel: (String?) -> Unit = {},
    onOpenModelsSettings: () -> Unit = {},
) {
    val colors = GravityTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var composerText by remember { mutableStateOf("") }
    var quotedText by remember { mutableStateOf<String?>(null) }
    var activeSelectionCopy by remember { mutableStateOf<(() -> Unit)?>(null) }
    val parentToolbar = LocalTextToolbar.current
    val selectionAwareToolbar = remember(parentToolbar) {
        object : TextToolbar {
            override val status: TextToolbarStatus
                get() = parentToolbar.status

            override fun showMenu(
                rect: Rect,
                onCopyRequested: (() -> Unit)?,
                onPasteRequested: (() -> Unit)?,
                onCutRequested: (() -> Unit)?,
                onSelectAllRequested: (() -> Unit)?,
            ) {
                activeSelectionCopy = onCopyRequested
                parentToolbar.showMenu(
                    rect = rect,
                    onCopyRequested = onCopyRequested,
                    onPasteRequested = onPasteRequested,
                    onCutRequested = onCutRequested,
                    onSelectAllRequested = onSelectAllRequested,
                )
            }

            override fun hide() {
                activeSelectionCopy = null
                parentToolbar.hide()
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onStartVoiceInput()
    }

    LaunchedEffect(uiState.voiceState.finalTranscript) {
        val transcript = uiState.voiceState.finalTranscript
        if (transcript.isNotBlank()) {
            composerText = if (composerText.isBlank()) transcript else "$composerText $transcript"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding()
            .imePadding(),
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Two-line menu button matching Stitch
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.border),
                onClick = onOpenDrawer,
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(modifier = Modifier.width(16.dp).height(1.8.dp).background(colors.onSurface))
                    Spacer(Modifier.height(4.dp))
                    Box(modifier = Modifier.width(11.dp).height(1.8.dp).background(colors.onSurface))
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = uiState.activeConversationTitle,
                    style = GravityTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onSurface,
                )
                GravityStatusIndicator(
                    label = uiState.runtimeStatusLabel,
                    dotColor = colors.electricBlue,
                )
            }

            GravityKsBrandMark(
                size = 40.dp,
                isAccentActive = false,
                onClick = onOpenKsProfile,
            )
        }

        // Messages or Empty State
        val listState = rememberLazyListState()
        val coroutineScope = rememberCoroutineScope()
        var hasScrolledUpOnce by remember { mutableStateOf(false) }
        val canScrollDown by remember { derivedStateOf { listState.canScrollForward } }
        val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

        LaunchedEffect(listState.isScrollInProgress, canScrollDown) {
            if (listState.isScrollInProgress && canScrollDown) {
                hasScrolledUpOnce = true
            } else if (!canScrollDown) {
                hasScrolledUpOnce = false
            }
        }

        LaunchedEffect(uiState.messages.size, uiState.liveStatusLabel, imeVisible) {
            if (uiState.messages.isNotEmpty() && (!hasScrolledUpOnce || imeVisible)) {
                val targetIndex = (listState.layoutInfo.totalItemsCount - 1)
                    .coerceAtLeast(uiState.messages.lastIndex)
                listState.animateScrollToItem(targetIndex)
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (uiState.messages.isEmpty() && uiState.liveStatusLabel == null) {
                GravityEmptyState(
                    title = "Gravity Agent",
                    subtitle = "Describe a coding task, inspect AI_Workspace, or configure your providers in Settings.",
                    icon = Icons.Default.Code,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(uiState.messages, key = { it.id }) { msg ->
                        ChatMessageItem(
                            message = msg,
                            selectionToolbar = selectionAwareToolbar,
                            onRegenerate = { onSendMessage(msg.content) },
                            onOpenActivity = onOpenActivityDetails,
                        )
                    }
                    uiState.liveStatusLabel?.let { statusText ->
                        item(key = "live_processing_status") {
                            Surface(
                                shape = GravityShapes.md,
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(colors.electricBlue),
                                    )
                                    Text(
                                        text = statusText,
                                        style = GravityTypography.bodySmall,
                                        color = colors.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    item(key = "bottom_spacer") {
                        Spacer(Modifier.height(8.dp))
                    }
                }

                if (hasScrolledUpOnce && canScrollDown) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .size(40.dp),
                        shape = CircleShape,
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.border),
                        onClick = {
                            coroutineScope.launch {
                                val total = listState.layoutInfo.totalItemsCount
                                if (total > 0) {
                                    listState.animateScrollToItem(total - 1)
                                } else if (uiState.messages.isNotEmpty()) {
                                    listState.animateScrollToItem(uiState.messages.lastIndex)
                                }
                                hasScrolledUpOnce = false
                            }
                        },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Scroll to bottom",
                                tint = colors.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Floating Ask Gravity pill — only visible while user is selecting text in a response
        activeSelectionCopy?.let { copySelection ->
            Surface(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .align(Alignment.CenterHorizontally),
                shape = CircleShape,
                color = colors.electricBlue,
                onClick = {
                    copySelection()
                    val selected = clipboard.getText()?.text?.trim().orEmpty()
                    if (selected.isNotBlank()) {
                        quotedText = selected
                    }
                    selectionAwareToolbar.hide()
                },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.FormatQuote,
                        contentDescription = "Ask Gravity",
                        tint = colors.absoluteBlack,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Ask Gravity about selection",
                        style = GravityTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.absoluteBlack,
                    )
                }
            }
        }

        // Inline Approval Card (Antigravity-style: Allow once | Allow for session | Decline)
        uiState.pendingToolApproval?.let { approval ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = GravityShapes.lg,
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.electricBlue),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Approval required • ${approval.title}",
                            style = GravityTypography.labelLarge,
                            color = colors.electricBlue,
                        )
                        GravityBadge(text = approval.risk.name, color = colors.warning)
                    }
                    Text(
                        text = approval.summary,
                        style = GravityTypography.monoSmall,
                        color = colors.onSurface,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GravityButton(
                            text = "Allow once",
                            onClick = { onResolveApproval(ApprovalChoice.ALLOW_ONCE) },
                            modifier = Modifier.weight(1f),
                        )
                        GravityButton(
                            text = "Allow session",
                            isPrimary = false,
                            onClick = { onResolveApproval(ApprovalChoice.ALLOW_SESSION) },
                            modifier = Modifier.weight(1f),
                        )
                        GravityButton(
                            text = "Decline",
                            isDestructive = true,
                            onClick = { onResolveApproval(ApprovalChoice.DECLINE) },
                            modifier = Modifier.weight(0.9f),
                        )
                    }
                }
            }
        }

        // Live Executing / Task List / Continue Bar above composer
        val showLiveBar = uiState.activeTask != null ||
            uiState.liveStatusLabel != null ||
            uiState.todoItems.isNotEmpty() ||
            uiState.canContinueTask
        if (showLiveBar) {
            LiveExecutionProcessBar(
                task = uiState.activeTask,
                liveStatusLabel = uiState.liveStatusLabel,
                todoItems = uiState.todoItems,
                canContinue = uiState.canContinueTask && !uiState.isGenerating,
                interruptionReason = uiState.interruptionReason,
                onPause = onPauseTask,
                onResume = onResumeTask,
                onStop = onStopTask,
                onContinue = onContinueTask,
                onOpenDetails = onOpenActivityDetails,
            )
        }

        val voiceActive = uiState.voiceState.status == VoiceSessionStatus.LISTENING ||
            uiState.voiceState.status == VoiceSessionStatus.TRANSCRIBING
        if (voiceActive) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = GravityShapes.md,
                color = colors.accentContainer,
                border = BorderStroke(1.dp, colors.electricBlue),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = uiState.voiceState.partialTranscript.ifBlank { "Listening..." },
                        style = GravityTypography.bodySmall,
                        color = colors.onAccentContainer,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onStopVoiceInput, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop listening", tint = colors.electricBlue)
                    }
                    IconButton(onClick = onCancelVoiceInput, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel voice", tint = colors.error)
                    }
                }
            }
        } else if (uiState.voiceState.status == VoiceSessionStatus.ERROR && !uiState.voiceState.errorMessage.isNullOrBlank()) {
            Text(
                text = uiState.voiceState.errorMessage!!,
                style = GravityTypography.bodySmall,
                color = colors.error,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }

        quotedText?.let { quote ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = GravityShapes.md,
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatQuote,
                            contentDescription = "Quoted text",
                            tint = colors.electricBlue,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = quote,
                            style = GravityTypography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { quotedText = null }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Remove quote", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Bottom Composer
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = GravityShapes.xxl,
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
                    if (composerText.isEmpty()) {
                        Text(
                            text = "Message Gravity or describe a task...",
                            style = GravityTypography.bodyMedium,
                            color = colors.textMuted,
                        )
                    }
                    BasicTextField(
                        value = composerText,
                        onValueChange = { composerText = it },
                        maxLines = 5,
                        textStyle = GravityTypography.bodyMedium.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.electricBlue),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(onClick = { /* Attachment sheet placeholder */ }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Add, contentDescription = "Attach file", tint = colors.textSecondary)
                        }
                        IconButton(
                            onClick = {
                                if (voiceActive) {
                                    onStopVoiceInput()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) onStartVoiceInput() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                Icons.Default.Mic,
                                contentDescription = "Voice typing",
                                tint = if (voiceActive) colors.electricBlue else colors.textSecondary,
                            )
                        }

                        var modelMenuExpanded by remember { mutableStateOf(false) }
                        Box {
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceSecondary,
                                border = BorderStroke(1.dp, colors.border),
                                onClick = { modelMenuExpanded = true },
                            ) {
                                Text(
                                    text = "▾ ${uiState.activeChatModelLabel}",
                                    style = GravityTypography.labelSmall,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            androidx.compose.material3.DropdownMenu(
                                expanded = modelMenuExpanded,
                                onDismissRequest = { modelMenuExpanded = false },
                                modifier = Modifier.background(colors.surfaceElevated),
                            ) {
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text("Auto (Smart Queue)", color = colors.electricBlue) },
                                    onClick = {
                                        modelMenuExpanded = false
                                        onSelectModel(null)
                                    },
                                )
                                uiState.availableQuickModels.forEach { modelName ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(modelName, color = colors.onSurface) },
                                        onClick = {
                                            modelMenuExpanded = false
                                            onSelectModel(modelName)
                                        },
                                    )
                                }
                                androidx.compose.material3.HorizontalDivider(color = colors.border)
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text("Configure models in Settings →", color = colors.textSecondary) },
                                    onClick = {
                                        modelMenuExpanded = false
                                        onOpenModelsSettings()
                                    },
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (composerText.isBlank() && !uiState.isGenerating) {
                            GravityButton(
                                text = "Live",
                                icon = Icons.Default.GraphicEq,
                                onClick = onOpenLiveMode,
                            )
                        } else if (uiState.isGenerating) {
                            GravityIconButton(
                                icon = Icons.Default.Stop,
                                contentDescription = "Stop generation",
                                tint = colors.error,
                                onClick = onStopTask,
                            )
                        } else {
                            GravityIconButton(
                                icon = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message",
                                tint = colors.onPrimary,
                                containerColor = colors.primary,
                                onClick = {
                                    if (!uiState.isGenerating) {
                                        val quotePrefix = quotedText?.takeIf { it.isNotBlank() }?.let { "> \"${it.trim()}\"\n\n" }.orEmpty()
                                        val outgoing = quotePrefix + composerText
                                        composerText = ""
                                        quotedText = null
                                        onSendMessage(outgoing)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageItem(
    message: Message,
    selectionToolbar: TextToolbar,
    onRegenerate: () -> Unit,
    onOpenActivity: () -> Unit,
) {
    val colors = GravityTheme.colors
    val clipboard = LocalClipboardManager.current
    val timeLabel = remember(message.timestampEpochMs) {
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(message.timestampEpochMs))
    }

    if (message.role == MessageRole.USER) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
            Surface(
                shape = GravityShapes.lg,
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Text(
                    text = message.content,
                    style = GravityTypography.bodyMedium,
                    color = colors.onSurface,
                    modifier = Modifier.padding(14.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(timeLabel, style = GravityTypography.monoSmall, color = colors.textMuted)
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GravityStatusIndicator(
                    label = "Gravity • ${message.elapsedLabel ?: "0.1s"}",
                    dotColor = colors.electricBlue,
                )
                message.statusBadge?.let { badge ->
                    GravityBadge(text = badge)
                }
            }

            GravityCard {
                CompositionLocalProvider(LocalTextToolbar provides selectionToolbar) {
                    SelectionContainer {
                        FormattedAssistantContent(text = message.content)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.clickable { clipboard.setText(AnnotatedString(message.content)) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Default.ContentCopy, null, tint = colors.textMuted, modifier = Modifier.size(14.dp))
                    Text("Copy", style = GravityTypography.bodySmall, color = colors.textSecondary)
                }
                Row(
                    modifier = Modifier.clickable(onClick = onRegenerate),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Default.Refresh, null, tint = colors.textMuted, modifier = Modifier.size(14.dp))
                    Text("Retry", style = GravityTypography.bodySmall, color = colors.textSecondary)
                }
                if (message.thinkingSteps.isNotEmpty()) {
                    Row(
                        modifier = Modifier.clickable(onClick = onOpenActivity),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.Psychology, null, tint = colors.textMuted, modifier = Modifier.size(14.dp))
                        Text("Activity (${message.thinkingSteps.size})", style = GravityTypography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveExecutionProcessBar(
    task: AgentTask?,
    liveStatusLabel: String?,
    todoItems: List<com.kingtech1120.gravity.core.model.TodoItem>,
    canContinue: Boolean,
    interruptionReason: String?,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onContinue: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    val colors = GravityTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val completedCount = todoItems.count { it.status == "completed" }
    val headerLabel = when {
        canContinue && !interruptionReason.isNullOrBlank() -> interruptionReason
        !liveStatusLabel.isNullOrBlank() -> liveStatusLabel
        task != null -> "Executing • Step ${task.currentStepIndex}/${task.totalSteps}"
        todoItems.isNotEmpty() -> "Task List • $completedCount/${todoItems.size} done"
        else -> "Executing..."
    }
    val dotColor = when {
        canContinue -> colors.warning
        task?.status == AgentTaskStatus.PAUSED -> colors.warning
        task?.status == AgentTaskStatus.FAILED -> colors.error
        else -> colors.electricBlue
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = GravityShapes.lg,
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, if (expanded || canContinue) colors.electricBlue.copy(alpha = 0.6f) else colors.border),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Text(
                        text = headerLabel,
                        style = GravityTypography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (todoItems.isNotEmpty()) {
                        GravityBadge(text = "$completedCount/${todoItems.size}", color = colors.electricBlue)
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle live process",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (canContinue) {
                        Surface(
                            shape = CircleShape,
                            color = colors.electricBlue,
                            onClick = onContinue,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Continue",
                                    tint = colors.absoluteBlack,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Continue",
                                    style = GravityTypography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.absoluteBlack,
                                )
                            }
                        }
                    } else if (task != null) {
                        if (task.status == AgentTaskStatus.PAUSED) {
                            GravityIconButton(
                                icon = Icons.Default.PlayArrow,
                                contentDescription = "Resume task",
                                onClick = onResume,
                            )
                        } else {
                            GravityIconButton(
                                icon = Icons.Default.Pause,
                                contentDescription = "Pause task",
                                onClick = onPause,
                            )
                        }
                        GravityIconButton(
                            icon = Icons.Default.Stop,
                            contentDescription = "Stop task",
                            tint = colors.error,
                            onClick = onStop,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (todoItems.isNotEmpty()) {
                        Text(
                            text = "Task Checklist ($completedCount/${todoItems.size})",
                            style = GravityTypography.labelSmall,
                            color = colors.electricBlue,
                        )
                        todoItems.forEach { item ->
                            val (icon, tint) = when (item.status) {
                                "completed" -> Icons.Default.CheckCircle to colors.success
                                "in_progress" -> Icons.Default.PlayArrow to colors.electricBlue
                                "cancelled" -> Icons.Default.Close to colors.textMuted
                                else -> Icons.Default.RadioButtonUnchecked to colors.textMuted
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(icon, contentDescription = item.status, tint = tint, modifier = Modifier.size(15.dp))
                                Text(
                                    text = item.content,
                                    style = GravityTypography.bodySmall,
                                    color = if (item.status == "completed") colors.textSecondary else colors.onSurface,
                                )
                            }
                        }
                    }

                    val steps = task?.steps.orEmpty()
                    if (steps.isNotEmpty()) {
                        Text(
                            text = "Live Execution Log (${steps.size})",
                            style = GravityTypography.labelSmall,
                            color = colors.electricBlue,
                        )
                        steps.takeLast(12).forEach { step ->
                            Text(
                                text = "• ${step.label}",
                                style = GravityTypography.monoSmall,
                                color = colors.textSecondary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenDetails)
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Text(
                            text = "Open full Activity →",
                            style = GravityTypography.labelSmall,
                            color = colors.electricBlue,
                        )
                    }
                }
            }
        }
    }
}

private sealed interface MarkdownSegment {
    data class Prose(val text: String) : MarkdownSegment
    data class CodeBlock(val language: String, val code: String) : MarkdownSegment
}

@Composable
private fun FormattedAssistantContent(text: String) {
    val colors = GravityTheme.colors
    val clipboard = LocalClipboardManager.current
    val segments = remember(text) { parseMarkdownSegments(text) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        segments.forEach { segment ->
            when (segment) {
                is MarkdownSegment.CodeBlock -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = GravityShapes.md,
                        color = colors.absoluteBlack,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = segment.language.ifBlank { "code" },
                                    style = GravityTypography.monoSmall,
                                    color = colors.electricBlue,
                                )
                                Row(
                                    modifier = Modifier.clickable {
                                        clipboard.setText(AnnotatedString(segment.code))
                                    },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy code",
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text("Copy", style = GravityTypography.monoSmall, color = colors.textSecondary)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = segment.code,
                                style = GravityTypography.monoSmall,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
                is MarkdownSegment.Prose -> {
                    val annotated = remember(segment.text, colors) {
                        formatProseMarkdown(
                            raw = segment.text,
                            accentColor = colors.electricBlue,
                            codeBg = colors.surfaceSecondary,
                            mutedColor = colors.textSecondary,
                        )
                    }
                    Text(
                        text = annotated,
                        style = GravityTypography.bodyMedium,
                        color = colors.onSurface,
                    )
                }
            }
        }
    }
}

private fun parseMarkdownSegments(input: String): List<MarkdownSegment> {
    val lines = input.replace("\r\n", "\n").lines()
    val segments = mutableListOf<MarkdownSegment>()
    val proseBuffer = StringBuilder()
    val codeBuffer = StringBuilder()
    var inCode = false
    var codeLang = ""

    for (line in lines) {
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            if (!inCode) {
                if (proseBuffer.isNotBlank()) {
                    segments += MarkdownSegment.Prose(proseBuffer.toString().trimEnd())
                    proseBuffer.clear()
                }
                inCode = true
                codeLang = trimmed.removePrefix("```").trim()
            } else {
                segments += MarkdownSegment.CodeBlock(codeLang, codeBuffer.toString().trimEnd())
                codeBuffer.clear()
                inCode = false
                codeLang = ""
            }
        } else if (inCode) {
            if (codeBuffer.isNotEmpty()) codeBuffer.append('\n')
            codeBuffer.append(line)
        } else {
            if (proseBuffer.isNotEmpty()) proseBuffer.append('\n')
            proseBuffer.append(line)
        }
    }
    if (inCode && codeBuffer.isNotEmpty()) {
        segments += MarkdownSegment.CodeBlock(codeLang, codeBuffer.toString().trimEnd())
    }
    if (proseBuffer.isNotBlank()) {
        segments += MarkdownSegment.Prose(proseBuffer.toString().trimEnd())
    }
    return if (segments.isEmpty()) listOf(MarkdownSegment.Prose(input)) else segments
}

private fun formatProseMarkdown(
    raw: String,
    accentColor: androidx.compose.ui.graphics.Color,
    codeBg: androidx.compose.ui.graphics.Color,
    mutedColor: androidx.compose.ui.graphics.Color,
): AnnotatedString = buildAnnotatedString {
    val lines = raw.lines()
    lines.forEachIndexed { idx, line ->
        val trimmed = line.trimStart()
        when {
            trimmed.startsWith("### ") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accentColor)) {
                    appendInlineMarkdown(trimmed.removePrefix("### "), codeBg)
                }
            }
            trimmed.startsWith("## ") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = accentColor)) {
                    appendInlineMarkdown(trimmed.removePrefix("## "), codeBg)
                }
            }
            trimmed.startsWith("# ") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = accentColor)) {
                    appendInlineMarkdown(trimmed.removePrefix("# "), codeBg)
                }
            }
            trimmed.startsWith("> ") -> {
                withStyle(SpanStyle(color = mutedColor)) {
                    append("▎ ")
                    appendInlineMarkdown(trimmed.removePrefix("> "), codeBg)
                }
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                append("• ")
                appendInlineMarkdown(trimmed.drop(2), codeBg)
            }
            else -> appendInlineMarkdown(line, codeBg)
        }
        if (idx < lines.lastIndex) append('\n')
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(
    text: String,
    codeBg: androidx.compose.ui.graphics.Color,
) {
    var i = 0
    while (i < text.length) {
        if (text.startsWith("**", i)) {
            val end = text.indexOf("**", i + 2)
            if (end != -1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(text.substring(i + 2, end))
                }
                i = end + 2
                continue
            }
        }
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end != -1) {
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg)) {
                    append(" ${text.substring(i + 1, end)} ")
                }
                i = end + 1
                continue
            }
        }
        append(text[i])
        i++
    }
}
