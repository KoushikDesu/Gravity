package com.kingtech1120.gravity.core.security

import com.kingtech1120.gravity.core.model.AutonomyMode
import com.kingtech1120.gravity.core.model.CriticalOperation
import com.kingtech1120.gravity.core.model.OperationRisk
import com.kingtech1120.gravity.core.model.PermissionDecision
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionScope
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralized permission evaluation engine.
 *
 * Evaluation order:
 * 1. Critical operations (always require explicit approval, even in Turbo mode)
 * 2. Global autonomy cap (project cannot exceed global security boundary)
 * 3. Private-project isolation (blocks unapproved external network/GitHub calls)
 * 4. Task-scoped approvals
 * 5. Project tool-level scope & risk classification
 */
@Singleton
class PermissionEvaluator @Inject constructor() {

    fun evaluate(
        globalAutonomyCap: AutonomyMode,
        policy: PermissionPolicy,
        permissionType: PermissionType,
        risk: OperationRisk = OperationRisk.MEDIUM,
        criticalOperation: CriticalOperation? = null,
        taskApprovedPermissions: Set<PermissionType> = emptySet(),
    ): PermissionDecision {
        // 1. Critical operations are NEVER bypassed, even in Turbo mode.
        if (criticalOperation != null) {
            return PermissionDecision.RequiresApproval(
                reason = "Critical operation requires explicit approval: ${criticalOperation.description}",
                risk = OperationRisk.CRITICAL,
                criticalOperation = criticalOperation,
            )
        }

        // 2. Effective autonomy cannot exceed the global cap.
        val effectiveAutonomy = minAutonomy(globalAutonomyCap, policy.autonomyMode)

        // 3. Private-project isolation rules.
        if (policy.privacyMode == ProjectPrivacyMode.PRIVATE || effectiveAutonomy == AutonomyMode.PRIVATE) {
            if (permissionType == PermissionType.NETWORK_REQUEST || permissionType == PermissionType.GITHUB_ACCESS) {
                return PermissionDecision.RequiresApproval(
                    reason = "Private project policy restricts external transmission.",
                    risk = OperationRisk.HIGH,
                    criticalOperation = CriticalOperation.SEND_PRIVATE_DATA_EXTERNALLY,
                )
            }
        }

        // 4. Configured tool scope.
        val configuredScope = policy.toolScopes[permissionType] ?: PermissionScope.ALWAYS_ASK
        if (configuredScope == PermissionScope.DENY) {
            return PermissionDecision.Denied(
                reason = "${permissionType.displayName} is denied by project policy.",
            )
        }

        // 5. Task-level temporary approval.
        if (permissionType in taskApprovedPermissions) {
            return PermissionDecision.Allowed(
                reason = "${permissionType.displayName} approved for this task.",
            )
        }

        // 6. Project-wide permission within effective autonomy boundary.
        if (configuredScope == PermissionScope.ALLOW_PROJECT) {
            val cappedByGlobal = policy.autonomyMode == AutonomyMode.TURBO &&
                effectiveAutonomy != AutonomyMode.TURBO &&
                permissionType.isSensitiveByDefault
            if (!cappedByGlobal) {
                return PermissionDecision.Allowed(
                    reason = "${permissionType.displayName} permitted by ${effectiveAutonomy.displayName} policy.",
                )
            }
        }

        return PermissionDecision.RequiresApproval(
            reason = "${permissionType.displayName} requires user confirmation.",
            risk = risk,
        )
    }

    fun effectiveAutonomy(globalCap: AutonomyMode, projectMode: AutonomyMode): AutonomyMode =
        minAutonomy(globalCap, projectMode)

    private fun minAutonomy(a: AutonomyMode, b: AutonomyMode): AutonomyMode {
        val rankA = autonomyRank(a)
        val rankB = autonomyRank(b)
        return if (rankA <= rankB) a else b
    }

    private fun autonomyRank(mode: AutonomyMode): Int = when (mode) {
        AutonomyMode.PRIVATE -> 0
        AutonomyMode.STANDARD -> 1
        AutonomyMode.TURBO -> 2
    }
}
