# Changelog

All notable changes to **Gravity** (by **King Tech 1120**) are documented in this file.

## [v0.1.0-alpha] - Unreleased (Foundation Phase)

### Added
- **Project & Build Foundation:** Multi-module Gradle Kotlin DSL project (`app`, `core:model`, `core:designsystem`, `core:security`, `core:datastore`, `core:database`, `core:storage`, `core:agent`) with version catalog (`gradle/libs.versions.toml`).
- **Gravity Design System:** Translated Google Stitch design tokens (`GravityColors`, `GravityTypography`, `GravityShapes`, `GravitySpacing`) with dark, light, and system theme support plus reusable Compose components.
- **Startup & Onboarding:** Native SplashScreen handoff to `KingTechSplashScreen` (particle convergence, `KING TECH 1120` light sweep, `KS` + `GRAVITY` reveal, reduced-motion support, optional startup sound toggle) and 7-step first-launch onboarding with DataStore persistence.
- **Main Chat & Navigation Drawer:** Compose chat interface with top-left two-line menu, `KS` brand button, collapsible **Thinking & Activity** panel, persistent **Agent Task Controls** bar, approval card UI, and `ModalNavigationDrawer` with local Room conversation persistence (create, rename, pin, archive, delete with confirmation, search).
- **Complete Settings Navigation:** `SettingsHubScreen` with search across all 21 settings categories and dedicated destinations for General, Appearance, Notifications, AI Providers & API Keys, Models & Routing, Agent Behavior & Autonomy, Project Permissions, Persistent Memory, Skills, Workspace & Storage, Terminal, Git, Voice, Privacy & Security, Developer Options, Diagnostics, Backup & Restore, and About.
- **Permission & Security Architecture:** `AutonomyMode` (`PRIVATE`, `STANDARD`, `TURBO`), `ProjectPrivacyMode`, `PermissionPreset`, 17 `PermissionType` controls, `PermissionEvaluator` with critical-operation Turbo guards, `PermissionAuditEvent` Room persistence, and Android Keystore-backed `CredentialRepository`.
- **Shared `AI_Workspace`:** Storage Access Framework (`ACTION_OPEN_DOCUMENT_TREE`) repository managing `AI_Workspace/{Projects,Memory,Skills,temp,Logs,Downloads,Backups,Exports}` with permission-revocation detection and reconnect flow.
- **Agent Runtime Interfaces:** Clean contracts for `AgentRuntime`, `AgentSession`, `ToolRegistry`, `ToolExecutor`, `ModelRouter`, `MemoryRepository`, `SkillRegistry`, and `ExecutionEnvironment` ready for Hermes integration.
- **Documentation:** Full product, design, permissions, architecture, versioning, and implementation status docs in `docs/`.
