package io.github.tohrutodo.tohru

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import io.github.tohrutodo.tohru.task.TaskFile
import io.github.tohrutodo.tohru.task.TaskName

class TaskNameTest {
    @Test fun normalizeUsesNfcAndLowercase() {
        val decomposed = "co\u0302ng vie\u0302\u0323c"
        assertEquals("công việc", TaskName.normalize(decomposed))
    }

    @Test fun groupDecodesUnderscoresAndCollapsesSpaces() {
        assertEquals("nhóm công việc", TaskName.group("Nhóm___Công  Việc"))
        assertNull(TaskName.group("   "))
    }

    @Test fun encodeGroupProducesPathSegment() {
        assertEquals("nhóm_công_việc", TaskName.encodeGroup("Nhóm Công Việc"))
        assertEquals("work_ui", TaskName.encodeGroup("work-ui"))
        assertNull(TaskName.encodeGroup("   "))
    }

    @Test fun topicKeepsValidSeparators() {
        assertEquals("chủ đề", TaskName.topic("Chủ  Đề"))
        assertEquals("chủ_đề-1", TaskName.topic("Chủ_đề-1"))
        assertEquals("chủđề", TaskName.topic("Chủ(đề)"))
    }

    @Test fun slugMatchesFileContract() {
        val long = "A".repeat(60)
        assertEquals("task", TaskName.slug("   "))
        assertEquals("a".repeat(48), TaskName.slug(long))
        assertEquals(TaskName.slug("Nhóm Công Việc"), TaskFile.slug("Nhóm Công Việc"))
    }
}
