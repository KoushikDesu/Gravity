# Known Limitations (`v0.7.0-alpha`)

1. **No Emulator or Physical Device Connected:** `adb devices` reported 0 attached devices; microphone/TTS hardware behavior was verified via JVM unit tests with mock speech providers rather than live audio hardware.
2. **Realtime WebSocket/WebRTC Audio Deferred:** `RealtimeVoiceTransport` defines the contract for OpenAI Realtime and Gemini Live, while live bidirectional audio streaming is deferred.
3. **Android `SpeechRecognizer` Cloud Fallback:** On devices without API 31+ on-device speech packs, `SpeechRecognizer` may route audio to Google/OEM cloud services; Gravity requires explicit `cloudVoiceApproved` consent and blocks cloud voice in Private projects by default.
4. **Playwright, `MediaProjection`, SSH Streaming, and Live MCP Deferred:** Scheduled or documented for future phases.
