# Changelog

All notable changes to **Gravity** (by **King Tech 1120**) are documented in this file.

## [v0.6.0-alpha] - Device Control, Embedded Preview Browser & Screenshot Inspection

### Added
- **Device Control Research (`docs/DEVICE_CONTROL.md`):** Documented Android Intents, Package Visibility (`<queries>`), WebView hardening, MediaProjection, AccessibilityService restrictions, and Playwright Android constraints.
- **Native Device Information & App Launcher (`AndroidDeviceInformationProvider`, `AndroidApplicationLauncher`):** Permission-gated device snapshot (OS, model, display, storage, battery, RAM, network — no IMEI/MAC/serial) and safe app/URL launching with `SensitivePackageGuard`.
- **Hardened Preview Browser & Screenshot Capture (`GravityPreviewManager`, `PreviewUrlValidator`, `DeviceControlScreen`):** Embedded WebView with `allowFileAccess=false`, `allowContentAccess=false`, zero `@JavascriptInterface`, localhost vs `10.0.2.2` environment labeling, remote HTTP rejection by default, and privacy-checked preview screenshot capture.
- **Experimental Accessibility Service (`GravityAccessibilityService`, `ExperimentalAccessibilityController`):** Disabled by default, excludes sensitive packages and security dialogs, with immediate emergency stop.
- **Agent Device Tool Registry (`GravityDeviceCapabilityProvider`):** Exposes operational tools (`device.get_information`, `device.open_application`, `device.open_settings`, `browser.open_url`, `browser.get_page_info`, `preview.open`, `preview.refresh`, `preview.close`, `preview.capture_screenshot`, `terminal.execute`) through `PermissionEvaluator` and audit logging.
- **Tests:** Added `DeviceControlTests` covering dev-server URL detection, localhost/emulator/remote validation, remote HTTP rejection, WebView security defaults, and sensitive package exclusion.

## [v0.5.0-alpha] - Workspace Engine, Code Editor, Diff Viewer, Terminal & JGit
- Added `docs/WORKSPACE_ENGINE.md`, `ProjectWorkspaceEngine`, `WorkspacePathGuard`, adaptive `WorkspaceEditorScreen`, `TerminalEngine`, `TermuxAdapter`, `SshExecutionAdapter`, and JGit `GitEngine`.

## [v0.4.0-alpha] - Persistent Memory, Skills, Project Instructions & Multi-Agent Orchestration
- Added `docs/AGENT_INTELLIGENCE.md`, `MemoryCompactionManager`, `SecretRedactionFilter`, `InstructionPrecedenceResolver`, `SkillParser`, `BuiltInSkillsCatalog`, `GravityAgentOrchestrator`, `TaskBoardRepository`, `SkillsLibraryScreen`, `AgentIntelligenceScreen`, and `McpClientTransport`.

## [v0.3.0-alpha] - Intelligent Model Routing & Multi-Provider Gateway
- Added `docs/MODEL_ROUTING.md`, `IntelligentModelRouter`, `MultiProviderGateway`, `ProviderHealthTracker`, `ContextManager`, multi-key provider management, and `DeviceCapabilityModels`.

## [v0.2.0-alpha] - Hermes Gateway & Runtime Integration
- Added `docs/HERMES_RESEARCH.md`, `docs/AGENT_RUNTIME.md`, `HermesGatewayRuntime`, `HermesErrorClassifier`, `HermesToolRegistry`, live SSE chat streaming, and filterable `AgentActivityScreen`.

## [v0.1.0-alpha] - Foundation Phase
- Initialized multi-module Gradle project, `GravityTheme`, `KingTechSplashScreen`, 7-step onboarding, Room/DataStore/Keystore/SAF `AI_Workspace`, 21-category Settings, and `PermissionEvaluator`.
