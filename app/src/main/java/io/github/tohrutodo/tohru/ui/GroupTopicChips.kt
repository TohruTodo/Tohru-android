package io.github.tohrutodo.tohru.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.tohrutodo.tohru.R

@Composable
fun GroupTopicChips(
    prefixes: List<String>,
    topicsByGroup: Map<String, List<String>>,
    selectedGroup: String?,
    selectedTopic: String?,
    expandedGroup: String?,
    onGroupClick: (String) -> Unit,
    onGroupLongClick: (String) -> Unit,
    onTopicClick: (String) -> Unit,
) {
    val groups = remember(prefixes, selectedGroup) {
        if (selectedGroup != null && selectedGroup !in prefixes) {
            listOf(selectedGroup) + prefixes
        } else {
            prefixes
        }
    }
    var displayedGroup by remember { mutableStateOf(expandedGroup) }
    LaunchedEffect(expandedGroup) {
        if (expandedGroup != null) displayedGroup = expandedGroup
    }
    val topicGroup = expandedGroup ?: displayedGroup
    val topics = topicGroup?.let { topicsByGroup[it] }.orEmpty()
    val topicChips = remember(topics, selectedTopic, expandedGroup, selectedGroup) {
        if (expandedGroup == selectedGroup && selectedTopic != null && selectedTopic !in topics) {
            listOf(selectedTopic) + topics
        } else {
            topics
        }
    }
    val chooseTopic = stringResource(R.string.ui_choose_topic)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AnimatedVisibility(
            visible = expandedGroup != null && topicChips.isNotEmpty(),
            enter = fadeIn(tween(Motion.FAST)) + expandVertically(tween(Motion.FAST)),
            exit = fadeOut(tween(Motion.FAST)) + shrinkVertically(tween(Motion.FAST)),
        ) {
            ChipRow {
                items(topicChips, key = { "topic:$it" }) { topic ->
                    TaskScopeChip(
                        label = topic,
                        level = TaskScopeLevel.Topic,
                        selected = expandedGroup == selectedGroup && selectedTopic == topic,
                        onClick = { onTopicClick(topic) },
                    )
                }
            }
        }
        if (groups.isNotEmpty()) {
            ChipRow {
                items(groups, key = { "group:$it" }) { group ->
                    TaskScopeChip(
                        label = group,
                        level = TaskScopeLevel.Group,
                        selected = selectedGroup == group,
                        onClick = { onGroupClick(group) },
                        onLongClick = { onGroupLongClick(group) },
                        onLongClickLabel = chooseTopic,
                    )
                }
            }
        }
    }
}

// Filter variant of the same chip system. Groups stay multi-select, and a
// long-press opens one group's topics; topics narrow only their own group.
@Composable
fun GroupTopicFilterChips(
    prefixes: List<String>,
    topicsByGroup: Map<String, List<String>>,
    selectedGroups: Set<String>,
    selectedTopics: Map<String, Set<String>>,
    expandedGroup: String?,
    onGroupClick: (String) -> Unit,
    onGroupLongClick: (String) -> Unit,
    onTopicClick: (String) -> Unit,
) {
    var displayedGroup by remember { mutableStateOf(expandedGroup) }
    LaunchedEffect(expandedGroup) {
        if (expandedGroup != null) displayedGroup = expandedGroup
    }
    val topicGroup = expandedGroup ?: displayedGroup
    val topics = topicGroup?.let { topicsByGroup[it] }.orEmpty()
    val selectedTopicChips = topicGroup?.let { selectedTopics[it] }.orEmpty()
    val chooseTopic = stringResource(R.string.ui_choose_topic)
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AnimatedVisibility(
            visible = expandedGroup != null && topics.isNotEmpty(),
            enter = fadeIn(tween(Motion.FAST)) + expandVertically(tween(Motion.FAST)),
            exit = fadeOut(tween(Motion.FAST)) + shrinkVertically(tween(Motion.FAST)),
        ) {
            ChipRow {
                items(topics, key = { "filter-topic:$it" }) { topic ->
                    TaskScopeChip(
                        label = topic,
                        level = TaskScopeLevel.Topic,
                        selected = topic in selectedTopicChips,
                        onClick = { onTopicClick(topic) },
                    )
                }
            }
        }
        if (prefixes.isNotEmpty()) {
            ChipRow {
                items(prefixes, key = { "filter-group:$it" }) { group ->
                    TaskScopeChip(
                        label = group,
                        level = TaskScopeLevel.Group,
                        selected = group in selectedGroups,
                        onClick = { onGroupClick(group) },
                        onLongClick = {
                            if (topicsByGroup[group].orEmpty().isNotEmpty()) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onGroupLongClick(group)
                        },
                        onLongClickLabel = chooseTopic,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChipRow(content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}
