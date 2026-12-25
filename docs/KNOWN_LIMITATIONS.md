# Known Limitations (`v0.8.0-alpha`)

1. **Physical-Device Testing Postponed:** No Android device or emulator was attached (`adb` testing deferred per user direction). All verification is via Gradle clean build, `:app:lintDebug`, and JVM unit/mock-HTTP-server tests.
2. **Desktop `STDIO` MCP Unsupported on Android:** `McpTransportKind.STDIO` is explicitly rejected on Android; remote/local MCP servers must expose Streamable HTTP.
3. **Mocked Live Services in Tests:** `McpAndIntegrationTests` verifies Streamable HTTP against an embedded JDK `HttpServer`; live third-party MCP servers were not called.
4. **Deferred Features:** Live WebSocket/WebRTC realtime audio, Playwright/CDP remote automation, system-wide `MediaProjection`, interactive SSH streaming, and semantic vector memory embeddings remain deferred.
