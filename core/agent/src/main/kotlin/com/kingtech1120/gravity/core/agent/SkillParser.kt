package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.SkillCategory
import com.kingtech1120.gravity.core.model.SkillMetadata
import com.kingtech1120.gravity.core.model.SkillSource
import java.util.UUID

object SkillParser {

    /**
     * Parses a SKILL.md document (optional YAML frontmatter + Markdown body).
     * Imported skills are always marked [SkillSource.IMPORTED_UNTRUSTED] and
     * cannot grant themselves permissions or capabilities automatically.
     */
    fun parseMarkdownSkill(
        rawMarkdown: String,
        source: SkillSource = SkillSource.IMPORTED_UNTRUSTED,
        fallbackName: String = "Imported Skill",
    ): Result<SkillMetadata> {
        val trimmed = rawMarkdown.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("SKILL.md content cannot be blank."))
        }

        var name = fallbackName
        var description = "Custom instruction skill"
        var version = "1.0.0"
        var category = SkillCategory.GENERAL
        var body = trimmed

        if (trimmed.startsWith("---")) {
            val endIdx = trimmed.indexOf("\n---", startIndex = 3)
            if (endIdx > 3) {
                val frontmatter = trimmed.substring(3, endIdx).trim()
                body = trimmed.substring(endIdx + 4).trim()
                frontmatter.lines().forEach { line ->
                    val parts = line.split(":", limit = 2)
                    if (parts.size == 2) {
                        val key = parts[0].trim().lowercase()
                        val value = parts[1].trim().removeSurrounding("\"").removeSurrounding("'")
                        when (key) {
                            "name" -> if (value.isNotBlank()) name = value
                            "description" -> if (value.isNotBlank()) description = value
                            "version" -> if (value.isNotBlank()) version = value
                            "category" -> category = SkillCategory.entries.firstOrNull {
                                it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true)
                            } ?: SkillCategory.GENERAL
                        }
                    }
                }
            }
        }

        if (body.isBlank()) {
            return Result.failure(IllegalArgumentException("SKILL.md must include instruction content."))
        }

        // Security rule: imported skills are untrusted and never self-grant permissions.
        return Result.success(
            SkillMetadata(
                id = "skill-${UUID.randomUUID()}",
                name = name,
                description = description,
                instructions = body,
                version = version,
                category = category,
                requiredCapabilities = emptyList(),
                requiredPermissions = emptyList(),
                source = source,
                isEnabled = source != SkillSource.IMPORTED_UNTRUSTED,
                isBuiltIn = source == SkillSource.BUILT_IN,
            ),
        )
    }

    fun exportToMarkdown(skill: SkillMetadata): String = buildString {
        appendLine("---")
        appendLine("name: \"${skill.name}\"")
        appendLine("description: \"${skill.description}\"")
        appendLine("version: \"${skill.version}\"")
        appendLine("category: \"${skill.category.name}\"")
        appendLine("---")
        appendLine()
        appendLine(skill.instructions.trim())
    }
}

object BuiltInSkillsCatalog {
    val starterSkills: List<SkillMetadata> = listOf(
        SkillMetadata(
            id = "builtin_code_analysis",
            name = "Code analysis",
            description = "Structured static analysis, dependency tracing, and architecture inspection.",
            instructions = "Inspect module boundaries, data flow, and call sites before proposing changes. Cite exact file paths and symbol names.",
            version = "1.0.0",
            category = SkillCategory.CODE_ANALYSIS,
            isEnabled = true,
            isBuiltIn = true,
        ),
        SkillMetadata(
            id = "builtin_debugging",
            name = "Debugging",
            description = "Systematic root-cause analysis for crashes, race conditions, and build failures.",
            instructions = "Reproduce or isolate the failing condition, inspect stack traces, verify assumptions, and apply minimal targeted fixes.",
            version = "1.0.0",
            category = SkillCategory.DEBUGGING,
            isEnabled = true,
            isBuiltIn = true,
        ),
        SkillMetadata(
            id = "builtin_android_dev",
            name = "Android development",
            description = "Jetpack Compose, Material 3, Hilt, Room, and Android lifecycle best practices.",
            instructions = "Follow unidirectional data flow, Compose state hoisting, lifecycle-aware collection, and Android security/sandbox rules.",
            version = "1.0.0",
            category = SkillCategory.ANDROID,
            isEnabled = true,
            isBuiltIn = true,
        ),
        SkillMetadata(
            id = "builtin_web_dev",
            name = "Web development",
            description = "Modern frontend/backend web architecture, accessibility, and API contracts.",
            instructions = "Prioritize semantic HTML, responsive layout, clean API boundaries, and minimal client bundle overhead.",
            version = "1.0.0",
            category = SkillCategory.WEB,
            isEnabled = false,
            isBuiltIn = true,
        ),
        SkillMetadata(
            id = "builtin_git_workflows",
            name = "Git workflows",
            description = "Conventional commits, safe branching, and diff review guidance.",
            instructions = "Use clear atomic commits, verify diffs before committing, and never force-push protected branches without explicit approval.",
            version = "1.0.0",
            category = SkillCategory.GIT,
            isEnabled = true,
            isBuiltIn = true,
        ),
        SkillMetadata(
            id = "builtin_testing",
            name = "Testing",
            description = "Deterministic unit tests, fake repositories, and edge-case coverage.",
            instructions = "Write fast, deterministic tests using fakes for network/IO, covering boundary conditions and failure modes.",
            version = "1.0.0",
            category = SkillCategory.TESTING,
            isEnabled = true,
            isBuiltIn = true,
        ),
        SkillMetadata(
            id = "builtin_code_review",
            name = "Code review",
            description = "Security, correctness, duplication, and maintainability audit checklist.",
            instructions = "Check for security flaws, secret exposure, duplicated logic, error handling gaps, and missing tests.",
            version = "1.0.0",
            category = SkillCategory.REVIEW,
            isEnabled = false,
            isBuiltIn = true,
        ),
        SkillMetadata(
            id = "builtin_documentation",
            name = "Project documentation",
            description = "Concise technical specs, changelogs, and architecture decision records.",
            instructions = "Document only verified behavior, include file references, and clearly distinguish implemented vs pending work.",
            version = "1.0.0",
            category = SkillCategory.DOCUMENTATION,
            isEnabled = false,
            isBuiltIn = true,
        ),
        SkillMetadata(
            id = "builtin_architecture",
            name = "Architecture planning",
            description = "Modular decomposition, contract-first interfaces, and migration planning.",
            instructions = "Define clear module boundaries, typed domain models, and incremental milestones before writing implementation code.",
            version = "1.0.0",
            category = SkillCategory.ARCHITECTURE,
            isEnabled = true,
            isBuiltIn = true,
        ),
    )
}
