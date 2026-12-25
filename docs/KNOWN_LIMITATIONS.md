# Known Limitations (`v0.3.0-alpha`)

1. **Live Provider Calls Require User Credentials / Local Servers:** Automated verification in this phase uses mock providers and local test fixtures; live requests to Gemini, OpenRouter, OpenAI, Anthropic, Ollama, or Hermes require user-configured keys or endpoints.
2. **Conservative Token Estimation:** Exact BPE/SentencePiece tokenizers are not bundled in the APK; `ContextManager` uses conservative character-based estimation (`~3.5 chars/token`).
3. **Hermes Model Selection Behavior:** Passing `modelId` in `/v1/chat/completions` requests client-side model selection, though a user's Hermes gateway `config.yaml` may override or constrain backend model routing.
4. **Device & Workspace Execution Pending:** `DeviceCapability` descriptors are defined and permission-mapped, while actual terminal execution, Gradle build debugging, and Git CLI/libgit2 operations remain scheduled for future phases.
5. **Emulator / Physical Device Testing:** Verification covers Gradle compilation, Kotlin/Compose typechecking, `:app:lintDebug`, and JVM unit tests; on-device UI/Keystore/SAF testing requires an emulator or physical device.
