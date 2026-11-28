package io.github.tohrutodo.tohru

import io.github.tohrutodo.tohru.store.TaskStore
import io.github.tohrutodo.tohru.task.Task
import io.github.tohrutodo.tohru.task.TaskOrder
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TaskStoreUndoTest {
    @get:Rule val folder = TemporaryFolder()

    private fun store(): TaskStore = TaskStore(folder.newFolder("tasks"))

    private fun sample(id: String, title: String = "work:one", body: String = "") =
        Task(id = id, title = title, body = body, created = 1, updated = 1)

    @Test
    fun createUndoRemovesTaskAndRedoRestoresIt() = runBlocking {
        val store = store()
        store.save(sample("1-0001"))
        assertTrue(store.undoState.value.canUndo)

        assertTrue(store.undo())
        assertTrue(store.tasks.value.isEmpty())
        assertTrue(store.undoState.value.canRedo)

        assertTrue(store.redo())
        assertEquals(listOf("1-0001"), store.tasks.value.map { it.id })
    }

    @Test
    fun editUndoRestoresPreviousContent() = runBlocking {
        val store = store()
        store.save(sample("1-0001", title = "work:one", body = "old"))
        store.save(sample("1-0001", title = "work:renamed", body = "new"))
        assertEquals("work:renamed", store.tasks.value.single().title)

        assertTrue(store.undo())
        val restored = store.tasks.value.single()
        assertEquals("work:one", restored.title)
        assertEquals("old", restored.body)

        assertTrue(store.redo())
        assertEquals("work:renamed", store.tasks.value.single().title)
        assertEquals("new", store.tasks.value.single().body)
    }

    @Test
    fun deleteUndoRestoresEveryFileInOneStep() = runBlocking {
        val store = store()
        store.save(sample("1-0001", title = "work:one"))
        store.save(sample("2-0002", title = "work:two"))
        store.removeAll(listOf("1-0001", "2-0002"))
        assertTrue(store.tasks.value.isEmpty())

        assertTrue(store.undo())
        assertEquals(setOf("1-0001", "2-0002"), store.tasks.value.map { it.id }.toSet())
    }

    @Test
    fun archiveUndoRestoresOpenState() = runBlocking {
        val store = store()
        store.save(sample("1-0001"))
        store.setArchived(listOf("1-0001"), true)
        assertTrue(store.tasks.value.single().archived)

        assertTrue(store.undo())
        assertFalse(store.tasks.value.single().archived)
    }

    @Test
    fun readmeUndoRestoresPreviousContentAndRemovesNewFile() = runBlocking {
        val store = store()
        store.saveReadme(listOf("work"), "first")
        store.saveReadme(listOf("work"), "second")
        assertEquals("second", store.readmes.value.single().body)

        assertTrue(store.undo())
        assertEquals("first", store.readmes.value.single().body)

        assertTrue(store.undo())
        assertTrue(store.readmes.value.isEmpty())
    }

    @Test
    fun orderUndoRestoresPreviousOrder() = runBlocking {
        val store = store()
        store.save(sample("1-0001", title = "work:one"))
        store.save(sample("2-0002", title = "work:two"))
        val group = TaskOrder.groupKey("work")
        val first = TaskOrder.taskId("1-0001")
        val second = TaskOrder.taskId("2-0002")
        store.move(group, second, first)
        assertTrue(store.order.value.forSibling(group).indexOf(second) <
            store.order.value.forSibling(group).indexOf(first))

        store.move(group, first, second)
        assertTrue(store.order.value.forSibling(group).indexOf(first) <
            store.order.value.forSibling(group).indexOf(second))

        assertTrue(store.undo())
        assertTrue(store.order.value.forSibling(group).indexOf(second) <
            store.order.value.forSibling(group).indexOf(first))
    }

    @Test
    fun newActionClearsRedo() = runBlocking {
        val store = store()
        store.save(sample("1-0001"))
        assertTrue(store.undo())
        store.save(sample("2-0002"))

        assertFalse(store.undoState.value.canRedo)
    }

    @Test
    fun historyIsCappedAndClearable() = runBlocking {
        val store = store()
        repeat(60) { index ->
            store.save(sample("$index-0001", title = "work:task$index"))
        }
        assertTrue(store.undoState.value.canUndo)

        var count = 0
        while (store.undo()) count++
        assertEquals(50, count)

        store.clearHistory()
        assertFalse(store.undoState.value.canUndo)
        assertFalse(store.undoState.value.canRedo)
    }
}
