# Known Limitations (`v1.0.0`)

1. **No Physical-Device / Emulator Run Yet:** All 45 automated tests ran on the JVM with mocks/local sockets; on-device UI, `MediaPlayer` hardware decoding, `SpeechRecognizer`, `TextToSpeech`, and `FileProvider` APK install handoff require physical Android testing.
2. **Unsigned Release APK:** `Gravity-v1.0.0-release-unsigned.apk` is R8-minified and resource-shrunk, but unsigned (no private production keystore is stored in the repo). Use `Gravity-v1.0.0-debug.apk` for direct testing/sideloading.
3. **MCP `STDIO` Unsupported on Android:** Desktop subprocess-based MCP servers (`STDIO`) cannot execute inside Android's sandbox; `STREAMABLE_HTTP` is supported and `HTTP_SSE` is experimental.
4. **Voice Realtime Transport:** Gravity Live provides turn-based `SpeechRecognizer` + `TextToSpeech`; full-duplex WebSocket/WebRTC audio streaming is not active.
5. **Android Sandbox Shell Limits:** Arbitrary Linux desktop toolchains are not bundled inside Gravity; Termux (`RUN_COMMAND`) or SSH is required for full Linux CLI workflows.
