package io.github.tohrutodo.tohru.ui

// Maps the vertical drag from the add-task FAB to one of its actions. Sync is
// nearest, undo is next, and redo is farthest.
object FabActionGesture {
    enum class Action { SYNC, UNDO, REDO, DETAIL }

    fun action(
        travel: Float,
        syncThreshold: Float,
        undoThreshold: Float,
        redoThreshold: Float,
        canSync: Boolean,
        canUndo: Boolean,
        canRedo: Boolean,
    ): Action? = when {
        travel >= redoThreshold && canRedo -> Action.REDO
        travel >= undoThreshold && canUndo -> Action.UNDO
        travel >= syncThreshold && canSync -> Action.SYNC
        else -> null
    }
}
