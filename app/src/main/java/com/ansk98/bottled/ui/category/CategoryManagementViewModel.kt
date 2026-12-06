package com.ansk98.bottled.ui.category

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.CategoryColor
import com.ansk98.bottled.domain.model.CategoryColorAlreadyAssignedException
import com.ansk98.bottled.domain.model.CategoryInputError
import com.ansk98.bottled.domain.model.CategoryInputResult
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.model.validateCategoryInput
import com.ansk98.bottled.domain.repository.CategoryDeletionResult
import com.ansk98.bottled.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Recoverable failures from category persistence operations. */
enum class CategoryManagementError {
    STORAGE,
    CATEGORY_NOT_FOUND,
    COLOR_ALREADY_ASSIGNED,
}

/** A pending confirmation or the bottles preventing deletion. */
data class CategoryDeletionDialog(
    val category: Category,
    val referencingBottles: List<MonthlyBottle> = emptyList(),
)

/** State used by the category editor and its active/archived category list. */
data class CategoryManagementUiState(
    val categories: List<Category> = emptyList(),
    val name: String = "",
    val selectedColor: CategoryColor? = CategoryColor.CORAL,
    val editingCategoryId: Long? = null,
    val inputError: CategoryInputError? = null,
    val operationError: CategoryManagementError? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val deletionDialog: CategoryDeletionDialog? = null,
) {
    /** Palette colors not assigned to a different category, including archived categories. */
    val availableColors: List<CategoryColor>
        get() {
            val unavailableColors = categories
                .filter { it.id != editingCategoryId }
                .mapNotNull { CategoryColor.fromHex(it.colorHex) }
                .toSet()
            return CategoryColor.entries.filterNot { it in unavailableColors }
        }
}

