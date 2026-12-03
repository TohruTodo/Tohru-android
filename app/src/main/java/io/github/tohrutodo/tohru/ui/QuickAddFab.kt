package io.github.tohrutodo.tohru.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.tohrutodo.tohru.R
import kotlinx.coroutines.withTimeoutOrNull

// The add-task FAB also carries Sync, Undo and Redo. A tap adds a task; a long
// press opens the actions above the FAB, and dragging up selects one.
@Composable
fun QuickAddFab(
    canUndo: Boolean,
    canRedo: Boolean,
    onAdd: () -> Unit,
    onNewDetail: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    gitBusy: Boolean,
    onSync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    var highlighted by rememberSaveable { mutableStateOf<FabActionGesture.Action?>(null) }
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val syncThreshold = with(density) { 64.dp.toPx() }
    val undoThreshold = with(density) { 124.dp.toPx() }
    val redoThreshold = with(density) { 184.dp.toPx() }
    val detailThreshold = with(density) { 64.dp.toPx() }
    val syncLabel = stringResource(R.string.ui_sync_git)
    val undoLabel = stringResource(R.string.app_undo)
    val redoLabel = stringResource(R.string.app_redo)
    val addLabel = stringResource(R.string.ui_add)
    val detailLabel = stringResource(R.string.ui_new_task_detail)
    val rotation by animateFloatAsState(
        targetValue = if (open) 45f else 0f,
        animationSpec = tween(Motion.FAST),
        label = "add-fab-rotation",
    )

    fun run(action: FabActionGesture.Action) {
        when (action) {
            FabActionGesture.Action.SYNC -> onSync()
            FabActionGesture.Action.UNDO -> onUndo()
            FabActionGesture.Action.REDO -> onRedo()
            FabActionGesture.Action.DETAIL -> onNewDetail()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (open) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            waitForUpOrCancellation()
                            open = false
                            highlighted = null
                        }
                    },
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AnimatedVisibility(
                visible = open,
                enter = fadeIn(tween(Motion.FAST)) + expandVertically(tween(Motion.FAST)),
                exit = fadeOut(tween(Motion.FAST)) + shrinkVertically(tween(Motion.FAST)),
            ) {
                FabAction(
                    label = redoLabel,
                    icon = R.drawable.ic_redo,
                    enabled = canRedo,
                    highlighted = highlighted == FabActionGesture.Action.REDO,
                    onClick = {
                        run(FabActionGesture.Action.REDO)
                        open = false
                        highlighted = null
                    },
                )
            }
            AnimatedVisibility(
                visible = open,
                enter = fadeIn(tween(Motion.FAST)) + expandVertically(tween(Motion.FAST)),
                exit = fadeOut(tween(Motion.FAST)) + shrinkVertically(tween(Motion.FAST)),
            ) {
                FabAction(
                    label = undoLabel,
                    icon = R.drawable.ic_undo,
                    enabled = canUndo,
                    highlighted = highlighted == FabActionGesture.Action.UNDO,
                    onClick = {
                        run(FabActionGesture.Action.UNDO)
                        open = false
                        highlighted = null
                    },
                )
            }
            AnimatedVisibility(
                visible = open,
                enter = fadeIn(tween(Motion.FAST)) + expandVertically(tween(Motion.FAST)),
                exit = fadeOut(tween(Motion.FAST)) + shrinkVertically(tween(Motion.FAST)),
            ) {
                FabAction(
                    label = syncLabel,
                    icon = R.drawable.ic_sync,
                    enabled = !gitBusy,
                    highlighted = highlighted == FabActionGesture.Action.SYNC,
                    onClick = {
                        run(FabActionGesture.Action.SYNC)
                        open = false
                        highlighted = null
                    },
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimatedVisibility(
                    visible = open,
                    enter = fadeIn(tween(Motion.FAST)) +
                        expandHorizontally(tween(Motion.FAST)),
                    exit = fadeOut(tween(Motion.FAST)) +
                        shrinkHorizontally(tween(Motion.FAST)),
                ) {
                    FabIconAction(
                        icon = R.drawable.ic_edit,
                        description = detailLabel,
                        highlighted = highlighted == FabActionGesture.Action.DETAIL,
                        onClick = {
                            run(FabActionGesture.Action.DETAIL)
                            open = false
                            highlighted = null
                        },
                    )
                }
                Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(6.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .indication(interactionSource, LocalIndication.current)
                    .pointerInput(canUndo, canRedo, gitBusy) {
                        val centerY = size.height / 2f
                        val centerX = size.width / 2f
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val press = PressInteraction.Press(down.position)
                            interactionSource.tryEmit(press)
                            var released = false
                            if (open) {
                                waitForUpOrCancellation()
                                interactionSource.tryEmit(PressInteraction.Release(press))
                                released = true
                                open = false
                                highlighted = null
                                return@awaitEachGesture
                            }
                            val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                waitForUpOrCancellation()
                            }
                            if (up != null) {
                                interactionSource.tryEmit(PressInteraction.Release(press))
                                released = true
                                onAdd()
                                return@awaitEachGesture
                            }
                            open = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            var current: FabActionGesture.Action? = null
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null) {
                                    interactionSource.tryEmit(PressInteraction.Cancel(press))
                                    released = true
                                    break
                                }
                                if (!change.pressed) {
                                    interactionSource.tryEmit(PressInteraction.Release(press))
                                    released = true
                                    if (current != null) run(current)
                                    break
                                }
                                val travelY = centerY - change.position.y
                                val travelX = centerX - change.position.x
                                val next = if (travelX >= detailThreshold) {
                                    FabActionGesture.Action.DETAIL
                                } else {
                                    FabActionGesture.action(
                                        travel = travelY,
                                        syncThreshold = syncThreshold,
                                        undoThreshold = undoThreshold,
                                        redoThreshold = redoThreshold,
                                        canSync = !gitBusy,
                                        canUndo = canUndo,
                                        canRedo = canRedo,
                                    )
                                }
                                if (next != current) {
                                    current = next
                                    highlighted = next
                                    if (next != null) {
                                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                    }
                                }
                                change.consume()
                            }
                            if (!released) {
                                interactionSource.tryEmit(PressInteraction.Cancel(press))
                            }
                            highlighted = null
                            if (current != null) open = false
                        }
                    }
                    .semantics {
                        role = Role.Button
                        contentDescription = addLabel
                        onClick(label = addLabel) {
                            if (open) open = false else onAdd()
                            true
                        }
                        customActions = listOf(
                            CustomAccessibilityAction(undoLabel) {
                                if (canUndo) {
                                    onUndo()
                                    true
                                } else {
                                    false
                                }
                            },
                            CustomAccessibilityAction(redoLabel) {
                                if (canRedo) {
                                    onRedo()
                                    true
                                } else {
                                    false
                                }
                            },
                            CustomAccessibilityAction(detailLabel) {
                                onNewDetail()
                                true
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.graphicsLayer { rotationZ = rotation },
                )
            }
            }
        }
    }
}

@Composable
private fun FabIconAction(
    icon: Int,
    description: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val container = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val content = if (highlighted) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = CircleShape,
        color = container,
        contentColor = content,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = description,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun FabAction(
    label: String,
    icon: Int,
    enabled: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    val container = when {
        highlighted -> MaterialTheme.colorScheme.primary
        enabled -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = when {
        highlighted -> MaterialTheme.colorScheme.onPrimary
        enabled -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = 120.dp)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (!enabled) disabled() },
        shape = shape,
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
