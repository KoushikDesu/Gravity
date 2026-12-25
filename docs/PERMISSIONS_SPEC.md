# Permissions & Autonomy Specification

## 1. Autonomy Modes
- **Private Mode:** Operates strictly within the selected private project. Prohibits unapproved external data transmission, isolates project memory from global memory, requires approval for external services/sensitive actions, and displays a prominent `Private` indicator.
- **Standard Mode:** Permits routine file reading, editing, and project analysis within the authorized workspace. Prompts for destructive, external, credential-related, or potentially costly operations.
- **Turbo Mode:** User-authorized high-autonomy mode minimizing repeated prompts for routine dev operations (file create/edit, directory read, refactoring, permitted commands, approved dependency installs, tests, builds, local Git commits, multi-step plans). Easy to pause/disable/revoke; prominent `Turbo` indicator when active.

## 2. Critical Operations Guard (Enforced Even in Turbo Mode)
Explicit approval or separate permission is ALWAYS required for:
- Accessing credentials and secrets
- Deleting unrelated projects or entire workspaces
- Factory resets or system-wide destructive commands
- Sending private data externally
- Purchasing services or creating paid resources
- Publishing publicly
- Pushing to protected remote branches
- Changing security restrictions
- Irreversible operations outside authorized scope

## 3. Per-Project Configuration & Presets
Presets: `Ask before acting`, `Standard development`, `Turbo development`, `Private development`, `Custom`.  
**Global Boundary Rule:** Global settings define the maximum security boundary. Project permissions may narrow it, never silently override critical global restrictions.

## 4. Granular Tool Permissions (17 Types)
File reading, File creation, File editing, File deletion, Folder access, Terminal commands, Network requests, Package installation, Git operations, GitHub access, Memory reading/writing, Skill installation, Subagent creation, Microphone, Camera, Notifications, Background operation.

Each supports: `Always ask`, `Allow once`, `Allow during this task`, `Allow for this project`, `Deny`.

## 5. Policy Evaluation Order
1. Global security policy / Global autonomy cap
2. Critical-operation Turbo guard
3. Project privacy & autonomy policy
4. Tool-level scope & risk classification
5. Current task-scoped approval
6. User confirmation (recorded in `PermissionAuditEvent`)
