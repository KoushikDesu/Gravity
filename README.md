# Gravity — Autonomous Android AI Coding Agent

**Developed by King Tech 1120**

---

## Latest Release Download (`v1.0.0`)

- **Download Latest APK (Installable Debug-Signed):** [Gravity-v1.0.0-debug.apk](https://github.com/KoushikDesu/Gravity/releases/latest/download/Gravity-v1.0.0-debug.apk) (22.6 MB | Android 8.0+ / API 26+)
- **Local Release Folder:** [`release/Gravity-v1.0.0-debug.apk`](release/Gravity-v1.0.0-debug.apk)
- **Unsigned R8 Release APK:** [`release/Gravity-v1.0.0-release-unsigned.apk`](release/Gravity-v1.0.0-release-unsigned.apk) (4.73 MB — requires release keystore signing)
- **SHA-256 Checksums:** [`release/Gravity-v1.0.0-checksums.sha256`](release/Gravity-v1.0.0-checksums.sha256)
  - `Gravity-v1.0.0-debug.apk`: `de6905085e8368fbda67472bf47aefcd7ab78a282b5f6cebe4420407271a5abc`
  - `Gravity-v1.0.0-release-unsigned.apk`: `8b7037b7b8fecc9a1e76795802a2c8acab9589589314580e663b2c859a4d33ed`

---

## About Gravity

**Gravity** is an Android-native autonomous AI coding agent built with Kotlin, Jetpack Compose, Room, DataStore, and Android Keystore encryption.

### Key Capabilities
- **KING TECH 1120 Intro & Minimal Black/White/Blue UI:** Full-screen startup video with parallel initialization, edge-to-edge display-cutout support, and KS branding.
- **Hermes Gateway & Multi-Provider Model Routing:** Connects to Hermes Gateway, Gemini, OpenRouter, OpenAI-compatible APIs, Anthropic, and Ollama with capability-based routing and circuit-breaker fallback.
- **Granular Autonomy & Privacy:** Enforced **Private**, **Standard**, and **Turbo** modes with per-project `PermissionEvaluator` policies and Android Keystore-encrypted credentials.
- **Workspace, Code Editor, Terminal & Git:** Project explorer (`AI_Workspace`), path-traversal protection, unified diffs, sandbox/Termux/SSH terminal adapters, and JGit version control.
- **Memory, Skills & Multi-Agent Orchestration:** Room-backed persistent memory, `SKILL.md` / `GRAVITY.md` instructions, and a bounded specialist agent task board.
- **Device Control, Preview Browser & Voice:** Sandboxed localhost preview browser, Android `SpeechRecognizer` + `TextToSpeech` (Jarvis / Gravity Live mode).
- **MCP & HTTP Integrations:** Streamable HTTP MCP client (`tools/list`, `resources/list`, `prompts/list`, `tools/call`), `HttpIntegrationEngine`, and `UntrustedToolResponseGuard`.
- **Automatic Wednesday GitHub Updates:** Checks `https://github.com/KoushikDesu/Gravity/releases/latest` every Wednesday (and on-demand in **Settings -> About & Updates**) with **Update** / **Cancel** prompts.

---

## Previous Releases & APKs

| Version | Build | Notes | Download / Artifact |
|---|---|---|---|
| **v1.0.0** | `10` | Final audit, R8 release build, Wednesday GitHub auto-update, watermark-free intro video & icon | [v1.0.0 Release](https://github.com/KoushikDesu/Gravity/releases/tag/v1.0.0) |
| **v0.8.0-alpha** | `8` | Advanced MCP Streamable HTTP client, HTTP integration engine, Unified Integration Registry | [v0.8.0-alpha](https://github.com/KoushikDesu/Gravity/releases/tag/v0.8.0-alpha) |
| **v0.7.0-alpha** | `7` | Voice engine (`SpeechRecognizer`, `TextToSpeech`, Gravity Live / Jarvis mode) | [v0.7.0-alpha](https://github.com/KoushikDesu/Gravity/releases/tag/v0.7.0-alpha) |
| **v0.6.0-alpha** | `6` | Device capability engine, sandboxed Preview Browser, optional Accessibility Service | [v0.6.0-alpha](https://github.com/KoushikDesu/Gravity/releases/tag/v0.6.0-alpha) |
| **v0.5.0-alpha** | `5` | `AI_Workspace` explorer, code editor, Termux/SSH terminal adapters, JGit integration | [v0.5.0-alpha](https://github.com/KoushikDesu/Gravity/releases/tag/v0.5.0-alpha) |
| **v0.4.0-alpha** | `4` | Persistent memory, `SKILL.md` / `GRAVITY.md`, multi-agent task board | [v0.4.0-alpha](https://github.com/KoushikDesu/Gravity/releases/tag/v0.4.0-alpha) |
| **v0.3.0-alpha** | `3` | Intelligent Model Router, multi-key Keystore vault, circuit-breaker fallback | [v0.3.0-alpha](https://github.com/KoushikDesu/Gravity/releases/tag/v0.3.0-alpha) |
| **v0.2.0-alpha** | `2` | Hermes Gateway runtime integration, Thinking & Activity panel | [v0.2.0-alpha](https://github.com/KoushikDesu/Gravity/releases/tag/v0.2.0-alpha) |
| **v0.1.0-alpha** | `1` | Initial Android foundation, Stitch UI, splash animation, Settings & Permissions | [v0.1.0-alpha](https://github.com/KoushikDesu/Gravity/releases/tag/v0.1.0-alpha) |

---

## User Guide (PDF)

Read the complete step-by-step manual in PDF format:
- **[Gravity User Guide (PDF)](docs/Gravity_User_Guide.pdf)**
- Additional docs: [Installation Guide](docs/INSTALLATION_GUIDE.md) | [Architecture Overview](docs/ARCHITECTURE_OVERVIEW.md) | [Final Audit](docs/FINAL_APPLICATION_AUDIT.md) | [Release Testing Report](docs/RELEASE_TESTING_REPORT.md)
