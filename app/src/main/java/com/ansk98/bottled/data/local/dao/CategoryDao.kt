package com.ansk98.bottled.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.ansk98.bottled.data.local.entity.CategoryEntity
import com.ansk98.bottled.data.local.entity.MonthlyBottleEntity
import com.ansk98.bottled.domain.model.CategoryColorAlreadyAssignedException
import kotlinx.coroutines.flow.Flow

/** Result of an atomic category deletion check. */
sealed interface CategoryDeletionCheck {
    data object Allowed : CategoryDeletionCheck
    data object Unavailable : CategoryDeletionCheck
    data class Referenced(
        val bottles: List<MonthlyBottleEntity>,
        val templates: List<String> = emptyList(),
    ) : CategoryDeletionCheck
}

/** Database operations for category persistence. */
@Dao
interface CategoryDao {
    /** Emits categories alphabetically. */
    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    /** Emits only categories available for new transactions. */
    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun observeAvailableCategories(): Flow<List<CategoryEntity>>

    /** Inserts a category and returns its generated database ID. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: CategoryEntity): Long

    /** Returns category colors except the optional category being edited. */
    @Query(
        "SELECT colorHex FROM categories " +
            "WHERE (:excludingCategoryId IS NULL OR id != :excludingCategoryId)",
    )
    suspend fun getColorHexes(excludingCategoryId: Long?): List<String>

    /** Checks whether a color is assigned to another category. */
    @Query(
        "SELECT EXISTS(SELECT 1 FROM categories " +
            "WHERE colorHex = :colorHex COLLATE NOCASE " +
            "AND (:excludingCategoryId IS NULL OR id != :excludingCategoryId))",
    )
    suspend fun isColorUsed(colorHex: String, excludingCategoryId: Long?): Boolean

    /** Atomically checks color availability and inserts a category. */
    @Transaction
    suspend fun insertIfColorAvailable(category: CategoryEntity): Long {
        if (isColorUsed(category.colorHex, excludingCategoryId = null)) {
            throw CategoryColorAlreadyAssignedException()
        }
        return insert(category)
    }

    /** Updates a category while preserving its database ID. */
    @Query("UPDATE categories SET name = :name, colorHex = :colorHex WHERE id = :categoryId")
    suspend fun update(categoryId: Long, name: String, colorHex: String): Int

    /** Atomically checks color availability and updates a category in place. */
    @Transaction
    suspend fun updateIfColorAvailable(
        categoryId: Long,
        name: String,
        colorHex: String,
    ): Boolean {
        if (isColorUsed(colorHex, excludingCategoryId = categoryId)) {
            throw CategoryColorAlreadyAssignedException()
        }
        return update(categoryId, name, colorHex) > 0
    }

    @Query("SELECT EXISTS(SELECT 1 FROM categories WHERE id = :categoryId)")
    suspend fun exists(categoryId: Long): Boolean

    @Query(
        "SELECT DISTINCT b.* FROM monthly_bottles b " +
            "JOIN transactions t ON t.bottleId = b.id WHERE t.categoryId = :categoryId " +
            "ORDER BY b.yearMonth DESC, b.id DESC",
    )
    suspend fun referencingBottles(categoryId: Long): List<MonthlyBottleEntity>

    @Query("SELECT title FROM transaction_templates WHERE categoryId = :categoryId ORDER BY title COLLATE NOCASE, id")
    suspend fun referencingTemplates(categoryId: Long): List<String>

    @Query(
        "DELETE FROM categories WHERE id = :categoryId " +
            "AND NOT EXISTS (SELECT 1 FROM transactions WHERE categoryId = :categoryId) " +
            "AND NOT EXISTS (SELECT 1 FROM transaction_templates WHERE categoryId = :categoryId)",
    )
    suspend fun deleteUnreferenced(categoryId: Long): Int

    /** Checks references and optionally deletes in the same database transaction. */
    @Transaction
    suspend fun checkDeletion(categoryId: Long, delete: Boolean): CategoryDeletionCheck {
        if (!exists(categoryId)) return CategoryDeletionCheck.Unavailable
        val bottles = referencingBottles(categoryId)
        val templates = referencingTemplates(categoryId)
        if (bottles.isNotEmpty() || templates.isNotEmpty()) {
            return CategoryDeletionCheck.Referenced(bottles, templates)
        }
        if (delete && deleteUnreferenced(categoryId) == 0) {
            return CategoryDeletionCheck.Unavailable
        }
        return CategoryDeletionCheck.Allowed
    }
}
