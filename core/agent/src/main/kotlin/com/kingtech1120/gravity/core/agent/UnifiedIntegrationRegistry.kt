package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.database.IntegrationConfigRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.IntegrationActivityEvent
import com.kingtech1120.gravity.core.model.IntegrationSourceKind
import com.kingtech1120.gravity.core.model.McpServerDescriptor
import com.kingtech1120.gravity.core.model.OperationRisk
import com.kingtech1120.gravity.core.model.PermissionDecision
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import com.kingtech1120.gravity.core.model.UnifiedToolDescriptor
import com.kingtech1120.gravity.core.security.PermissionEvaluator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UnifiedIntegrationRegistry @Inject constructor(
    private val integrationRepo: IntegrationConfigRepository,
    private val mcpClient: StreamableHttpMcpClient,
    private val permissionEvaluator: PermissionEvaluator,
    private val preferencesDataSource: GravityPreferencesDataSource,
) {
    private val exportJson = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private val _activityEvents = MutableStateFlow<List<IntegrationActivityEvent>>(emptyList())
    val activityEvents: StateFlow<List<IntegrationActivityEvent>> = _activityEvents.asStateFlow()

    suspend fun listPermittedTools(policy: PermissionPolicy): List<UnifiedToolDescriptor> {
        val prefs = preferencesDataSource.preferences.first()
        val allCandidates = mutableListOf<UnifiedToolDescriptor>()

        // 1. Built-in Workspace, Browser, and Device-Control tools
        allCandidates += listOf(
            UnifiedToolDescriptor(
                uniqueId = "workspace.read_file",
                humanName = "Read Workspace File",
                description = "Read a file inside the authorized project directory.",
                risk = OperationRisk.LOW,
                requiredPermissions = listOf(PermissionType.FILE_READ),
                sourceKind = IntegrationSourceKind.WORKSPACE,
                sourceId = "workspace",
            ),
            UnifiedToolDescriptor(
                uniqueId = "workspace.write_file",
                humanName = "Write Workspace File",
                description = "Write or patch a file with conflict detection and backup.",
                risk = OperationRisk.MEDIUM,
                requiredPermissions = listOf(PermissionType.FILE_EDIT),
                sourceKind = IntegrationSourceKind.WORKSPACE,
                sourceId = "workspace",
            ),
            UnifiedToolDescriptor(
                uniqueId = "browser.open_preview",
                humanName = "Open Preview Browser",
                description = "Open localhost or HTTPS preview inside Gravity's hardened WebView.",
                risk = OperationRisk.LOW,
                requiredPermissions = listOf(PermissionType.NETWORK_REQUEST),
                requiresNetwork = true,
                sourceKind = IntegrationSourceKind.BROWSER,
                sourceId = "preview",
            ),
            UnifiedToolDescriptor(
                uniqueId = "device.get_information",
                humanName = "Get Device Information",
                description = "Read permitted Android OS, screen, battery, and network info.",
                risk = OperationRisk.LOW,
                requiredPermissions = listOf(PermissionType.FOLDER_ACCESS),
                sourceKind = IntegrationSourceKind.DEVICE_CONTROL,
                sourceId = "device",
            ),
            UnifiedToolDescriptor(
                uniqueId = "device.open_app",
                humanName = "Open Installed App",
                description = "Launch an installed non-sensitive Android app locally (OpenUltron-style device tool).",
                risk = OperationRisk.MEDIUM,
                requiredPermissions = listOf(PermissionType.TERMINAL_COMMAND),
                sourceKind = IntegrationSourceKind.DEVICE_CONTROL,
                sourceId = "device",
            ),
            UnifiedToolDescriptor(
                uniqueId = "device.set_alarm_or_timer",
                humanName = "Set Alarm or Timer",
                description = "Create a local Android alarm or timer via AlarmClock intent without external servers.",
                risk = OperationRisk.LOW,
                requiredPermissions = listOf(PermissionType.TERMINAL_COMMAND),
                sourceKind = IntegrationSourceKind.DEVICE_CONTROL,
                sourceId = "device",
            ),
            UnifiedToolDescriptor(
                uniqueId = "device.adjust_volume",
                humanName = "Adjust Device Volume",
                description = "Adjust media or notification volume locally via Android AudioManager.",
                risk = OperationRisk.LOW,
                requiredPermissions = listOf(PermissionType.TERMINAL_COMMAND),
                sourceKind = IntegrationSourceKind.DEVICE_CONTROL,
                sourceId = "device",
            ),
            UnifiedToolDescriptor(
                uniqueId = "device.toggle_flashlight",
                humanName = "Toggle Flashlight",
                description = "Toggle the device rear camera torch locally via Android CameraManager.",
                risk = OperationRisk.LOW,
                requiredPermissions = listOf(PermissionType.CAMERA),
                sourceKind = IntegrationSourceKind.DEVICE_CONTROL,
                sourceId = "device",
            ),
            UnifiedToolDescriptor(
                uniqueId = "device.pilot_read_screen",
                humanName = "Pilot: Read Visible UI",
                description = "Read non-sensitive UI elements via Gravity Accessibility Service (excludes banking/passwords).",
                risk = OperationRisk.HIGH,
                requiredPermissions = listOf(PermissionType.TERMINAL_COMMAND),
                sourceKind = IntegrationSourceKind.DEVICE_CONTROL,
                sourceId = "device",
            ),
            UnifiedToolDescriptor(
                uniqueId = "device.pilot_tap_element",
                humanName = "Pilot: Tap UI Element",
                description = "Perform a user-confirmed tap on a visible UI element (auto-stops on lock or 5m idle).",
                risk = OperationRisk.HIGH,
                requiredPermissions = listOf(PermissionType.TERMINAL_COMMAND),
                sourceKind = IntegrationSourceKind.DEVICE_CONTROL,
                sourceId = "device",
            ),
        )

        // 2. Discovered MCP tools (namespaced to prevent collisions!)
        val mcpServers = integrationRepo.observeMcpServers().first()
        for (server in mcpServers) {
            if (!server.isEnabled) continue
            if (policy.privacyMode == ProjectPrivacyMode.PRIVATE && !server.isTrustedForPrivateProjects) continue
            val caps = mcpClient.getCachedCapabilities(server.id) ?: continue
            for (tool in caps.tools) {
                allCandidates += UnifiedToolDescriptor(
                    uniqueId = "mcp.${server.id}.${tool.name}",
                    humanName = "${server.name}: ${tool.name}",
                    description = tool.description,
                    inputSchemaJson = tool.inputSchemaJson,
                    outputSchemaJson = tool.outputSchemaJson,
                    risk = tool.risk,
                    requiredPermissions = listOf(tool.requiredPermission),
                    requiresNetwork = true,
                    timeoutSeconds = server.timeoutSeconds,
                    sourceKind = IntegrationSourceKind.MCP,
                    sourceId = server.id,
                    isAvailable = true,
                )
            }
        }

        // 3. Filter strictly by PermissionEvaluator
        return allCandidates.filter { tool ->
            tool.requiredPermissions.all { perm ->
                val decision = permissionEvaluator.evaluate(
                    globalAutonomyCap = prefs.globalAutonomyCap,
                    policy = policy,
                    permissionType = perm,
                    risk = tool.risk,
                )
                decision !is PermissionDecision.Denied
            }
        }
    }

    fun recordActivity(
        integrationName: String,
        connectionStatus: String,
        toolName: String,
        stageSummary: String,
        permissionDecision: String = "Evaluated",
        durationMs: Long = 0L,
        success: Boolean = true,
        sanitizedSummary: String = "",
    ) {
        val evt = IntegrationActivityEvent(
            id = UUID.randomUUID().toString(),
            integrationName = integrationName,
            connectionStatus = connectionStatus,
            toolName = toolName,
            stageSummary = stageSummary,
            permissionDecision = permissionDecision,
            durationMs = durationMs,
            success = success,
            sanitizedSummary = SecretRedactionFilter.redactSecrets(sanitizedSummary).take(200),
            timestampEpochMs = System.currentTimeMillis(),
        )
        _activityEvents.value = (listOf(evt) + _activityEvents.value).take(100)
    }

    /**
     * Exports MCP server configurations without any API keys, bearer tokens, or secrets.
     */
    fun exportSanitizedMcpConfigs(servers: List<McpServerDescriptor>): String =
        exportJson.encodeToString(servers)

    fun importSanitizedMcpConfigs(rawJson: String): Result<List<McpServerDescriptor>> = runCatching {
        exportJson.decodeFromString<List<McpServerDescriptor>>(rawJson)
    }
}
