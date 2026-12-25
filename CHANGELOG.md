# Changelog

All notable changes to **Gravity** (by **King Tech 1120**) are documented in this file.

## [v0.8.0-alpha] - Advanced MCP & Integration Engine

### Added
- **MCP Architecture & Research (`docs/MCP_INTEGRATION_ENGINE.md`):** Evaluated `modelcontextprotocol.io`, `kotlin-sdk`, and `java-sdk`; implemented Streamable HTTP JSON-RPC 2.0 (`initialize` -> `Mcp-Session-Id` -> `notifications/initialized` -> `tools/list`, `tools/call`, `resources/list`, `prompts/list`) over Gravity's `HttpURLConnection` + `kotlinx.serialization.json` stack.
- **Streamable HTTP MCP Client (`StreamableHttpMcpClient`):** Supports `STREAMABLE_HTTP` (and legacy SSE responses), Android Keystore Bearer/API-key auth, configurable timeouts, bounded retries, HTTPS enforcement, and explicit rejection of unsupported desktop `STDIO` subprocesses on Android.
- **Reusable HTTP API Engine (`HttpIntegrationEngine`):** Supports `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, query parameters, headers, JSON bodies, Keystore auth, idempotent-only retries, and response redaction/truncation.
- **Unified Integration Registry (`UnifiedIntegrationRegistry`):** Namespaces remote MCP tools (`mcp.<serverId>.<toolName>`), filters tools by `PermissionEvaluator` and Private-project boundaries, tracks factual integration activity, and provides sanitized JSON import/export (zero secrets exported).
- **Untrusted Response & Prompt-Injection Guard (`UntrustedToolResponseGuard`):** Flags suspicious override instructions, redacts secrets, bounds output size, and wraps external tool outputs.
- **Room Persistence & UI (`IntegrationsScreen`, `McpServerEntity`, `HttpIntegrationEntity`):** Manage MCP servers, inspect discovered tools/resources/prompts, view unified tools, and monitor integration activity.
- **Tests:** Added `McpAndIntegrationTests` using an embedded JDK `HttpServer` for Streamable HTTP + `Mcp-Session-Id` + SSE verification, prompt-injection/secret redaction, sanitized export, and transport compatibility.

## [v0.7.0-alpha] - Voice Engine, Chat Dictation, TTS & Jarvis Live Mode
- Added `docs/VOICE_ENGINE.md`, `VoiceSessionManager`, `SpokenResponseFormatter`, `AndroidSpeechRecognitionProvider`, `AndroidTextToSpeechProvider`, Chat composer voice input, `GravityLiveScreen`, and Voice Settings UI.

## [v0.6.0-alpha] - Device Control, Embedded Preview Browser & Screenshot Inspection
- Added `docs/DEVICE_CONTROL.md`, `AndroidDeviceInformationProvider`, `AndroidApplicationLauncher`, `GravityPreviewManager`, `GravityAccessibilityService`, `GravityDeviceCapabilityProvider`, and `DeviceControlScreen`.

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
