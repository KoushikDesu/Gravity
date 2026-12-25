# Changelog

All notable changes to **Gravity** (by **King Tech 1120**) are documented in this file.

## [v0.4.0-alpha] - Persistent Memory, Skills, Project Instructions & Multi-Agent Orchestration

### Added
- **Agent Intelligence Research (`docs/AGENT_INTELLIGENCE.md`):** Documented memory, `AGENTS.md`/`CLAUDE.md`/`GRAVITY.md`, `SKILL.md`, multi-agent orchestration, and Model Context Protocol (MCP) architecture decisions.
- **Persistent Memory & Secret Filtering (`MemoryCompactionManager`, `SecretRedactionFilter`):** Room-backed memory persistence across restarts with pinning, editing, scoped clearing, Private-project isolation, and automatic redaction of API keys/tokens/secrets.
- **Project Instructions Precedence (`InstructionPrecedenceResolver`):** Resolves `GRAVITY.md` > `AGENTS.md` > `CLAUDE.md` by closest directory depth alongside Global Settings while keeping Mandatory Security Policy non-overridable.
- **Gravity Skills System (`SkillParser`, `BuiltInSkillsCatalog`, `SkillsLibraryScreen`):** Supports Markdown `SKILL.md` import/export, 9 built-in starter skills, custom skill creation/deletion, and untrusted-import sandboxing (`IMPORTED_UNTRUSTED` cannot grant permissions).
- **Multi-Agent Orchestration & Shared Task Board (`GravityAgentOrchestrator`, `TaskBoardRepository`, `AgentIntelligenceScreen`):** Specialist roles (`Lead`, `Architect`, `Developer`, `Debugger`, `Reviewer`, `Tester`, `Research`, `Documentation`), bounded execution (`maxConcurrentAgents`, `maxDelegationDepth`, `tokenBudget`), DFS cycle detection, and cancellation propagation.
- **MCP Preparation (`McpModels.kt`, `McpClientTransport`):** Typed interfaces for `stdio` and `Streamable HTTP` MCP servers gated by `PermissionEvaluator`.
- **Tests:** Added `AgentIntelligenceTests` covering secret filtering, instruction precedence, skill parsing, untrusted skill handling, cycle detection, and delegation limits.

## [v0.3.0-alpha] - Intelligent Model Routing & Multi-Provider Gateway
- Added `docs/MODEL_ROUTING.md`, `IntelligentModelRouter`, `MultiProviderGateway`, `ProviderHealthTracker`, `ContextManager`, multi-key provider management, and `DeviceCapabilityModels`.

## [v0.2.0-alpha] - Hermes Gateway & Runtime Integration
- Added `docs/HERMES_RESEARCH.md`, `docs/AGENT_RUNTIME.md`, `HermesGatewayRuntime`, `HermesErrorClassifier`, `HermesToolRegistry`, live SSE chat streaming, and filterable `AgentActivityScreen`.

## [v0.1.0-alpha] - Foundation Phase
- Initialized multi-module Gradle project, `GravityTheme`, `KingTechSplashScreen`, 7-step onboarding, Room/DataStore/Keystore/SAF `AI_Workspace`, 21-category Settings, and `PermissionEvaluator`.
