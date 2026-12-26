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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
    onStartVoiceInput: () -> Unit = {},
    onStopVoiceInput: () -> Unit = {},
    onCancelVoiceInput: () -> Unit = {},
    onSelectModel: (String?) -> Unit = {},
    onOpenModelsSettings: () -> Unit = {},
) {
    val colors = GravityTheme.colors
    val context = LocalContext.current
    var composerText by remember { mutableStateOf("") }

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

        LaunchedEffect(listState.isScrollInProgress, canScrollDown) {
            if (listState.isScrollInProgress && canScrollDown) {
                hasScrolledUpOnce = true
            } else if (!canScrollDown) {
                hasScrolledUpOnce = false
            }
        }

        LaunchedEffect(uiState.messages.size, uiState.liveStatusLabel) {
            if (uiState.messages.isNotEmpty() && !hasScrolledUpOnce) {
                listState.animateScrollToItem(uiState.messages.lastIndex)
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
                            onRegenerate = { onSendMessage(msg.content) },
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
                                if (uiState.messages.isNotEmpty()) {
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

        // Persistent Agent Task Controls
        uiState.activeTask?.let { task ->
            AgentTaskControlBar(
                task = task,
                onPause = onPauseTask,
                onResume = onResumeTask,
                onStop = onStopTask,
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
                                        val outgoing = composerText
                                        composerText = ""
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
    onRegenerate: () -> Unit,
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
        var thinkingExpanded by remember { mutableStateOf(false) }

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

            if (message.thinkingSteps.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { thinkingExpanded = !thinkingExpanded },
                    shape = GravityShapes.md,
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Psychology, null, tint = colors.electricBlue, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Thinking & Activity",
                                    style = GravityTypography.labelLarge,
                                    color = colors.onSurface,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${message.thinkingSteps.size} events",
                                    style = GravityTypography.monoSmall,
                                    color = colors.textMuted,
                                )
                                Icon(
                                    imageVector = if (thinkingExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle thinking",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        AnimatedVisibility(visible = thinkingExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                message.thinkingSteps.forEach { step ->
                                    Text(
                                        text = "• ${step.label}",
                                        style = GravityTypography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            GravityCard {
                Text(
                    text = message.content,
                    style = GravityTypography.bodyMedium,
                    color = colors.onSurface,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
            }
        }
    }
}

@Composable
private fun AgentTaskControlBar(
    task: AgentTask,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    val colors = GravityTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = GravityShapes.lg,
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border),
        onClick = onOpenDetails,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            GravityStatusIndicator(
                label = "Step ${task.currentStepIndex}/${task.totalSteps} • ${task.status.displayName}",
                dotColor = if (task.status == AgentTaskStatus.PAUSED) colors.warning else colors.electricBlue,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
}
