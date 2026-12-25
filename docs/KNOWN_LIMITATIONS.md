# Known Limitations (`v0.6.0-alpha`)

1. **No Emulator or Physical Device Connected:** `adb devices` reported 0 attached devices during this phase; verification covers Gradle compilation, Kotlin/Compose typechecking, `:app:lintDebug`, and JVM unit tests (`DeviceControlTests`, `WorkspaceAndGitEngineTests`, `AgentIntelligenceTests`, `IntelligentModelRouterTest`, `HermesAgentTests`, `PermissionEvaluatorTest`).
2. **Playwright / Remote Browser Automation Deferred:** Playwright cannot run inside an Android APK without a host-side ADB/CDP daemon; `BrowserController` operates via Gravity's hardened embedded WebView.
3. **Experimental Accessibility Service:** `GravityAccessibilityService` is disabled by default and requires explicit user activation in Android System Accessibility Settings.
4. **System-Wide MediaProjection Deferred:** Screenshot capture currently targets Gravity's embedded preview WebView; full-screen `MediaProjection` requires per-session Android system consent.
5. **Voice, SSH Streaming, and Live MCP Pending:** Scheduled for subsequent phases.
