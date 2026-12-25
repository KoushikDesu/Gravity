package com.kingtech1120.gravity.feature.integrations

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.agent.StreamableHttpMcpClient
import com.kingtech1120.gravity.core.agent.UnifiedIntegrationRegistry
import com.kingtech1120.gravity.core.database.IntegrationConfigRepository
import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.designsystem.components.GravityBadge
import com.kingtech1120.gravity.core.designsystem.components.GravityButton
import com.kingtech1120.gravity.core.designsystem.components.GravityCard
import com.kingtech1120.gravity.core.designsystem.components.GravityEmptyState
import com.kingtech1120.gravity.core.designsystem.components.GravitySwitch
import com.kingtech1120.gravity.core.designsystem.components.GravityTextField
import com.kingtech1120.gravity.core.designsystem.components.GravityTopBar
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography
import com.kingtech1120.gravity.core.model.HttpIntegrationConfig
import com.kingtech1120.gravity.core.model.IntegrationActivityEvent
import com.kingtech1120.gravity.core.model.McpAuthType
import com.kingtech1120.gravity.core.model.McpConnectionStatus
import com.kingtech1120.gravity.core.model.McpServerCapabilitiesSnapshot
import com.kingtech1120.gravity.core.model.McpServerDescriptor
import com.kingtech1120.gravity.core.model.McpTransportKind
import com.kingtech1120.gravity.core.model.UnifiedToolDescriptor
import com.kingtech1120.gravity.core.security.CredentialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class IntegrationsUiState(
    val mcpServers: List<McpServerDescriptor> = emptyList(),
    val httpIntegrations: List<HttpIntegrationConfig> = emptyList(),
    val availableTools: List<UnifiedToolDescriptor> = emptyList(),
    val activityEvents: List<IntegrationActivityEvent> = emptyList(),
    val inspectedCapabilities: McpServerCapabilitiesSnapshot? = null,
    val statusMessage: String? = null,
)