/** Manages category editing while keeping archived categories available to history. */
class CategoryManagementViewModel(
    private val repository: CategoryRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CategoryManagementUiState())
    val uiState: StateFlow<CategoryManagementUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeCategories().collect { categories ->
                _uiState.update { state ->
                    val updated = state.copy(categories = categories, isLoading = false)
                    val editingStillActive = updated.editingCategoryId == null ||
                        categories.any { it.id == updated.editingCategoryId && !it.isArchived }
                    val editable = if (editingStillActive) updated else updated.copy(
                        name = "",
                        selectedColor = null,
                        editingCategoryId = null,
                    )
                    editable.copy(
                        selectedColor = editable.selectedColor
                            ?.takeIf { it in editable.availableColors }
                            ?: editable.availableColors.firstOrNull(),
                    )
                }
            }
        }
    }

    /** Updates the name being created or edited and clears stale feedback. */
    fun updateName(name: String) {
        _uiState.update {
            it.copy(name = name, inputError = null, operationError = null)
        }
    }

    /** Selects one of the curated palette colors. */
    fun selectColor(color: CategoryColor) {
        _uiState.update { state ->
            if (color !in state.availableColors) {
                state.copy(
                    inputError = CategoryInputError.COLOR_ALREADY_ASSIGNED,
                    operationError = null,
                )
            } else {
                state.copy(selectedColor = color, inputError = null, operationError = null)
            }
        }
    }

    /** Loads an existing category into the editor. */
    fun editCategory(category: Category) {
        if (category.isArchived || _uiState.value.isSaving) return
        _uiState.update {
            val editing = it.copy(
                name = category.name,
                selectedColor = CategoryColor.fromHex(category.colorHex),
                editingCategoryId = category.id,
                inputError = null,
                operationError = null,
            )
            editing.copy(
                selectedColor = editing.selectedColor
                    ?.takeIf { color -> color in editing.availableColors }
                    ?: editing.availableColors.firstOrNull(),
            )
        }
    }

    /** Resets the editor to category creation mode. */
    fun cancelEditing() {
        _uiState.update {
            val reset = it.copy(
                name = "",
                selectedColor = null,
                editingCategoryId = null,
                inputError = null,
                operationError = null,
            )
            reset.copy(selectedColor = reset.availableColors.firstOrNull())
        }
    }

    /** Validates and creates or updates the current category. */
    fun saveCategory() {
        val state = _uiState.value
        if (state.isSaving) return

        val selectedColor = state.selectedColor
        if (selectedColor == null) {
            _uiState.update {
                it.copy(inputError = CategoryInputError.NO_COLORS_AVAILABLE, operationError = null)
            }
            return
        }
        val unavailableColors = state.categories
            .filter { it.id != state.editingCategoryId }
            .mapNotNull { CategoryColor.fromHex(it.colorHex) }
            .toSet()

        when (val input = validateCategoryInput(state.name, selectedColor.hex, unavailableColors)) {
            is CategoryInputResult.Invalid -> _uiState.update {
                it.copy(inputError = input.error, operationError = null)
            }
            is CategoryInputResult.Valid -> {
                _uiState.update {
                    it.copy(
                        name = input.name,
                        inputError = null,
                        operationError = null,
                        isSaving = true,
                    )
                }
                viewModelScope.launch {
                    try {
                        val categoryId = state.editingCategoryId
                        if (categoryId == null) {
                            repository.createCategory(input.name, input.colorHex)
                            cancelEditing()
                        } else if (repository.updateCategory(categoryId, input.name, input.colorHex)) {
                            cancelEditing()
                        } else {
                            _uiState.update {
                                it.copy(operationError = CategoryManagementError.CATEGORY_NOT_FOUND)
                            }
                        }
                    } catch (_: CategoryColorAlreadyAssignedException) {
                        _uiState.update {
                            it.copy(operationError = CategoryManagementError.COLOR_ALREADY_ASSIGNED)
                        }
                    } catch (_: SQLiteException) {
                        _uiState.update {
                            it.copy(operationError = CategoryManagementError.STORAGE)
                        }
                    } finally {
                        _uiState.update { it.copy(isSaving = false) }
                    }
                }
            }
        }
    }

    /** Archives a category in place so transaction references remain valid. */
    fun archiveCategory(categoryId: Long) {
        updateArchiveState(categoryId, archive = true)
    }

    /** Restores an archived category for new transactions. */
    fun restoreCategory(categoryId: Long) {
        updateArchiveState(categoryId, archive = false)
    }

    private fun updateArchiveState(categoryId: Long, archive: Boolean) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(operationError = null, isSaving = true) }
        viewModelScope.launch {
            try {
                val changed = if (archive) {
                    repository.archiveCategory(categoryId)
                } else {
                    repository.restoreCategory(categoryId)
                }
                if (!changed) {
                    _uiState.update {
                        it.copy(operationError = CategoryManagementError.CATEGORY_NOT_FOUND)
                    }
                }
            } catch (_: SQLiteException) {
                _uiState.update {
                    it.copy(operationError = CategoryManagementError.STORAGE)
                }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    /** Checks whether deletion requires recategorizing transactions first. */
    fun requestDeletion(category: Category) {
        if (!category.isArchived || _uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, operationError = null) }
        viewModelScope.launch {
            try {
                showDeletionResult(category, repository.checkDeletion(category.id), deleted = false)
            } catch (_: SQLiteException) {
                _uiState.update { it.copy(operationError = CategoryManagementError.STORAGE) }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    /** Rechecks archive state and references before permanently deleting the category. */
    fun confirmDeletion() {
        val state = _uiState.value
        val dialog = state.deletionDialog ?: return
        if (state.isSaving || dialog.referencingBottles.isNotEmpty()) return
        _uiState.update { it.copy(isSaving = true, operationError = null) }
        viewModelScope.launch {
            try {
                showDeletionResult(
                    dialog.category,
                    repository.deleteArchivedCategory(dialog.category.id),
                    deleted = true,
                )
            } catch (_: SQLiteException) {
                _uiState.update { it.copy(operationError = CategoryManagementError.STORAGE) }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    /** Closes the deletion dialog without changing data. */
    fun dismissDeletion() {
        if (!_uiState.value.isSaving) {
            _uiState.update { it.copy(deletionDialog = null, operationError = null) }
        }
    }

    private fun showDeletionResult(
        category: Category,
        result: CategoryDeletionResult,
        deleted: Boolean,
    ) {
        _uiState.update {
            when (result) {
                CategoryDeletionResult.Allowed -> it.copy(
                    deletionDialog = if (deleted) null else CategoryDeletionDialog(category),
                )
                is CategoryDeletionResult.Referenced -> it.copy(
                    deletionDialog = CategoryDeletionDialog(category, result.bottles),
                )
                CategoryDeletionResult.Unavailable -> it.copy(
                    deletionDialog = null,
                    operationError = CategoryManagementError.CATEGORY_NOT_FOUND,
                )
            }
        }
    }

    /** Creates this ViewModel with its category repository dependency. */
    class Factory(
        private val repository: CategoryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(CategoryManagementViewModel::class.java))
            return CategoryManagementViewModel(repository) as T
        }
    }
}
