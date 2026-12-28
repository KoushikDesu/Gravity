package com.kingtech1120.gravity.navigation

import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kingtech1120.gravity.core.model.WorkspaceFolderStatus
import com.kingtech1120.gravity.feature.agent.AgentActivityScreen
import com.kingtech1120.gravity.feature.agent.AgentIntelligenceScreen
import com.kingtech1120.gravity.feature.chat.ChatViewModel
import com.kingtech1120.gravity.feature.chat.GravityDrawerContent
import com.kingtech1120.gravity.feature.chat.MainChatScreen
import com.kingtech1120.gravity.feature.device.DeviceControlScreen
import com.kingtech1120.gravity.feature.integrations.IntegrationsScreen
import com.kingtech1120.gravity.feature.live.GravityLiveScreen
import com.kingtech1120.gravity.feature.memory.PersistentMemoryScreen
import com.kingtech1120.gravity.feature.models.ModelsRoutingScreen
import com.kingtech1120.gravity.feature.onboarding.OnboardingScreen
import com.kingtech1120.gravity.feature.permissions.ProjectPermissionsScreen
import com.kingtech1120.gravity.feature.projects.ProjectsDashboardScreen
import com.kingtech1120.gravity.feature.settings.SettingsDetailScreen
import com.kingtech1120.gravity.feature.settings.SettingsHubScreen
import com.kingtech1120.gravity.feature.skills.SkillsLibraryScreen
import com.kingtech1120.gravity.feature.splash.KingTechSplashScreen
import com.kingtech1120.gravity.feature.workspace.WorkspaceEditorScreen
import kotlinx.coroutines.launch

