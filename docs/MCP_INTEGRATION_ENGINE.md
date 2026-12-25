# Gravity Advanced MCP & Integration Engine (`v0.8.0-alpha`)

**Access Date:** `2026-12-25`

## 1. Official MCP Research & SDK Evaluation

- **Official Specification:** `https://modelcontextprotocol.io`
- **Kotlin SDK:** `https://github.com/modelcontextprotocol/kotlin-sdk` (`io.modelcontextprotocol:kotlin-sdk:0.16.0`, Ktor-based)
- **Java SDK:** `https://github.com/modelcontextprotocol/java-sdk`

### Transport & Dependency Decision
Instead of adding a heavy Ktor dependency tree solely for MCP, Gravity implements the **MCP Streamable HTTP** JSON-RPC 2.0 specification directly on top of Gravity's existing `HttpURLConnection` + `kotlinx.serialization.json` networking stack:
- **Handshake:** `POST` `initialize` (`protocolVersion: "2024-11-05"`) → capture `Mcp-Session-Id` response header → `POST` `notifications/initialized`.
- **Operations:** `tools/list`, `tools/call`, `resources/list`, `prompts/list` with `Mcp-Session-Id` header and support for both `application/json` and `text/event-stream` (SSE) responses.
- **Transport Support Matrix:**
  - `STREAMABLE_HTTP` (Remote HTTPS or localhost dev): **Fully Implemented (Android-compatible)**
  - `HTTP_SSE` (Legacy SSE): **Experimental**
  - `STDIO` (Desktop child-process): **Unsupported on Standard Android** (explicitly rejected; never simulated)

## 2. Unified Integration Registry & Namespacing
`UnifiedIntegrationRegistry` aggregates:
- Built-in Gravity tools, Workspace tools, Browser/Preview tools, Device-control tools, HTTP API integrations, and discovered MCP tools.
- **Collision Prevention:** Remote MCP tools are namespaced as `mcp.<serverId>.<toolName>`.
- **Permission Filtering:** Only currently available and `PermissionEvaluator`-permitted tools are exposed to Hermes and specialist agents.

## 3. Security & Untrusted-Response Protections (`UntrustedToolResponseGuard`)
- **Prompt Injection & Hidden Instructions:** Scans remote tool descriptions and responses for override phrases (`ignore previous instructions`, `system prompt:`, `<system>`, etc.) and wraps remote payloads in explicit `[UNTRUSTED EXTERNAL TOOL OUTPUT]` boundaries.
- **Output Bounding:** Truncates excessive remote tool outputs (`maxOutputChars = 16_000`).
- **Credential Protection:** `API` keys, bearer tokens, and passwords are stored encrypted in Android Keystore (`CredentialRepository`), never exported in sanitized JSON configs, and redacted from logs/outputs via `SecretRedactionFilter`.
- **Private Project Isolation:** Private projects block unapproved remote MCP servers and HTTP integrations.
- **Turbo Guard:** Turbo mode never overrides critical security boundaries or untrusted remote execution rules.

## 4. Configuration Example (Sanitized Export)
```json
{
  "id": "mcp_github_remote",
  "name": "GitHub MCP",
  "transport": "STREAMABLE_HTTP",
  "endpointOrCommand": "https://mcp.example.com/mcp",
  "authType": "BEARER_TOKEN",
  "timeoutSeconds": 30,
  "isEnabled": true,
  "isTrustedForPrivateProjects": false
}
```
*(Credentials are stored separately in Android Keystore and never included in exported JSON.)*
