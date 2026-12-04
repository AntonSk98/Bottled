package com.ansk98.bottled.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.ansk98.bottled.data.local.entity.CategoryEntity
import com.ansk98.bottled.domain.model.CategoryColorAlreadyAssignedException
import kotlinx.coroutines.flow.Flow

/** Database operations for category persistence without any hard-delete operation. */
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

    /** Updates a category while preserving its database ID and archive state. */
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

    /** Archives a category in place, preserving IDs held by historical transactions. */
    @Query("UPDATE categories SET isArchived = 1 WHERE id = :categoryId AND isArchived = 0")
    suspend fun archive(categoryId: Long): Int

    /** Restores an archived category in place. */
    @Query("UPDATE categories SET isArchived = 0 WHERE id = :categoryId AND isArchived = 1")
    suspend fun restore(categoryId: Long): Int
}
