package io.github.tohrutodo.tohru.search

enum class SearchMode { EXACT, WILDCARD, REGEX }

data class SearchOptions(
    val mode: SearchMode = SearchMode.EXACT,
    val matchCase: Boolean = false,
    val wholeWord: Boolean = false,
)

// Finds matches in plain text. Modes differ only in how the query is turned
// into a pattern; navigation and highlighting consume the returned ranges.
object TextSearch {
    private const val WORD_EDGE = """[\p{L}\p{N}_]"""

    fun find(text: String, query: String, options: SearchOptions): List<IntRange> {
        if (query.isEmpty()) return emptyList()
        val body = when (options.mode) {
            SearchMode.EXACT -> Regex.escape(query)
            SearchMode.WILDCARD -> wildcardPattern(query)
            SearchMode.REGEX -> query
        }
        val pattern = if (options.wholeWord) {
            "(?<!$WORD_EDGE)(?:$body)(?!$WORD_EDGE)"
        } else {
            body
        }
        val flags = buildSet {
            if (!options.matchCase) add(RegexOption.IGNORE_CASE)
            if (options.mode == SearchMode.WILDCARD) add(RegexOption.DOT_MATCHES_ALL)
        }
        val regex = runCatching { Regex(pattern, flags) }.getOrNull() ?: return emptyList()
        return regex.findAll(text)
            .map { it.range }
            .filterNot { it.isEmpty() }
            .toList()
    }

    private fun wildcardPattern(query: String): String = buildString {
        query.forEach { char ->
            when (char) {
                '*' -> append(".*?")
                '?' -> append('.')
                else -> append(Regex.escape(char.toString()))
            }
        }
    }
}
