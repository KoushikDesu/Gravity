# Gravity v1.0.0 — Architecture Overview

## Module Graph
- `:core:model` — Pure Kotlin domain models (Chat, Projects, Permissions, Providers, Memory, Skills, Orchestration, Workspace/Git, Device/Preview, Voice, MCP, Integrations).
- `:core:designsystem` — Black/White/Electric-Blue Compose theme (`GravityTheme`), typography, spacing, and reusable components (`GravityKsBrandMark`, `GravityCard`, `GravityBadge`, `GravityEmptyState`).
- `:core:security` — Android Keystore AES/GCM encryption (`KeystoreCryptoManager`, `CredentialRepository`), `PermissionEvaluator`, `SecretRedactionFilter`.
- `:core:datastore` — User preferences (`GravityPreferencesDataSource`) for theme, autonomy cap, Hermes config, model routing, voice settings, and Wednesday auto-update state.
- `:core:database` — Room v4 database (`GravityDatabase`) with non-destructive `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, DAOs, and repositories.
- `:core:storage` — `ProjectWorkspaceEngine` (`AI_Workspace`), `WorkspacePathGuard`, `TerminalEngine` (Sandbox, Termux `RUN_COMMAND`, SSH), and `GitEngine` (JGit).
- `:core:agent` — `HermesGatewayRuntime`, `IntelligentModelRouter`, `AgentOrchestrator`, `StreamableHttpMcpClient`, `HttpIntegrationEngine`, `UnifiedIntegrationRegistry`, `UntrustedToolResponseGuard`, `VoiceEngine`.
- `:app` — Jetpack Compose UI, Hilt DI (`AppModule`), `KingTechSplashScreen` (`R.raw.gravity_intro`), `GitHubUpdateManager`, `GravityAccessibilityService`, and `MainActivity`.
