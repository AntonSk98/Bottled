package com.ansk98.bottled.data.repository

import com.ansk98.bottled.data.local.dao.CategoryDao
import com.ansk98.bottled.data.local.dao.CategoryDeletionCheck
import com.ansk98.bottled.data.local.entity.CategoryEntity
import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.CategoryColor
import com.ansk98.bottled.domain.model.CategoryColorAlreadyAssignedException
import com.ansk98.bottled.domain.model.CategoryInputError
import com.ansk98.bottled.domain.model.CategoryInputResult
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.model.validateCategoryInput
import com.ansk98.bottled.domain.repository.CategoryRepository
import com.ansk98.bottled.domain.repository.CategoryDeletionResult
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed category repository that retains archived rows and their stable IDs. */
class RoomCategoryRepository(
    private val dao: CategoryDao,
) : CategoryRepository {
    override fun observeCategories(): Flow<List<Category>> =
        dao.observeCategories().map { categories -> categories.map { it.toDomain() } }

    override fun observeAvailableCategories(): Flow<List<Category>> =
        dao.observeAvailableCategories().map { categories -> categories.map { it.toDomain() } }

    override suspend fun createCategory(name: String, colorHex: String): Category {
        val input = validateInput(name, colorHex, excludingCategoryId = null)
        val entity = CategoryEntity(
            name = input.name,
            colorHex = input.colorHex,
        )
        return entity.toDomain(dao.insertIfColorAvailable(entity))
    }

    override suspend fun updateCategory(
        categoryId: Long,
        name: String,
        colorHex: String,
    ): Boolean {
        val input = validateInput(name, colorHex, excludingCategoryId = categoryId)
        return dao.updateIfColorAvailable(categoryId, input.name, input.colorHex)
    }

    override suspend fun archiveCategory(categoryId: Long): Boolean =
        dao.archive(categoryId) > 0

    override suspend fun restoreCategory(categoryId: Long): Boolean =
        dao.restore(categoryId) > 0

    override suspend fun checkDeletion(categoryId: Long): CategoryDeletionResult =
        dao.checkArchivedDeletion(categoryId, delete = false).toDomain()

    override suspend fun deleteArchivedCategory(categoryId: Long): CategoryDeletionResult =
        dao.checkArchivedDeletion(categoryId, delete = true).toDomain()

    private fun CategoryDeletionCheck.toDomain(): CategoryDeletionResult = when (this) {
        CategoryDeletionCheck.Allowed -> CategoryDeletionResult.Allowed
        CategoryDeletionCheck.Unavailable -> CategoryDeletionResult.Unavailable
        is CategoryDeletionCheck.Referenced -> CategoryDeletionResult.Referenced(
            bottles.map {
                MonthlyBottle(it.id, YearMonth.parse(it.yearMonth), EuroCents(it.totalCapacityCents), it.isSealed)
            },
        )
    }

    private fun CategoryEntity.toDomain(id: Long = this.id) = Category(
        id = id,
        name = name,
        colorHex = colorHex,
        icon = icon,
        isArchived = isArchived,
    )

    private suspend fun validateInput(
        name: String,
        colorHex: String,
        excludingCategoryId: Long?,
    ): CategoryInputResult.Valid {
        val unavailableColors = dao.getColorHexes(excludingCategoryId)
            .mapNotNull { CategoryColor.fromHex(it) }
            .toSet()
        return validateCategoryInput(name, colorHex, unavailableColors).requireValid()
    }

    private fun CategoryInputResult.requireValid(): CategoryInputResult.Valid =
        when (this) {
            is CategoryInputResult.Valid -> this
            is CategoryInputResult.Invalid -> {
                if (error == CategoryInputError.COLOR_ALREADY_ASSIGNED) {
                    throw CategoryColorAlreadyAssignedException()
                }
                throw IllegalArgumentException("Invalid category input: $error")
            }
        }
}
