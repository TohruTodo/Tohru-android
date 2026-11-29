package io.github.tohrutodo.tohru

import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.tohrutodo.tohru.sync.SyncSettings

class SyncSettingsTest {
    @Test fun defaultRepoPathLivesUnderFilesDir() {
        val files = Files.createTempDirectory("tohru-files").toFile()
        try {
            assertEquals(
                files.resolve("repo").absolutePath,
                SyncSettings.defaultRepoPath(files).absolutePath,
            )
        } finally {
            files.deleteRecursively()
        }
    }

    @Test fun clearSshKeyRemovesOnlyTheKey() {
        val ssh = Files.createTempDirectory("tohru-ssh").toFile()
        try {
            val key = SyncSettings.sshKeyFile(ssh)
            val knownHosts = SyncSettings.knownHostsFile(ssh)
            key.writeText("key")
            knownHosts.writeText("host")

            SyncSettings.clearSshKey(ssh)

            assertFalse(key.exists())
            assertTrue(knownHosts.exists())
        } finally {
            ssh.deleteRecursively()
        }
    }
}
