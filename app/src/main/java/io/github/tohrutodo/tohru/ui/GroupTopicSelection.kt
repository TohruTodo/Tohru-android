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

    // Long-press toggles the topic row for the pressed group. It never changes
    // the current selection; the row shows the topics of that group.
    fun longPressGroup(
        group: String?,
        topic: String?,
        expandedGroup: String?,
        target: String,
        topics: List<String>,
    ): GroupTopicSelection = GroupTopicSelection(
        group = group,
        topic = topic,
        expandedGroup = when {
            topics.isEmpty() -> null
            expandedGroup == target -> null
            else -> target
        },
    )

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
