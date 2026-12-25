# Gravity Workspace, Editor, Terminal & Git Engine (`v0.5.0-alpha`)

**Access Date:** `2026-12-25`

## 1. Researched References

| Area | Official Repository / Docs | Key Decisions |
|---|---|---|
| **Storage Access Framework** | `https://developer.android.com/guide/topics/providers/document-provider` | Use `ACTION_OPEN_DOCUMENT_TREE` for user-owned `AI_Workspace`, plus app-private `filesDir/workspaces` & `temp_workspace` for fast POSIX file I/O and JGit repositories without requesting `MANAGE_EXTERNAL_STORAGE`. |
| **Code Editor** | Monaco (`https://github.com/microsoft/monaco-editor`), CodeMirror (`https://github.com/codemirror/dev`) | **Chosen: Native Jetpack Compose Editor**. Avoids WebView IME/touch-selection quirks, bundle bloat, and JS bridge overhead; provides offline syntax highlighting, line numbers, undo/redo, search/replace, and unified diff comparison. |
| **Terminal & Termux** | Termux (`https://github.com/termux/termux-app`), `RUN_COMMAND` (`https://github.com/termux/termux-app/wiki/RUN_COMMAND-Intent`) | Support `TerminalEngine` with `APP_SANDBOX`, `TERMUX` (`com.termux.RUN_COMMAND` + `com.termux.permission.RUN_COMMAND` + `<queries>`), `SSH` (strict host-key verification contract), and `HERMES_REMOTE`. |
| **Git Engine** | JGit (`https://github.com/eclipse-jgit/jgit`) vs libgit2 (`https://github.com/libgit2/libgit2`) | **Chosen: Eclipse JGit (`6.10.x`)**. Pure JVM/ART compatible without NDK/JNI `libgit2` binary packaging; supports init, status, stage, unstage, commit, diff, branches, checkout, log, and remote config. |
| **Coding Agent Workflows** | Codex (`https://github.com/openai/codex`), Claude Code (`https://code.claude.com/docs/`), Hermes (`https://github.com/NousResearch/hermes-agent`) | Path-canonicalized filesystem tools, unified diff previews, atomic writes with backup snapshots, conflict detection, and strict `PermissionEvaluator` gating. |

## 2. Security & Sandbox Architecture
- **Path Traversal & Symlink Escape Prevention (`WorkspacePathGuard`):** Canonicalizes every target path (`toRealPath()` / `canonicalFile`) and verifies it remains strictly inside the authorized project root. Symlinks pointing outside the workspace are rejected.
- **Ignored Directories:** `.git`, `build`, `.gradle`, `node_modules`, `.cxx`, and `__pycache__` are excluded from content indexing/search by default.
- **Terminal Safety:** Every command passes through `PermissionEvaluator`, enforces working-directory containment, bounded timeout, output truncation, cancellation, and `SecretRedactionFilter` on logs/output.
- **SSH Safety:** Host-key verification is mandatory; passwords and private keys are never hardcoded or logged.
- **Git Safety:** Remote push/pull/clone require explicit user authorization; force-push and destructive history rewrites are never automated.
