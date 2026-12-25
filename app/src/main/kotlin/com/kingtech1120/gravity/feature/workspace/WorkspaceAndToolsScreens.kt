package com.kingtech1120.gravity.feature.workspace

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravityEmptyState
import com.kingtech1120.gravity.core.designsystem.components.GravityIconButton
import com.kingtech1120.gravity.core.designsystem.components.GravityKsBrandMark
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography

@Composable
fun WorkspaceEditorScreen(
    workspaceName: String,
    workspaceConnected: Boolean,
    initialTab: String = "Editor",
    onBack: () -> Unit,
    onOpenWorkspaceSettings: () -> Unit,
) {
    val colors = GravityTheme.colors
    var selectedTab by remember { mutableStateOf(initialTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = workspaceName,
            subtitle = if (workspaceConnected) "SAF Connected" else "Not linked",
            onBack = onBack,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Editor", "Files", "Terminal").forEach { tab ->
                GravityButton(
                    text = tab,
                    isPrimary = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GravityCard {
                GravityBadge(text = "Phase 3 Execution Pending", color = colors.warning)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = when (selectedTab) {
                        "Editor" -> "Code editor & AI diff accept/reject will read and write files inside $workspaceName in Phase 3."
                        "Files" -> "Directory browser for AI_Workspace/{Projects,Memory,Skills,temp,Logs,Downloads,Backups,Exports}."
                        else -> "Sandboxed terminal execution bridge will run permitted commands in Phase 3."
                    },
                    style = GravityTypography.bodyMedium,
                    color = colors.textSecondary,
                )
                if (!workspaceConnected) {
                    Spacer(Modifier.height(12.dp))
                    GravityButton(text = "Connect AI_Workspace", onClick = onOpenWorkspaceSettings)
                }
            }
        }
    }
}

@Composable
fun SkillsScreen(
    onBack: () -> Unit,
) {
    val colors = GravityTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(title = "Skills", subtitle = "SkillRegistry interface ready", onBack = onBack)
        GravityEmptyState(
            title = "Skills runtime pending",
            subtitle = "Skill package loading and execution from AI_Workspace/Skills will be enabled in Phase 4.",
            icon = Icons.Default.Extension,
            modifier = Modifier.weight(1f),
        )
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
                    Text("UI Foundation • Phase 4", style = GravityTypography.monoSmall, color = colors.electricBlue)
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
                "Real-time voice streaming and hands-free tool approval are scheduled for Phase 4 (v0.4.0-beta).",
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
