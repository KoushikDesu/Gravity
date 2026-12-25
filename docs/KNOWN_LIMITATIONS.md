# Known Limitations (`v0.2.0-alpha`)

1. **Requires User-Hosted Hermes Gateway for Live AI:** Gravity connects to a user-configured `hermes gateway` (`api_server.py`) over HTTPS (or localhost/LAN for local testing). Without a configured Hermes server URL, chat clearly reports that the gateway is unconfigured.
2. **Remote Tool Execution & Terminal Bridge Pending:** `HermesToolRegistry` evaluates permissions and redacts arguments locally, while full Android-side file diff application, sandboxed terminal execution, and Git CLI/libgit2 operations remain scheduled for later phases.
3. **Intelligent Multi-Provider Routing Pending:** Model fallback hierarchies and per-provider cooldown probes are scheduled for Prompt 04.
4. **Voice Engine & Gravity Live Audio Pipeline Pending:** Speech-to-Text, Text-to-Speech, and real-time audio streaming are scheduled for a later phase.
5. **Device / Emulator Testing:** Verification in this phase covers Gradle compilation, Kotlin/Compose typechecking, `:app:lintDebug`, and JVM unit tests (`:core:security:testDebugUnitTest`, `:core:agent:testDebugUnitTest`); live on-device testing against a running Hermes server requires an Android emulator or physical device.
