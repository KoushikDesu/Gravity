# Changelog

All notable changes to **Gravity** (by **King Tech 1120**) are documented in this file.

## [v0.5.0-alpha] - Workspace Engine, Code Editor, Diff Viewer, Terminal & JGit

### Added
- **Workspace Research (`docs/WORKSPACE_ENGINE.md`):** Evaluated SAF, Termux `RUN_COMMAND`, JGit vs libgit2, and native Compose vs Monaco/CodeMirror.
- **Workspace & Filesystem Engine (`ProjectWorkspaceEngine`, `WorkspacePathGuard`):** Multi-project and `temp_workspace` support, expandable explorer, search, atomic writes with `.gravity_backups/` snapshots, SHA-256 conflict detection, unified diff generation, and path traversal/symlink escape protection.
- **Native Compose Code Editor & Diff Viewer (`WorkspaceAndToolsScreens.kt`, `WorkspaceViewModel.kt`):** Adaptive phone/tablet layout with line numbers, undo/redo, find & replace, unsaved indicators, save/discard, and color-coded unified diff view.
- **Terminal Engine (`TerminalEngine`, `TermuxAdapter`, `SshExecutionAdapter`):** Permission-gated sandbox execution with bounded timeouts, output truncation, secret redaction, Termux `RUN_COMMAND` intent integration (`AndroidManifest.xml` `<queries>` + `com.termux.permission.RUN_COMMAND`), and strict SSH host-key fingerprint validation.
- **JGit Engine (`GitEngine`):** Pure-JVM/ART Git repository init, status, stage, unstage, commit, branch list/create/checkout, log, diff, and clone support.
- **Prompt 07 Contracts (`BrowserAndDeviceContracts.kt`):** Extensible permission-gated interfaces for localhost/browser inspection and Android app testing.
- **Tests:** Added `WorkspaceAndGitEngineTests` covering path traversal prevention, diff/SHA-256 conflict detection, JGit init/stage/commit/log, SSH host-key validation, and terminal redaction/truncation.

## [v0.4.0-alpha] - Persistent Memory, Skills, Project Instructions & Multi-Agent Orchestration
- Added `docs/AGENT_INTELLIGENCE.md`, `MemoryCompactionManager`, `SecretRedactionFilter`, `InstructionPrecedenceResolver`, `SkillParser`, `BuiltInSkillsCatalog`, `GravityAgentOrchestrator`, `TaskBoardRepository`, `SkillsLibraryScreen`, `AgentIntelligenceScreen`, and `McpClientTransport`.

## [v0.3.0-alpha] - Intelligent Model Routing & Multi-Provider Gateway
- Added `docs/MODEL_ROUTING.md`, `IntelligentModelRouter`, `MultiProviderGateway`, `ProviderHealthTracker`, `ContextManager`, multi-key provider management, and `DeviceCapabilityModels`.

## [v0.2.0-alpha] - Hermes Gateway & Runtime Integration
- Added `docs/HERMES_RESEARCH.md`, `docs/AGENT_RUNTIME.md`, `HermesGatewayRuntime`, `HermesErrorClassifier`, `HermesToolRegistry`, live SSE chat streaming, and filterable `AgentActivityScreen`.

## [v0.1.0-alpha] - Foundation Phase
- Initialized multi-module Gradle project, `GravityTheme`, `KingTechSplashScreen`, 7-step onboarding, Room/DataStore/Keystore/SAF `AI_Workspace`, 21-category Settings, and `PermissionEvaluator`.
