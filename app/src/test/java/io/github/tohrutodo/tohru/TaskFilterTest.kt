package io.github.tohrutodo.tohru

import io.github.tohrutodo.tohru.task.Task
import io.github.tohrutodo.tohru.task.TaskFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskFilterTest {
    private val release = Task("1", "work(release): one")
    private val work = Task("2", "work: two")
    private val home = Task("3", "home: three")
    private val plain = Task("4", "plain")

    @Test fun emptyFilterMatchesEveryTask() {
        val filter = TaskFilter()
        listOf(release, work, home, plain).forEach { assertTrue(it.title, filter.matches(it)) }
    }

    @Test fun groupFilterMatchesEveryTaskInThatGroup() {
        val filter = TaskFilter(groups = setOf("work"))
        assertTrue(filter.matches(release))
        assertTrue(filter.matches(work))
        assertFalse(filter.matches(home))
        assertFalse(filter.matches(plain))
    }

    @Test fun topicFilterNarrowsItsGroupOnly() {
        val filter = TaskFilter(
            groups = setOf("work", "home"),
            topics = mapOf("work" to setOf("release")),
        )
        assertTrue(filter.matches(release))
        assertFalse(filter.matches(work))
        assertTrue(filter.matches(home))
        assertFalse(filter.matches(plain))
    }

    @Test fun selectedTopicExcludesTopiclessTasksInThatGroup() {
        val filter = TaskFilter(topics = mapOf("work" to setOf("release")))
        assertTrue(filter.matches(release))
        assertFalse(filter.matches(work))
    }

    @Test fun ungroupedTaskIsExcludedWhenFilterIsActive() {
        val groupFilter = TaskFilter(groups = setOf("work"))
        val topicFilter = TaskFilter(topics = mapOf("work" to setOf("release")))
        assertFalse(groupFilter.matches(plain))
        assertFalse(topicFilter.matches(plain))
    }

    @Test fun togglingGroupOffClearsItsTopics() {
        val filter = TaskFilter(
            groups = setOf("work"),
            topics = mapOf("work" to setOf("release")),
        )
        assertEquals(TaskFilter(), filter.toggleGroup("work"))
    }

    @Test fun togglingTopicSelectsTheGroup() {
        val filter = TaskFilter().toggleTopic("work", "release")
        assertEquals(setOf("work"), filter.groups)
        assertEquals(setOf("release"), filter.topics["work"])
    }

    @Test fun clearingLastTopicKeepsTheGroupSelected() {
        val filter = TaskFilter().toggleTopic("work", "release").toggleTopic("work", "release")
        assertEquals(setOf("work"), filter.groups)
        assertEquals(emptyMap<String, Set<String>>(), filter.topics)
        assertTrue(filter.matches(work))
    }

    @Test fun multipleTopicsInOneGroupAreCombined() {
        val filter = TaskFilter().toggleTopic("work", "release").toggleTopic("work", "ui")
        assertEquals(setOf("release", "ui"), filter.topics["work"])
        assertTrue(filter.matches(release))
        assertTrue(filter.matches(Task("5", "work(ui): three")))
        assertFalse(filter.matches(work))
    }

    @Test fun pruneDropsMissingGroupsAndTopics() {
        val filter = TaskFilter(
            groups = setOf("work", "gone"),
            topics = mapOf(
                "work" to setOf("release", "gone"),
                "gone" to setOf("one"),
            ),
        )
        assertEquals(
            TaskFilter(
                groups = setOf("work"),
                topics = mapOf("work" to setOf("release")),
            ),
            filter.prune(
                validGroups = setOf("work"),
                topicsByGroup = mapOf("work" to listOf("release")),
            ),
        )
    }

    @Test fun pruneKeepsGroupFromATopicSelection() {
        val filter = TaskFilter(topics = mapOf("work" to setOf("release")))
        val pruned = filter.prune(
            validGroups = setOf("work"),
            topicsByGroup = mapOf("work" to listOf("release")),
        )
        assertEquals(setOf("work"), pruned.groups)
    }

    @Test fun topicsRoundTripThroughTheSaveableForm() {
        val filter = TaskFilter(
            groups = setOf("work", "home"),
            topics = mapOf(
                "work" to setOf("release", "ui"),
                "home" to setOf("moving"),
            ),
        )
        val decoded = TaskFilter.decodeTopics(filter.encodeTopics())
        assertEquals(filter.topics, decoded)
        assertEquals(
            TaskFilter(groups = filter.groups, topics = decoded),
            TaskFilter(groups = filter.groups, topics = filter.topics),
        )
    }
}