@HiltViewModel
class IntegrationsViewModel @Inject constructor(
    private val integrationRepo: IntegrationConfigRepository,
    private val mcpClient: StreamableHttpMcpClient,
    private val registry: UnifiedIntegrationRegistry,
    private val credentialRepository: CredentialRepository,
    private val permissionRepository: PermissionRepository,
) : ViewModel() {

    private val availableTools = MutableStateFlow<List<UnifiedToolDescriptor>>(emptyList())
    private val inspectedCapabilities = MutableStateFlow<McpServerCapabilitiesSnapshot?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<IntegrationsUiState> = combine(
        integrationRepo.observeMcpServers(),
        integrationRepo.observeHttpIntegrations(),
        availableTools,
        registry.activityEvents,
        inspectedCapabilities,
        statusMessage,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        IntegrationsUiState(
            mcpServers = values[0] as List<McpServerDescriptor>,
            httpIntegrations = values[1] as List<HttpIntegrationConfig>,
            availableTools = values[2] as List<UnifiedToolDescriptor>,
            activityEvents = values[3] as List<IntegrationActivityEvent>,
            inspectedCapabilities = values[4] as McpServerCapabilitiesSnapshot?,
            statusMessage = values[5] as String?,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IntegrationsUiState())

    init {
        refreshTools()
    }

    fun refreshTools() {
        viewModelScope.launch {
            val policy = permissionRepository.observePolicy("default").first()
            availableTools.value = registry.listPermittedTools(policy)
        }
    }

    fun addMcpServer(
        name: String,
        endpoint: String,
        transport: McpTransportKind,
        authType: McpAuthType,
        rawToken: String,
        trustedForPrivate: Boolean,
    ) {
        if (name.isBlank() || endpoint.isBlank()) return
        viewModelScope.launch {
            val id = "mcp_${UUID.randomUUID().toString().take(8)}"
            if (authType != McpAuthType.NONE && rawToken.isNotBlank()) {
                credentialRepository.saveApiKey(StreamableHttpMcpClient.keyIdFor(id), rawToken)
            }
            integrationRepo.saveMcpServer(
                McpServerDescriptor(
                    id = id,
                    name = name.trim(),
                    transport = transport,
                    endpointOrCommand = endpoint.trim(),
                    authType = authType,
                    isEnabled = true,
                    isTrustedForPrivateProjects = trustedForPrivate,
                ),
            )
            statusMessage.value = "Saved MCP server '${name.trim()}'."
            refreshTools()
        }
    }

    fun toggleServerEnabled(server: McpServerDescriptor) {
        viewModelScope.launch {
            integrationRepo.saveMcpServer(server.copy(isEnabled = !server.isEnabled))
            refreshTools()
        }
    }

    fun deleteMcpServer(server: McpServerDescriptor) {
        viewModelScope.launch {
            mcpClient.disconnect(server.id)
            credentialRepository.deleteApiKey(StreamableHttpMcpClient.keyIdFor(server.id))
            integrationRepo.deleteMcpServer(server.id)
            refreshTools()
        }
    }

    fun testAndDiscover(server: McpServerDescriptor) {
        viewModelScope.launch {
            val start = System.currentTimeMillis()
            registry.recordActivity(server.name, "Connecting", "initialize", "Connecting to MCP server")
            val res = mcpClient.connect(server)
            val duration = System.currentTimeMillis() - start
            res.onSuccess {
                val caps = mcpClient.getCachedCapabilities(server.id)
                inspectedCapabilities.value = caps
                integrationRepo.saveMcpServer(
                    server.copy(connectionStatus = McpConnectionStatus.CONNECTED, lastError = null),
                )
                registry.recordActivity(
                    integrationName = server.name,
                    connectionStatus = "Connected",
                    toolName = "tools/list",
                    stageSummary = "Discovered ${caps?.tools?.size ?: 0} tools, ${caps?.resources?.size ?: 0} resources",
                    durationMs = duration,
                    success = true,
                )
                statusMessage.value = "Connected to '${server.name}' (${caps?.tools?.size ?: 0} tools)."
                refreshTools()
            }.onFailure { err ->
                val msg = err.message ?: "Connection failed"
                integrationRepo.saveMcpServer(
                    server.copy(
                        connectionStatus = if (err is UnsupportedOperationException) McpConnectionStatus.UNSUPPORTED else McpConnectionStatus.ERROR,
                        lastError = msg,
                    ),
                )
                registry.recordActivity(
                    integrationName = server.name,
                    connectionStatus = "Error",
                    toolName = "initialize",
                    stageSummary = msg,
                    durationMs = duration,
                    success = false,
                )
                statusMessage.value = msg
            }
        }
    }

    fun exportSanitizedJson(): String = registry.exportSanitizedMcpConfigs(uiState.value.mcpServers)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntegrationsScreen(
    onBack: () -> Unit,
    viewModel: IntegrationsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = GravityTheme.colors
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableStateOf("MCP") }
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .safeDrawingPadding(),
    ) {
        GravityTopBar(
            title = "Integrations & MCP",
            subtitle = "${uiState.mcpServers.size} servers • ${uiState.availableTools.size} permitted tools",
            onBack = onBack,
            actions = {
                IconButton(onClick = { clipboard.setText(AnnotatedString(viewModel.exportSanitizedJson())) }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Export sanitized MCP JSON", tint = colors.textSecondary)
                }
                GravityButton(text = "Add", icon = Icons.Default.Add, onClick = { showAddDialog = true })
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("MCP", "Tools", "Activity").forEach { tab ->
                GravityButton(
                    text = tab,
                    isPrimary = selectedTab == tab,
                    onClick = {
                        selectedTab = tab
                        if (tab == "Tools") viewModel.refreshTools()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        uiState.statusMessage?.let { msg ->
            Text(
                text = msg,
                style = GravityTypography.monoSmall,
                color = colors.electricBlue,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        Spacer(Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
            when (selectedTab) {
                "MCP" -> {
                    if (uiState.mcpServers.isEmpty()) {
                        GravityEmptyState(
                            title = "No MCP servers configured",
                            subtitle = "Add a Streamable HTTP MCP server. Credentials are stored in Android Keystore and never exported.",
                            icon = Icons.Default.Hub,
                            actionLabel = "Add MCP server",
                            onAction = { showAddDialog = true },
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(uiState.mcpServers, key = { it.id }) { server ->
                                val statusColor = when (server.connectionStatus) {
                                    McpConnectionStatus.CONNECTED -> colors.success
                                    McpConnectionStatus.ERROR, McpConnectionStatus.UNSUPPORTED -> colors.error
                                    else -> colors.textMuted
                                }
                                GravityCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(server.name, style = GravityTypography.labelLarge, color = colors.onSurface)
                                            Text("${server.transport.displayName} (${server.transport.compatibilityLabel})", style = GravityTypography.bodySmall, color = colors.textSecondary)
                                            Text(server.endpointOrCommand, style = GravityTypography.monoSmall, color = colors.textMuted)
                                        }
                                        GravitySwitch(checked = server.isEnabled, onCheckedChange = { viewModel.toggleServerEnabled(server) })
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        GravityBadge(text = server.connectionStatus.displayName, color = statusColor)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            GravityButton(text = "Test", icon = Icons.Default.Refresh, isPrimary = false, onClick = { viewModel.testAndDiscover(server) })
                                            IconButton(onClick = { viewModel.deleteMcpServer(server) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete server", tint = colors.error)
                                            }
                                        }
                                    }
                                }
                            }
                            uiState.inspectedCapabilities?.let { caps ->
                                item {
                                    GravityCard(borderColor = colors.electricBlue) {
                                        Text("Discovered on ${caps.serverName}", style = GravityTypography.labelLarge, color = colors.electricBlue)
                                        Text(
                                            "Tools: ${caps.tools.size} • Resources: ${caps.resources.size} • Prompts: ${caps.prompts.size}",
                                            style = GravityTypography.monoSmall,
                                            color = colors.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "Tools" -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(uiState.availableTools, key = { it.uniqueId }) { tool ->
                            GravityCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(tool.humanName, style = GravityTypography.labelLarge, color = colors.onSurface, modifier = Modifier.weight(1f))
                                    GravityBadge(text = tool.sourceKind.displayName)
                                }
                                Text(tool.uniqueId, style = GravityTypography.monoSmall, color = colors.electricBlue)
                                Spacer(Modifier.height(4.dp))
                                Text(tool.description, style = GravityTypography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    }
                }

                "Activity" -> {
                    if (uiState.activityEvents.isEmpty()) {
                        GravityEmptyState(
                            title = "No integration activity",
                            subtitle = "MCP handshakes, tool discoveries, and execution events appear here.",
                            icon = Icons.Default.Hub,
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.activityEvents, key = { it.id }) { evt ->
                                GravityCard {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${evt.integrationName} • ${evt.toolName}", style = GravityTypography.labelLarge, color = colors.onSurface)
                                        GravityBadge(
                                            text = evt.connectionStatus,
                                            color = if (evt.success) colors.success else colors.error,
                                        )
                                    }
                                    Text(evt.stageSummary, style = GravityTypography.bodySmall, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var endpoint by remember { mutableStateOf("https://") }
        var transport by remember { mutableStateOf(McpTransportKind.STREAMABLE_HTTP) }
        var authType by remember { mutableStateOf(McpAuthType.NONE) }
        var rawToken by remember { mutableStateOf("") }
        var trustedPrivate by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Add MCP server", style = GravityTypography.headlineSmall, color = colors.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GravityTextField(value = name, onValueChange = { name = it }, placeholder = "Server name")
                    GravityTextField(value = endpoint, onValueChange = { endpoint = it }, placeholder = "https://mcp.example.com/mcp")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        McpTransportKind.entries.forEach { t ->
                            GravityButton(
                                text = t.displayName.substringBefore(" "),
                                isPrimary = transport == t,
                                onClick = { transport = t },
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        McpAuthType.entries.forEach { a ->
                            GravityButton(
                                text = a.displayName.substringBefore(" "),
                                isPrimary = authType == a,
                                onClick = { authType = a },
                            )
                        }
                    }
                    if (authType != McpAuthType.NONE) {
                        GravityTextField(value = rawToken, onValueChange = { rawToken = it }, placeholder = "Secret token (Keystore)")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Trusted for Private projects", style = GravityTypography.bodySmall, color = colors.textSecondary)
                        GravitySwitch(checked = trustedPrivate, onCheckedChange = { trustedPrivate = it })
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addMcpServer(name, endpoint, transport, authType, rawToken, trustedPrivate)
                        showAddDialog = false
                    },
                ) { Text("Save", color = colors.electricBlue) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel", color = colors.textSecondary) } },
        )
    }
}
