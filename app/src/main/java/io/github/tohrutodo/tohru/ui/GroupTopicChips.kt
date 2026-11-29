package io.github.tohrutodo.tohru.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
        if (selectedGroup != null && selectedGroup !in prefixes) prefixes + selectedGroup else prefixes
    }
    val topics = expandedGroup?.let { topicsByGroup[it] }.orEmpty()
    val topicChips = remember(topics, selectedTopic, expandedGroup, selectedGroup) {
        if (expandedGroup == selectedGroup && selectedTopic != null && selectedTopic !in topics) {
            topics + selectedTopic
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
                    val selected = expandedGroup == selectedGroup && selectedTopic == topic
                    ClickableChip(
                        label = topic,
                        selected = selected,
                        container = if (selected) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (selected) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        onClick = { onTopicClick(topic) },
                    )
                }
            }
        }
        if (groups.isNotEmpty()) {
            ChipRow {
                items(groups, key = { "group:$it" }) { group ->
                    val selected = selectedGroup == group
                    ClickableChip(
                        label = group,
                        selected = selected,
                        container = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (selected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        onClick = { onGroupClick(group) },
                        onLongClick = { onGroupLongClick(group) },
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

@Composable
private fun ClickableChip(
    label: String,
    selected: Boolean,
    container: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
) {
    val shape = MaterialTheme.shapes.small
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = onLongClickLabel,
                role = Role.Button,
            )
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        LabelChip(label = label, container = container, contentColor = contentColor)
    }
}
