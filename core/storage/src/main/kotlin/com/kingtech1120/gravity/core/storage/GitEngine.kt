package com.kingtech1120.gravity.core.storage

import com.kingtech1120.gravity.core.model.GitCommitEntry
import com.kingtech1120.gravity.core.model.GitStatusSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GitEngine @Inject constructor() {

    fun isRepository(projectRoot: File): Boolean = File(projectRoot, ".git").exists()

    suspend fun initRepository(projectRoot: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Git.init().setDirectory(projectRoot).call().use { Unit }
        }
    }

    suspend fun status(projectRoot: File): Result<GitStatusSummary> = withContext(Dispatchers.IO) {
        if (!isRepository(projectRoot)) {
            return@withContext Result.success(GitStatusSummary(isRepository = false))
        }
        runCatching {
            Git.open(projectRoot).use { git ->
                val branch = git.repository.branch.orEmpty()
                val st = git.status().call()
                GitStatusSummary(
                    isRepository = true,
                    currentBranch = branch,
                    stagedFiles = (st.added + st.changed + st.removed).sorted(),
                    modifiedFiles = (st.modified + st.missing).sorted(),
                    untrackedFiles = st.untracked.sorted(),
                    clean = st.isClean,
                )
            }
        }
    }

    suspend fun stageAll(projectRoot: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(projectRoot).use { git ->
                git.add().addFilepattern(".").call()
                Unit
            }
        }
    }

    suspend fun stageFile(projectRoot: File, relativePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(projectRoot).use { git ->
                git.add().addFilepattern(relativePath).call()
                Unit
            }
        }
    }

    suspend fun unstageFile(projectRoot: File, relativePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(projectRoot).use { git ->
                git.reset().addPath(relativePath).call()
                Unit
            }
        }
    }

    suspend fun commit(
        projectRoot: File,
        message: String,
        authorName: String = "Gravity Developer",
        authorEmail: String = "developer@kingtech1120.local",
    ): Result<String> = withContext(Dispatchers.IO) {
        if (message.isBlank()) return@withContext Result.failure(IllegalArgumentException("Commit message cannot be blank."))
        runCatching {
            Git.open(projectRoot).use { git ->
                val rev = git.commit()
                    .setMessage(message.trim())
                    .setAuthor(authorName, authorEmail)
                    .setCommitter(authorName, authorEmail)
                    .call()
                rev.name.take(7)
            }
        }
    }

    suspend fun listBranches(projectRoot: File): Result<List<String>> = withContext(Dispatchers.IO) {
        if (!isRepository(projectRoot)) return@withContext Result.success(emptyList())
        runCatching {
            Git.open(projectRoot).use { git ->
                git.branchList().call().map { it.name.removePrefix("refs/heads/") }
            }
        }
    }

    suspend fun createAndCheckoutBranch(projectRoot: File, branchName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(projectRoot).use { git ->
                git.checkout().setCreateBranch(true).setName(branchName.trim()).call()
                Unit
            }
        }
    }

    suspend fun checkoutBranch(projectRoot: File, branchName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Git.open(projectRoot).use { git ->
                git.checkout().setName(branchName.trim()).call()
                Unit
            }
        }
    }

    suspend fun log(projectRoot: File, maxCount: Int = 20): Result<List<GitCommitEntry>> = withContext(Dispatchers.IO) {
        if (!isRepository(projectRoot)) return@withContext Result.success(emptyList())
        runCatching {
            Git.open(projectRoot).use { git ->
                git.log().setMaxCount(maxCount).call().map { rev ->
                    GitCommitEntry(
                        hashShort = rev.name.take(7),
                        message = rev.shortMessage,
                        author = rev.authorIdent.name,
                        timestampEpochMs = rev.commitTime * 1000L,
                    )
                }
            }
        }
    }

    suspend fun diff(projectRoot: File): Result<String> = withContext(Dispatchers.IO) {
        if (!isRepository(projectRoot)) return@withContext Result.success("")
        runCatching {
            Git.open(projectRoot).use { git ->
                val out = ByteArrayOutputStream()
                git.diff().setOutputStream(out).call()
                out.toString(Charsets.UTF_8)
            }
        }
    }

    suspend fun clone(remoteUrl: String, targetDir: File, token: String? = null): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cmd = Git.cloneRepository().setURI(remoteUrl.trim()).setDirectory(targetDir)
            if (!token.isNullOrBlank()) {
                cmd.setCredentialsProvider(UsernamePasswordCredentialsProvider("x-access-token", token))
            }
            cmd.call().use { Unit }
        }
    }
}
