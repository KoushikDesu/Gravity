# Gravity Product Specification

**Developer:** King Tech 1120 (`KS`)  
**Platform:** Android-native (Kotlin + Jetpack Compose, minSdk 26, targetSdk 35)  
**Version:** `v0.1.0-alpha`

## 1. Vision
Gravity is a personal AI development headquarters inside a smartphone—combining conversational AI simplicity, transparent autonomous-agent execution, strict per-project security boundaries, and local `AI_Workspace` file ownership.

## 2. Startup & Branding
- Native Android `SplashScreen` transitions seamlessly into `KingTechSplashScreen` (~1.2s total):
  1. Absolute black (`#000000`) canvas.
  2. Converging white particle streaks with subtle blue accent (`0–400ms`).
  3. Clean white `KING TECH 1120` typography with subtle light sweep (`400–850ms`).
  4. Smooth handoff to `KS` icon + `GRAVITY` + `"Build anything. Anywhere."` (`850–1200ms`).
  5. Optional short original electronic chime (user-toggleable in Settings, no copyrighted audio).
  6. Reduced-motion alternative (instant fade, zero particle/sweep motion).
- First-launch 7-step onboarding (Welcome, Theme & Language, `AI_Workspace` SAF selection, Optional Provider Setup, Permission Explanation, Optional Voice Config, Completion) runs once and is persisted in DataStore.

## 3. Hermes-Style Thinking & Activity
- Collapsible **Thinking & Activity** panel inside chat messages.
- Displays truthful, structured execution events (`Started`, `Planning`, `ReadingFiles`, `EditingFiles`, `ExecutingCommand`, `WaitingForApproval`, `ModelFallback`, `Error`, `Completed`, `Cancelled`).
- Never fabricates hidden chain-of-thought.
- Supports collapse/expand, copy summary, view tool logs, modified files, command output, subagent activity, model/provider info, and token/cost metrics when available.

## 4. Persistent Agent Task Controls
While a task is active or paused:
- Current task & step progress (`Step X/Y`)
- Pause / Resume / Stop / Retry
- Open activity details / Open modified files / Approve pending action
- Safe cancellation clearly reports whether partial changes remain.

## 5. Complete Settings (21 Categories)
General, Appearance, Notifications, AI Providers & API Keys, Models, Automatic Model Routing, Model Hierarchy, Agent Behavior, Autonomy & Permissions, Project Permissions, Persistent Memory, Skills, Workspace & Storage, Terminal & Execution, Git & Version Control, Voice & Audio, Privacy & Security, Developer Options, Diagnostics, Backup & Restore, About & Updates.

## 6. Shared `AI_Workspace`
User-selected shared folder via Android Storage Access Framework (`ACTION_OPEN_DOCUMENT_TREE`):
`AI_Workspace/{Projects, Memory, Skills, temp, Logs, Downloads, Backups, Exports}`.
API keys and internal databases remain strictly in app-private encrypted storage.
