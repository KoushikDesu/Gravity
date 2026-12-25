package com.kingtech1120.gravity.core.storage

import com.kingtech1120.gravity.core.model.SshHostConfig
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class WorkspaceAndGitEngineTests {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `path guard blocks traversal outside project root`() {
        val root = tempFolder.newFolder("proj")
        val inside = WorkspacePathGuard.resolveSafe(root, "src/Main.kt")
        assertTrue(inside.isSuccess)

        val traversal = WorkspacePathGuard.resolveSafe(root, "../other/secret.txt")
        assertTrue(traversal.isFailure)
        assertTrue(traversal.exceptionOrNull() is SecurityException)
    }

    @Test
    fun `unified diff and sha256 conflict detection work accurately`() {
        val original = "val x = 1\nval y = 2"
        val modified = "val x = 1\nval y = 3"
        val diff = ProjectWorkspaceEngine.generateUnifiedDiff("App.kt", original, modified)
        assertTrue(diff.contains("--- a/App.kt"))
        assertTrue(diff.contains("+++ b/App.kt"))
        assertTrue(diff.contains("- val y = 2"))
        assertTrue(diff.contains("+ val y = 3"))

        val h1 = ProjectWorkspaceEngine.sha256(original)
        val h2 = ProjectWorkspaceEngine.sha256(modified)
        assertFalse(h1 == h2)
    }

    @Test
    fun `jgit engine initializes status stages commits and logs in temp directory`() = runTest {
        val repoDir = tempFolder.newFolder("git_proj")
        val gitEngine = GitEngine()

        assertFalse(gitEngine.isRepository(repoDir))
        assertTrue(gitEngine.initRepository(repoDir).isSuccess)
        assertTrue(gitEngine.isRepository(repoDir))

        File(repoDir, "README.md").writeText("# Gravity Test\n")
        val statusBefore = gitEngine.status(repoDir).getOrThrow()
        assertTrue(statusBefore.untrackedFiles.contains("README.md"))

        assertTrue(gitEngine.stageAll(repoDir).isSuccess)
        val commitRes = gitEngine.commit(repoDir, "feat: initial readme")
        assertTrue(commitRes.isSuccess)

        val statusAfter = gitEngine.status(repoDir).getOrThrow()
        assertTrue(statusAfter.clean)

        val log = gitEngine.log(repoDir).getOrThrow()
        assertEquals(1, log.size)
        assertEquals("feat: initial readme", log.first().message)
    }

    @Test
    fun `ssh adapter requires host key fingerprint`() {
        val ssh = SshExecutionAdapter()
        val missingFingerprint = SshHostConfig(
            id = "s1",
            name = "Dev VPS",
            host = "dev.example.com",
            username = "ubuntu",
            remoteProjectDirectory = "/home/ubuntu/app",
            expectedHostKeyFingerprint = "",
        )
        val res = ssh.validateHostConfig(missingFingerprint)
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull() is SecurityException)

        val valid = missingFingerprint.copy(expectedHostKeyFingerprint = "SHA256:abcdef123456")
        assertTrue(ssh.validateHostConfig(valid).isSuccess)
    }

    @Test
    fun `terminal output truncation and secret redaction protect credentials`() {
        val raw = "api_key=sk-ant-1234567890abcdef1234\n" + "a".repeat(200)
        val (redacted, truncated) = TerminalEngine.truncateAndRedact(raw, maxChars = 60)
        assertFalse(redacted.contains("sk-ant-1234567890abcdef1234"))
        assertTrue(redacted.contains("[REDACTED]"))
        assertTrue(truncated)
    }
}
