package io.github.tohrutodo.tohru.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.tohrutodo.tohru.R
import io.github.tohrutodo.tohru.task.Task
import io.github.tohrutodo.tohru.task.TaskEditor
import io.github.tohrutodo.tohru.task.TaskParser

@Composable
fun TaskEditSheet(
    task: Task,
    prefixes: List<String>,
    topicsByGroup: Map<String, List<String>>,
    onSave: (Task) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by rememberSaveable(task.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(task.title, TextRange(task.title.length)))
    }
    var body by rememberSaveable(task.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(task.body, TextRange(task.body.length)))
    }
    val titleHistory = remember(task.id) { ValueHistory<TextFieldValue>() }
    val bodyHistory = remember(task.id) { ValueHistory<TextFieldValue>() }
    val titleFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = LocalHapticFeedback.current
    val draft = remember(title.text) { TaskParser.parseDraft(title.text) }
    val parsed = draft.title
    var selectedGroup by rememberSaveable(task.id) { mutableStateOf(task.parsed.prefix) }
    var selectedTopic by rememberSaveable(task.id) { mutableStateOf(task.parsed.topic) }
    var expandedGroup by rememberSaveable(task.id) {
        mutableStateOf(task.parsed.prefix.takeIf { task.parsed.topic != null })
    }

    LaunchedEffect(parsed.prefix, parsed.topic) {
        selectedGroup = parsed.prefix
        selectedTopic = parsed.topic
    }

    fun applyTitle(group: String?, topic: String?) {
        if (title.text.isBlank()) return
        val next = TaskParser.formatDraft(group, topic, draft.title.body)
        if (next == title.text) return
        titleHistory.record(title)
        title = TextFieldValue(next, TextRange(next.length))
    }

    fun applySelection(selection: GroupTopicSelection, haptic: Boolean = false) {
        applyTitle(selection.group, selection.topic)
        selectedGroup = selection.group
        selectedTopic = selection.topic
        expandedGroup = selection.expandedGroup
        if (haptic) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun selectGroup(group: String) {
        applySelection(GroupTopicSelectionLogic.tapGroup(selectedGroup, selectedTopic, group))
    }

    fun expandGroup(group: String) {
        val topics = topicsByGroup[group].orEmpty()
        expandedGroup = GroupTopicSelectionLogic.toggleExpandedGroup(
            current = expandedGroup,
            target = group,
            topics = topics,
        )
        if (topics.isNotEmpty()) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    fun selectTopic(topic: String) {
        applySelection(
            GroupTopicSelectionLogic.tapTopic(selectedGroup, selectedTopic, expandedGroup, topic),
        )
    }

    fun closeTopicsOnFocus(focused: Boolean) {
        if (!focused) return
        if (selectedTopic == null || expandedGroup != selectedGroup) expandedGroup = null
    }

    fun flush() {
        if (TaskEditor.needsSave(task, title.text, body.text)) {
            onSave(TaskEditor.draft(task, title.text, body.text))
        }
    }
    val latestFlush by rememberUpdatedState(::flush)

    LaunchedEffect(Unit) {
        androidx.compose.runtime.withFrameNanos { }
        title = title.copy(selection = TextRange(title.text.length))
        titleFocus.requestFocus()
        keyboard?.show()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { latestFlush() }

    InstantSheet(onDismissRequest = {
        flush()
        onDismiss()
    }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GroupTopicChips(
                prefixes = prefixes,
                topicsByGroup = topicsByGroup,
                selectedGroup = selectedGroup,
                selectedTopic = selectedTopic,
                expandedGroup = expandedGroup,
                onGroupClick = ::selectGroup,
                onGroupLongClick = ::expandGroup,
                onTopicClick = ::selectTopic,
            )
            OutlinedTextField(
                value = title,
                onValueChange = { next ->
                    if (next.text != title.text) titleHistory.record(title)
                    val previous = TaskParser.parseDraft(title.text)
                    val nextDraft = TaskParser.parseDraft(next.text)
                    expandedGroup = GroupTopicSelectionLogic.nextExpandedGroup(
                        previous = previous,
                        next = nextDraft,
                        current = expandedGroup,
                    )
                    title = next
                },
                label = { Text(stringResource(R.string.ui_title_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    flush()
                    onDismiss()
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .historyKeys(
                        onUndo = { titleHistory.undo(title)?.let { title = it } },
                        onRedo = { titleHistory.redo(title)?.let { title = it } },
                    )
                    .onFocusChanged { closeTopicsOnFocus(it.isFocused) }
                    .focusRequester(titleFocus),
            )
            OutlinedTextField(
                value = body,
                onValueChange = { next ->
                    if (next.text != body.text) bodyHistory.record(body)
                    body = next
                },
                label = { Text(stringResource(R.string.ui_description_markdown)) },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .historyKeys(
                        onUndo = { bodyHistory.undo(body)?.let { body = it } },
                        onRedo = { bodyHistory.redo(body)?.let { body = it } },
                    )
                    .onFocusChanged { closeTopicsOnFocus(it.isFocused) },
            )
        }
    }
}
