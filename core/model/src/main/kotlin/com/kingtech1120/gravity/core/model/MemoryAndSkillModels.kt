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
enum class MemoryCategory(val displayName: String) {
    USER_PREFERENCE("User preference"),
    PROJECT_MEMORY("Project memory"),
    CONVERSATION_SUMMARY("Conversation summary"),
    TECHNICAL_DECISION("Technical decision"),
    CODING_CONVENTION("Coding convention"),
    KNOWN_PROBLEM("Known problem"),
    SUCCESSFUL_SOLUTION("Successful solution"),
    FREQUENT_COMMAND("Frequent command"),
    WORKING_NOTE("Working note"),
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
    val isPinned: Boolean = false,
    val embeddingRef: String? = null,
    val createdAtLabel: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long = createdAtEpochMs,
)

@Serializable
data class MemoryRetrievalPolicy(
    val globalMemoryEnabled: Boolean = true,
    val projectMemoryEnabled: Boolean = true,
    val autoCreateEnabled: Boolean = true,
    val maxEntriesPerPrompt: Int = 8,
    val includeGlobalInPrivateProjects: Boolean = false,
)

@Serializable
enum class SkillSource(val displayName: String) {
    BUILT_IN("Built-in"),
    CUSTOM("Custom"),
    IMPORTED_UNTRUSTED("Imported (Untrusted)"),
}

@Serializable
enum class SkillCategory(val displayName: String) {
    CODE_ANALYSIS("Code analysis"),
    DEBUGGING("Debugging"),
    ANDROID("Android development"),
    WEB("Web development"),
    GIT("Git workflows"),
    TESTING("Testing"),
    REVIEW("Code review"),
    DOCUMENTATION("Project documentation"),
    ARCHITECTURE("Architecture planning"),
    GENERAL("General"),
}

@Serializable
data class SkillMetadata(
    val id: String,
    val name: String,
    val description: String,
    val instructions: String = "",
    val version: String = "1.0.0",
    val category: SkillCategory = SkillCategory.GENERAL,
    val requiredCapabilities: List<String> = emptyList(),
    val requiredPermissions: List<PermissionType> = emptyList(),
    val source: SkillSource = SkillSource.BUILT_IN,
    val isEnabled: Boolean = false,
    val isBuiltIn: Boolean = true,
)
