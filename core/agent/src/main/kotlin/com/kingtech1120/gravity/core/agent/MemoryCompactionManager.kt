package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.database.MemoryAndSkillRepository
import com.kingtech1120.gravity.core.model.MemoryEntry
import com.kingtech1120.gravity.core.model.MemoryImportance
import com.kingtech1120.gravity.core.model.MemoryRetrievalPolicy
import com.kingtech1120.gravity.core.model.MemoryScope
import com.kingtech1120.gravity.core.model.ProjectPrivacyMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MemoryCompactionManager @Inject constructor(
    private val repository: MemoryAndSkillRepository,
) : MemoryRepository {

    override fun observeMemories(scope: MemoryScope?, projectId: String?): Flow<List<MemoryEntry>> =
        repository.observeMemories().map { list ->
            list.filter { entry ->
                (scope == null || entry.scope == scope) &&
                    (projectId == null || entry.projectId == null || entry.projectId == projectId)
            }
        }

    override suspend fun storeMemory(entry: MemoryEntry) {
        if (SecretRedactionFilter.containsSensitiveSecret(entry.content) ||
            SecretRedactionFilter.containsSensitiveSecret(entry.title)
        ) {
            val sanitized = entry.copy(
                title = SecretRedactionFilter.redactSecrets(entry.title),
                content = SecretRedactionFilter.redactSecrets(entry.content),
            )
            repository.saveMemory(sanitized)
        } else {
            repository.saveMemory(entry)
        }
    }

    override suspend fun deleteMemory(id: String) {
        repository.deleteMemory(id)
    }

    /**
     * Retrieves memories strictly respecting project isolation and privacy boundaries.
     * Private projects never receive memories from other projects, and global memories
     * are only included if [MemoryRetrievalPolicy.includeGlobalInPrivateProjects] is true.
     */
    suspend fun retrieveForPrompt(
        projectId: String?,
        privacyMode: ProjectPrivacyMode,
        policy: MemoryRetrievalPolicy,
        query: String = "",
    ): List<MemoryEntry> {
        val all = repository.observeMemories().first()
        return all
            .filter { entry ->
                when (entry.scope) {
                    MemoryScope.GLOBAL -> {
                        policy.globalMemoryEnabled &&
                            (privacyMode != ProjectPrivacyMode.PRIVATE || policy.includeGlobalInPrivateProjects)
                    }
                    MemoryScope.PROJECT -> {
                        policy.projectMemoryEnabled &&
                            projectId != null &&
                            entry.projectId == projectId
                    }
                    MemoryScope.SESSION -> {
                        projectId == null || entry.projectId == null || entry.projectId == projectId
                    }
                }
            }
            .filter { entry ->
                query.isBlank() ||
                    entry.title.contains(query, ignoreCase = true) ||
                    entry.content.contains(query, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<MemoryEntry> { it.isPinned }
                    .thenByDescending { it.importance == MemoryImportance.HIGH }
                    .thenByDescending { it.updatedAtEpochMs },
            )
            .take(policy.maxEntriesPerPrompt)
    }
}
