package com.ansk98.bottled.domain.repository

import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.CategoryColorAlreadyAssignedException
import kotlinx.coroutines.flow.Flow

/** Provides domain-level access to categories and their archive state. */
interface CategoryRepository {
    /** Emits every category, including archived categories retained for history. */
    fun observeCategories(): Flow<List<Category>>

    /** Emits only categories available for new transactions. */
    fun observeAvailableCategories(): Flow<List<Category>>

    /**
     * Creates a category after normalizing and validating its name and palette color.
     *
     * @throws IllegalArgumentException if the name is blank or the color is outside the palette.
     * @throws CategoryColorAlreadyAssignedException if the color is already assigned, including to
     * an archived category.
     */
    suspend fun createCategory(name: String, colorHex: String): Category

    /**
     * Updates a category without changing its ID or archive state.
     *
     * @return `false` if the category no longer exists.
     * @throws IllegalArgumentException if the name is blank or the color is outside the palette.
     * @throws CategoryColorAlreadyAssignedException if another category already owns the color.
     */
    suspend fun updateCategory(categoryId: Long, name: String, colorHex: String): Boolean

    /**
     * Archives a category in place; categories are never hard-deleted.
     *
     * @return `false` if the category is missing or already archived.
     */
    suspend fun archiveCategory(categoryId: Long): Boolean

    /** Restores an archived category; returns `false` if it is missing or already active. */
    suspend fun restoreCategory(categoryId: Long): Boolean
}
