package io.github.tohrutodo.tohru

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.tohrutodo.tohru.ui.taskChipColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskChipColorsTest {
    private data class Palette(
        val name: String,
        val scheme: ColorScheme,
    )

    private val palettes = listOf(
        Palette(
            "fallback light",
            lightColorScheme(
                secondary = Color(0xFF2C6B57),
                onSecondary = Color.White,
                tertiary = Color(0xFFB03A2E),
                onTertiary = Color.White,
            ),
        ),
        Palette(
            "fallback dark",
            darkColorScheme(
                secondary = Color(0xFF6FC9AC),
                onSecondary = Color(0xFF10261F),
                tertiary = Color(0xFFF49C8F),
                onTertiary = Color(0xFF3A1310),
            ),
        ),
        Palette(
            "dynamic light",
            lightColorScheme(
                secondary = Color(0xFF625B71),
                onSecondary = Color.White,
                tertiary = Color(0xFF7D5260),
                onTertiary = Color.White,
            ),
        ),
        Palette(
            "dynamic dark",
            darkColorScheme(
                secondary = Color(0xFFCCC2DC),
                onSecondary = Color(0xFF332D41),
                tertiary = Color(0xFFEFB8C8),
                onTertiary = Color(0xFF492532),
            ),
        ),
        Palette(
            "oled black",
            darkColorScheme(
                secondary = Color(0xFF6FC9AC),
                onSecondary = Color(0xFF10261F),
                tertiary = Color(0xFFF49C8F),
                onTertiary = Color(0xFF3A1310),
            ),
        ),
    )

    private fun contrast(first: Color, second: Color): Float {
        val lighter = maxOf(first.luminance(), second.luminance())
        val darker = minOf(first.luminance(), second.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test fun chipsFollowTheTreeHeaderRoles() {
        palettes.forEach { palette ->
            val colors = taskChipColors(palette.scheme)
            assertEquals(palette.name, palette.scheme.tertiary, colors.groupContainer)
            assertEquals(palette.name, palette.scheme.onTertiary, colors.groupContent)
            assertEquals(palette.name, palette.scheme.secondary, colors.topicContainer)
            assertEquals(palette.name, palette.scheme.onSecondary, colors.topicContent)
        }
    }

    @Test fun groupAndTopicContainersDiffer() {
        palettes.forEach { palette ->
            val colors = taskChipColors(palette.scheme)
            assertNotEquals(palette.name, colors.groupContainer, colors.topicContainer)
        }
    }

    @Test fun textStaysReadableOnBothLevels() {
        palettes.forEach { palette ->
            val colors = taskChipColors(palette.scheme)
            assertTrue(
                "group on ${palette.name}",
                contrast(colors.groupContent, colors.groupContainer) >= 4.5f,
            )
            assertTrue(
                "topic on ${palette.name}",
                contrast(colors.topicContent, colors.topicContainer) >= 4.5f,
            )
        }
    }
}
