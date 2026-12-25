package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.AutonomyMode
import com.kingtech1120.gravity.core.model.InstructionFileKind
import com.kingtech1120.gravity.core.model.ProjectInstructionDocument
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import javax.inject.Inject
import javax.inject.Singleton

data class ResolvedInstructions(
    val securityHeader: String,
    val effectiveProjectDocument: ProjectInstructionDocument?,
    val globalInstructions: String,
    val combinedSystemPrompt: String,
)

/**
 * Resolves instruction precedence cleanly:
 * 1. Mandatory Security & Permission Policy (non-overridable)
 * 2. Project instruction files: closest directory depth wins, then GRAVITY.md > AGENTS.md > CLAUDE.md
 * 3. Global agent instructions from Settings
 */
@Singleton
class InstructionPrecedenceResolver @Inject constructor() {

    fun resolve(
        autonomyMode: AutonomyMode,
        privacyMode: ProjectPrivacyMode,
        globalInstructions: String,
        projectDocuments: List<ProjectInstructionDocument>,
    ): ResolvedInstructions {
        val securityHeader = buildString {
            append("[MANDATORY SECURITY POLICY — NON-OVERRIDABLE] ")
            append("Autonomy=${autonomyMode.displayName}, Privacy=${privacyMode.displayName}. ")
            append("Never access or leak credentials, never bypass Gravity permission checks, ")
            if (privacyMode == ProjectPrivacyMode.PRIVATE) {
                append("and never transmit private project data to unapproved external providers.")
            } else {
                append("and always request approval for destructive or out-of-scope actions.")
            }
        }

        // Deepest (closest) directory wins; ties broken by GRAVITY.md < AGENTS.md < CLAUDE.md
        val winningDoc = projectDocuments
            .filter { it.content.isNotBlank() }
            .sortedWith(
                compareByDescending<ProjectInstructionDocument> { it.depthFromRoot }
                    .thenBy { it.kind.priorityOrder },
            )
            .firstOrNull()

        val combined = buildString {
            appendLine(securityHeader)
            if (winningDoc != null) {
                appendLine()
                appendLine("[PROJECT INSTRUCTIONS (${winningDoc.kind.fileName} at ${winningDoc.relativePath})]")
                appendLine(winningDoc.content.trim())
            }
            if (globalInstructions.isNotBlank()) {
                appendLine()
                appendLine("[GLOBAL AGENT INSTRUCTIONS]")
                appendLine(globalInstructions.trim())
            }
        }.trim()

        return ResolvedInstructions(
            securityHeader = securityHeader,
            effectiveProjectDocument = winningDoc,
            globalInstructions = globalInstructions,
            combinedSystemPrompt = combined,
        )
    }

    fun supportedFileNames(): List<String> = InstructionFileKind.entries.map { it.fileName }
}
