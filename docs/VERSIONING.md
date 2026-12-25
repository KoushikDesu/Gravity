# Versioning Strategy

Gravity follows **Semantic Versioning 2.0.0** (`MAJOR.MINOR.PATCH[-PRERELEASE]`).

## Version Stages

| Version | Milestone | Meaning |
|---|---|---|
| `v0.1.0-alpha` | Foundation Phase (Current) | Android-native Compose UI, design system, Room/DataStore, Keystore, SAF workspace, permission engine, agent interfaces. |
| `v0.2.0-alpha` | Hermes & Provider Runtime | Real provider adapters, Hermes integration, live streaming responses, tool execution bridge. |
| `v0.3.0-alpha` | Workspace Execution & Git | Local/sandboxed terminal, file editor diffs, Git status/commit/branch operations. |
| `v0.4.0-beta` | Memory, Skills & Voice | Persistent vector/indexed memory, Skill packages, Voice typing, Gravity Live mode. |
| `v1.0.0` | Production Release | Full security hardening, automated E2E tests, signed release APK. |

## Rules

- Do not tag a production release (`v1.0.0`) until all phases pass security and integration verification.
- `versionCode` in `app/build.gradle.kts` increments monotonically on every release candidate.
