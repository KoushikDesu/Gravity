# Hermes Agent Research & Integration Evaluation

**Target Project:** `NousResearch/hermes-agent`  
**Official Repository:** `https://github.com/NousResearch/hermes-agent`  
**License:** MIT License (with OAuth Client ID non-reuse clause for forks/redistributions)  
**Pinned Reference:** Hermes Agent `v0.x` / `v1.x` (`pyproject.toml` `requires-python >= 3.11`, `api_server.py` gateway architecture)

---

## 1. Verified Hermes Agent Architecture

- **Tech Stack:** Primarily Python (~88%, managed via `uv` and `pyproject.toml`, requiring Python `>=3.11`) and TypeScript (~8.8%).
- **Core Loop (`agent/run_agent.py`):** `AIAgent` manages the turn-based reasoning loop, tool dispatch, context compaction, and `ProviderTransport` abstractions (Anthropic, OpenAI ChatCompletions/Responses, OpenRouter, Nous Portal, Bedrock, local vLLM).
- **Server & Gateway Interfaces:**
  - `hermes gateway` starts `api_server.py` (default port `8642`), exposing an **OpenAI-compatible REST + SSE streaming API** (`/v1/chat/completions`, `/v1/models`) secured by `API_SERVER_ENABLED=true` and `API_SERVER_KEY` (`Authorization: Bearer <token>`).
  - `hermes acp` provides Agent Client Protocol support for editor integrations.
- **Persistence, Memory & Skills:**
  - Local SQLite with **FTS5** for session transcripts, state, and persistent memory.
  - Open-standard **`SKILL.md`** skill packages (`~/.hermes/skills/`) loaded on demand.
  - Native **MCP client** configured via `mcp_servers` in `~/.hermes/config.yaml`.
- **Execution Environments:** Local terminal, Docker (hardened), SSH Remote, Modal, Singularity, and cloud sandboxes.
- **Android / Termux Status:** Termux (`aarch64`) is Tier-2 / best-effort. Known limitations include lack of `systemd` (`hermes gateway install` unavailable), `~/.hermes` sandbox conflicts if multiple apps access it, and `uv` wheel/permission constraints.

## 2. Integration Architecture Comparison

### Option A: Embedded Local Runtime (Rejected for Direct APK)
Embedding CPython 3.11+, `uv`, native scientific/build wheels, and an unrestricted shell inside an Android APK without Termux faces severe barriers:
- Android SELinux `W^X` restrictions block executing arbitrary downloaded binaries/interpreters.
- Heavy APK size, RAM/battery drain, and OS background process termination.

### Option B: Remote Hermes Backend via Secure Gateway (Chosen Primary)
Gravity runs natively on Android (Jetpack Compose) and connects as a client to a user-controlled Hermes `api_server` (`hermes gateway`) over **HTTPS** (or explicit localhost/LAN for local testing):
- **Auth:** Bearer token (`API_SERVER_KEY`) encrypted at rest in **Android Keystore**.
- **Streaming:** Standard SSE (`stream: true`) on `/v1/chat/completions` with clean cancellation and bounded transient-error retries.
- **Privacy & Permissions:** Gravity's local `PermissionEvaluator` evaluates project autonomy (`Private`, `Standard`, `Turbo`) and blocks unapproved external transmission before requests leave the device.

### Option C: Hybrid Abstraction (Supported via `AgentRuntime` Interfaces)
Gravity's `:core:agent` module defines transport-agnostic interfaces (`AgentRuntime`, `AgentConnection`, `AgentSession`, `ToolRegistry`), allowing a future Termux companion bridge or local-network discovery adapter to coexist with the remote HTTPS gateway without rewriting UI or database layers.

## 3. Security & Licensing Compliance
- **MIT Attribution:** Gravity does not bundle Hermes source code; it communicates via standard HTTP/SSE client contracts.
- **Credential Isolation:** Server URLs and Bearer tokens are stored in Android Keystore (`CredentialRepository`), never in `AI_Workspace`, DataStore plaintext, or logs.
- **OAuth Clause:** Gravity never embeds or reuses Nous Research's Google Cloud OAuth Client ID.
