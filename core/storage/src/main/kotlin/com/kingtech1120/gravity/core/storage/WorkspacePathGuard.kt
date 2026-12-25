package com.kingtech1120.gravity.core.storage

import java.io.File
import java.nio.file.Files

object WorkspacePathGuard {

    val IGNORED_DIRECTORIES = setOf(
        ".git",
        ".gradle",
        "build",
        "node_modules",
        ".cxx",
        "__pycache__",
        ".gravity_backups",
    )

    /**
     * Resolves [relativePath] safely inside [projectRoot].
     * Rejects absolute paths, ".." traversal, and symlinks resolving outside [projectRoot].
     */
    fun resolveSafe(projectRoot: File, relativePath: String): Result<File> {
        val cleanRel = relativePath.trim().replace('\\', '/').trimStart('/')
        if (cleanRel.contains("..")) {
            return Result.failure(SecurityException("Path traversal ('..') is not allowed: $relativePath"))
        }

        val rootCanonical = runCatching { projectRoot.canonicalFile }.getOrElse {
            return Result.failure(SecurityException("Invalid project root."))
        }

        val candidate = if (cleanRel.isEmpty() || cleanRel == ".") rootCanonical else File(rootCanonical, cleanRel)
        val candidateCanonical = runCatching { candidate.canonicalFile }.getOrElse {
            return Result.failure(SecurityException("Cannot resolve target path: $relativePath"))
        }

        val rootPath = rootCanonical.toPath().normalize()
        val targetPath = candidateCanonical.toPath().normalize()
        if (!targetPath.startsWith(rootPath)) {
            return Result.failure(SecurityException("Access outside authorized project root is blocked: $relativePath"))
        }

        // Check symlink escape if file/parent already exists
        if (Files.isSymbolicLink(candidate.toPath())) {
            val realTarget = runCatching { candidate.toPath().toRealPath() }.getOrNull()
            if (realTarget == null || !realTarget.startsWith(rootPath)) {
                return Result.failure(SecurityException("Symlink escape outside workspace is blocked: $relativePath"))
            }
        }

        return Result.success(candidateCanonical)
    }

    fun isIgnoredDirectory(name: String): Boolean = name in IGNORED_DIRECTORIES
}
