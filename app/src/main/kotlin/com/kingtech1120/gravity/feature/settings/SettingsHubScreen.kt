package com.kingtech1120.gravity.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravitySettingsRow
import com.kingtech1120.gravity.core.designsystem.components.GravityTextField
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography

data class SettingsCategoryItem(
    val id: String,
    val section: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val valueProvider: (SettingsUiState) -> String?,
)

val AllSettingsCategories: List<SettingsCategoryItem> = listOf(
    SettingsCategoryItem("general", "Core & experience", "General", "Language, startup sound, reduced motion", Icons.Default.Tune) { it.prefs.selectedLanguageCode.uppercase() },
    SettingsCategoryItem("appearance", "Core & experience", "Appearance", "Theme mode, dark/light/system", Icons.Default.Palette) { it.prefs.themeMode.displayName },
    SettingsCategoryItem("notifications", "Core & experience", "Notifications", "Task progress, approvals, alerts", Icons.Default.Notifications) { if (it.prefs.notificationsEnabled) "Enabled" else "Muted" },

    SettingsCategoryItem("providers", "AI providers & models", "AI providers & API keys", "Android Keystore vault, masked keys", Icons.Default.Key) { "${it.providers.size} saved" },
    SettingsCategoryItem("integrations", "AI providers & models", "Integrations & MCP", "MCP servers, HTTP APIs & unified tools", Icons.Default.Hub) { "MCP" },
    SettingsCategoryItem("models", "AI providers & models", "Models", "Available models & capabilities", Icons.Default.Psychology) { "Catalog" },
    SettingsCategoryItem("model_routing", "AI providers & models", "Automatic model routing", "Auto selection & private provider lock", Icons.Default.Route) { if (it.prefs.autoModelRouting) "Auto" else "Manual" },
    SettingsCategoryItem("model_hierarchy", "AI providers & models", "Model hierarchy", "Fallback order & cooldown rules", Icons.Default.Psychology) { "Configured" },

    SettingsCategoryItem("agent_behavior", "Agent, autonomy & memory", "Agent behavior", "Thinking summaries & retry limits", Icons.Default.Bolt) { "Truthful" },
    SettingsCategoryItem("autonomy", "Agent, autonomy & memory", "Autonomy & permissions", "Global cap: Private, Standard, Turbo", Icons.Default.Shield) { it.prefs.globalAutonomyCap.displayName },
    SettingsCategoryItem("project_permissions", "Agent, autonomy & memory", "Project permissions", "Per-project tool & security boundaries", Icons.Default.Security) { "Per-project" },
    SettingsCategoryItem("memory", "Agent, autonomy & memory", "Persistent memory", "Global/project isolation & auto-create", Icons.Default.Memory) { if (it.prefs.autoMemoryCreation) "Auto" else "Manual" },
    SettingsCategoryItem("skills", "Agent, autonomy & memory", "Skills", "Installed skill packages", Icons.Default.Extension) { "Active" },

    SettingsCategoryItem("workspace", "Developer tools & voice", "Workspace & storage", "AI_Workspace & SAF folder", Icons.Default.Storage) { it.workspace.displayName },
    SettingsCategoryItem("terminal", "Developer tools & voice", "Terminal & execution", "Sandbox, Termux & SSH limits", Icons.Default.Terminal) { "Ready" },
    SettingsCategoryItem("git", "Developer tools & voice", "Git & version control", "JGit repository & commit rules", Icons.Default.AccountTree) { "JGit" },
    SettingsCategoryItem("voice", "Developer tools & voice", "Voice & audio", "Voice profile, dictation, startup chime", Icons.Default.GraphicEq) { it.prefs.voiceName },

    SettingsCategoryItem("privacy_security", "Security, backup & system", "Privacy & security", "Keystore vault, audit log, isolation", Icons.Default.Fingerprint) { "Protected" },
    SettingsCategoryItem("developer_options", "Security, backup & system", "Developer options", "Verbose logs & runtime flags", Icons.Default.Code) { if (it.prefs.developerVerboseLogs) "On" else "Off" },
    SettingsCategoryItem("diagnostics", "Security, backup & system", "Diagnostics", "Build info, DB & SAF health", Icons.Default.BugReport) { "Healthy" },
    SettingsCategoryItem("backup", "Security, backup & system", "Backup & restore", "Export settings & non-secret data", Icons.Default.Backup) { "Manual" },
    SettingsCategoryItem("about", "Security, backup & system", "About & updates", "King Tech 1120 • GitHub Releases", Icons.Default.Info) { "v${com.kingtech1120.gravity.BuildConfig.VERSION_NAME}" },
)

@Composable
fun SettingsHubScreen(
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenModelsRouting: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenDefaultProjectPermissions: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    var search by remember { mutableStateOf("") }

    val filtered = remember(search) {
        if (search.isBlank()) {
            AllSettingsCategories
        } else {
            val q = search.trim().lowercase()
            AllSettingsCategories.filter {
                it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
            }
        }
    }
    val grouped = remember(filtered) { filtered.groupBy { it.section } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = "Settings",
            subtitle = "v${com.kingtech1120.gravity.BuildConfig.VERSION_NAME}",
            onBack = onBack,
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            GravityTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = "Search all 21 settings categories...",
                leadingIcon = Icons.Default.Search,
            )
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            grouped.forEach { (section, itemsInSection) ->
                item(key = "header_$section") {
                    Text(
                        text = section,
                        style = GravityTypography.labelMedium,
                        color = colors.textMuted,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    GravityCard(modifier = Modifier.fillMaxWidth()) {
                        itemsInSection.forEachIndexed { index, item ->
                            GravitySettingsRow(
                                title = item.title,
                                subtitle = item.subtitle,
                                valueText = item.valueProvider(uiState),
                                icon = item.icon,
                                onClick = {
                                    when (item.id) {
                                        "models", "model_routing", "model_hierarchy" -> onOpenModelsRouting()
                                        "memory" -> onOpenMemory()
                                        "skills" -> onOpenCategory("skills_nav")
                                        "project_permissions" -> onOpenDefaultProjectPermissions()
                                        else -> onOpenCategory(item.id)
                                    }
                                },
                            )
                            if (index < itemsInSection.lastIndex) {
                                HorizontalDivider(color = colors.border)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
