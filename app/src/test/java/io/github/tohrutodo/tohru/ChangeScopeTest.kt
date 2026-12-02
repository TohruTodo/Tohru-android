package io.github.tohrutodo.tohru

import io.github.tohrutodo.tohru.sync.DirtyKind
import io.github.tohrutodo.tohru.sync.changeScopeLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class ChangeScopeTest {
    @Test
    fun singleChangeIncludesOperationAndFileName() {
        assertEquals(
            "modified 1-0001.md",
            changeScopeLabel(
                fileCount = 1,
                fileName = "tasks/1-0001.md",
                kinds = mapOf(DirtyKind.MODIFIED to 1),
            ),
        )
    }

    @Test
    fun singleUntrackedFileCountsAsAdded() {
        assertEquals(
            "added 2-0002.md",
            changeScopeLabel(
                fileCount = 1,
                fileName = "tasks/2-0002.md",
                kinds = mapOf(DirtyKind.UNTRACKED to 1),
            ),
        )
    }

    @Test
    fun multipleChangesCountEachKindInOrder() {
        assertEquals(
            "1 modified, 2 added, 1 moved, 3 deleted",
            changeScopeLabel(
                fileCount = 7,
                fileName = null,
                kinds = mapOf(
                    DirtyKind.REMOVED to 3,
                    DirtyKind.MOVED to 1,
                    DirtyKind.UNTRACKED to 1,
                    DirtyKind.ADDED to 1,
                    DirtyKind.MODIFIED to 1,
                ),
            ),
        )
    }

    @Test
    fun untrackedFilesCountAsAdded() {
        assertEquals(
            "2 added",
            changeScopeLabel(2, null, mapOf(DirtyKind.UNTRACKED to 2)),
        )
    }

    @Test
    fun missingKindsFallBackToFileCount() {
        assertEquals("4 files", changeScopeLabel(4, null, emptyMap()))
    }
}
