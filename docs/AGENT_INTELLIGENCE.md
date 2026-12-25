# Agent Intelligence Architecture (`v0.4.0-alpha`)

**Access Date:** `2026-12-25`

## 1. Researched Architectures & Verified Sources

| System | Repository / Docs | Key Patterns Adopted by Gravity |
|---|---|---|
| **Hermes Agent** | `https://github.com/NousResearch/hermes-agent` | SQLite FTS5 persistent memory, `SKILL.md` closed-loop skills, `mcp_servers` in `config.yaml`. |
| **OpenAI Codex** | `https://github.com/openai/codex` | `AGENTS.md` hierarchical project instructions (closest file wins), localized memory index. |
| **Claude Code** | `https://code.claude.com/docs/` | `CLAUDE.md` project instructions, `MEMORY.md` persistent learnings, lazy-loaded `SKILL.md` (name/description upfront, full body on demand). |
| **Google Antigravity** | `https://antigravity.google/` | Explicit subagent roles, workspace isolation, structured task plans, transparent activity. |
| **Microsoft AutoGen** | `https://github.com/microsoft/autogen` | Event-driven actor/role message passing (`AgentMessage`). |
| **CrewAI** | `https://github.com/crewAIInc/crewAI` | Explicit `AgentRole` + `AgentAssignment` + hierarchical/sequential delegation. |
| **LangGraph** | `https://github.com/langchain-ai/langgraph` | Typed central state + durable task board (`Pending`, `Assigned`, `Running`, `WaitingForApproval`, `Completed`, `Failed`, `Cancelled`) + cycle prevention. |
| **Model Context Protocol** | `https://github.com/modelcontextprotocol` | Host-Client-Server decoupling, JSON-RPC 2.0, `tools/*`, `resources/*`, `prompts/*`, `stdio` & `Streamable HTTP` transports. |

## 2. Gravity Design Decisions

### A. Persistent Memory & Secret Exclusion
- **Structured Room Persistence:** `MemoryMetadataEntity` stores scope (`GLOBAL`, `PROJECT`, `SESSION`), `MemoryCategory`, `MemoryImportance`, `isPinned`, `projectId`, `isPrivateIsolated`, and optional `embeddingRef` placeholder for future vector search.
- **Secret Filtering (`SecretRedactionFilter`):** Rejects/redacts API keys (`sk-`, `AIza`, `ghp_`, `xoxb-`), Bearer tokens, passwords, and sensitive env vars (`API_KEY=`, `SECRET=`, `TOKEN=`) before automatic or manual persistence.
- **Strict Isolation:** Private project memories (`isPrivateIsolated = true`) are never surfaced to other projects or unapproved cloud providers.

### B. Instruction Precedence (`GRAVITY.md`, `AGENTS.md`, `CLAUDE.md`)
Precedence order (highest to lowest):
1. **Mandatory Security & Permission Policies** (`PermissionEvaluator`, Global Cap, Private Lock) — *never overridden*.
2. **Explicit User Message** (current turn intent).
3. **Project Instructions** (`GRAVITY.md` > `AGENTS.md` > `CLAUDE.md`, closest directory takes precedence; never auto-overwritten).
4. **Global Agent Instructions** (configured in Settings).

### C. Skills System (`SKILL.md`)
- Supports Markdown `SKILL.md` parsing (optional YAML frontmatter `name`, `description`, `version`, `category`, `requiredCapabilities`, `requiredPermissions` + Markdown body).
- **Untrusted Import Rule:** Imported skills are tagged `source = IMPORTED_UNTRUSTED` and **cannot** grant themselves permissions or bypass `PermissionEvaluator`.
- Includes 9 built-in instruction-based starter skills (Code analysis, Debugging, Android development, Web development, Git workflows, Testing, Code review, Project documentation, Architecture planning).

### D. Multi-Agent Orchestration & Shared Task Board
- **Roles:** Lead, Architect, Developer, Debugger, Reviewer, Tester, Research, Documentation.
- **Bounded Execution (`AgentExecutionPolicy`):** Default conservative limits for mobile (`maxConcurrentAgents = 2`, `maxDelegationDepth = 2`, `maxIterations = 8`, `tokenBudget = 24_000`, `taskTimeoutSeconds = 120`).
- **Cycle Prevention:** `TaskBoardValidator` detects circular dependencies (DFS cycle check) before assigning tasks.
- **Model Router Integration:** Maps specialist roles to `TaskType` (`Research -> LARGE_CONTEXT`, `Debugger -> REASONING/DEBUGGING`, `Developer -> CODING`, `Reviewer -> REVIEW`, `Documentation -> QUICK_CHAT`).
- **Honest UI:** Single-model requests are never misrepresented as multi-agent execution.

### E. Future Tool & MCP Interfaces
Prepared `McpClientTransport`, `McpServerDescriptor`, `McpToolDefinition`, `McpResourceDescriptor`, and `McpPromptDescriptor` in `:core:agent` (all gated by `PermissionEvaluator` and audit logging; live MCP transport execution deferred to later phases).
