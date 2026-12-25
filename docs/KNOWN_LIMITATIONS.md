# Known Limitations (`v0.4.0-alpha`)

1. **Instruction-Based Skills & Simulated Multi-Agent Board:** Built-in skills and specialist roles are instruction- and coordination-level until local workspace file editing, terminal execution, and Git tools are implemented in future phases.
2. **Semantic Vector Memory Pending:** Room stores `embeddingRef` placeholders for future vector search; current retrieval uses keyword + pin/importance ranking.
3. **Live MCP Transport Pending:** `McpClientTransport` and `McpServerDescriptor` define the contract, while live `stdio` / `Streamable HTTP` client execution is deferred to a future phase.
4. **Live Provider Calls Require User Credentials:** Automated verification uses mock providers and local fixtures.
5. **Emulator / Physical Device Testing:** Verification covers Gradle compilation, Kotlin/Compose typechecking, `:app:lintDebug`, and JVM unit tests; on-device UI/Keystore/SAF testing requires an emulator or physical device.
