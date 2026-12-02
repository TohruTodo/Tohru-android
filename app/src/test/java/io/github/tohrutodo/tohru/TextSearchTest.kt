package io.github.tohrutodo.tohru

import io.github.tohrutodo.tohru.search.SearchMode
import io.github.tohrutodo.tohru.search.SearchOptions
import io.github.tohrutodo.tohru.search.TextSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextSearchTest {
    private fun ranges(text: String, query: String, options: SearchOptions = SearchOptions()): List<String> =
        TextSearch.find(text, query, options).map { text.substring(it.first, it.last + 1) }

    @Test
    fun exactIsCaseInsensitiveByDefault() {
        assertEquals(listOf("Ab", "ab", "AB"), ranges("Ab ab AB", "ab"))
    }

    @Test
    fun matchCaseFiltersDifferentCase() {
        assertEquals(
            listOf("Ab"),
            ranges("Ab ab AB", "Ab", SearchOptions(matchCase = true)),
        )
    }

    @Test
    fun wildcardMatchesAnySequence() {
        assertEquals(
            listOf("work"),
            ranges("work warm word", "w*rk", SearchOptions(mode = SearchMode.WILDCARD)),
        )
    }

    @Test
    fun wildcardQuestionMatchesOneCharacter() {
        assertEquals(
            listOf("warm"),
            ranges("work warm word", "w?rm", SearchOptions(mode = SearchMode.WILDCARD)),
        )
    }

    @Test
    fun wildcardStarCrossesLines() {
        assertEquals(
            listOf("one\ntwo"),
            ranges("one\ntwo three", "one*two", SearchOptions(mode = SearchMode.WILDCARD)),
        )
    }

    @Test
    fun regexUsesQueryPattern() {
        assertEquals(
            listOf("task-1", "task-22"),
            ranges("task-1 task-22 note", """task-\d+""", SearchOptions(mode = SearchMode.REGEX)),
        )
    }

    @Test
    fun invalidRegexReturnsNoMatches() {
        assertTrue(TextSearch.find("text", "(", SearchOptions(mode = SearchMode.REGEX)).isEmpty())
    }

    @Test
    fun wholeWordSkipsSubstrings() {
        assertEquals(
            listOf("cat"),
            ranges("cat concat scatter", "cat", SearchOptions(wholeWord = true)),
        )
    }

    @Test
    fun wholeWordWorksWithUnicodeLetters() {
        assertEquals(
            listOf("việc", "việc"),
            ranges("việc làm, mọi việc", "việc", SearchOptions(wholeWord = true)),
        )
    }

    @Test
    fun emptyQueryReturnsNoMatches() {
        assertTrue(TextSearch.find("text", "", SearchOptions()).isEmpty())
    }

    @Test
    fun regexWholeWordUsesQueryPattern() {
        assertEquals(
            listOf("task-1"),
            ranges(
                "task-1 xtask-22",
                """task-\d+""",
                SearchOptions(mode = SearchMode.REGEX, wholeWord = true),
            ),
        )
    }
}
