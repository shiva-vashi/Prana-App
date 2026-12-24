package com.shivavashi.prana.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertTrue

class ColorTest {

    @Test
    fun `text is easy to read on every background in both themes`() = inBothThemes { theme, colors ->
        val texts = mapOf(
            "main colour" to colors.primary,
            "text" to colors.onSurface,
            "quiet text" to colors.onSurfaceVariant,
            "error" to colors.error,
            "reached goal" to colors.tertiary,
        )
        val backgrounds = mapOf(
            "page" to colors.background,
            "card" to colors.surfaceContainerHighest,
            "dialog" to colors.surfaceContainerHigh,
            "menu" to colors.surfaceContainer,
        )
        texts.forEach { (text, color) ->
            backgrounds.forEach { (name, behind) -> assertReadable("$text on a $theme $name", color, behind) }
        }
    }

    @Test
    fun `text on buttons is easy to read in both themes`() = inBothThemes { theme, colors ->
        assertReadable("a $theme main button", colors.onPrimary, colors.primary)
        listOf(colors.background, colors.surfaceContainerHighest).forEach {
            assertReadable("a $theme soft button", colors.primary, colors.surfaceVariant.compositeOver(it))
        }
        assertReadable("the $theme delete behind a row", colors.onErrorContainer, colors.errorContainer)
        assertReadable("the chosen part of a $theme bar", colors.onSurface, colors.surfaceBright)
    }

    private fun inBothThemes(check: (String, ColorScheme) -> Unit) {
        check("light", LightColors)
        check("dark", DarkColors)
    }

    private fun assertReadable(what: String, text: Color, behind: Color) {
        val (darker, lighter) = listOf(text.luminance(), behind.luminance()).sorted()
        val contrast = (lighter + 0.05f) / (darker + 0.05f)
        assertTrue(contrast >= MIN_CONTRAST, "$what has a contrast of $contrast")
    }

    private companion object {
        /** WCAG AA for normal text. */
        const val MIN_CONTRAST = 4.5f
    }
}
