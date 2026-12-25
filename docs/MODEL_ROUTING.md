# Intelligent Model Routing & Context Architecture (`v0.3.0-alpha`)

**Access Date:** `2026-12-25`

## 1. Researched Sources & Protocol Findings

| Provider / Framework | Official Reference | Auth & Endpoints Verified | Streaming & Routing Notes |
|---|---|---|---|
| **Hermes Agent** | `https://github.com/NousResearch/hermes-agent` | `Authorization: Bearer <API_SERVER_KEY>`, `POST /v1/chat/completions`, `GET /v1/models` (port `8642`) | OpenAI-compatible SSE; `model` field is passed through, though server-side `config.yaml` / active portal determines backend routing unless configured otherwise. |
| **Google Gemini API** | `https://ai.google.dev/` | Native: `x-goog-api-key` on `generateContent` / `streamGenerateContent`; OpenAI Compat: `Authorization: Bearer` on `https://generativelanguage.googleapis.com/v1beta/openai/chat/completions` | Supports `reasoning_effort`, vision, tools, and large context windows (1M+ tokens on Pro/Flash). |
| **OpenRouter** | `https://openrouter.ai/docs` | `Authorization: Bearer <OPENROUTER_API_KEY>`, `POST https://openrouter.ai/api/v1/chat/completions`, `GET /api/v1/models` | Supports provider failover automatically and opt-in model fallback via `"models": [...]` array; `:free` models have strict RPM/RPD caps (429). |
| **OpenAI API** | `https://platform.openai.com/docs` | `Authorization: Bearer <OPENAI_API_KEY>`, `POST https://api.openai.com/v1/chat/completions`, `GET /v1/models` | Standard SSE (`data: {...}` + `data: [DONE]`). |
| **Anthropic API** | `https://docs.anthropic.com/` | `x-api-key: <KEY>`, `anthropic-version: 2023-06-01`, `POST https://api.anthropic.com/v1/messages` | Typed SSE events (`message_start`, `content_block_delta` with `text_delta`, `message_stop`). Requires `max_tokens`. |
| **LiteLLM** | `https://github.com/BerriAI/litellm` | Router pattern reference | Pre-call context-window checks, `ContextWindowExceededError` (400) routing to larger-context models without tripping deployment circuit breakers, and cooldowns on 429/408/5xx. |
| **Ollama** | `https://github.com/ollama/ollama` | Local/LAN `http://localhost:11434/v1/chat/completions` (OpenAI-compat) or `/api/chat`, `GET /api/tags` | Local/self-hosted models ideal for `Private` projects and offline/low-cost fallback; no API key required locally. |

## 2. Architecture Decisions

1. **Provider-Agnostic Routing (`IntelligentModelRouter`):**
   - Evaluates `TaskType` (`QUICK_CHAT`, `CODING`, `PLANNING`, `REVIEW`, `LARGE_CONTEXT`, `DEBUGGING`, `VISION`, `COMMAND_INTERPRETATION`), `ModelCapabilities`, `ProviderHealthStatus`, circuit-breaker cooldowns, `ProjectPrivacyMode`, and user overrides (`ModelSelectionPolicy`).
2. **Pre-Call Context & Token Management (`ContextManager`):**
   - Estimates tokens conservatively (`~3.5 chars/token` + per-message framing overhead), reserves `responseBudgetTokens`, preserves system instructions and permission rules, and trims/summarizes older middle turns before overflowing the target model's context window.
3. **Circuit Breaker & Safe Fallback (`ProviderHealthTracker` + `ModelExecutionCoordinator`):**
   - `429` (Rate limit), `5xx` (Outage), and network timeouts trigger bounded exponential backoff with jitter and temporary provider/key cooldowns.
   - `401`/`403` (Invalid credentials) immediately mark the specific key `AUTH_ERROR` and fail over to the next active key or provider.
   - `400`/`413` (Context length exceeded) bypass retries on the same model and route to a larger-context fallback model without tripping the provider's circuit breaker.
   - **Side-Effect Guard:** Retries and fallbacks are **strictly blocked** once any partial output or side-effecting tool call has started.
4. **Multi-Key Vault (`CredentialRepository`):**
   - Multiple accounts and multiple keys per provider are stored as `keyId -> encryptedSecret` in Android Keystore, with priority order, enable/disable toggle, and optional monthly token/spend limits in Room/DataStore. Raw keys are never stored in Room, DataStore, logs, or exports.
5. **Hermes Compatibility:**
   - Gravity preserves `HermesGatewayRuntime` as a first-class `ModelProvider` mode. Passing `modelId` in `/v1/chat/completions` requests client-side model selection when supported by the user's Hermes gateway, while server-side routing remains governed by the gateway's `~/.hermes/config.yaml`.

## 3. Implementation Limitations (`v0.3.0-alpha`)
- Live provider HTTP calls require user-supplied API keys or a running Ollama/Hermes instance; automated verification in this phase uses deterministic mock providers and local test fixtures.
- Exact BPE/SentencePiece tokenizers are not bundled in the APK to keep binary size small; conservative character-based estimation is used.
- Full Android device-control tools (running builds, inspecting apps, Git CLI) are prepared via extensible `DeviceCapability` / `ToolRegistry` interfaces, with execution deferred to later phases.
