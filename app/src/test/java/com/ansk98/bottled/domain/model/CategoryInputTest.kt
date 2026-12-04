package com.ansk98.bottled.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryInputTest {
    @Test
    fun categoryColorPalette_containsDistinctHexColors() {
        val colors = CategoryColor.entries.map { it.hex }

        assertEquals(48, colors.size)
        assertTrue(colors.all { it.matches(Regex("#[0-9A-F]{6}")) })
        assertEquals(colors.size, colors.toSet().size)
    }

    @Test
    fun fromHex_matchesPaletteIgnoringCaseAndWhitespace() {
        assertEquals(CategoryColor.CORAL, CategoryColor.fromHex("  #f2a7a0 "))
        assertEquals(null, CategoryColor.fromHex("#FFFFFF"))
        assertEquals(null, CategoryColor.fromHex("not-a-color"))
    }

    @Test
    fun validateCategoryInput_trimsNameAndCanonicalizesPaletteColor() {
        assertEquals(
            CategoryInputResult.Valid("Groceries", CategoryColor.CORAL.hex),
            validateCategoryInput("  Groceries  ", " #f2a7a0 "),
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
