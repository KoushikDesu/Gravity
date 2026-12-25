package com.kingtech1120.gravity.feature.permissions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.AutonomyMode
import com.kingtech1120.gravity.core.model.OperationRisk
import com.kingtech1120.gravity.core.model.PermissionAuditEvent
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionPreset
import com.kingtech1120.gravity.core.model.PermissionScope
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ProjectPermissionsUiState(
    val projectId: String = "default",
    val globalAutonomyCap: AutonomyMode = AutonomyMode.STANDARD,
    val policy: PermissionPolicy = PermissionPolicy(projectId = "default"),
    val auditEvents: List<PermissionAuditEvent> = emptyList(),
)

@HiltViewModel
class ProjectPermissionsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val permissionRepository: PermissionRepository,
    preferencesDataSource: GravityPreferencesDataSource,
) : ViewModel() {

    private val projectId: String = savedStateHandle["projectId"] ?: "default"

    val uiState: StateFlow<ProjectPermissionsUiState> = combine(
        preferencesDataSource.preferences,
        permissionRepository.observePolicy(projectId),
        permissionRepository.observeAuditEvents(projectId),
    ) { prefs, policy, audit ->
        ProjectPermissionsUiState(
            projectId = projectId,
            globalAutonomyCap = prefs.globalAutonomyCap,
            policy = policy,
            auditEvents = audit,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProjectPermissionsUiState(projectId = projectId),
    )

    fun setAutonomyMode(mode: AutonomyMode) {
        val current = uiState.value.policy
        val updated = current.copy(
            autonomyMode = mode,
            privacyMode = if (mode == AutonomyMode.PRIVATE) ProjectPrivacyMode.PRIVATE else current.privacyMode,
        )
        saveAndAudit(updated, PermissionType.SUBAGENT_CREATE, "Autonomy mode -> ${mode.displayName}")
    }

    fun applyPreset(preset: PermissionPreset) {
        val current = uiState.value.policy
        val updated = current.copy(
            preset = preset,
            toolScopes = PermissionPolicy.defaultToolScopes(preset),
            autonomyMode = when (preset) {
                PermissionPreset.TURBO_DEVELOPMENT -> AutonomyMode.TURBO
                PermissionPreset.PRIVATE_DEVELOPMENT -> AutonomyMode.PRIVATE
                else -> AutonomyMode.STANDARD
            },
            privacyMode = if (preset == PermissionPreset.PRIVATE_DEVELOPMENT) ProjectPrivacyMode.PRIVATE else ProjectPrivacyMode.STANDARD,
        )
        saveAndAudit(updated, PermissionType.FOLDER_ACCESS, "Preset -> ${preset.displayName}")
    }

    fun setToolScope(type: PermissionType, scope: PermissionScope) {
        val current = uiState.value.policy
        val newScopes = current.toolScopes.toMutableMap().apply { put(type, scope) }
        val updated = current.copy(preset = PermissionPreset.CUSTOM, toolScopes = newScopes)
        saveAndAudit(updated, type, "${type.displayName} -> ${scope.displayName}")
    }

    fun resetToDefault() {
        val reset = PermissionPolicy(projectId = projectId)
        saveAndAudit(reset, PermissionType.FOLDER_ACCESS, "Reset project permissions")
    }

    private fun saveAndAudit(policy: PermissionPolicy, type: PermissionType, summary: String) {
        viewModelScope.launch {
            permissionRepository.savePolicy(policy)
            permissionRepository.recordAuditEvent(
                PermissionAuditEvent(
                    id = UUID.randomUUID().toString(),
                    projectId = projectId,
                    permissionType = type,
                    actionSummary = summary,
                    decision = "Updated",
                    risk = if (type.isSensitiveByDefault) OperationRisk.MEDIUM else OperationRisk.LOW,
                    timestampEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }
}
