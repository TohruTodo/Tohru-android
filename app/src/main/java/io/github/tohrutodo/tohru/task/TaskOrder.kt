package io.github.tohrutodo.tohru.task

import org.json.JSONArray
import org.json.JSONObject

// Persisted manual ordering. Lists are ordered node ids:
//   groups   -> prefix keys
//   children -> prefix -> ["k:<taskId>", "t:<topic>", ...]
//   tasks    -> "<prefix>|<topic>" -> ["<taskId>", ...]
// Manual order wins over the automatic activity sort for its level.
data class TaskOrder(
    val groups: List<String> = emptyList(),
    val children: Map<String, List<String>> = emptyMap(),
    val tasks: Map<String, List<String>> = emptyMap(),
) {
    fun forSibling(siblingKey: String): List<String> = when {
        siblingKey == GROUPS -> groups
        siblingKey.startsWith(PREFIX) -> children[siblingKey.removePrefix(PREFIX)].orEmpty()
        siblingKey.startsWith(TOPIC) -> tasks[siblingKey.removePrefix(TOPIC)].orEmpty()
        else -> emptyList()
    }

    fun withSibling(siblingKey: String, value: List<String>): TaskOrder = when {
        siblingKey == GROUPS -> copy(groups = value)
        siblingKey.startsWith(PREFIX) ->
            copy(children = children + (siblingKey.removePrefix(PREFIX) to value))
        siblingKey.startsWith(TOPIC) ->
            copy(tasks = tasks + (siblingKey.removePrefix(TOPIC) to value))
        else -> this
    }

    // Drops entries whose task, prefix, or topic no longer exists. Topic
    // entries are given as "prefix|topic".
    fun prune(
        validTasks: Set<String>,
        validPrefixes: Set<String>,
        validTopics: Set<String>,
    ): TaskOrder = copy(
        groups = groups.filter { it in validPrefixes },
        children = children.mapNotNull { (prefix, ids) ->
            if (prefix !in validPrefixes) return@mapNotNull null
            val kept = ids.filter { node ->
                when {
                    node.startsWith("k:") -> node.removePrefix("k:") in validTasks
                    node.startsWith("t:") -> "$prefix|${node.removePrefix("t:")}" in validTopics
                    else -> false
                }
            }
            if (kept.isEmpty()) null else prefix to kept
        }.toMap(),
        tasks = tasks.mapNotNull { (scope, ids) ->
            val kept = ids.filter { it in validTasks }
            if (kept.isEmpty()) null else scope to kept
        }.toMap(),
    )

    companion object {
        const val GROUPS = "groups"
        const val PREFIX = "p:"
        const val TOPIC = "t:"

        fun groupKey(prefix: String) = "$PREFIX$prefix"
        fun topicKey(prefix: String, topic: String) = "$TOPIC$prefix|$topic"
        fun taskId(id: String) = "k:$id"
        fun topicChild(topic: String) = "t:$topic"
    }
}

// JSON reader and writer for the order file. The document is an object with
// array fields and maps of string arrays; other shapes are ignored.
object OrderFile {
    fun serialize(order: TaskOrder): String = buildString {
        append("{\n")
        append("  \"groups\": ").append(array(order.groups)).append(",\n")
        append("  \"children\": ").append(map(order.children)).append(",\n")
        append("  \"tasks\": ").append(map(order.tasks)).append("\n")
        append("}\n")
    }

    fun parse(text: String): TaskOrder {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return TaskOrder()
        return TaskOrder(
            groups = stringList(root.optJSONArray("groups")),
            children = arrayMap(root.optJSONObject("children")),
            tasks = arrayMap(root.optJSONObject("tasks")),
        )
    }

    private fun stringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                (array.opt(index) as? String)?.let(::add)
            }
        }
    }

    private fun arrayMap(root: JSONObject?): Map<String, List<String>> {
        if (root == null) return emptyMap()
        val result = linkedMapOf<String, List<String>>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            result[key] = stringList(root.optJSONArray(key))
        }
        return result
    }

    private fun array(values: List<String>): String =
        values.joinToString(prefix = "[", postfix = "]") { JsonText.quote(it) }

    private fun map(values: Map<String, List<String>>): String =
        values.entries.joinToString(prefix = "{", postfix = "}") { (key, value) ->
            JsonText.quote(key) + ": " + array(value)
        }
}
