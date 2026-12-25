# Known Limitations (`v0.5.0-alpha`)

1. **Android Sandbox & Termux Constraints:** App-sandbox shell commands run under Gravity's unprivileged UID; Termux `RUN_COMMAND` requires Termux installed, `com.termux.permission.RUN_COMMAND` granted, and `allow-external-apps=true` in `~/.termux/termux.properties`.
2. **SSH Transport:** `SshExecutionAdapter` validates host, port, username, and mandatory host-key fingerprint; full interactive SSH session streaming is deferred.
3. **Browser & Device Control:** `BrowserControlBridge` and `AndroidDeviceBridge` define permission-gated contracts for Prompt 07.
4. **Live Provider & Hardware Testing:** Automated verification uses JGit/temp-directory fixtures and mocks; on-device Termux, SAF, and live LLM testing require an Android emulator or physical device.
