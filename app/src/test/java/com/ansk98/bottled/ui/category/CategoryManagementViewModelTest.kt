package com.ansk98.bottled.ui.category

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModelStore
import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.CategoryColor
import com.ansk98.bottled.domain.model.CategoryColorAlreadyAssignedException
import com.ansk98.bottled.domain.model.CategoryInputError
import com.ansk98.bottled.domain.model.CategoryInputResult
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.model.validateCategoryInput
import com.ansk98.bottled.domain.repository.CategoryDeletionResult
import com.ansk98.bottled.domain.repository.CategoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CategoryManagementViewModelTest {
    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun createEditArchiveAndRestore_categoriesUsingCuratedInput() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val viewModelStore = ViewModelStore()
        try {
            val repository = FakeCategoryRepository()
            val viewModel = CategoryManagementViewModel(repository)
            viewModelStore.put("categories", viewModel)

            viewModel.updateName("  Groceries  ")
            viewModel.selectColor(CategoryColor.PEACH)
            viewModel.saveCategory()
            runCurrent()
            val created = viewModel.uiState.value.categories.single()
            assertEquals("Groceries", created.name)
            assertEquals(CategoryColor.PEACH.hex, created.colorHex)

            viewModel.editCategory(created)
            viewModel.updateName("Food")
            viewModel.selectColor(CategoryColor.SAGE)
            viewModel.saveCategory()
            runCurrent()
            val updated = viewModel.uiState.value.categories.single()
            assertEquals(created.id, updated.id)
            assertEquals("Food", updated.name)
            assertEquals(CategoryColor.SAGE.hex, updated.colorHex)

            viewModel.archiveCategory(updated.id)
            runCurrent()
            assertTrue(viewModel.uiState.value.categories.single().isArchived)
            assertTrue(repository.observeAvailableCategories().first().isEmpty())

            viewModel.restoreCategory(updated.id)
            runCurrent()
            assertEquals(updated, viewModel.uiState.value.categories.single())
            assertEquals(1, repository.observeAvailableCategories().first().size)
        } finally {
            viewModelStore.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun saveCategory_rejectsBlankNameWithoutRepositoryWrite() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val viewModelStore = ViewModelStore()
        try {
            val repository = FakeCategoryRepository()
            val viewModel = CategoryManagementViewModel(repository)
            viewModelStore.put("categories", viewModel)

            viewModel.updateName("  ")
            viewModel.saveCategory()

            assertEquals(
                CategoryInputError.EMPTY_NAME,
                viewModel.uiState.value.inputError,
            )
            assertTrue(viewModel.uiState.value.categories.isEmpty())
        } finally {
            viewModelStore.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun availableColors_excludesAssignedColorsButKeepsTheEditingCategoryColor() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val viewModelStore = ViewModelStore()
        try {
            val repository = FakeCategoryRepository()
            val existing = repository.createCategory("Travel", CategoryColor.CORAL.hex)
            val viewModel = CategoryManagementViewModel(repository)
            viewModelStore.put("categories", viewModel)

            assertFalse(CategoryColor.CORAL in viewModel.uiState.value.availableColors)
            val firstAvailable = viewModel.uiState.value.selectedColor
            viewModel.selectColor(CategoryColor.CORAL)
            assertEquals(firstAvailable, viewModel.uiState.value.selectedColor)
            assertEquals(
                CategoryInputError.COLOR_ALREADY_ASSIGNED,
                viewModel.uiState.value.inputError,
            )

            viewModel.editCategory(existing)
            assertTrue(CategoryColor.CORAL in viewModel.uiState.value.availableColors)
            assertEquals(CategoryColor.CORAL, viewModel.uiState.value.selectedColor)
        } finally {
            viewModelStore.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun saveCategory_rejectsCreationWhenAllPaletteColorsAreAssigned() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val viewModelStore = ViewModelStore()
        try {
            val repository = FakeCategoryRepository()
            CategoryColor.entries.forEachIndexed { index, color ->
                repository.createCategory("Category $index", color.hex)
            }
            val viewModel = CategoryManagementViewModel(repository)
            viewModelStore.put("categories", viewModel)

            assertTrue(viewModel.uiState.value.availableColors.isEmpty())
            assertNull(viewModel.uiState.value.selectedColor)
            viewModel.updateName("One too many")
            viewModel.saveCategory()

            assertEquals(
                CategoryInputError.NO_COLORS_AVAILABLE,
                viewModel.uiState.value.inputError,
            )
            assertEquals(CategoryColor.entries.size, viewModel.uiState.value.categories.size)
        } finally {
            viewModelStore.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun archivedCategory_deletionRequiresConfirmationAndCannotBeEdited() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeCategoryRepository()
            val category = repository.createCategory("Travel", CategoryColor.BLUE.hex)
            repository.archiveCategory(category.id)
            val archived = category.copy(isArchived = true)
            val viewModel = CategoryManagementViewModel(repository)
            store.put("categories", viewModel)

            viewModel.editCategory(archived)
            assertNull(viewModel.uiState.value.editingCategoryId)
            viewModel.requestDeletion(archived)
            assertEquals(archived, viewModel.uiState.value.deletionDialog?.category)
            assertEquals(1, viewModel.uiState.value.categories.size)
            viewModel.dismissDeletion()
            assertEquals(1, viewModel.uiState.value.categories.size)
            viewModel.requestDeletion(archived)
            viewModel.confirmDeletion()
            runCurrent()
            assertTrue(viewModel.uiState.value.categories.isEmpty())
            assertNull(viewModel.uiState.value.deletionDialog)
            assertTrue(CategoryColor.BLUE in viewModel.uiState.value.availableColors)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun deletion_rechecksReferencesBeforeConfirming() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeCategoryRepository()
            val category = repository.createCategory("Travel", CategoryColor.BLUE.hex)
            repository.archiveCategory(category.id)
            val viewModel = CategoryManagementViewModel(repository)
            store.put("categories", viewModel)
            viewModel.requestDeletion(category.copy(isArchived = true))
            val bottle = MonthlyBottle(1, java.time.YearMonth.of(2026, 12), com.ansk98.bottled.domain.model.EuroCents(100), true)
            repository.references = listOf(bottle)

            viewModel.confirmDeletion()
            runCurrent()
            assertEquals(listOf(bottle), viewModel.uiState.value.deletionDialog?.referencingBottles)
            assertEquals(1, viewModel.uiState.value.categories.size)
            viewModel.confirmDeletion()
            assertEquals(1, viewModel.uiState.value.categories.size)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun deletion_storageFailureKeepsConfirmationAndReportsError() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeCategoryRepository()
            val category = repository.createCategory("Travel", CategoryColor.BLUE.hex)
            repository.archiveCategory(category.id)
            val viewModel = CategoryManagementViewModel(repository)
            store.put("categories", viewModel)
            viewModel.requestDeletion(category.copy(isArchived = true))
            repository.failDeletion = true
            viewModel.confirmDeletion()
            runCurrent()
            assertEquals(CategoryManagementError.STORAGE, viewModel.uiState.value.operationError)
            assertEquals(category.id, viewModel.uiState.value.deletionDialog?.category?.id)
            assertEquals(1, viewModel.uiState.value.categories.size)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun archivedWhileEditing_closesEditorAndShowsExistingReferences() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = FakeCategoryRepository()
            val category = repository.createCategory("Travel", CategoryColor.BLUE.hex)
            val bottle = MonthlyBottle(1, java.time.YearMonth.of(2026, 12), com.ansk98.bottled.domain.model.EuroCents(100), false)
            repository.references = listOf(bottle)
            val viewModel = CategoryManagementViewModel(repository)
            store.put("categories", viewModel)
            viewModel.requestDeletion(category)
            assertNull(viewModel.uiState.value.deletionDialog)
            viewModel.editCategory(category)
            viewModel.archiveCategory(category.id)
            runCurrent()
            assertNull(viewModel.uiState.value.editingCategoryId)
            viewModel.requestDeletion(category.copy(isArchived = true))
            runCurrent()
            assertEquals(listOf(bottle), viewModel.uiState.value.deletionDialog?.referencingBottles)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    private class FakeCategoryRepository : CategoryRepository {
        private val categories = MutableStateFlow<List<Category>>(emptyList())
        private var nextId = 1L
        var references = emptyList<MonthlyBottle>()
        var failDeletion = false

        override fun observeCategories() = categories

        override fun observeAvailableCategories() =
            categories.map { values -> values.filterNot(Category::isArchived) }

        override suspend fun createCategory(name: String, colorHex: String): Category {
            val input = validate(name, colorHex, excludingCategoryId = null)
            return Category(
                id = nextId++,
                name = input.name,
                colorHex = input.colorHex,
                icon = null,
                isArchived = false,
            ).also { category ->
                categories.value = categories.value + category
            }
        }

        override suspend fun updateCategory(
            categoryId: Long,
            name: String,
            colorHex: String,
        ): Boolean {
            val input = validate(name, colorHex, excludingCategoryId = categoryId)
            val existing = categories.value.firstOrNull { it.id == categoryId } ?: return false
            categories.value = categories.value.map { category ->
                if (category.id == categoryId) {
                    existing.copy(name = input.name, colorHex = input.colorHex)
                } else {
                    category
                }
            }
            return true
        }

        override suspend fun archiveCategory(categoryId: Long): Boolean =
            setArchived(categoryId, archived = true)

        override suspend fun restoreCategory(categoryId: Long): Boolean =
            setArchived(categoryId, archived = false)

        override suspend fun checkDeletion(categoryId: Long): CategoryDeletionResult {
            if (categories.value.none { it.id == categoryId && it.isArchived }) {
                return CategoryDeletionResult.Unavailable
            }
            return if (references.isEmpty()) CategoryDeletionResult.Allowed
            else CategoryDeletionResult.Referenced(references)
        }

        override suspend fun deleteArchivedCategory(categoryId: Long): CategoryDeletionResult {
            if (failDeletion) throw SQLiteException("Failed")
            val result = checkDeletion(categoryId)
            if (result == CategoryDeletionResult.Allowed) {
                categories.value = categories.value.filterNot { it.id == categoryId }
            }
            return result
        }

        private fun setArchived(categoryId: Long, archived: Boolean): Boolean {
            if (categories.value.none { it.id == categoryId }) return false
            categories.value = categories.value.map { category ->
                if (category.id == categoryId) category.copy(isArchived = archived) else category
            }
            return true
        }

        private fun validate(
            name: String,
            colorHex: String,
            excludingCategoryId: Long?,
        ): CategoryInputResult.Valid {
            val unavailableColors = categories.value
                .filter { it.id != excludingCategoryId }
                .mapNotNull { CategoryColor.fromHex(it.colorHex) }
                .toSet()
            return when (
                val input = validateCategoryInput(name, colorHex, unavailableColors)
            ) {
                is CategoryInputResult.Valid -> input
                is CategoryInputResult.Invalid -> {
                    if (input.error == CategoryInputError.COLOR_ALREADY_ASSIGNED) {
                        throw CategoryColorAlreadyAssignedException()
                    }
                    throw IllegalArgumentException("Invalid category input: ${input.error}")
                }
            }
        }
    }
}
