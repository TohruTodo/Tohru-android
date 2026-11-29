package io.github.tohrutodo.tohru

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import io.github.tohrutodo.tohru.task.TaskParser

class TaskParserTest {
    @Test fun plainTitleHasNoPrefix() {
        val parsed = TaskParser.parse("upload training data")
        assertNull(parsed.prefix)
        assertNull(parsed.topic)
        assertEquals("upload training data", parsed.body)
    }

    @Test fun prefixIsExtracted() {
        val parsed = TaskParser.parse("aniyt:add zero entry")
        assertEquals("aniyt", parsed.prefix)
        assertNull(parsed.topic)
        assertEquals("add zero entry", parsed.body)
    }

    @Test fun prefixAndTopicAreExtracted() {
        val parsed = TaskParser.parse("task1(topic1): fix layout")
        assertEquals("task1", parsed.prefix)
        assertEquals("topic1", parsed.topic)
        assertEquals("fix layout", parsed.body)
    }


    @Test fun unicodePrefixAndTopicAreAccepted() {
        val parsed = TaskParser.parse("Nhóm_Công_Việc(Chủ Đề): Việc cần làm")
        assertEquals("nhóm công việc", parsed.prefix)
        assertEquals("chủ đề", parsed.topic)
        assertEquals("Việc cần làm", parsed.body)
    }

    @Test fun unicodeWithoutSpacesIsAccepted() {
        val parsed = TaskParser.parse("仕事(今日): やる")
        assertEquals("仕事", parsed.prefix)
        assertEquals("今日", parsed.topic)
        assertEquals("やる", parsed.body)
    }

    @Test fun colonWithoutSpaceStillParses() {
        val parsed = TaskParser.parse("nhóm(chủ đề):title")
        assertEquals("nhóm", parsed.prefix)
        assertEquals("chủ đề", parsed.topic)
        assertEquals("title", parsed.body)
    }

    @Test fun underscoresInTopicStayLiteral() {
        val parsed = TaskParser.parse("work(chủ_đề): task")
        assertEquals("work", parsed.prefix)
        assertEquals("chủ_đề", parsed.topic)
    }

    @Test fun inboxAliasBecomesUntagged() {
        assertEquals(null, TaskParser.parse("inbox:buy milk").prefix)
        assertEquals(null, TaskParser.parse("inbox(topic):buy milk").topic)
        assertEquals("buy milk", TaskParser.parse("inbox(topic):buy milk").body)
    }

    @Test fun configuredInboxAliasBecomesUntagged() {
        try {
            TaskParser.configureInbox(setOf("inbox", "hộp"))
            assertNull(TaskParser.parse("hộp: việc").prefix)
        } finally {
            TaskParser.configureInbox(setOf("inbox"))
        }
    }

    @Test fun urlsAndTimesAreNotGroups() {
        assertNull(TaskParser.parse("https://example.com").prefix)
        assertNull(TaskParser.parse("http://example.com").prefix)
        assertNull(TaskParser.parse("10:30 họp").prefix)
        assertNull(TaskParser.parse("C:\\Users\\me").prefix)
        assertNull(TaskParser.parse("mailto:user@example.com").prefix)
    }

    @Test fun uppercaseIsAcceptedAndNormalized() {
        val parsed = TaskParser.parse("TODO: fix tests")
        assertEquals("todo", parsed.prefix)
        assertEquals("fix tests", parsed.body)
    }

    @Test fun invalidSpecialCharactersStayPlain() {
        val parsed = TaskParser.parse("work+:fix")
        assertNull(parsed.prefix)
        assertEquals("work+:fix", parsed.body)
    }

    @Test fun inboxGroupsUnprefixed() {
        assertEquals("inbox", TaskParser.groupKey(TaskParser.parse("plain")))
        assertEquals("aniyt", TaskParser.groupKey(TaskParser.parse("aniyt:x")))
    }

    @Test fun formatKeepsPlainTitlesPlain() {
        assertEquals("buy milk", TaskParser.format(null, null, "buy milk"))
    }

    @Test fun formatWritesGroupWithoutTopic() {
        assertEquals("work: fix layout", TaskParser.format("work", null, "fix layout"))
    }

    @Test fun formatWritesGroupAndTopic() {
        assertEquals("work(ui): fix layout", TaskParser.format("work", "ui", "fix layout"))
    }

    @Test fun formatEncodesGroupSpaces() {
        val title = TaskParser.format("Nhóm Công Việc", "Chủ Đề", "Việc cần làm")
        assertEquals("nhóm_công_việc(chủ đề): Việc cần làm", title)
        val parsed = TaskParser.parse(title)
        assertEquals("nhóm công việc", parsed.prefix)
        assertEquals("chủ đề", parsed.topic)
        assertEquals("Việc cần làm", parsed.body)
    }

    @Test fun formatDropsInboxAlias() {
        assertEquals("buy milk", TaskParser.format("inbox", "errand", "buy milk"))
    }

    @Test fun formatDropsTopicWithoutGroup() {
        assertEquals("buy milk", TaskParser.format(null, "errand", "buy milk"))
    }

    @Test fun formatTrimsBody() {
        assertEquals("work: fix layout", TaskParser.format("work", null, "  fix layout  "))
    }

    @Test fun formatDropsGroupForBlankBody() {
        assertEquals("", TaskParser.format("work", "ui", "   "))
    }

    @Test fun formatRoundTripsUnicode() {
        val title = TaskParser.format("công việc", "chủ đề", "Việc cần làm")
        val parsed = TaskParser.parse(title)
        assertEquals("công việc", parsed.prefix)
        assertEquals("chủ đề", parsed.topic)
        assertEquals("Việc cần làm", parsed.body)
    }

    @Test fun editableTitleRecognizesPrefixWithoutBody() {
        val group = TaskParser.parseEditable("work: ")
        assertEquals("work", group.prefix)
        assertNull(group.topic)
        assertEquals("", group.body)

        val topic = TaskParser.parseEditable("work(ui):")
        assertEquals("work", topic.prefix)
        assertEquals("ui", topic.topic)
        assertEquals("", topic.body)
    }

    @Test fun editableTitleKeepsPlainText() {
        val parsed = TaskParser.parseEditable("fix layout")
        assertNull(parsed.prefix)
        assertEquals("fix layout", parsed.body)
    }

    @Test fun formatPrefixWritesEmptyBodyPrefix() {
        assertEquals("work:", TaskParser.formatPrefix("work", null))
        assertEquals("work(ui):", TaskParser.formatPrefix("work", "ui"))
        assertNull(TaskParser.formatPrefix("inbox", null))
    }
}
