# Screen Inventory & Stitch Mapping

Mapping of all 11 Google Stitch prototype screens and newly required screens to Android Jetpack Compose destinations.

| # | Stitch Screen | Android Compose Screen | Status in `v0.1.0-alpha` |
|---|---|---|---|
| 1 | `splash_launch_sequence` | `KingTechSplashScreen` (`feature/splash`) | Implemented (particle convergence, `KING TECH 1120` sweep, `KS` + `GRAVITY` reveal, reduced motion, sound toggle) |
| 2 | *(New)* | `OnboardingScreen` (`feature/onboarding`) | Implemented (7-step flow with skip & DataStore persistence) |
| 3 | `main_chat` | `MainChatScreen` (`feature/chat`) | Implemented (UI, Room messages, collapsible Thinking & Activity, Task bar, Approval card, Composer) |
| 4 | `navigation_drawer` | `GravityDrawerContent` (`feature/conversations`) | Implemented (New chat, search, agent tools, pinned/recent chats, rename/pin/archive/delete, `AI_Workspace` bar) |
| 5 | `settings_hub` | `SettingsHubScreen` (`feature/settings`) | Implemented (Searchable hub covering all 21 settings categories) |
| 6 | *(New)* | `SettingsDetailScreen` & sub-screens (`feature/settings`) | Implemented (General, Appearance, Notifications, Providers/Keys, Models, Autonomy, Permissions, Memory, Skills, Workspace, Terminal, Git, Voice, Privacy/Security, Developer/Diagnostics, Backup, About) |
| 7 | `projects_dashboard` | `ProjectsDashboardScreen` (`feature/projects`) | Implemented (Cards with Private/Standard/Turbo badges, branch, status, diff summary, Permissions shortcut) |
| 8 | `autonomy_project_permissions` | `ProjectPermissionsScreen` (`feature/permissions`) | Implemented (Autonomy segmented control, Global cap, 5 presets, 17 granular tool controls, Audit log, Reset) |
| 9 | `autonomous_agent_activity` | `AgentActivityScreen` (`feature/agent`) | Implemented (Objective, token/cost summary, task plan checklist, subagent & file changes, Pause/Stop/Approve) |
| 10 | `model_settings_routing` | `ModelsRoutingScreen` (`feature/models`) | Implemented (Auto routing, Private-project provider lock, hierarchy list, Keystore-masked provider keys) |
| 11 | `persistent_memory` | `PersistentMemoryScreen` (`feature/memory`) | Implemented (Global/Project/Session tabs, auto-create toggle, search, add/delete/export) |
| 12 | `workspace_code_editor` | `WorkspaceEditorScreen` (`feature/workspace`) | Implemented (Editor/Files/Terminal tabs, SAF `AI_Workspace` status, diff preview) |
| 13 | `gravity_live_mode` | `GravityLiveScreen` (`feature/live`) | Implemented (UI foundation with pulsing orb, state pills, approval prompt; voice engine pending Phase 4) |
