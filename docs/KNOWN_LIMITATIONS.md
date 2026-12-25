# Known Limitations (`v0.1.0-alpha`)

1. **No Live AI / Hermes Backend Yet:** Chat replies use a clearly labeled unconfigured/preview runtime state rather than a live LLM or Hermes connection.
2. **No Real Terminal / Shell Execution:** Terminal and Git screens provide configuration and UI structure; actual command execution and Git CLI/libgit2 integration are scheduled for Phase 3.
3. **No Voice Engine / Gravity Live Audio Pipeline:** Microphone and Gravity Live screens provide UI foundations; Speech-to-Text, Text-to-Speech, and real-time audio streaming are scheduled for Phase 4.
4. **Device / Emulator Testing:** Verification in this phase covers Gradle compilation, Kotlin/Compose typechecking, lint, and JVM unit tests; on-device SAF and Keystore instrumentation tests require an Android emulator or physical device.
5. **Custom Fonts:** `Inter` and `JetBrains Mono` font files are not bundled in `res/font/` yet; `GravityTypography` uses system SansSerif and Monospace fallbacks until licensed `.ttf` assets are added.
