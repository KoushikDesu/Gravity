# Gravity Voice Engine & Jarvis Live Architecture (`v0.7.0-alpha`)

**Access Date:** `2026-12-25`

## 1. Verified References

| Component / API | Official Reference | Key Architectural Findings |
|---|---|---|
| **Android `SpeechRecognizer`** | `https://developer.android.com/reference/android/speech/SpeechRecognizer` | All calls (`startListening`, `stopListening`, `cancel`, `destroy`) must run on the **Main** thread. Supports `EXTRA_PARTIAL_RESULTS`. API 31+ adds `isOnDeviceRecognitionAvailable` / `createOnDeviceSpeechRecognizer`; standard `createSpeechRecognizer` may route audio to OEM/cloud services. |
| **Android `TextToSpeech`** | `https://developer.android.com/reference/android/speech/tts/TextToSpeech` | Provides system voices, `setSpeechRate`, `setPitch`, `UtteranceProgressListener`, and `stop()` for immediate barge-in cancellation. |
| **Android Audio Recording** | `https://developer.android.com/media/platform/mediarecorder` | Requires runtime `RECORD_AUDIO` permission; background capture is restricted by Android lifecycle policies. |
| **OpenAI Realtime API** | `https://platform.openai.com/docs/guides/realtime` | WebRTC / WebSocket (`PCM16`), ephemeral `client_secret` tokens, JSON control events (`session.update`, `response.audio.delta`, barge-in truncation). |
| **Gemini Live API** | `https://ai.google.dev/gemini-api/docs/live` | Bidirectional WebSocket (`BidiGenerateContentSetup`, `RealtimeInput`, `BidiGenerateContentToolCall`). |
| **Offline Engines Evaluated** | Whisper (`https://github.com/openai/whisper`), whisper.cpp (`https://github.com/ggml-org/whisper.cpp`), Vosk (`https://github.com/alphacep/vosk-api`), Piper (`https://github.com/rhasspy/piper`) | Bundling multi-hundred-MB native models inside the APK is deferred to keep APK size lean; Gravity starts with Android `SpeechRecognizer` + `TextToSpeech`. |

## 2. Architecture & Privacy Guarantees
- **Session-Scoped Callback Guard:** Every `VoiceSession` carries a unique `sessionId`. Stale `SpeechRecognizer` or `TextToSpeech` callbacks from prior/cancelled sessions are ignored.
- **Spoken Response Formatting (`SpokenResponseFormatter`):** Strips fenced code blocks, terminal logs, and secrets (`SecretRedactionFilter`), and condenses long answers to concise spoken summaries.
- **Voice Privacy (`VoicePrivacyPolicy`):**
  - Microphone activates **only** on explicit user tap (no hidden always-on listening).
  - Raw audio is never persisted by default.
  - Private projects block cloud voice processing unless explicitly approved by the user.
  - Immediate Mute, Stop, and Cancel controls release microphone and TTS resources immediately.
- **Realtime Voice Contracts:** Extensible `RealtimeVoiceTransport` interfaces are defined for future OpenAI Realtime / Gemini Live WebSocket/WebRTC sessions without claiming live realtime streaming is operational yet.
