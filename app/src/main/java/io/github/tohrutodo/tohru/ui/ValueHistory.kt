package io.github.tohrutodo.tohru.ui

// Groups consecutive edits into one undo step: the value from before a burst
// is kept, and changes inside the same window extend the burst instead of
// pushing another entry.
class ValueHistory<T>(
    private val limit: Int = 100,
    private val burstMillis: Long = 700,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private data class Entry<T>(val value: T, val at: Long)

    private val undoStack = ArrayDeque<Entry<T>>()
    private val redoStack = ArrayDeque<Entry<T>>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun record(before: T) {
        val now = clock()
        redoStack.clear()
        val last = undoStack.lastOrNull()
        if (last != null && now - last.at <= burstMillis) {
            undoStack.removeLast()
            undoStack.addLast(last.copy(at = now))
            return
        }
        undoStack.addLast(Entry(before, now))
        if (undoStack.size > limit) undoStack.removeFirst()
    }

    fun undo(current: T): T? {
        val entry = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(Entry(current, clock()))
        return entry.value
    }

    fun redo(current: T): T? {
        val entry = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(Entry(current, clock()))
        return entry.value
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}
