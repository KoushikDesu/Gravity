# Gravity Architecture

## Module Dependency Graph

```text
:app
 ├── :core:designsystem
 ├── :core:model
 ├── :core:security     ──▶ :core:model
 ├── :core:datastore    ──▶ :core:model
 ├── :core:database     ──▶ :core:model
 ├── :core:storage      ──▶ :core:model
 └── :core:agent        ──▶ :core:model, :core:security
```

## Layer Separation
- **UI (`app/feature/*`):** Jetpack Compose screens, stateless components, unidirectional data flow.
- **Presentation (`*ViewModel`):** `StateFlow` UI state, Hilt-injected repositories/use-cases.
- **Domain & Contracts (`core/model`, `core/agent`, `core/security`):** Pure Kotlin models, `PermissionEvaluator`, `AgentRuntime`, `ToolRegistry`, `ModelRouter`, `MemoryRepository`, `SkillRegistry`, `ExecutionEnvironment`.
- **Data (`core/database`, `core/datastore`, `core/storage`, `core/security`):** Room v1 (`exportSchema = true`), Preferences DataStore, SAF `DocumentFile` workspace, Android Keystore AES-256-GCM credential vault.

## Hermes Integration Preparation
- No Hermes SDK, endpoint, or package name is assumed or hardcoded in `v0.1.0-alpha`.
- `core/agent` defines runtime-agnostic interfaces (`AgentRuntime`, `AgentSession`, `AgentEvent`) so a future Hermes adapter (whether local JNI/binary, local HTTP/WebSocket bridge, or remote API) can be plugged in via Hilt without modifying UI or database layers.
- Android compatibility notes: Android restricts arbitrary background execution and untrusted native binary execution (`W^X` / SELinux); future execution backends must run through `ExecutionEnvironment` and user-visible Foreground Services when long-running.
