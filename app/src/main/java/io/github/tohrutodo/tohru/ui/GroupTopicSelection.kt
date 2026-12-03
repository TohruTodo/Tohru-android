package io.github.tohrutodo.tohru.ui

import io.github.tohrutodo.tohru.task.ParsedDraft

// Result of a group or topic chip action in the quick editor.
data class GroupTopicSelection(
    val group: String?,
    val topic: String?,
    val expandedGroup: String?,
)

object GroupTopicSelectionLogic {
    fun tapGroup(group: String?, topic: String?, target: String): GroupTopicSelection =
        if (group == target) {
            GroupTopicSelection(group = null, topic = null, expandedGroup = null)
        } else {
            GroupTopicSelection(group = target, topic = null, expandedGroup = null)
        }

    fun tapTopic(
        group: String?,
        topic: String?,
        expandedGroup: String?,
        target: String,
    ): GroupTopicSelection {
        val scope = expandedGroup ?: group
            ?: return GroupTopicSelection(group, topic, expandedGroup)
        val selected = group == scope && topic == target
        return if (selected) {
            GroupTopicSelection(scope, topic = null, expandedGroup = null)
        } else {
            GroupTopicSelection(scope, topic = target, expandedGroup = expandedGroup)
        }
    }

    // Long-press toggles the topic row without touching the current
    // selection; the row shows the topics of the pressed group.
    fun toggleExpandedGroup(
        current: String?,
        target: String,
        topics: List<String>,
    ): String? = when {
        topics.isEmpty() -> null
        current == target -> null
        else -> target
    }

    // The topic row follows the title draft. A typed topic segment opens its
    // group; changing scope without one hides the row; other edits keep the
    // row as the user left it.
    fun nextExpandedGroup(
        previous: ParsedDraft,
        next: ParsedDraft,
        current: String?,
    ): String? {
        next.title.prefix?.takeIf { next.editingTopic }?.let { return it }
        val scopeChanged = previous.title.prefix != next.title.prefix ||
            previous.title.topic != next.title.topic
        return if (scopeChanged) null else current
    }
}
