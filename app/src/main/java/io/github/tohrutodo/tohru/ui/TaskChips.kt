package io.github.tohrutodo.tohru.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

// Group and topic reuse the same roles as the task tree headers: group is
// tertiary and topic is secondary. Accent fills keep them distinct from the
// container tints used by filter, document, and badge chips, and each level
// uses its own paired content color.
internal data class TaskChipColors(
    val groupContainer: Color,
    val groupContent: Color,
    val topicContainer: Color,
    val topicContent: Color,
)

internal fun taskChipColors(scheme: ColorScheme): TaskChipColors = TaskChipColors(
    groupContainer = scheme.tertiary,
    groupContent = scheme.onTertiary,
    topicContainer = scheme.secondary,
    topicContent = scheme.onSecondary,
)

@Composable
internal fun rememberTaskChipColors(): TaskChipColors {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) { taskChipColors(scheme) }
}

internal enum class TaskScopeLevel { Group, Topic }

@Composable
internal fun TaskScopeChips(
    group: String?,
    topic: String?,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        group?.let { TaskScopeChip(label = it, level = TaskScopeLevel.Group) }
        topic?.let { TaskScopeChip(label = it, level = TaskScopeLevel.Topic) }
    }
}

// Unselected picker chips stay neutral; the level fill only marks selection,
// so the group and topic rows keep the same hierarchy as the badges.
@Composable
internal fun TaskScopeChip(
    label: String,
    level: TaskScopeLevel,
    modifier: Modifier = Modifier,
    selected: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
) {
    val colors = rememberTaskChipColors()
    val container: Color
    val content: Color
    if (!selected) {
        container = MaterialTheme.colorScheme.surfaceContainerHigh
        content = MaterialTheme.colorScheme.onSurfaceVariant
    } else if (level == TaskScopeLevel.Group) {
        container = colors.groupContainer
        content = colors.groupContent
    } else {
        container = colors.topicContainer
        content = colors.topicContent
    }
    if (onClick == null) {
        LabelChip(label = label, container = container, contentColor = content, modifier = modifier)
        return
    }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = onLongClickLabel,
                role = Role.Button,
            )
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        LabelChip(label = label, container = container, contentColor = content)
    }
}
