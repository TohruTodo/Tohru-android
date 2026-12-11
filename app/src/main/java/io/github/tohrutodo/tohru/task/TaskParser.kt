package io.github.tohrutodo.tohru.task

// Parses titles shaped like "group:", "group(topic):" or plain text. The
// group segment before ':' is stored as prefix, the parenthesized one as topic.
//
// Group names use '_' for a literal space; topics keep spaces and underscores
// as written. Unicode letters and combining marks are valid so titles in
// Vietnamese and other scripts stay usable.
data class ParsedTitle(val prefix: String?, val topic: String?, val body: String)

// A draft may hold an unfinished topic segment such as "work(ui" or
// "work(ui)" before the colon is typed.
data class ParsedDraft(val title: ParsedTitle, val editingTopic: Boolean)

object TaskParser {
    const val INBOX = "inbox"

    // These patterns encode the documented title grammar. They are structural
    // parsing, not keyword-based intent detection or routing.
    private const val LETTER = """[\p{L}\p{M}\p{N}]"""
    private const val PREFIX = """$LETTER+(?:[_-]+$LETTER+)*"""
    private const val TOPIC = """$LETTER+(?:[ _-]+$LETTER+)*"""
    private val pattern = Regex("""^($PREFIX)(?:\(($TOPIC)\))?:\s*(.+)$""")
    private val editablePattern = Regex("""^($PREFIX)(?:\(($TOPIC)\))?:\s*(.*)$""")
    private val draftTopicOpen = Regex("""^($PREFIX)\(([^)]*)$""")
    private val draftTopicClosed = Regex("""^($PREFIX)\(([^)]*)\)\s*(.*)$""")
    private val schemePrefixes = setOf(
        "http", "https", "ftp", "file", "mailto", "tel", "data", "javascript",
    )

    @Volatile
    private var inboxAliases: Set<String> = setOf(INBOX)

    // The inbox alias is always reserved: a real prefix with the same key
    // would collide with the untagged bucket.
    fun configureInbox(aliases: Set<String>) {
        inboxAliases = aliases.mapNotNull(TaskName::prefix).toSet() + INBOX
    }

    fun parse(raw: String): ParsedTitle = parse(raw, allowEmptyBody = false)

    // Draft editors need to recognize a prefix before the user has typed the
    // task body, so "work: " still parses as group "work" with an empty body.
    fun parseEditable(raw: String): ParsedTitle = parse(raw, allowEmptyBody = true)

    // Editors also recognize a topic segment while it is still open. The
    // title body excludes the typed segment so chip actions can replace it.
    fun parseDraft(raw: String): ParsedDraft {
        val editable = parseEditable(raw)
        if (editable.topic != null) return ParsedDraft(editable, editingTopic = true)
        val trimmed = TaskName.trim(raw)
        draftTopicClosed.matchEntire(trimmed)?.let { match ->
            val prefix = draftGroup(match.groupValues[1]) ?: return@let
            val body = TaskName.trimStart(
                TaskName.trimStart(match.groupValues[3]).removePrefix(":"),
            )
            return ParsedDraft(
                ParsedTitle(prefix, TaskName.topic(match.groupValues[2]), body),
                editingTopic = true,
            )
        }
        draftTopicOpen.matchEntire(trimmed)?.let { match ->
            val prefix = draftGroup(match.groupValues[1]) ?: return@let
            val segment = match.groupValues[2]
            val colon = segment.indexOf(':')
            val title = if (colon >= 0) {
                ParsedTitle(
                    prefix,
                    TaskName.topic(segment.substring(0, colon)),
                    TaskName.trimStart(segment.substring(colon + 1)),
                )
            } else {
                ParsedTitle(prefix, TaskName.topic(segment), "")
            }
            return ParsedDraft(title, editingTopic = true)
        }
        return ParsedDraft(editable, editingTopic = false)
    }

    private fun parse(raw: String, allowEmptyBody: Boolean): ParsedTitle {
        val trimmed = TaskName.trim(raw)
        if (isTimeTitle(trimmed)) return ParsedTitle(null, null, trimmed)
        val match = (if (allowEmptyBody) editablePattern else pattern)
            .matchEntire(trimmed)
            ?: return ParsedTitle(null, null, trimmed)
        val prefix = TaskName.group(match.groupValues[1])
            ?: return ParsedTitle(null, null, trimmed)
        val topic = TaskName.topic(match.groupValues[2])
        val body = TaskName.trim(match.groupValues[3])
        if (body.isEmpty() && !allowEmptyBody) return ParsedTitle(null, null, trimmed)
        // Reject URL/path-like shapes that happen to look like tags.
        if (prefix in schemePrefixes || body.startsWith("//") || body.startsWith("\\")) {
            return ParsedTitle(null, null, trimmed)
        }
        if (prefix in inboxAliases) return ParsedTitle(null, null, body)
        return ParsedTitle(prefix = prefix, topic = topic, body = body)
    }

    fun groupKey(parsed: ParsedTitle): String = parsed.prefix ?: INBOX

    // Builds the canonical prefix for an editable title.
    fun formatPrefix(prefix: String?, topic: String?): String? {
        val group = canonicalGroup(prefix) ?: return null
        val cleanTopic = TaskName.topic(topic)
        return if (cleanTopic == null) "$group:" else "$group($cleanTopic):"
    }

    // Builds the canonical title for a parsed body. A blank or reserved group
    // drops the prefix, and a topic without a group is ignored.
    fun format(prefix: String?, topic: String?, body: String): String {
        val text = TaskName.trim(body)
        if (text.isEmpty()) return ""
        val head = formatPrefix(prefix, topic) ?: return text
        return "$head $text"
    }

    // Chip actions in draft editors keep the prefix while the body is still
    // empty, so tapping a topic does not erase the typed group.
    fun formatDraft(prefix: String?, topic: String?, body: String): String {
        val text = TaskName.trim(body)
        val head = formatPrefix(prefix, topic) ?: return text
        return if (text.isEmpty()) "$head " else "$head $text"
    }

    private fun draftGroup(raw: String): String? {
        val prefix = TaskName.group(raw) ?: return null
        if (prefix in schemePrefixes || prefix in inboxAliases) return null
        return prefix
    }

    // Normalization for the documented title grammar; not semantic matching.
    private fun canonicalGroup(prefix: String?): String? {
        val encoded = TaskName.encodeGroup(prefix) ?: return null
        if (encoded.replace('_', ' ') in inboxAliases) return null
        return encoded
    }

    // Two digits, a colon, two digits, then White_Space or the end.
    private fun isTimeTitle(value: String): Boolean {
        var index = 0
        var digits = 0
        while (index < value.length && digits < 2 && value[index] in '0'..'9') {
            index++
            digits++
        }
        if (digits == 0) return false
        if (index >= value.length || value[index] != ':') return false
        index++
        val minuteStart = index
        while (index < value.length && index - minuteStart < 2 && value[index] in '0'..'9') {
            index++
        }
        if (index - minuteStart != 2) return false
        return index == value.length || TaskName.isWhiteSpace(value[index].code)
    }
}
