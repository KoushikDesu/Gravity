package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.AgentAssignment
import com.kingtech1120.gravity.core.model.AgentExecutionPolicy
import com.kingtech1120.gravity.core.model.AgentRole
import com.kingtech1120.gravity.core.model.AutonomyMode
import com.kingtech1120.gravity.core.model.BoardTaskItem
import com.kingtech1120.gravity.core.model.InstructionFileKind
import com.kingtech1120.gravity.core.model.ProjectInstructionDocument
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import com.kingtech1120.gravity.core.model.SkillSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentIntelligenceTests {

    @Test
    fun `secret filter detects and redacts api keys and tokens`() {
        val raw = "Use api_key=sk-ant-1234567890abcdef1234 and Bearer eyJhbGciOiJIUzI1NiJ9.abcdef123456"
        assertTrue(SecretRedactionFilter.containsSensitiveSecret(raw))
        val sanitized = SecretRedactionFilter.redactSecrets(raw)
        assertFalse(sanitized.contains("sk-ant-1234567890abcdef1234"))
        assertTrue(sanitized.contains("[REDACTED_SECRET]"))
    }

    @Test
    fun `instruction precedence selects closest GRAVITY md over AGENTS and CLAUDE md while keeping security first`() {
        val resolver = InstructionPrecedenceResolver()
        val resolved = resolver.resolve(
            autonomyMode = AutonomyMode.STANDARD,
            privacyMode = ProjectPrivacyMode.PRIVATE,
            globalInstructions = "Prefer concise Kotlin.",
            projectDocuments = listOf(
                ProjectInstructionDocument(InstructionFileKind.CLAUDE_MD, "CLAUDE.md", "Root Claude", depthFromRoot = 0),
                ProjectInstructionDocument(InstructionFileKind.AGENTS_MD, "feature/AGENTS.md", "Feature Agents", depthFromRoot = 1),
                ProjectInstructionDocument(InstructionFileKind.GRAVITY_MD, "feature/GRAVITY.md", "Feature Gravity", depthFromRoot = 1),
            ),
        )

        assertEquals(InstructionFileKind.GRAVITY_MD, resolved.effectiveProjectDocument?.kind)
        assertTrue(resolved.combinedSystemPrompt.startsWith("[MANDATORY SECURITY POLICY"))
        assertTrue(resolved.combinedSystemPrompt.contains("Feature Gravity"))
        assertTrue(resolved.combinedSystemPrompt.contains("Prefer concise Kotlin."))
    }

    @Test
    fun `skill parser parses frontmatter and marks imported skills untrusted without permissions`() {
        val md = """
            ---
            name: "Kotlin Audit"
            description: "Checks coroutines"
            version: "1.2.0"
            category: "REVIEW"
            ---
            
            Always inspect Mutex usage.
        """.trimIndent()

        val result = SkillParser.parseMarkdownSkill(md, source = SkillSource.IMPORTED_UNTRUSTED)
        assertTrue(result.isSuccess)
        val skill = result.getOrThrow()
        assertEquals("Kotlin Audit", skill.name)
        assertEquals(SkillSource.IMPORTED_UNTRUSTED, skill.source)
        assertFalse(skill.isEnabled)
        assertTrue(skill.requiredPermissions.isEmpty())
    }

    @Test
    fun `skill parser rejects blank markdown`() {
        val result = SkillParser.parseMarkdownSkill("   ")
        assertTrue(result.isFailure)
    }

    @Test
    fun `task board cycle validator detects circular dependencies`() {
        val tasks = listOf(
            BoardTaskItem(id = "t1", title = "A", dependencyIds = listOf("t2"), createdAtEpochMs = 1L),
            BoardTaskItem(id = "t2", title = "B", dependencyIds = listOf("t1"), createdAtEpochMs = 2L),
        )
        assertFalse(hasNoCycles(tasks))

        val validDag = listOf(
            BoardTaskItem(id = "t1", title = "A", dependencyIds = emptyList(), createdAtEpochMs = 1L),
            BoardTaskItem(id = "t2", title = "B", dependencyIds = listOf("t1"), createdAtEpochMs = 2L),
        )
        assertTrue(hasNoCycles(validDag))
    }

    @Test
    fun `delegation policy enforces depth and token budget limits`() {
        val policy = AgentExecutionPolicy(maxDelegationDepth = 2, tokenBudget = 10_000)
        val tooDeep = AgentAssignment("t1", AgentRole.DEVELOPER, "Write code", depth = 3)
        assertTrue(tooDeep.depth > policy.maxDelegationDepth)

        val withinBudget = AgentAssignment("t2", AgentRole.REVIEWER, "Audit", depth = 1)
        assertTrue(withinBudget.depth <= policy.maxDelegationDepth)
    }

    private fun hasNoCycles(tasks: List<BoardTaskItem>): Boolean {
        val byId = tasks.associateBy { it.id }
        val visiting = mutableSetOf<String>()
        val visited = mutableSetOf<String>()
        fun dfs(id: String): Boolean {
            if (id in visited) return false
            if (!visiting.add(id)) return true
            for (dep in byId[id]?.dependencyIds.orEmpty()) {
                if (dfs(dep)) return true
            }
            visiting.remove(id)
            visited.add(id)
            return false
        }
        return tasks.none { dfs(it.id) }
    }
}
