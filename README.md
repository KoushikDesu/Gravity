# Gravity

**Gravity** is an Android-native autonomous AI coding agent and mobile development environment developed by **King Tech 1120** (`KS`).

> **Current Phase:** `v0.1.0-alpha` — Android Foundation & Design System Implementation (Prompt 02).  
> Autonomous agent execution, Hermes integration, live voice engine, and production APK signing are scheduled for subsequent development phases.

## Core Principles

- **Minimalist Industrial UI:** Deep black surfaces (`#080808`, `#121212`, `#191919`), crisp white typography, `1px` hairline borders (`#292929`), and selective electric-blue accents (`#3B82F6`).
- **Truthful Agent Transparency:** Collapsible **Thinking & Activity** panel renders structured execution events—never fabricated chain-of-thought.
- **Security-First Autonomy:** Global security boundary + per-project permission profiles (`Private`, `Standard`, `Turbo`) + 17 granular tool permissions + Android Keystore credential vault.
- **Shared `AI_Workspace`:** Storage Access Framework (`ACTION_OPEN_DOCUMENT_TREE`) integration for user-owned `AI_Workspace/` outside app-private storage.

## Module Structure

```text
gravity/
├── app/                 # Compose UI, Navigation, ViewModels, Onboarding, Splash
├── core/
│   ├── model/           # Domain models, enums, permission & agent contracts
│   ├── designsystem/    # GravityTheme, colors, typography, shapes, reusable components
│   ├── security/        # Android Keystore crypto, CredentialRepository, PermissionEvaluator
│   ├── datastore/       # DataStore preferences (theme, onboarding, workspace URI, caps)
│   ├── database/        # Room database (conversations, messages, projects, policies, audit)
│   ├── storage/         # SAF AI_Workspace repository & directory management
│   └── agent/           # AgentRuntime, ToolRegistry, ModelRouter, MemoryRepository interfaces
└── docs/                # Specifications, architecture, roadmap, status
```

## Build & Verification

Requires Android Studio / JDK 21 and Android SDK (API 35 target, API 26 min).

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

See [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md) for current progress and [docs/FEATURE_ROADMAP.md](docs/FEATURE_ROADMAP.md) for upcoming phases.
