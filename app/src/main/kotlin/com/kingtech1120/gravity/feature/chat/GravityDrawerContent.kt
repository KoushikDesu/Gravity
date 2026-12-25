package com.kingtech1120.gravity.feature.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalDrawerSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityDialog
import com.kingtech1120.gravity.core.designsystem.components.GravityIconButton
import com.kingtech1120.gravity.core.designsystem.components.GravityKsBrandMark
import com.kingtech1120.gravity.core.designsystem.components.GravityTextField
import com.kingtech1120.gravity.core.designsystem.theme.GravityShapes
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.Conversation
import com.kingtech1120.gravity.core.model.WorkspaceConfig
import com.kingtech1120.gravity.core.model.WorkspaceFolderStatus

@Composable
fun GravityDrawerContent(
    conversations: List<Conversation>,
    activeConversationId: String?,
    searchQuery: String,
    projectCount: Int,
    workspace: WorkspaceConfig,
    onSearchChange: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onTogglePin: (String, Boolean) -> Unit,
    onArchiveConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onNavigateProjects: () -> Unit,
    onNavigateActivity: () -> Unit,
    onNavigateSkills: () -> Unit,
    onNavigateMemory: () -> Unit,
    onNavigateWorkspace: () -> Unit,
    onNavigateTerminal: () -> Unit,
    onNavigateScheduled: () -> Unit,
    onNavigateConnectedTools: () -> Unit,
    onNavigateSettings: () -> Unit,
) {
    val colors = GravityTheme.colors
    var pendingDelete by remember { mutableStateOf<Conversation?>(null) }
    var pendingRename by remember { mutableStateOf<Conversation?>(null) }
    var renameText by remember { mutableStateOf("") }

    ModalDrawerSheet(
        drawerContainerColor = colors.surface,
        drawerContentColor = colors.onSurface,
        modifier = Modifier.width(316.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GravityKsBrandMark(size = 34.dp, isAccentActive = true)
                    Text("Gravity", style = GravityTypography.headlineSmall, color = colors.onSurface)
                }
                GravityButton(
                    text = "New chat",
                    icon = Icons.Default.AddComment,
                    onClick = onNewChat,
                )
            }

            Spacer(Modifier.height(12.dp))

            GravityTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = "Search chats...",
                leadingIcon = Icons.Default.Search,
            )

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                item {
                    Text(
                        text = "Agent tools",
                        style = GravityTypography.labelMedium,
                        color = colors.textMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                item {
                    DrawerToolRow(
                        icon = Icons.Default.Folder,
                        label = "Projects",
                        trailingText = projectCount.toString(),
                        onClick = onNavigateProjects,
                    )
                }
                item {
                    DrawerToolRow(
                        icon = Icons.Default.Bolt,
                        label = "Agent activity",
                        onClick = onNavigateActivity,
                    )
                }
                item {
                    DrawerToolRow(
                        icon = Icons.Default.Extension,
                        label = "Skills",
                        onClick = onNavigateSkills,
                    )
                }
                item {
                    DrawerToolRow(
                        icon = Icons.Default.Memory,
                        label = "Memory",
                        onClick = onNavigateMemory,
                    )
                }
                item {
                    DrawerToolRow(
                        icon = Icons.Default.Storage,
                        label = "Workspace",
                        onClick = onNavigateWorkspace,
                    )
                }
                item {
                    DrawerToolRow(
                        icon = Icons.Default.Terminal,
                        label = "Terminal",
                        onClick = onNavigateTerminal,
                    )
                }
                item {
                    DrawerToolRow(
                        icon = Icons.Default.Schedule,
                        label = "Scheduled tasks",
                        onClick = onNavigateScheduled,
                    )
                }
                item {
                    DrawerToolRow(
                        icon = Icons.Default.Hub,
                        label = "Connected tools",
                        onClick = onNavigateConnectedTools,
                    )
                }

                val pinned = conversations.filter { it.isPinned }
                val recent = conversations.filterNot { it.isPinned }

                if (pinned.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Pinned",
                            style = GravityTypography.labelMedium,
                            color = colors.textMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                    items(pinned, key = { it.id }) { conv ->
                        DrawerConversationRow(
                            conversation = conv,
                            isSelected = conv.id == activeConversationId,
                            onSelect = { onSelectConversation(conv.id) },
                            onPin = { onTogglePin(conv.id, conv.isPinned) },
                            onRename = {
                                renameText = conv.title
                                pendingRename = conv
                            },
                            onArchive = { onArchiveConversation(conv.id) },
                            onDelete = { pendingDelete = conv },
                        )
                    }
                }

                if (recent.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Conversations",
                            style = GravityTypography.labelMedium,
                            color = colors.textMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                    items(recent, key = { it.id }) { conv ->
                        DrawerConversationRow(
                            conversation = conv,
                            isSelected = conv.id == activeConversationId,
                            onSelect = { onSelectConversation(conv.id) },
                            onPin = { onTogglePin(conv.id, conv.isPinned) },
                            onRename = {
                                renameText = conv.title
                                pendingRename = conv
                            },
                            onArchive = { onArchiveConversation(conv.id) },
                            onDelete = { pendingDelete = conv },
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.border)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(workspace.displayName, style = GravityTypography.monoSmall, color = colors.textSecondary)
                Text(
                    text = if (workspace.status == WorkspaceFolderStatus.CONNECTED) "Connected" else "Not linked",
                    style = GravityTypography.monoSmall,
                    color = if (workspace.status == WorkspaceFolderStatus.CONNECTED) colors.success else colors.warning,
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { if (workspace.status == WorkspaceFolderStatus.CONNECTED) 0.2f else 0.05f },
                modifier = Modifier.fillMaxWidth(),
                color = colors.electricBlue,
                trackColor = colors.surfaceSecondary,
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceSecondary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("KT", style = GravityTypography.labelMedium, color = colors.onSurface)
                    }
                    Column {
                        Text("Local Developer", style = GravityTypography.labelLarge, color = colors.onSurface)
                        Text("King Tech 1120", style = GravityTypography.bodySmall, color = colors.textMuted)
                    }
                }
                GravityIconButton(
                    icon = Icons.Default.Settings,
                    contentDescription = "Open settings",
                    onClick = onNavigateSettings,
                )
            }
        }
    }

    pendingDelete?.let { conv ->
        GravityDialog(
            title = "Delete conversation?",
            message = "Delete \"${conv.title}\" and all its local messages? This cannot be undone.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                onDeleteConversation(conv.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

    pendingRename?.let { conv ->
        AlertDialog(
            onDismissRequest = { pendingRename = null },
            containerColor = colors.surfaceElevated,
            title = { Text("Rename conversation", style = GravityTypography.headlineSmall, color = colors.onSurface) },
            text = {
                GravityTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    placeholder = "Conversation title",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameConversation(conv.id, renameText)
                        pendingRename = null
                    },
                ) {
                    Text("Save", color = colors.electricBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRename = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun DrawerToolRow(
    icon: ImageVector,
    label: String,
    trailingText: String? = null,
    onClick: () -> Unit,
) {
    val colors = GravityTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GravityShapes.md)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = GravityTypography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (trailingText != null) {
            Text(trailingText, style = GravityTypography.monoSmall, color = colors.textMuted)
        }
    }
}

@Composable
private fun DrawerConversationRow(
    conversation: Conversation,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onPin: () -> Unit,
    onRename: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = GravityTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = GravityShapes.md,
        color = if (isSelected) colors.surfaceElevated else colors.surface,
        border = if (isSelected) BorderStroke(1.dp, colors.border) else null,
        onClick = onSelect,
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (conversation.isPinned) {
                Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = "Pinned",
                    tint = colors.electricBlue,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = conversation.title,
                style = GravityTypography.bodyMedium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.MoreHoriz, contentDescription = "Conversation actions", tint = colors.textMuted)
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = colors.surfaceElevated,
                ) {
                    DropdownMenuItem(
                        text = { Text(if (conversation.isPinned) "Unpin" else "Pin", color = colors.onSurface) },
                        leadingIcon = { Icon(Icons.Default.PushPin, null, tint = colors.electricBlue) },
                        onClick = {
                            menuExpanded = false
                            onPin()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Rename", color = colors.onSurface) },
                        leadingIcon = { Icon(Icons.Default.Edit, null, tint = colors.textSecondary) },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Archive", color = colors.onSurface) },
                        leadingIcon = { Icon(Icons.Default.Archive, null, tint = colors.textSecondary) },
                        onClick = {
                            menuExpanded = false
                            onArchive()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = colors.error) },
                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = colors.error) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}
