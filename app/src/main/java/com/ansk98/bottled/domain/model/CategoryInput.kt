package com.ansk98.bottled.domain.model

/** Validation failures for category creation and editing. */
enum class CategoryInputError {
    EMPTY_NAME,
    COLOR_NOT_IN_PALETTE,
    COLOR_ALREADY_ASSIGNED,
    NO_COLORS_AVAILABLE,
}

/** A validated category name and canonical palette color, or the reason input was rejected. */
sealed interface CategoryInputResult {
    data class Valid(val name: String, val colorHex: String) : CategoryInputResult
    data class Invalid(val error: CategoryInputError) : CategoryInputResult
}

/** Thrown when another category already owns the requested palette color. */
class CategoryColorAlreadyAssignedException :
    IllegalArgumentException("The selected color is already assigned to another category.")

/** Trims the name and canonicalizes an unassigned color from the curated palette. */
fun validateCategoryInput(
    name: String,
    colorHex: String,
    unavailableColors: Set<CategoryColor> = emptySet(),
): CategoryInputResult {
    val trimmedName = name.trim()
    if (trimmedName.isEmpty()) {
        return CategoryInputResult.Invalid(CategoryInputError.EMPTY_NAME)
    }

    val color = CategoryColor.fromHex(colorHex)
        ?: return CategoryInputResult.Invalid(CategoryInputError.COLOR_NOT_IN_PALETTE)
    if (color in unavailableColors) {
        return CategoryInputResult.Invalid(CategoryInputError.COLOR_ALREADY_ASSIGNED)
    }

    return CategoryInputResult.Valid(trimmedName, color.hex)
}
