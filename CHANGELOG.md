# Changelog

All notable changes to **Gravity** (by **King Tech 1120**) are documented in this file.

## [v0.3.0-alpha] - Intelligent Model Routing & Multi-Provider Gateway

### Added
- **Model Routing Research & Architecture (`docs/MODEL_ROUTING.md`):** Documented Hermes Agent, Google Gemini API, OpenRouter, OpenAI, Anthropic, LiteLLM, and Ollama protocols, fallback patterns, and token/context strategies.
- **Intelligent Model Router (`IntelligentModelRouter`):** Task-based model selection (`QUICK_CHAT`, `COMMAND_INTERPRETATION`, `CODING`, `DEBUGGING`, `PLANNING`, `REVIEW`, `LARGE_CONTEXT`, `VISION`), manual overrides, role preferences, and Private-project provider lock enforcement.
- **Multi-Provider Streaming & Circuit Breaker (`MultiProviderGateway`, `ProviderHealthTracker`):** Unified SSE streaming for Hermes Gateway, Google Gemini, OpenRouter, OpenAI-compatible, Anthropic Messages API, Ollama, and Custom endpoints with jittered exponential backoff, `429`/`5xx` cooldowns, `401` auth failover, and side-effect-safe retry guards.
- **Context & Token Management (`ContextManager`):** Conservative token estimation, response-budget reservation, recent-turn prioritization, and middle-history summarization.
- **Multi-Key Provider Management & UI:** Supports multiple accounts/keys per provider stored in Android Keystore, priority ordering, enable/disable toggles, Model Intelligence role overrides, and expandable advanced settings in `ModelsRoutingScreen`.
- **Extensible Device Capabilities (`DeviceCapabilityModels.kt`):** Prepared permission-gated descriptors for future Android device, build, browser, terminal, and Git tools.
- **Tests:** Added `IntelligentModelRouterTest` covering automatic routing, manual overrides, Private project lock, circuit-breaker cooldowns, auth errors, and context window trimming.

## [v0.2.0-alpha] - Hermes Gateway & Runtime Integration
- Added `docs/HERMES_RESEARCH.md`, `docs/AGENT_RUNTIME.md`, `HermesGatewayRuntime`, `HermesErrorClassifier`, `HermesToolRegistry`, live SSE chat streaming, and filterable `AgentActivityScreen`.

## [v0.1.0-alpha] - Foundation Phase
- Initialized multi-module Gradle project, `GravityTheme`, `KingTechSplashScreen`, 7-step onboarding, Room/DataStore/Keystore/SAF `AI_Workspace`, 21-category Settings, and `PermissionEvaluator`.
