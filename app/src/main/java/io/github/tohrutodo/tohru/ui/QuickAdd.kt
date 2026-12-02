package io.github.tohrutodo.tohru.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import io.github.tohrutodo.tohru.task.TaskParser

// Creating a task: title and description are visible from the start, and
// Enter saves.
@Composable
fun QuickAddSheet(
    prefixes: List<String>,
    topicsByGroup: Map<String, List<String>>,
    onDismiss: () -> Unit,
    onSave: (title: String, body: String) -> Unit,
) {
    var title by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    var body by rememberSaveable { mutableStateOf("") }
    var selectedGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTopic by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var consumed by remember { mutableStateOf(false) }
    val titleFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = LocalHapticFeedback.current

    fun applySelection(selection: GroupTopicSelection) {
        val body = TaskParser.parseDraft(title.text).title.body
        val next = TaskParser.formatDraft(selection.group, selection.topic, body)
        if (next != title.text) {
            title = TextFieldValue(next, TextRange(next.length))
        }
        selectedGroup = selection.group
        selectedTopic = selection.topic
        expandedGroup = selection.expandedGroup
    }

    fun selectGroup(group: String) {
        applySelection(GroupTopicSelectionLogic.tapGroup(selectedGroup, selectedTopic, group))
    }

    fun expandGroup(group: String) {
        val topics = topicsByGroup[group].orEmpty()
        applySelection(
            GroupTopicSelectionLogic.longPressGroup(
                selectedGroup,
                selectedTopic,
                expandedGroup,
                group,
                topics,
            ),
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

    fun commit() {
        if (consumed) return
        consumed = true
        val parsed = TaskParser.parseDraft(title.text).title
        val composed = if (selectedGroup != null || selectedTopic != null) {
            TaskParser.format(selectedGroup, selectedTopic, parsed.body)
        } else {
            title.text.trim()
        }
        if (composed.isNotBlank()) onSave(composed, body)
        onDismiss()
    }

    LaunchedEffect(Unit) {
        androidx.compose.runtime.withFrameNanos { }
        titleFocus.requestFocus()
        keyboard?.show()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { commit() }

    InstantSheet(onDismissRequest = { commit() }) {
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
                    val previous = TaskParser.parseDraft(title.text)
                    val draft = TaskParser.parseDraft(next.text)
                    expandedGroup = GroupTopicSelectionLogic.nextExpandedGroup(
                        previous = previous,
                        next = draft,
                        current = expandedGroup,
                    )
                    selectedGroup = draft.title.prefix
                    selectedTopic = draft.title.topic
                    title = next
                },
                label = { Text(stringResource(R.string.ui_quick_add_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { closeTopicsOnFocus(it.isFocused) }
                    .focusRequester(titleFocus),
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text(stringResource(R.string.ui_description_markdown)) },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { closeTopicsOnFocus(it.isFocused) },
            )
        }
    }
}
