package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MemoryScope(val displayName: String) {
    GLOBAL("Global"),
    PROJECT("Project"),
    SESSION("Session"),
}

@Serializable
enum class MemoryImportance(val displayName: String) {
    HIGH("High"),
    NORMAL("Normal"),
    LOW("Low"),
    ISOLATED("Isolated"),
}

@Serializable
data class MemoryEntry(
    val id: String,
    val title: String,
    val content: String,
    val scope: MemoryScope,
    val importance: MemoryImportance,
    val category: String,
    val projectId: String? = null,
    val isPrivateIsolated: Boolean = false,
    val createdAtLabel: String,
    val createdAtEpochMs: Long,
)

@Serializable
data class SkillMetadata(
    val id: String,
    val name: String,
    val description: String,
    val version: String,
    val isEnabled: Boolean = false,
    val isBuiltIn: Boolean = true,
)