@Composable
fun GravityNavHost() {
    val navController = rememberNavController()
    val chatViewModel: ChatViewModel = hiltViewModel()
    val chatState by chatViewModel.uiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = GravityDestinations.SPLASH,
    ) {
        composable(GravityDestinations.SPLASH) {
            KingTechSplashScreen(
                onFinished = { onboardingCompleted ->
                    val target = if (onboardingCompleted) GravityDestinations.CHAT else GravityDestinations.ONBOARDING
                    navController.navigate(target) {
                        popUpTo(GravityDestinations.SPLASH) { inclusive = true }
                    }
                },
            )
        }

        composable(GravityDestinations.ONBOARDING) {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(GravityDestinations.CHAT) {
                        popUpTo(GravityDestinations.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }

        composable(GravityDestinations.CHAT) {
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val scope = rememberCoroutineScope()

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    GravityDrawerContent(
                        conversations = chatState.conversations,
                        activeConversationId = chatState.activeConversationId,
                        searchQuery = chatState.searchQuery,
                        projectCount = chatState.projectCount,
                        workspace = chatState.workspace,
                        onSearchChange = chatViewModel::updateSearchQuery,
                        onNewChat = {
                            chatViewModel.createNewConversation()
                            scope.launch { drawerState.close() }
                        },
                        onSelectConversation = { id ->
                            chatViewModel.selectConversation(id)
                            scope.launch { drawerState.close() }
                        },
                        onRenameConversation = chatViewModel::renameConversation,
                        onTogglePin = chatViewModel::togglePin,
                        onArchiveConversation = chatViewModel::archiveConversation,
                        onDeleteConversation = chatViewModel::deleteConversation,
                        onNavigateProjects = {
                            scope.launch { drawerState.close() }
                            navController.navigate(GravityDestinations.PROJECTS)
                        },
                        onNavigateActivity = {
                            scope.launch { drawerState.close() }
                            navController.navigate(GravityDestinations.AGENT_ACTIVITY)
                        },
                        onNavigateSkills = {
                            scope.launch { drawerState.close() }
                            navController.navigate(GravityDestinations.SKILLS)
                        },
                        onNavigateMemory = {
                            scope.launch { drawerState.close() }
                            navController.navigate(GravityDestinations.MEMORY)
                        },
                        onNavigateWorkspace = {
                            scope.launch { drawerState.close() }
                            navController.navigate(GravityDestinations.WORKSPACE)
                        },
                        onNavigateTerminal = {
                            scope.launch { drawerState.close() }
                            navController.navigate(GravityDestinations.settingsDetail("terminal"))
                        },
                        onNavigateScheduled = {
                            scope.launch { drawerState.close() }
                            navController.navigate(GravityDestinations.settingsDetail("agent_behavior"))
                        },
                        onNavigateConnectedTools = {
                            scope.launch { drawerState.close() }
                            navController.navigate(GravityDestinations.DEVICE_CONTROL)
                        },
                        onNavigateSettings = {
                            scope.launch { drawerState.close() }
                            navController.navigate(GravityDestinations.SETTINGS_HUB)
                        },
                    )
                },
            ) {
                MainChatScreen(
                    uiState = chatState,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onOpenKsProfile = { navController.navigate(GravityDestinations.settingsDetail("about")) },
                    onOpenLiveMode = { navController.navigate(GravityDestinations.LIVE) },
                    onOpenActivityDetails = { navController.navigate(GravityDestinations.AGENT_ACTIVITY) },
                    onSendMessage = chatViewModel::sendMessage,
                    onPauseTask = chatViewModel::pauseActiveTask,
                    onResumeTask = chatViewModel::resumeActiveTask,
                    onStopTask = chatViewModel::stopActiveTask,
                    onContinueTask = chatViewModel::continueInterruptedTask,
                    onResolveApproval = chatViewModel::resolvePendingToolApproval,
                    onStartVoiceInput = chatViewModel::startVoiceListening,
                    onStopVoiceInput = chatViewModel::stopVoiceListening,
                    onCancelVoiceInput = chatViewModel::cancelVoiceSession,
                    onSelectModel = chatViewModel::selectChatModel,
                    onOpenModelsSettings = { navController.navigate(GravityDestinations.MODELS_ROUTING) },
                )
            }
        }

        composable(GravityDestinations.PROJECTS) {
            ProjectsDashboardScreen(
                onBack = { navController.popBackStack() },
                onOpenProjectPermissions = { projectId ->
                    navController.navigate(GravityDestinations.projectPermissions(projectId))
                },
            )
        }

        composable(GravityDestinations.AGENT_ACTIVITY) {
            AgentActivityScreen(
                activeTask = chatState.activeTask,
                activityLog = chatState.activityLog,
                todoItems = chatState.todoItems,
                canContinue = chatState.canContinueTask && !chatState.isGenerating,
                interruptionReason = chatState.interruptionReason,
                onBack = { navController.popBackStack() },
                onOpenAgentIntelligence = { navController.navigate(GravityDestinations.AGENT_INTELLIGENCE) },
                onPause = chatViewModel::pauseActiveTask,
                onResume = chatViewModel::resumeActiveTask,
                onStop = chatViewModel::stopActiveTask,
                onContinue = chatViewModel::continueInterruptedTask,
            )
        }

        composable(GravityDestinations.SKILLS) {
            SkillsLibraryScreen(onBack = { navController.popBackStack() })
        }

        composable(GravityDestinations.AGENT_INTELLIGENCE) {
            AgentIntelligenceScreen(
                onBack = { navController.popBackStack() },
                onOpenMemory = { navController.navigate(GravityDestinations.MEMORY) },
                onOpenSkills = { navController.navigate(GravityDestinations.SKILLS) },
                onOpenGlobalInstructions = { navController.navigate(GravityDestinations.settingsDetail("agent_behavior")) },
            )
        }

        composable(GravityDestinations.DEVICE_CONTROL) {
            DeviceControlScreen(onBack = { navController.popBackStack() })
        }

        composable(GravityDestinations.INTEGRATIONS) {
            IntegrationsScreen(onBack = { navController.popBackStack() })
        }

        composable(GravityDestinations.MEMORY) {
            PersistentMemoryScreen(onBack = { navController.popBackStack() })
        }

        composable(GravityDestinations.WORKSPACE) {
            WorkspaceEditorScreen(
                workspaceName = chatState.workspace.displayName,
                workspaceConnected = chatState.workspace.status == WorkspaceFolderStatus.CONNECTED,
                onBack = { navController.popBackStack() },
                onOpenWorkspaceSettings = { navController.navigate(GravityDestinations.settingsDetail("workspace")) },
            )
        }

        composable(GravityDestinations.LIVE) {
            GravityLiveScreen(
                voiceState = chatState.voiceState,
                isAgentProcessing = chatState.isGenerating,
                onStartListening = chatViewModel::startLiveVoiceListening,
                onStopListening = chatViewModel::stopVoiceListening,
                onToggleMute = chatViewModel::toggleVoiceMute,
                onInterruptAndStop = chatViewModel::cancelVoiceSession,
                onBack = {
                    chatViewModel.cancelVoiceSession()
                    navController.popBackStack()
                },
            )
        }

        composable(GravityDestinations.MODELS_ROUTING) {
            ModelsRoutingScreen(
                onBack = { navController.popBackStack() },
                onOpenProviders = { navController.navigate(GravityDestinations.settingsDetail("providers")) },
            )
        }

        composable(GravityDestinations.SETTINGS_HUB) {
            SettingsHubScreen(
                onBack = { navController.popBackStack() },
                onOpenCategory = { id ->
                    when (id) {
                        "skills", "skills_nav" -> navController.navigate(GravityDestinations.SKILLS)
                        "integrations" -> navController.navigate(GravityDestinations.INTEGRATIONS)
                        "models", "model_routing", "model_hierarchy" -> navController.navigate(GravityDestinations.MODELS_ROUTING)
                        "memory" -> navController.navigate(GravityDestinations.MEMORY)
                        "project_permissions" -> navController.navigate(GravityDestinations.projectPermissions("default"))
                        "terminal", "git" -> navController.navigate(GravityDestinations.WORKSPACE)
                        else -> navController.navigate(GravityDestinations.settingsDetail(id))
                    }
                },
                onOpenModelsRouting = { navController.navigate(GravityDestinations.MODELS_ROUTING) },
                onOpenMemory = { navController.navigate(GravityDestinations.MEMORY) },
                onOpenDefaultProjectPermissions = {
                    navController.navigate(GravityDestinations.projectPermissions("default"))
                },
            )
        }

        composable(
            route = GravityDestinations.SETTINGS_DETAIL,
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val categoryId = backStackEntry.arguments?.getString("categoryId") ?: "general"
            SettingsDetailScreen(
                categoryId = categoryId,
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = GravityDestinations.PROJECT_PERMISSIONS,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType }),
        ) {
            ProjectPermissionsScreen(onBack = { navController.popBackStack() })
        }
    }
}
