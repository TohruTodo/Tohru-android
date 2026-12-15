package io.github.tohrutodo.tohru.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Material width classes: medium and wider windows switch to the rail and to
// multi-column boards. Short windows are landscape phones, where vertical
// room is scarcer than width.
internal val WideWidthThreshold = 600.dp
internal val ShortHeightThreshold = 480.dp

// Comfortable line length for text-heavy screens and sheets.
internal val ContentMaxWidth = 640.dp

internal data class WindowLayout(val width: Dp, val height: Dp) {
    val wide: Boolean = width >= WideWidthThreshold
    val short: Boolean = height < ShortHeightThreshold
}

@Composable
internal fun rememberWindowLayout(): WindowLayout {
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    return remember(windowInfo.containerSize, density) {
        with(density) {
            WindowLayout(
                width = windowInfo.containerSize.width.toDp(),
                height = windowInfo.containerSize.height.toDp(),
            )
        }
    }
}
