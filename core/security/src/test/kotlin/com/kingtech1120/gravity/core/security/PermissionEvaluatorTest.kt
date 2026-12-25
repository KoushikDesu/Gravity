package com.kingtech1120.gravity.core.security

import com.kingtech1120.gravity.core.model.AutonomyMode
import com.kingtech1120.gravity.core.model.CriticalOperation
import com.kingtech1120.gravity.core.model.OperationRisk
import com.kingtech1120.gravity.core.model.PermissionDecision
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionPreset
import com.kingtech1120.gravity.core.model.PermissionScope
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionEvaluatorTest {

    private val evaluator = PermissionEvaluator()

    @Test
    fun `turbo mode still requires explicit approval for critical operations`() {
        val turboPolicy = PermissionPolicy(
            projectId = "p1",
            autonomyMode = AutonomyMode.TURBO,
            preset = PermissionPreset.TURBO_DEVELOPMENT,
        )

        val decision = evaluator.evaluate(
            globalAutonomyCap = AutonomyMode.TURBO,
            policy = turboPolicy,
            permissionType = PermissionType.TERMINAL_COMMAND,
            risk = OperationRisk.CRITICAL,
            criticalOperation = CriticalOperation.ACCESS_CREDENTIALS,
        )

        assertTrue(decision is PermissionDecision.RequiresApproval)
    }

    @Test
    fun `global standard cap restricts project turbo sensitive tools`() {
        val turboPolicy = PermissionPolicy(
            projectId = "p1",
            autonomyMode = AutonomyMode.TURBO,
            preset = PermissionPreset.TURBO_DEVELOPMENT,
        )

        val decision = evaluator.evaluate(
            globalAutonomyCap = AutonomyMode.STANDARD,
            policy = turboPolicy,
            permissionType = PermissionType.TERMINAL_COMMAND,
        )

        assertTrue(decision is PermissionDecision.RequiresApproval)
    }

    @Test
    fun `private project blocks external network without explicit approval`() {
        val privatePolicy = PermissionPolicy(
            projectId = "p2",
            autonomyMode = AutonomyMode.PRIVATE,
            privacyMode = ProjectPrivacyMode.PRIVATE,
            preset = PermissionPreset.PRIVATE_DEVELOPMENT,
        )

        val decision = evaluator.evaluate(
            globalAutonomyCap = AutonomyMode.TURBO,
            policy = privatePolicy,
            permissionType = PermissionType.NETWORK_REQUEST,
        )

        assertTrue(decision is PermissionDecision.RequiresApproval)
    }

    @Test
    fun `deny scope blocks tool regardless of task approval`() {
        val policy = PermissionPolicy(
            projectId = "p3",
            toolScopes = mapOf(PermissionType.FILE_DELETE to PermissionScope.DENY),
        )

        val decision = evaluator.evaluate(
            globalAutonomyCap = AutonomyMode.TURBO,
            policy = policy,
            permissionType = PermissionType.FILE_DELETE,
            taskApprovedPermissions = setOf(PermissionType.FILE_DELETE),
        )

        assertTrue(decision is PermissionDecision.Denied)
    }
}
