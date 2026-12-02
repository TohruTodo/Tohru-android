package io.github.tohrutodo.tohru

import io.github.tohrutodo.tohru.ui.ValueHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValueHistoryTest {
    private var now = 0L

    private fun history(limit: Int = 100) = ValueHistory<String>(
        limit = limit,
        burstMillis = 700,
        clock = { now },
    )

    @Test
    fun oneBurstIsOneUndoStep() {
        val history = history()
        history.record("a")
        now = 100
        history.record("ab")
        now = 200
        history.record("abc")

        assertEquals("a", history.undo("abcd"))
        assertNull(history.undo("abcd"))
    }

    @Test
    fun pauseStartsANewStep() {
        val history = history()
        history.record("a")
        now = 1_000
        history.record("ab")

        assertEquals("ab", history.undo("abc"))
        assertEquals("a", history.undo("abc"))
    }

    @Test
    fun redoRestoresUndoneStep() {
        val history = history()
        history.record("a")
        now = 1_000
        history.record("ab")

        assertEquals("ab", history.undo("abc"))
        assertEquals("abc", history.redo("ab"))
    }

    @Test
    fun recordingAfterUndoDropsRedo() {
        val history = history()
        history.record("a")
        assertEquals("a", history.undo("ab"))

        now = 2_000
        history.record("ab")
        assertNull(history.redo("x"))
    }

    @Test
    fun oldEntriesFallOffAtTheLimit() {
        val history = history(limit = 2)
        history.record("1")
        now = 1_000
        history.record("2")
        now = 2_000
        history.record("3")

        assertEquals("3", history.undo("4"))
        assertEquals("2", history.undo("3"))
        assertNull(history.undo("2"))
    }

    @Test
    fun canUndoAndRedoFollowTheStacks() {
        val history = history()
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)

        history.record("a")
        assertTrue(history.canUndo)
        assertFalse(history.canRedo)

        assertEquals("a", history.undo("ab"))
        assertFalse(history.canUndo)
        assertTrue(history.canRedo)

        assertEquals("ab", history.redo("a"))
        assertTrue(history.canUndo)
        assertFalse(history.canRedo)
    }

    @Test
    fun clearDropsBothDirections() {
        val history = history()
        history.record("a")
        history.undo("b")
        history.clear()

        assertNull(history.undo("c"))
        assertNull(history.redo("c"))
    }
}
