package com.ansk98.bottled.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BottledColorSchemeTest {
    @Test
    fun surfaceTintMatchesPrimary() {
        assertEquals(BottledColorScheme.primary, BottledColorScheme.surfaceTint)
    }

    @Test
    fun mainTextAndControlColorsHaveReadableContrast() {
        val colors = BottledColorScheme
        val pairs = listOf(
            colors.onPrimary to colors.primary,
            colors.primary to colors.background,
            colors.primary to colors.primaryContainer,
            colors.onPrimaryContainer to colors.primaryContainer,
            colors.onSecondary to colors.secondary,
            colors.secondary to colors.background,
            colors.onSecondaryContainer to colors.secondaryContainer,
            colors.onTertiary to colors.tertiary,
            colors.onTertiaryContainer to colors.tertiaryContainer,
            colors.onBackground to colors.background,
            colors.onSurface to colors.surface,
            colors.onSurface to colors.surfaceContainerLowest,
            colors.onSurface to colors.surfaceContainerHighest,
            colors.onSurfaceVariant to colors.surface,
            colors.onSurfaceVariant to colors.surfaceVariant,
            colors.error to colors.surface,
            colors.onError to colors.error,
            colors.onErrorContainer to colors.errorContainer,
        )

        pairs.forEach { (foreground, background) ->
            assertTrue(
                "Insufficient contrast between $foreground and $background",
                contrastRatio(foreground, background) >= 4.5f,
            )
        }
    }

    private fun contrastRatio(first: Color, second: Color): Float {
        val firstLuminance = first.luminance()
        val secondLuminance = second.luminance()
        return (maxOf(firstLuminance, secondLuminance) + 0.05f) /
            (minOf(firstLuminance, secondLuminance) + 0.05f)
    }
}
