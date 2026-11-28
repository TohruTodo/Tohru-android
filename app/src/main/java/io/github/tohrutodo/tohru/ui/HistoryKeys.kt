package io.github.tohrutodo.tohru.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

// Ctrl+Z / Ctrl+Shift+Z / Ctrl+Y for fields that keep their own text history.
internal fun Modifier.historyKeys(onUndo: () -> Unit, onRedo: () -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed) {
            return@onPreviewKeyEvent false
        }
        when (event.key) {
            Key.Z -> {
                if (event.isShiftPressed) onRedo() else onUndo()
                true
            }
            Key.Y -> {
                onRedo()
                true
            }
            else -> false
        }
    }
