package io.github.tohrutodo.tohru

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.tohrutodo.tohru.task.TaskParser
import io.github.tohrutodo.tohru.ui.GroupTopicSelection
import io.github.tohrutodo.tohru.ui.GroupTopicSelectionLogic

class GroupTopicSelectionTest {
    @Test fun tapSelectedGroupClearsGroupAndTopic() {
        assertEquals(
            GroupTopicSelection(null, null, null),
            GroupTopicSelectionLogic.tapGroup("work", "ui", "work"),
        )
    }

    @Test fun tapOtherGroupClearsTopic() {
        assertEquals(
            GroupTopicSelection("home", null, null),
            GroupTopicSelectionLogic.tapGroup("work", "ui", "home"),
        )
    }

    @Test fun tapSameGroupAgainSelectsItAfterClearing() {
        val cleared = GroupTopicSelectionLogic.tapGroup("work", "ui", "work")
        assertEquals(
            GroupTopicSelection("work", null, null),
            GroupTopicSelectionLogic.tapGroup(cleared.group, cleared.topic, "work"),
        )
    }

    @Test fun longPressKeepsCurrentSelectionAndOpensTopics() {
        assertEquals(
            GroupTopicSelection("work", "ui", "work"),
            GroupTopicSelectionLogic.longPressGroup("work", "ui", null, "work", listOf("ui")),
        )
    }

    @Test fun longPressOtherGroupDoesNotChangeSelection() {
        assertEquals(
            GroupTopicSelection("work", "ui", "home"),
            GroupTopicSelectionLogic.longPressGroup("work", "ui", null, "home", listOf("chore")),
        )
    }

    @Test fun longPressGroupWithoutTopicsDoesNotOpenRow() {
        assertEquals(
            GroupTopicSelection("work", "ui", null),
            GroupTopicSelectionLogic.longPressGroup("work", "ui", "home", "home", emptyList()),
        )
    }

    @Test fun longPressOpenGroupAgainHidesTopics() {
        assertEquals(
            GroupTopicSelection("work", "ui", null),
            GroupTopicSelectionLogic.longPressGroup("work", "ui", "work", "work", listOf("ui")),
        )
    }

    @Test fun tapSelectedTopicClearsTopicAndHidesRow() {
        assertEquals(
            GroupTopicSelection("work", null, null),
            GroupTopicSelectionLogic.tapTopic("work", "ui", "work", "ui"),
        )
    }

    @Test fun tapOtherTopicReplacesTopicAndKeepsRow() {
        assertEquals(
            GroupTopicSelection("work", "chore", "work"),
            GroupTopicSelectionLogic.tapTopic("work", "ui", "work", "chore"),
        )
    }

    @Test fun typingTopicOpensItsGroup() {
        assertEquals(
            "work",
            GroupTopicSelectionLogic.nextExpandedGroup(
                previous = TaskParser.parseDraft("work"),
                next = TaskParser.parseDraft("work("),
                current = null,
            ),
        )
    }

    @Test fun typingMoreTopicTextKeepsGroupOpen() {
        assertEquals(
            "work",
            GroupTopicSelectionLogic.nextExpandedGroup(
                previous = TaskParser.parseDraft("work(u"),
                next = TaskParser.parseDraft("work(ui"),
                current = "work",
            ),
        )
    }

    @Test fun validTopicSyntaxOpensItsGroup() {
        assertEquals(
            "work",
            GroupTopicSelectionLogic.nextExpandedGroup(
                previous = TaskParser.parseDraft("work: task"),
                next = TaskParser.parseDraft("work(ui): task"),
                current = null,
            ),
        )
    }

    @Test fun removingTopicClosesTheRow() {
        assertEquals(
            null,
            GroupTopicSelectionLogic.nextExpandedGroup(
                previous = TaskParser.parseDraft("work(ui): task"),
                next = TaskParser.parseDraft("work: task"),
                current = "work",
            ),
        )
    }

    @Test fun unchangedScopeKeepsManuallyOpenedRow() {
        assertEquals(
            "home",
            GroupTopicSelectionLogic.nextExpandedGroup(
                previous = TaskParser.parseDraft("work: task"),
                next = TaskParser.parseDraft("work: task two"),
                current = "home",
            ),
        )
    }
}
