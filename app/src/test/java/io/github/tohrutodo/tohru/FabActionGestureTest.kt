package io.github.tohrutodo.tohru

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import io.github.tohrutodo.tohru.ui.FabActionGesture

class FabActionGestureTest {
    private val sync = 64f
    private val undo = 124f
    private val redo = 184f

    @Test fun belowSyncSelectsNothing() {
        assertNull(FabActionGesture.action(0f, sync, undo, redo, true, true, true))
        assertNull(FabActionGesture.action(63f, sync, undo, redo, true, true, true))
    }

    @Test fun syncThresholdSelectsSync() {
        assertEquals(
            FabActionGesture.Action.SYNC,
            FabActionGesture.action(64f, sync, undo, redo, true, true, true),
        )
    }

    @Test fun undoThresholdSelectsUndo() {
        assertEquals(
            FabActionGesture.Action.UNDO,
            FabActionGesture.action(124f, sync, undo, redo, true, true, true),
        )
    }

    @Test fun redoThresholdSelectsRedo() {
        assertEquals(
            FabActionGesture.Action.REDO,
            FabActionGesture.action(184f, sync, undo, redo, true, true, true),
        )
    }

    @Test fun disabledSyncIsSkipped() {
        assertNull(FabActionGesture.action(64f, sync, undo, redo, false, true, true))
    }

    @Test fun disabledUndoFallsBackToSync() {
        assertEquals(
            FabActionGesture.Action.SYNC,
            FabActionGesture.action(124f, sync, undo, redo, true, false, true),
        )
    }

    @Test fun disabledRedoFallsBackToUndo() {
        assertEquals(
            FabActionGesture.Action.UNDO,
            FabActionGesture.action(184f, sync, undo, redo, true, true, false),
        )
    }

    @Test fun allDisabledSelectsNothing() {
        assertNull(FabActionGesture.action(184f, sync, undo, redo, false, false, false))
    }
}
