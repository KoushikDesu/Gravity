package com.kingtech1120.gravity.core.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import com.kingtech1120.gravity.core.model.WorkspaceConfig
import com.kingtech1120.gravity.core.model.WorkspaceFolderStatus
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface WorkspaceRepository {
    val workspaceConfig: Flow<WorkspaceConfig>
    suspend fun connectWorkspaceUri(treeUri: Uri): WorkspaceConfig
    suspend fun refreshStatus(): WorkspaceConfig
    suspend fun disconnectWorkspace()
}

@Singleton
class SafWorkspaceRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataSource: GravityPreferencesDataSource,
) : WorkspaceRepository {

    override val workspaceConfig: Flow<WorkspaceConfig> =
        preferencesDataSource.preferences.map { prefs ->
            val uriStr = prefs.workspaceTreeUri
            if (uriStr.isNullOrBlank()) {
                val localRoot = ensureLocalAiWorkspace()
                WorkspaceConfig(
                    treeUri = Uri.fromFile(localRoot).toString(),
                    displayName = "AI_Workspace",
                    status = WorkspaceFolderStatus.CONNECTED,
                    initializedSubfolders = REQUIRED_SUBFOLDERS,
                )
            } else {
                val uri = Uri.parse(uriStr)
                val hasPermission = hasPersistedWritePermission(uri)
                val rootDoc = if (hasPermission) DocumentFile.fromTreeUri(context, uri) else null
                val accessible = hasPermission && rootDoc != null && rootDoc.exists() && rootDoc.canWrite()
                if (accessible) {
                    WorkspaceConfig(
                        treeUri = uriStr,
                        displayName = rootDoc?.name ?: prefs.workspaceDisplayName,
                        status = WorkspaceFolderStatus.CONNECTED,
                        initializedSubfolders = REQUIRED_SUBFOLDERS,
                    )
                } else {
                    val localRoot = ensureLocalAiWorkspace()
                    WorkspaceConfig(
                        treeUri = Uri.fromFile(localRoot).toString(),
                        displayName = "AI_Workspace",
                        status = WorkspaceFolderStatus.CONNECTED,
                        initializedSubfolders = REQUIRED_SUBFOLDERS,
                    )
                }
            }
        }

    override suspend fun connectWorkspaceUri(treeUri: Uri): WorkspaceConfig = withContext(Dispatchers.IO) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        }

        val root = DocumentFile.fromTreeUri(context, treeUri)
        val displayName = root?.name ?: "AI_Workspace"
        val createdFolders = mutableListOf<String>()

        if (root != null && root.exists() && root.canWrite()) {
            val workspaceRoot = if (displayName.equals("AI_Workspace", ignoreCase = true)) {
                root
            } else {
                root.findFile("AI_Workspace")?.takeIf { it.isDirectory }
                    ?: root.createDirectory("AI_Workspace")
                    ?: root
            }

            REQUIRED_SUBFOLDERS.forEach { folderName ->
                val existing = workspaceRoot.findFile(folderName)
                if (existing != null && existing.isDirectory) {
                    createdFolders.add(folderName)
                } else if (workspaceRoot.createDirectory(folderName) != null) {
                    createdFolders.add(folderName)
                }
            }

            preferencesDataSource.setWorkspaceTreeUri(workspaceRoot.uri.toString(), workspaceRoot.name ?: "AI_Workspace")
            WorkspaceConfig(
                treeUri = workspaceRoot.uri.toString(),
                displayName = workspaceRoot.name ?: "AI_Workspace",
                status = WorkspaceFolderStatus.CONNECTED,
                initializedSubfolders = createdFolders,
            )
        } else {
            preferencesDataSource.setWorkspaceTreeUri(treeUri.toString(), displayName)
            WorkspaceConfig(
                treeUri = treeUri.toString(),
                displayName = displayName,
                status = WorkspaceFolderStatus.PERMISSION_REVOKED,
            )
        }
    }

    override suspend fun refreshStatus(): WorkspaceConfig = withContext(Dispatchers.IO) {
        var latest = WorkspaceConfig()
        workspaceConfig.collect {
            latest = it
            return@collect
        }
        latest
    }

    override suspend fun disconnectWorkspace() {
        preferencesDataSource.setWorkspaceTreeUri(null, "AI_Workspace")
    }

    private fun ensureLocalAiWorkspace(): java.io.File {
        val root = java.io.File(context.filesDir, "AI_Workspace").apply { mkdirs() }
        REQUIRED_SUBFOLDERS.forEach { folderName ->
            java.io.File(root, folderName).mkdirs()
        }
        return root
    }

    private fun hasPersistedWritePermission(uri: Uri): Boolean {
        val persisted = context.contentResolver.persistedUriPermissions
        return persisted.any { perm ->
            perm.uri == uri && perm.isReadPermission && perm.isWritePermission
        }
    }

    companion object {
        val REQUIRED_SUBFOLDERS = listOf(
            "Projects",
            "Memory",
            "Skills",
            "temp",
            "Logs",
            "Downloads",
            "Backups",
            "Exports",
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class StorageModule {
    @Binds
    @Singleton
    abstract fun bindWorkspaceRepository(
        impl: SafWorkspaceRepository,
    ): WorkspaceRepository
}
