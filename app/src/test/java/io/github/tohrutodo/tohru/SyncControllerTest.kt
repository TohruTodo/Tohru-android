package io.github.tohrutodo.tohru

import io.github.tohrutodo.tohru.store.TaskStore
import io.github.tohrutodo.tohru.sync.ConflictSession
import io.github.tohrutodo.tohru.sync.GitSnapshot
import io.github.tohrutodo.tohru.sync.GitSync
import io.github.tohrutodo.tohru.sync.PullOutcome
import io.github.tohrutodo.tohru.sync.SyncAction
import io.github.tohrutodo.tohru.sync.SyncController
import io.github.tohrutodo.tohru.sync.SyncMergeFailedException
import io.github.tohrutodo.tohru.sync.SyncMessages
import io.github.tohrutodo.tohru.sync.SyncPersistence
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncControllerTest {
    private val tempDir: File = Files.createTempDirectory("tohru-sync-test").toFile()
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val store = TaskStore(tasksDir = File(tempDir, "tasks"))

    private class FakeGit : GitSync {
        var gate: CompletableDeferred<Unit>? = null
        var pullResult: Result<PullOutcome> = Result.success(PullOutcome.UpToDate)
        var pullCalls = 0
        var snapshotState = GitSnapshot(remoteConfigured = true)
        val commitMessages = mutableListOf<String>()
        val autoPrefixes = mutableListOf<String>()

        override suspend fun status() = io.github.tohrutodo.tohru.sync.SyncState.Synced

        override suspend fun commit(message: String): Result<Unit> {
            commitMessages += message
            return Result.success(Unit)
        }

        override suspend fun commitAuto(prefix: String): Result<Unit> {
            autoPrefixes += prefix
            return Result.success(Unit)
        }

        override suspend fun pull(rebase: Boolean): Result<PullOutcome> {
            pullCalls += 1
            gate?.await()
            return pullResult
        }

        override suspend fun pendingSession(): ConflictSession? = null

        override suspend fun saveDrafts(choices: Map<String, io.github.tohrutodo.tohru.sync.ConflictChoice>): Result<Unit> =
            Result.success(Unit)

        override suspend fun applySession(resolution: io.github.tohrutodo.tohru.sync.ConflictResolution): Result<PullOutcome> =
            Result.success(PullOutcome.UpToDate)

        override suspend fun discardSession(): Result<Unit> = Result.success(Unit)

        override suspend fun push(): Result<Unit> = Result.success(Unit)

        override suspend fun maintain(): Result<Unit> = Result.success(Unit)

        override suspend fun snapshot(): GitSnapshot = snapshotState
    }

    private val messages = object : SyncMessages {
        override fun text(id: Int, args: List<Any>): String = when (id) {
            R.string.app_synced -> "synced"
            R.string.app_pulled -> "pulled"
            R.string.app_pushed -> "pushed"
            R.string.app_remote_updated -> "fetched"
            R.string.app_commit_local -> "committed"
            R.string.sync_error_not_configured -> "not_configured"
            R.string.sync_error_merge_failed -> "merge_failed"
            else -> "message_$id"
        }
    }

    private val persistence = object : SyncPersistence {
        var last = 0L
        override fun readLastSync(): Long = last
        override fun writeLastSync(at: Long) {
            last = at
        }
    }

    private fun controller(git: FakeGit) = SyncController(
        scope = appScope,
        messages = messages,
        persistence = persistence,
        gitProvider = { git },
        storeProvider = { store },
    )

    @After
    fun tearDown() {
        appScope.cancel()
        tempDir.deleteRecursively()
    }

    private fun awaitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "condition not met before timeout" }
            Thread.sleep(10)
        }
    }

    @Test
    fun syncFinishesWhenCallerScopeIsCancelled() = runBlocking {
        val git = FakeGit().apply { gate = CompletableDeferred() }
        val sync = controller(git)
        val caller = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        caller.launch { sync.syncNow() }
        awaitUntil { sync.running.value == SyncAction.SYNC }
        caller.cancel()
        git.gate!!.complete(Unit)
        awaitUntil { sync.running.value == null }

        assertEquals("synced", sync.outcome.value?.message)
        assertTrue(persistence.last > 0)
    }

    @Test
    fun secondOperationDoesNotStartWhileRunning() = runBlocking {
        val git = FakeGit().apply { gate = CompletableDeferred() }
        val sync = controller(git)

        sync.syncNow()
        awaitUntil { sync.running.value == SyncAction.SYNC }
        sync.fetchNow()
        assertEquals(SyncAction.SYNC, sync.running.value)

        git.gate!!.complete(Unit)
        awaitUntil { sync.running.value == null }
        assertEquals(1, git.pullCalls)
        assertEquals("synced", sync.outcome.value?.message)
    }

    @Test
    fun failureEndsRunAndReportsMappedMessage() = runBlocking {
        val git = FakeGit().apply {
            pullResult = Result.failure(SyncMergeFailedException())
        }
        val sync = controller(git)

        sync.syncNow()
        awaitUntil { sync.running.value == null }

        assertEquals("merge_failed", sync.outcome.value?.message)
        assertEquals(SyncAction.SYNC, sync.outcome.value?.action)
        assertEquals(0L, persistence.last)
    }

    @Test
    fun syncAsksGitForTheCommitMessage() = runBlocking {
        val git = FakeGit().apply {
            snapshotState = GitSnapshot(
                remoteConfigured = true,
                dirtyFiles = listOf("tasks/1-0001.md", "tasks/2-0002.md"),
                pendingFiles = 2,
            )
        }
        val sync = controller(git)

        sync.syncNow()
        awaitUntil { sync.running.value == null }

        assertEquals(listOf("sync"), git.autoPrefixes)
        assertTrue(git.commitMessages.isEmpty())
    }

    @Test
    fun conflictIsSurfacedWithoutMessage() = runBlocking {
        val session = ConflictSession(files = emptyList())
        val git = FakeGit().apply {
            pullResult = Result.success(PullOutcome.Conflicts(session))
        }
        val sync = controller(git)

        sync.syncNow()
        awaitUntil { sync.running.value == null }

        assertEquals(session, sync.conflict.value)
        assertNull(sync.outcome.value)
    }
}
