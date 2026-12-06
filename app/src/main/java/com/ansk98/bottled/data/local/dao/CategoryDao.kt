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

/** Result of an atomic archived-category deletion check. */
sealed interface CategoryDeletionCheck {
    data object Allowed : CategoryDeletionCheck
    data object Unavailable : CategoryDeletionCheck
    data class Referenced(val bottles: List<MonthlyBottleEntity>) : CategoryDeletionCheck
}

/** Database operations for category persistence. */
@Dao
interface CategoryDao {
    /** Emits all categories, with active categories first and names alphabetically within each group. */
    @Query("SELECT * FROM categories ORDER BY isArchived ASC, name COLLATE NOCASE ASC, id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    /** Emits only categories available for new transactions. */
    @Query("SELECT * FROM categories WHERE isArchived = 0 ORDER BY name COLLATE NOCASE ASC, id ASC")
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

    /** Checks whether a color is assigned to another category, including archived categories. */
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

    /** Updates an active category while preserving its database ID. */
    @Query("UPDATE categories SET name = :name, colorHex = :colorHex WHERE id = :categoryId AND isArchived = 0")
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

    /** Archives a category in place, preserving IDs held by historical transactions. */
    @Query("UPDATE categories SET isArchived = 1 WHERE id = :categoryId AND isArchived = 0")
    suspend fun archive(categoryId: Long): Int

    /** Restores an archived category in place. */
    @Query("UPDATE categories SET isArchived = 0 WHERE id = :categoryId AND isArchived = 1")
    suspend fun restore(categoryId: Long): Int

    @Query("SELECT EXISTS(SELECT 1 FROM categories WHERE id = :categoryId AND isArchived = 1)")
    suspend fun isArchived(categoryId: Long): Boolean

    @Query(
        "SELECT DISTINCT b.* FROM monthly_bottles b " +
            "JOIN transactions t ON t.bottleId = b.id WHERE t.categoryId = :categoryId " +
            "ORDER BY b.yearMonth DESC, b.id DESC",
    )
    suspend fun referencingBottles(categoryId: Long): List<MonthlyBottleEntity>

    @Query(
        "DELETE FROM categories WHERE id = :categoryId AND isArchived = 1 " +
            "AND NOT EXISTS (SELECT 1 FROM transactions WHERE categoryId = :categoryId)",
    )
    suspend fun deleteUnreferencedArchived(categoryId: Long): Int

    /** Checks references and optionally deletes in the same database transaction. */
    @Transaction
    suspend fun checkArchivedDeletion(categoryId: Long, delete: Boolean): CategoryDeletionCheck {
        if (!isArchived(categoryId)) return CategoryDeletionCheck.Unavailable
        val bottles = referencingBottles(categoryId)
        if (bottles.isNotEmpty()) return CategoryDeletionCheck.Referenced(bottles)
        if (delete && deleteUnreferencedArchived(categoryId) == 0) {
            return CategoryDeletionCheck.Unavailable
        }
        return CategoryDeletionCheck.Allowed
    }
}
