package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM,
}

@Serializable
data class CodeDiffSnippet(
    val fileName: String,
    val addedLines: Int,
    val removedLines: Int,
    val code: String,
    val language: String = "kotlin",
)

@Serializable
data class Message(
    val id: String,
    val conversationId: String,
    val role: MessageRole,
    val content: String,
    val timestampEpochMs: Long,
    val elapsedLabel: String? = null,
    val statusBadge: String? = null,
    val thinkingSteps: List<ThinkingStep> = emptyList(),
    val codeSnippet: CodeDiffSnippet? = null,
    val pendingApproval: ApprovalRequest? = null,
    val isMockOrPlaceholder: Boolean = false,
)

@Serializable
data class Conversation(
    val id: String,
    val title: String,
    val projectId: String? = null,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)
