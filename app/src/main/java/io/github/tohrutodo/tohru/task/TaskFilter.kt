package io.github.tohrutodo.tohru.task

// Selected group and topic scopes for the board filter. A selected group
// raises every task in it; selecting topics narrows that group to the chosen
// topics. Groups are independent, so one group can show all tasks while
// another shows only one topic.
data class TaskFilter(
    val groups: Set<String> = emptySet(),
    val topics: Map<String, Set<String>> = emptyMap(),
) {
    val isEmpty: Boolean get() = groups.isEmpty() && topics.values.all { it.isEmpty() }

    fun matches(task: Task): Boolean {
        if (isEmpty) return true
        val group = task.parsed.prefix ?: return false
        val selectedTopics = topics[group]
        if (!selectedTopics.isNullOrEmpty()) {
            return task.parsed.topic in selectedTopics
        }
        return group in groups
    }

    fun toggleGroup(group: String): TaskFilter =
        if (group in groups) {
            copy(groups = groups - group, topics = topics - group)
        } else {
            copy(groups = groups + group)
        }

    fun toggleTopic(group: String, topic: String): TaskFilter {
        val current = topics[group].orEmpty()
        val next = if (topic in current) current - topic else current + topic
        val nextTopics = if (next.isEmpty()) topics - group else topics + (group to next)
        return copy(groups = groups + group, topics = nextTopics)
    }

    // Drops groups and topics that no longer exist. A group that still has a
    // selected topic stays selected even if its group chip was not stored.
    fun prune(
        validGroups: Set<String>,
        topicsByGroup: Map<String, List<String>>,
    ): TaskFilter {
        val keptTopics = topics.mapNotNull { (group, selected) ->
            if (group !in validGroups) return@mapNotNull null
            val valid = topicsByGroup[group].orEmpty().toSet()
            val kept = selected.filterTo(mutableSetOf()) { it in valid }
            if (kept.isEmpty()) null else group to kept
        }.toMap()
        return TaskFilter(
            groups = groups.filterTo(mutableSetOf()) { it in validGroups } + keptTopics.keys,
            topics = keptTopics,
        )
    }

    // Saveable form: group and topic between a NUL byte, which the name rules
    // never produce. Sorted so equal filters persist identically.
    fun encodeTopics(): List<String> = topics.toSortedMap().flatMap { (group, selected) ->
        selected.sorted().map { topic -> "$group$TOPIC_SEPARATOR$topic" }
    }

    companion object {
        private const val TOPIC_SEPARATOR = '\u0000'

        fun decodeTopics(entries: List<String>): Map<String, Set<String>> {
            val pairs = entries.mapNotNull { entry ->
                val separator = entry.indexOf(TOPIC_SEPARATOR)
                if (separator <= 0 || separator == entry.lastIndex) return@mapNotNull null
                entry.substring(0, separator) to entry.substring(separator + 1)
            }
            return pairs.groupBy({ it.first }, { it.second })
                .mapValues { it.value.toSet() }
        }
    }
}
