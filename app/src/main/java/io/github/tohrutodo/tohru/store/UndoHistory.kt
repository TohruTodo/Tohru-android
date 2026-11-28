package io.github.tohrutodo.tohru.store

import java.util.Arrays

data class UndoState(
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
)

// One user action as the files it changed. A path maps to its bytes, or null
// when the file did not exist.
data class UndoEntry(
    val before: Map<String, ByteArray?>,
    val after: Map<String, ByteArray?>,
) {
    val byteSize: Int
        get() = before.values.sumOf { it?.size ?: 0 } + after.values.sumOf { it?.size ?: 0 }
}

class UndoHistory(
    private val maxEntries: Int = 50,
    private val maxBytes: Int = 8 * 1024 * 1024,
) {
    private val undoStack = ArrayDeque<UndoEntry>()
    private val redoStack = ArrayDeque<UndoEntry>()
    private var storedBytes = 0

    val state: UndoState
        get() = UndoState(
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
        )

    fun record(entry: UndoEntry) {
        if (entry.byteSize == 0) return
        undoStack.addLast(entry)
        storedBytes += entry.byteSize
        redoStack.clear()
        trim()
    }

    fun undo(): UndoEntry? {
        val entry = undoStack.removeLastOrNull() ?: return null
        storedBytes -= entry.byteSize
        redoStack.addLast(entry)
        return entry
    }

    fun redo(): UndoEntry? {
        val entry = redoStack.removeLastOrNull() ?: return null
        storedBytes -= entry.byteSize
        undoStack.addLast(entry)
        return entry
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
        storedBytes = 0
    }

    private fun trim() {
        while (undoStack.size > maxEntries || storedBytes > maxBytes) {
            val removed = undoStack.removeFirstOrNull() ?: break
            storedBytes -= removed.byteSize
        }
    }

    companion object {
        fun sameBytes(left: ByteArray?, right: ByteArray?): Boolean {
            if (left == null) return right == null
            if (right == null) return false
            return Arrays.equals(left, right)
        }
    }
}
