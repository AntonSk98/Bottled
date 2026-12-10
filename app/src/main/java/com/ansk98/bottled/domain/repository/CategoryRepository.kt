package com.ansk98.bottled.domain.repository

import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.CategoryColorAlreadyAssignedException
import com.ansk98.bottled.domain.model.MonthlyBottle
import kotlinx.coroutines.flow.Flow

/** Result of checking or permanently deleting a category. */
sealed interface CategoryDeletionResult {
    /** The category can be deleted, or was deleted when deletion was requested. */
    data object Allowed : CategoryDeletionResult
    /** Transactions and templates still reference the category. */
    data class Referenced(
        val bottles: List<MonthlyBottle>,
        val templates: List<String> = emptyList(),
    ) : CategoryDeletionResult
    /** The category is missing. */
    data object Unavailable : CategoryDeletionResult
}

/** Provides domain-level access to categories. */
interface CategoryRepository {
    /** Emits every category. */
    fun observeCategories(): Flow<List<Category>>

    /** Emits only categories available for new transactions. */
    fun observeAvailableCategories(): Flow<List<Category>>

    /**
     * Creates a category after normalizing and validating its name and palette color.
     *
     * @throws IllegalArgumentException if the name is blank or the color is outside the palette.
     * @throws CategoryColorAlreadyAssignedException if the color is already assigned.
     */
    suspend fun createCategory(name: String, colorHex: String): Category

    /**
     * Updates a category without changing its ID.
     *
     * @return `false` if the category no longer exists.
     * @throws IllegalArgumentException if the name is blank or the color is outside the palette.
     * @throws CategoryColorAlreadyAssignedException if another category already owns the color.
     */
    suspend fun updateCategory(categoryId: Long, name: String, colorHex: String): Boolean

    /** Checks whether a category can be deleted and identifies its references. */
    suspend fun checkDeletion(categoryId: Long): CategoryDeletionResult

    /** Atomically deletes an unreferenced category, or reports why it cannot be deleted. */
    suspend fun deleteCategory(categoryId: Long): CategoryDeletionResult
}
