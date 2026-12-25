# Changelog

All notable changes to **Gravity** (by **King Tech 1120**) are documented in this file.

## [v0.2.0-alpha] - Hermes Gateway & Runtime Integration

### Added
- **Hermes Agent Research (`docs/HERMES_RESEARCH.md` & `docs/AGENT_RUNTIME.md`):** Documented `NousResearch/hermes-agent` (MIT license), `api_server.py` (`hermes gateway`, port `8642`, `/v1/chat/completions`, `/v1/models`, `API_SERVER_KEY` Bearer auth), SQLite FTS5 sessions, `SKILL.md`, and Android/Termux compatibility constraints.
- **Hermes Gateway Runtime (`HermesGatewayRuntime`):** Implemented `AgentRuntime` and `AgentConnection` over HTTPS (with localhost HTTP allowed for local dev), Android Keystore Bearer token auth, SSE token streaming, health check (`GET /v1/models`), cancellation, pause/resume hooks, and bounded transient-error retries.
- **Private Project & Permission Enforcement:** Enforces `ProjectPrivacyMode.PRIVATE` provider/gateway trust boundaries and routes tool evaluations through `PermissionEvaluator` with `PermissionAuditEvent` logging and sensitive-argument redaction (`ToolInvocationRecord.redactedArguments()`).
- **Typed Error Classification (`HermesErrorClassifier`):** Maps HTTP status codes and network exceptions to 14 typed `AgentError` variants with retry-safety guards.
- **UI & Activity History Wiring:** Connected `ChatViewModel` to live streaming responses, updated Settings (`AI providers & API keys` for Hermes Gateway setup/test, `Agent behavior` for system instructions/streaming/verbosity/reasoning effort), and added filterable `AgentActivityScreen` event history.
- **Tests:** Added unit tests in `:core:agent` (`HermesAgentTests`) and `:core:security` (`PermissionEvaluatorTest`).

## [v0.1.0-alpha] - Foundation Phase

### Added
- Multi-module Gradle Kotlin DSL project (`app`, `core:model`, `core:designsystem`, `core:security`, `core:datastore`, `core:database`, `core:storage`, `core:agent`).
- `GravityTheme` design system, `KingTechSplashScreen`, 7-step `OnboardingScreen`, `MainChatScreen`, `GravityDrawerContent`, 21-category `SettingsHubScreen`, `ProjectPermissionsScreen`, `AndroidKeystoreCredentialRepository`, and `SafWorkspaceRepository`.
