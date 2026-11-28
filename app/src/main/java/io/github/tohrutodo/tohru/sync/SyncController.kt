package io.github.tohrutodo.tohru.sync

import io.github.tohrutodo.tohru.R
import io.github.tohrutodo.tohru.store.TaskStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Long-running git work must outlive the activity composition, so it runs in
// an application scope instead of rememberCoroutineScope. The UI only observes
// this controller and replays the last outcome when it comes back.
enum class SyncAction {
    SYNC,
    PULL,
    PUSH,
    FETCH,
    COMMIT,
    BRANCH_LIST,
    BRANCH_CREATE,
    BRANCH_SWITCH,
    BRANCH_DELETE,
    CONFLICT_APPLY,
    CONFLICT_DISCARD,
    ARCHIVE_EXPORT,
    ARCHIVE_IMPORT,
}

data class SyncOutcome(val action: SyncAction, val message: String)

// Android resources and preferences stay outside the controller so its state
// machine can run in plain JVM tests.
interface SyncMessages {
    fun text(id: Int, args: List<Any> = emptyList()): String
}

interface SyncPersistence {
    fun readLastSync(): Long
    fun writeLastSync(at: Long)
}

class SyncController(
    private val scope: CoroutineScope,
    private val messages: SyncMessages,
    private val persistence: SyncPersistence,
    private val gitProvider: () -> GitSync,
    private val storeProvider: () -> TaskStore,
) {
    private val git: GitSync get() = gitProvider()
    private val store: TaskStore get() = storeProvider()

    private val _running = MutableStateFlow<SyncAction?>(null)
    val running: StateFlow<SyncAction?> = _running.asStateFlow()

    private val _outcome = MutableStateFlow<SyncOutcome?>(null)
    val outcome: StateFlow<SyncOutcome?> = _outcome.asStateFlow()

    private val _conflict = MutableStateFlow<ConflictSession?>(null)
    val conflict: StateFlow<ConflictSession?> = _conflict.asStateFlow()

    private val _snapshot = MutableStateFlow<GitSnapshot?>(null)
    val snapshot: StateFlow<GitSnapshot?> = _snapshot.asStateFlow()

    private val _branches = MutableStateFlow<List<GitBranch>?>(null)
    val branches: StateFlow<List<GitBranch>?> = _branches.asStateFlow()

    private val _lastSync = MutableStateFlow(persistence.readLastSync())
    val lastSync: StateFlow<Long> = _lastSync.asStateFlow()

    fun isBusy(): Boolean = _running.value != null

    fun consumeOutcome() {
        _outcome.value = null
    }

    // Restores state that lives on disk, such as an unfinished merge.
    fun restore() {
        _conflict.value = null
        _branches.value = null
        scope.launch {
            _snapshot.value = runCatching { git.snapshot() }.getOrNull()
            _conflict.value = runCatching { git.pendingSession() }.getOrNull()
            _lastSync.value = persistence.readLastSync()
        }
    }

    fun refreshSnapshot() {
        scope.launch {
            _snapshot.value = runCatching { git.snapshot() }.getOrNull() ?: _snapshot.value
        }
    }

    fun reloadConflict() {
        scope.launch {
            _conflict.value = runCatching { git.pendingSession() }.getOrNull()
        }
    }

    // Archive export/import share the busy flag with git work because both
    // touch the same repository.
    fun beginLocal(action: SyncAction): Boolean {
        if (_running.value != null) return false
        _running.value = action
        _outcome.value = null
        return true
    }

    fun endLocal(action: SyncAction, message: String?, refreshSnapshot: Boolean = false) {
        if (message != null) _outcome.value = SyncOutcome(action, message)
        _running.value = null
        if (refreshSnapshot) scheduleSnapshotRefresh()
    }

    fun syncNow() = run(SyncAction.SYNC) {
        store.flushWrites()
        var snapshot = git.snapshot()
        if (!snapshot.remoteConfigured) {
            _outcome.value = SyncOutcome(
                SyncAction.SYNC,
                messages.text(R.string.sync_error_not_configured),
            )
            return@run
        }
        if (snapshot.conflicts.isNotEmpty()) {
            _conflict.value = git.pendingSession()
            store.clearHistory()
            return@run
        }
        if (snapshot.dirtyFiles.isNotEmpty() || snapshot.unpushedCommits > 0) {
            val fileCount = snapshot.pendingFiles
            val fileName = snapshot.pendingFileName?.substringAfterLast('/')
            val scopeLabel = if (fileCount == 1 && fileName != null) {
                fileName
            } else {
                "$fileCount ${if (fileCount == 1) "file" else "files"}"
            }
            git.commit("chore(tasks): sync $scopeLabel").getOrThrow()
        }
        when (val pulled = git.pull(rebase = true).getOrThrow()) {
            is PullOutcome.Conflicts -> {
                _conflict.value = pulled.session
                store.clearHistory()
                return@run
            }
            PullOutcome.UpToDate, PullOutcome.Updated -> Unit
        }
        snapshot = git.snapshot()
        if (snapshot.ahead > 0) {
            git.push().getOrThrow()
        }
        store.refresh()
        store.clearHistory()
        markSynced()
        _outcome.value = SyncOutcome(SyncAction.SYNC, messages.text(R.string.app_synced))
    }

    fun pullNow() = run(SyncAction.PULL) {
        store.flushWrites()
        when (val pulled = git.pull().getOrThrow()) {
            is PullOutcome.Conflicts -> {
                _conflict.value = pulled.session
                store.clearHistory()
            }
            PullOutcome.UpToDate, PullOutcome.Updated -> {
                store.refresh()
                store.clearHistory()
                markSynced()
                _outcome.value = SyncOutcome(SyncAction.PULL, messages.text(R.string.app_pulled))
            }
        }
    }

    fun pushNow() = run(SyncAction.PUSH) {
        git.push().getOrThrow()
        markSynced()
        _outcome.value = SyncOutcome(SyncAction.PUSH, messages.text(R.string.app_pushed))
    }

    fun fetchNow() = run(SyncAction.FETCH) {
        git.fetch().getOrThrow()
        _outcome.value = SyncOutcome(SyncAction.FETCH, messages.text(R.string.app_remote_updated))
    }

    fun commitNow(message: String) = run(SyncAction.COMMIT) {
        store.flushWrites()
        git.commit(message).getOrThrow()
        store.refresh()
        _outcome.value = SyncOutcome(SyncAction.COMMIT, messages.text(R.string.app_commit_local))
    }

    fun loadBranches() {
        scope.launch {
            val cached = git.branches().getOrElse {
                reportFailure(SyncAction.BRANCH_LIST, it)
                return@launch
            }
            _branches.value = cached
            // Refreshing refs can take a network round trip; skip it while a
            // repository operation is already running.
            if (_running.value != null) return@launch
            git.fetch()
            _branches.value = git.branches().getOrElse { cached }
        }
    }

    fun chooseBranch(name: String, create: Boolean = false) {
        val action = if (create) SyncAction.BRANCH_CREATE else SyncAction.BRANCH_SWITCH
        run(action) {
            if (create) git.createBranch(name).getOrThrow() else git.checkout(name).getOrThrow()
            store.refresh()
            store.clearHistory()
            reloadBranches()
            val message = if (create) {
                messages.text(R.string.app_branch_created, listOf(name))
            } else {
                messages.text(R.string.app_branch_switched, listOf(name))
            }
            _outcome.value = SyncOutcome(action, message)
        }
    }

    fun deleteBranch(name: String) = run(SyncAction.BRANCH_DELETE) {
        git.deleteBranch(name).getOrThrow()
        reloadBranches()
        _outcome.value = SyncOutcome(
            SyncAction.BRANCH_DELETE,
            messages.text(R.string.app_branch_deleted, listOf(name)),
        )
    }

    fun applyConflict(resolution: ConflictResolution) = run(SyncAction.CONFLICT_APPLY) {
        _conflict.value = null
        try {
            git.applySession(resolution).getOrThrow()
        } catch (error: Throwable) {
            _conflict.value = git.pendingSession()
            throw error
        }
        store.refresh()
        store.clearHistory()
        _outcome.value = SyncOutcome(
            SyncAction.CONFLICT_APPLY,
            messages.text(R.string.app_conflict_resolved),
        )
    }

    fun discardConflict() = run(SyncAction.CONFLICT_DISCARD) {
        _conflict.value = null
        git.discardSession().getOrThrow()
        store.clearHistory()
        _outcome.value = SyncOutcome(
            SyncAction.CONFLICT_DISCARD,
            messages.text(R.string.app_conflict_discarded),
        )
    }

    private fun run(action: SyncAction, block: suspend () -> Unit) {
        if (!beginLocal(action)) return
        scope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                reportFailure(action, error)
            } finally {
                _running.value = null
                scheduleSnapshotRefresh()
                scope.launch {
                    if (_running.value == null) git.maintain()
                }
            }
        }
    }

    private suspend fun reloadBranches() {
        _branches.value = git.branches().getOrElse { _branches.value.orEmpty() }
    }

    private fun markSynced() {
        val now = System.currentTimeMillis()
        persistence.writeLastSync(now)
        _lastSync.value = now
    }

    private fun reportFailure(action: SyncAction, error: Throwable) {
        _outcome.value = SyncOutcome(action, messages.text(syncFailureRes(error)))
    }

    private fun scheduleSnapshotRefresh() {
        scope.launch {
            _snapshot.value = runCatching { git.snapshot() }.getOrNull() ?: _snapshot.value
        }
    }
}
