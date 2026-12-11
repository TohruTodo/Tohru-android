package io.github.tohrutodo.tohru.task

import org.json.JSONObject

// Repository-wide settings stored beside the task files. The repository copy
// is authoritative; app preferences are only a legacy fallback.
data class TaskConfig(
    val inboxPrefixes: Set<String> = setOf(TaskParser.INBOX),
    val notePrefixes: Set<String> = setOf(TaskSettings.DEFAULT_NOTE),
)

object TaskConfigFile {
    const val NAME = "_config.json"
    const val VERSION = 1

    fun parse(text: String): TaskConfig {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return TaskConfig()
        val version = root.opt("version") as? Number
        if (version?.toInt() != VERSION || version.toDouble() != VERSION.toDouble()) {
            return TaskConfig()
        }
        val inbox = root.optJSONArray("inboxPrefixes")
            ?.let(::strings)
            ?: listOf(TaskParser.INBOX)
        val note = root.optJSONArray("notePrefixes")
            ?.let(::strings)
            ?: listOf(TaskSettings.DEFAULT_NOTE)
        return TaskConfig(
            inboxPrefixes = normalized(inbox, forceInbox = true),
            notePrefixes = normalized(note, forceInbox = false),
        )
    }

    fun serialize(config: TaskConfig): String = buildString {
        append("{\n  \"version\": ").append(VERSION).append(",\n")
        append("  \"inboxPrefixes\": ")
        append(array(config.inboxPrefixes))
        append(",\n  \"notePrefixes\": ")
        append(array(config.notePrefixes))
        append("\n}\n")
    }

    fun normalized(values: Collection<String>, forceInbox: Boolean): Set<String> {
        val result = values.mapNotNull(TaskName::prefix).toMutableSet()
        if (forceInbox) result += TaskParser.INBOX
        return result
    }

    private fun strings(array: org.json.JSONArray): List<String> = buildList {
        for (index in 0 until array.length()) {
            (array.opt(index) as? String)?.let(::add)
        }
    }

    private fun array(values: Collection<String>): String =
        values.sortedWith(TaskName::compareCodePoints)
            .joinToString(prefix = "[", postfix = "]", separator = ", ") { JsonText.quote(it) }
}
