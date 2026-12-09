package com.ansk98.bottled.domain.model

import androidx.core.graphics.ColorUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryInputTest {
    @Test
    fun categoryColorPalette_containsDistinctHexColors() {
        val colors = CategoryColor.entries.map { it.hex }

        assertEquals(30, colors.size)
        assertTrue(colors.all { it.matches(Regex("#[0-9A-F]{6}")) })
        assertEquals(colors.size, colors.toSet().size)
    }

    @Test
    fun categoryColorPalette_hasMinimumPerceptualDistanceBetweenEveryPair() {
        val colors = CategoryColor.entries
        val labs = colors.map { color ->
            val rgb = color.hex.substring(1).toInt(16)
            DoubleArray(3).also {
                ColorUtils.RGBToLAB(rgb shr 16 and 0xFF, rgb shr 8 and 0xFF, rgb and 0xFF, it)
            }
        }

        for (i in colors.indices) {
            for (j in i + 1 until colors.size) {
                val distance = ColorUtils.distanceEuclidean(labs[i], labs[j])
                assertTrue("${colors[i]} and ${colors[j]} have CIE76 distance $distance", distance >= 25.0)
            }
        }
    }

    @Test
    fun fromHex_matchesPaletteIgnoringCaseAndWhitespace() {
        assertEquals(CategoryColor.CORAL, CategoryColor.fromHex("  #e85d75 "))
        assertEquals(null, CategoryColor.fromHex("#FFFFFF"))
        assertEquals(null, CategoryColor.fromHex("not-a-color"))
    }

    @Test
    fun validateCategoryInput_trimsNameAndCanonicalizesPaletteColor() {
        assertEquals(
            CategoryInputResult.Valid("Groceries", CategoryColor.CORAL.hex),
            validateCategoryInput("  Groceries  ", " #e85d75 "),
        )
    }

    @Test
    fun validateCategoryInput_rejectsBlankName() {
        assertEquals(
            CategoryInputResult.Invalid(CategoryInputError.EMPTY_NAME),
            validateCategoryInput(" \t ", CategoryColor.CORAL.hex),
        )
    }

    @Test
    fun validateCategoryInput_rejectsColorsOutsidePalette() {
        assertEquals(
            CategoryInputResult.Invalid(CategoryInputError.COLOR_NOT_IN_PALETTE),
            validateCategoryInput("Groceries", "#FFFFFF"),
        )
    }

    @Test
    fun validateCategoryInput_rejectsColorsAssignedToOtherCategories() {
        assertEquals(
            CategoryInputResult.Invalid(CategoryInputError.COLOR_ALREADY_ASSIGNED),
            validateCategoryInput(
                "Groceries",
                CategoryColor.CORAL.hex,
                unavailableColors = setOf(CategoryColor.CORAL),
            ),
        )
    }
}
