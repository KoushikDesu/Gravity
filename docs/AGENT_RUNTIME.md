# Agent Runtime & Gateway Specification (`v0.2.0-alpha`)

## 1. Core Contracts (`:core:agent`)

- `AgentRuntime`: Lifecycle entry point (`connect`, `disconnect`, `healthCheck`, `listCapabilities`, `startSession`, `resumeSession`, `getTaskStatus`).
- `AgentConnection`: Manages runtime endpoint configuration, auth headers (via `CredentialRepository`), connection state (`DISCONNECTED`, `CONNECTING`, `CONNECTED`, `RECONNECTING`, `ERROR`), and health diagnostics.
- `AgentSession`: Represents an active conversation/task session (`sendMessage`, `events: Flow<AgentEvent>`, `submitApproval`, `pause`, `resume`, `cancel`).
- `AgentConfiguration`: Typed configuration for system instructions, max iterations, task timeout, response verbosity, reasoning effort, streaming toggle, and debug logging.
- `ToolRegistry` & `ToolExecutor`: Typed tool invocation records with scope, permission requirement, risk level, and **sensitive-argument redaction**.

## 2. Hermes Gateway Adapter (`HermesGatewayRuntime`)

- Connects to user-configured Hermes `api_server` URL (HTTPS required for remote hosts; `localhost`/`127.0.0.1`/`10.0.2.2` permitted for local dev).
- Uses `Authorization: Bearer <API_SERVER_KEY>` retrieved on-demand from Android Keystore.
- **Health Check:** `GET /v1/models` with bounded timeout.
- **Streaming Chat:** `POST /v1/chat/completions` with `"stream": true`, parsing `data: {...}` SSE chunks into `AgentEvent.Delta` / `AgentEvent.Completed` / `AgentEvent.Error`.
- **Error Classification:** Typed `AgentError` (`RuntimeUnavailable`, `ConnectionFailure`, `AuthenticationFailure`, `ModelUnavailable`, `RateLimited`, `ContextLimitExceeded`, `InvalidToolCall`, `PermissionDenied`, `CommandFailed`, `WorkspaceUnavailable`, `SessionExpired`, `UnsupportedCapability`, `Cancelled`, `Unknown`).
- **Retry Safety:** Bounded exponential backoff **only** for idempotent/transient connection errors (`ConnectionFailure`, `RateLimited`) before any side-effecting tool has executed.

## 3. Private Project & Approval Enforcement

Before `HermesGatewayRuntime` dispatches a request for a **Private** project:
1. `PermissionEvaluator` checks `ProjectPrivacyMode.PRIVATE` and `privateProviderLock`.
2. If the configured runtime endpoint is an unapproved external host, dispatch is **blocked** with `AgentError.PermissionDenied` and a clear explanation—never silently weakened.
3. Consequential tool requests pause the task in `AgentTaskStatus.WAITING_FOR_APPROVAL`, persist a `PermissionAuditEvent`, and resume only on explicit user approval.
