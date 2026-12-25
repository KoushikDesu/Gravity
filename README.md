# Gravity

**Gravity** is an Android-native autonomous AI coding agent and mobile development environment developed by **King Tech 1120** (`KS`).

> **Current Phase:** `v0.8.0-alpha` — Advanced MCP & Integration Engine.

## Core Capabilities

- **Minimalist Industrial UI:** Deep black surfaces (`#080808`, `#121212`, `#191919`), crisp white typography, `1px` hairline borders (`#292929`), and selective electric-blue accents (`#3B82F6`).
- **Hermes & Multi-Provider Routing:** `HermesGatewayRuntime`, `IntelligentModelRouter`, `MultiProviderGateway` (Gemini, OpenRouter, Anthropic, OpenAI-compatible, Ollama, Custom), circuit-breaker cooldowns, and `ContextManager`.
- **Agent Intelligence:** Persistent Room memory with secret redaction, `GRAVITY.md`/`AGENTS.md`/`CLAUDE.md` precedence, `SKILL.md` skills library, and bounded multi-agent task board.
- **Workspace, Editor, Terminal & Git:** Adaptive phone/tablet code editor, unified diff viewer, `WorkspacePathGuard`, `TerminalEngine` (Sandbox, Termux `RUN_COMMAND`, SSH host-key validation), and Eclipse JGit `6.10.0`.
- **Device Control, Preview & Voice:** Permission-gated device info, app launcher, hardened WebView preview, `SpeechRecognizer` + `TextToSpeech` + `GravityLiveScreen`.
- **MCP & Unified Integrations:** Streamable HTTP MCP client (`Mcp-Session-Id` + SSE), reusable `HttpIntegrationEngine`, `UnifiedIntegrationRegistry`, and `UntrustedToolResponseGuard`.

## Build & Verification

Requires JDK 21 and Android SDK (API 35 target, API 26 min).

```bash
.\gradlew.bat clean testDebugUnitTest assembleDebug :app:lintDebug --no-daemon
```

See [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md) and [docs/MCP_INTEGRATION_ENGINE.md](docs/MCP_INTEGRATION_ENGINE.md).
