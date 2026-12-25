# Changelog

All notable changes to **Gravity** (by **King Tech 1120**) are documented in this file.

## [v0.7.0-alpha] - Voice Engine, Chat Dictation, TTS & Jarvis Live Mode

### Added
- **Voice Engine Research (`docs/VOICE_ENGINE.md`):** Documented Android `SpeechRecognizer` (main-thread & on-device API 31+ requirements), `TextToSpeech`, OpenAI Realtime API, Gemini Live API, and offline engine trade-offs.
- **Voice Architecture (`VoiceModels.kt`, `VoiceContracts.kt`, `VoiceSessionManager`, `SpokenResponseFormatter`):** Session-scoped voice orchestration with stale-callback rejection, barge-in interruption, secret/code-block spoken response formatting, and voice model capability fields (`supportsAudioInput`, `supportsAudioOutput`, `supportsRealtimeVoice`).
- **Android Speech & TTS Providers (`AndroidSpeechRecognitionProvider`, `AndroidTextToSpeechProvider`):** Main-thread `SpeechRecognizer` with partial/final transcripts and on-device detection, plus `TextToSpeech` with configurable rate, pitch, and `stop()` interruption.
- **Chat Composer Voice, Jarvis Live & Voice Settings:** Added `RECORD_AUDIO` permission handling, live partial transcript banner, edit-before-send, upgraded `GravityLiveScreen`, and full Voice & Audio settings (sliders, privacy disclosure, cloud approval, reset).
- **Realtime Contracts (`RealtimeVoiceTransport`):** Extensible interfaces prepared for future WebSocket/WebRTC realtime voice streaming.
- **Tests:** Added `VoiceEngineTests` covering partial/final transcription, stale callback rejection, permission denial, interruption/cancellation, spoken-response formatting, and cloud privacy policy.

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
