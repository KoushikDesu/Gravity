package com.kingtech1120.gravity.core.storage

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.kingtech1120.gravity.core.database.PermissionRepository
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.FilePatchProposal
import com.kingtech1120.gravity.core.model.FileSearchMatch
import com.kingtech1120.gravity.core.model.OperationRisk
import com.kingtech1120.gravity.core.model.PermissionAuditEvent
import com.kingtech1120.gravity.core.model.PermissionDecision
import com.kingtech1120.gravity.core.model.PermissionPolicy
import com.kingtech1120.gravity.core.model.PermissionType
import com.kingtech1120.gravity.core.model.WorkspaceFileNode
import com.kingtech1120.gravity.core.security.PermissionEvaluator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectWorkspaceEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val permissionEvaluator: PermissionEvaluator,
    private val permissionRepository: PermissionRepository,
    private val preferencesDataSource: GravityPreferencesDataSource,
) {
    fun getProjectsBaseDir(): File =
        File(context.filesDir, "AI_Workspace/Projects").apply { mkdirs() }

    fun getTempWorkspaceDir(): File =
        File(context.filesDir, "AI_Workspace/temp").apply { mkdirs() }

    suspend fun clearTempWorkspace(): Result<Int> = withContext(Dispatchers.IO) {
        val tempDir = getTempWorkspaceDir()
        var deleted = 0
        tempDir.listFiles().orEmpty().forEach { child ->
            if (child.deleteRecursively()) deleted++
        }
        Result.success(deleted)
    }

    suspend fun listMobileDirectory(absolutePath: String): Result<List<String>> = withContext(Dispatchers.IO) {
        val dir = File(absolutePath)
        if (!dir.exists() || !dir.isDirectory) {
            return@withContext Result.failure(IllegalArgumentException("Directory not accessible or not found: $absolutePath"))
        }
        val items = dir.listFiles()?.sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            ?.take(100)
            ?.map { (if (it.isDirectory) "[DIR] " else "") + it.name }
            ?: return@withContext Result.failure(SecurityException("Access restricted by Android OS for: $absolutePath"))
        Result.success(items)
    }

    suspend fun readMobileFile(absolutePath: String, maxChars: Int = 8_000): Result<String> = withContext(Dispatchers.IO) {
        val file = File(absolutePath)
        if (!file.exists() || !file.isFile) {
            return@withContext Result.failure(IllegalArgumentException("File not found: $absolutePath"))
        }
        runCatching { file.readText(Charsets.UTF_8).take(maxChars) }
    }

    suspend fun writeProjectFileAndSyncSaf(
        projectId: String,
        relativePath: String,
        content: String,
    ): Result<String> {
        val projectRoot = getProjectRoot(projectId)
        val writeRes = writeFileAtomic(projectRoot, relativePath, content)
        if (writeRes.isFailure) {
            return Result.failure(writeRes.exceptionOrNull() ?: IllegalStateException("Write failed"))
        }
        val safSynced = syncFileToSelectedSaf(projectId, relativePath, content)
        val localPath = File(projectRoot, relativePath).absolutePath
        return Result.success(
            if (safSynced != null) "$safSynced (synced with $localPath)" else localPath,
        )
    }

    private suspend fun syncFileToSelectedSaf(
        projectId: String,
        relativePath: String,
        content: String,
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = preferencesDataSource.preferences.first()
            val treeStr = prefs.workspaceTreeUri ?: return@runCatching null
            if (!treeStr.startsWith("content://")) return@runCatching null
            val rootDoc = DocumentFile.fromTreeUri(context, Uri.parse(treeStr)) ?: return@runCatching null
            if (!rootDoc.exists() || !rootDoc.canWrite()) return@runCatching null

            val projectsDir = rootDoc.findFile("Projects")?.takeIf { it.isDirectory }
                ?: rootDoc.createDirectory("Projects")
                ?: return@runCatching null
            val safeProject = projectId.replace(Regex("[^A-Za-z0-9_\\-]"), "_").ifBlank { "default" }
            var currentDir = projectsDir.findFile(safeProject)?.takeIf { it.isDirectory }
                ?: projectsDir.createDirectory(safeProject)
                ?: return@runCatching null

            val parts = relativePath.replace('\\', '/').trimStart('/').split('/').filter { it.isNotBlank() }
            if (parts.isEmpty()) return@runCatching null
            for (dirName in parts.dropLast(1)) {
                currentDir = currentDir.findFile(dirName)?.takeIf { it.isDirectory }
                    ?: currentDir.createDirectory(dirName)
                    ?: return@runCatching null
            }
            val fileName = parts.last()
            currentDir.findFile(fileName)?.delete()
            val docFile = currentDir.createFile("application/octet-stream", fileName) ?: return@runCatching null
            context.contentResolver.openOutputStream(docFile.uri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            }
            "AI_Workspace/Projects/$safeProject/${parts.joinToString("/")}"
        }.getOrNull()
    }

    fun getProjectRoot(projectId: String): File {
        val safeId = projectId.replace(Regex("[^A-Za-z0-9_\\-]"), "_").ifBlank { "default" }
        return File(getProjectsBaseDir(), safeId).apply { mkdirs() }
    }

    suspend fun listDirectory(
        projectRoot: File,
        relativeDir: String = "",
        includeHidden: Boolean = false,
    ): Result<List<WorkspaceFileNode>> = withContext(Dispatchers.IO) {
        val dir = WorkspacePathGuard.resolveSafe(projectRoot, relativeDir).getOrElse { return@withContext Result.failure(it) }
        if (!dir.exists() || !dir.isDirectory) {
            return@withContext Result.success(emptyList())
        }
        val rootPath = projectRoot.canonicalFile.toPath()
        val entries = dir.listFiles().orEmpty()
            .filter { file ->
                if (file.isDirectory && WorkspacePathGuard.isIgnoredDirectory(file.name)) return@filter false
                includeHidden || !file.name.startsWith(".")
            }
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            .map { file ->
                val rel = rootPath.relativize(file.canonicalFile.toPath()).toString().replace('\\', '/')
                WorkspaceFileNode(
                    relativePath = rel,
                    name = file.name,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isFile) file.length() else 0L,
                    lastModifiedEpochMs = file.lastModified(),
                )
            }
        Result.success(entries)
    }

    suspend fun readFile(projectRoot: File, relativePath: String): Result<String> = withContext(Dispatchers.IO) {
        val target = WorkspacePathGuard.resolveSafe(projectRoot, relativePath).getOrElse { return@withContext Result.failure(it) }
        if (!target.exists() || !target.isFile) {
            return@withContext Result.failure(IllegalArgumentException("File not found: $relativePath"))
        }
        Result.success(target.readText(Charsets.UTF_8))
    }

    suspend fun searchFiles(
        projectRoot: File,
        query: String,
        maxMatches: Int = 50,
    ): Result<List<FileSearchMatch>> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext Result.success(emptyList())
        val rootCanonical = projectRoot.canonicalFile
        val rootPath = rootCanonical.toPath()
        val matches = mutableListOf<FileSearchMatch>()

        fun walk(dir: File) {
            if (matches.size >= maxMatches) return
            dir.listFiles().orEmpty().forEach { file ->
                if (matches.size >= maxMatches) return
                if (file.isDirectory) {
                    if (!WorkspacePathGuard.isIgnoredDirectory(file.name)) walk(file)
                } else if (file.length() in 1..512_000) {
                    val rel = rootPath.relativize(file.canonicalFile.toPath()).toString().replace('\\', '/')
                    runCatching {
                        file.bufferedReader().useLines { lines ->
                            lines.forEachIndexed { idx, line ->
                                if (matches.size < maxMatches && line.contains(query, ignoreCase = true)) {
                                    matches.add(FileSearchMatch(rel, idx + 1, line.trim().take(120)))
                                }
                            }
                        }
                    }
                }
            }
        }
        walk(rootCanonical)
        Result.success(matches)
    }

    suspend fun createFolder(projectRoot: File, relativePath: String): Result<File> = withContext(Dispatchers.IO) {
        val target = WorkspacePathGuard.resolveSafe(projectRoot, relativePath).getOrElse { return@withContext Result.failure(it) }
        if (!target.exists() && !target.mkdirs()) {
            return@withContext Result.failure(IllegalStateException("Failed to create folder: $relativePath"))
        }
        Result.success(target)
    }

    suspend fun writeFileAtomic(
        projectRoot: File,
        relativePath: String,
        content: String,
        expectedOriginalSha256: String? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val target = WorkspacePathGuard.resolveSafe(projectRoot, relativePath).getOrElse { return@withContext Result.failure(it) }
        if (target.exists() && expectedOriginalSha256 != null) {
            val currentHash = sha256(target.readText(Charsets.UTF_8))
            if (currentHash != expectedOriginalSha256) {
                return@withContext Result.failure(IllegalStateException("Conflict detected: $relativePath changed on disk."))
            }
        }

        if (target.exists()) {
            val backupDir = File(projectRoot, ".gravity_backups").apply { mkdirs() }
            val backupName = "${relativePath.replace('/', '_')}.${System.currentTimeMillis()}.bak"
            target.copyTo(File(backupDir, backupName), overwrite = true)
        }

        target.parentFile?.mkdirs()
        val tempFile = File(target.parentFile, ".${target.name}.tmp.${UUID.randomUUID()}")
        tempFile.writeText(content, Charsets.UTF_8)
        Files.move(tempFile.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        Result.success(Unit)
    }

    suspend fun renameOrMove(projectRoot: File, fromRelative: String, toRelative: String): Result<Unit> = withContext(Dispatchers.IO) {
        val src = WorkspacePathGuard.resolveSafe(projectRoot, fromRelative).getOrElse { return@withContext Result.failure(it) }
        val dst = WorkspacePathGuard.resolveSafe(projectRoot, toRelative).getOrElse { return@withContext Result.failure(it) }
        if (!src.exists()) return@withContext Result.failure(IllegalArgumentException("Source not found: $fromRelative"))
        dst.parentFile?.mkdirs()
        Files.move(src.toPath(), dst.toPath(), StandardCopyOption.REPLACE_EXISTING)
        Result.success(Unit)
    }

    suspend fun deletePath(projectRoot: File, relativePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        val target = WorkspacePathGuard.resolveSafe(projectRoot, relativePath).getOrElse { return@withContext Result.failure(it) }
        if (target.canonicalFile == projectRoot.canonicalFile) {
            return@withContext Result.failure(SecurityException("Cannot delete workspace root."))
        }
        if (target.exists()) target.deleteRecursively()
        Result.success(Unit)
    }

    suspend fun buildPatchProposal(
        projectRoot: File,
        relativePath: String,
        proposedContent: String,
    ): Result<FilePatchProposal> = withContext(Dispatchers.IO) {
        val target = WorkspacePathGuard.resolveSafe(projectRoot, relativePath).getOrElse { return@withContext Result.failure(it) }
        val original = if (target.exists() && target.isFile) target.readText(Charsets.UTF_8) else ""
        val diff = generateUnifiedDiff(relativePath, original, proposedContent)
        Result.success(
            FilePatchProposal(
                relativePath = relativePath,
                originalContent = original,
                proposedContent = proposedContent,
                unifiedDiff = diff,
                originalSha256 = sha256(original),
            ),
        )
    }

    suspend fun applyPatchProposal(
        projectRoot: File,
        proposal: FilePatchProposal,
    ): Result<Unit> = writeFileAtomic(
        projectRoot = projectRoot,
        relativePath = proposal.relativePath,
        content = proposal.proposedContent,
        expectedOriginalSha256 = if (proposal.originalContent.isEmpty()) null else proposal.originalSha256,
    )

    suspend fun executeAgentFilesystemOperation(
        policy: PermissionPolicy,
        permissionType: PermissionType,
        actionSummary: String,
        risk: OperationRisk = OperationRisk.MEDIUM,
        block: suspend () -> Result<String>,
    ): Result<String> {
        val prefs = preferencesDataSource.preferences.first()
        val decision = permissionEvaluator.evaluate(
            globalAutonomyCap = prefs.globalAutonomyCap,
            policy = policy,
            permissionType = permissionType,
            risk = risk,
        )
        permissionRepository.recordAuditEvent(
            PermissionAuditEvent(
                id = UUID.randomUUID().toString(),
                projectId = policy.projectId,
                permissionType = permissionType,
                actionSummary = actionSummary,
                decision = when (decision) {
                    is PermissionDecision.Allowed -> "Allowed"
                    is PermissionDecision.RequiresApproval -> "Approval required"
                    is PermissionDecision.Denied -> "Denied"
                },
                risk = risk,
                timestampEpochMs = System.currentTimeMillis(),
            ),
        )
        return when (decision) {
            is PermissionDecision.Allowed -> block()
            is PermissionDecision.RequiresApproval -> Result.failure(IllegalStateException(decision.reason))
            is PermissionDecision.Denied -> Result.failure(SecurityException(decision.reason))
        }
    }

    companion object {
        fun generateUnifiedDiff(fileName: String, original: String, modified: String): String {
            val oldLines = if (original.isEmpty()) emptyList() else original.lines()
            val newLines = if (modified.isEmpty()) emptyList() else modified.lines()
            return buildString {
                appendLine("--- a/$fileName")
                appendLine("+++ b/$fileName")
                appendLine("@@ -1,${oldLines.size} +1,${newLines.size} @@")
                oldLines.forEach { line ->
                    if (line !in newLines) appendLine("- $line")
                }
                newLines.forEach { line ->
                    if (line !in oldLines) appendLine("+ $line") else appendLine("  $line")
                }
            }.trimEnd()
        }

        fun sha256(text: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
