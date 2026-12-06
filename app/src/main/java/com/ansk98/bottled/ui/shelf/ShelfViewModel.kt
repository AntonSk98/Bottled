package com.ansk98.bottled.ui.shelf

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ansk98.bottled.domain.model.BottleCategorySpending
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.repository.MonthlyBottleRepository
import com.ansk98.bottled.domain.repository.TransactionRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** A bottle and the category totals needed to draw its shelf artwork. */
data class ShelfBottle(
    val bottle: MonthlyBottle,
    val categories: List<BottleCategorySpending>,
)

/** Observable contents and loading/error state for the shelf. */
data class ShelfUiState(
    val bottles: List<ShelfBottle> = emptyList(),
    val isLoading: Boolean = true,
    val hasStorageError: Boolean = false,
)

/** Observes all bottles and their category totals for the monthly shelf. */
class ShelfViewModel(
    private val bottleRepository: MonthlyBottleRepository,
    private val transactionRepository: TransactionRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ShelfUiState())
    val uiState: StateFlow<ShelfUiState> = _uiState.asStateFlow()
    private var observationJob: Job? = null

    init {
        observeShelf()
    }

    /** Retries shelf observation after a storage failure. */
    fun retry() {
        _uiState.value = _uiState.value.copy(isLoading = true, hasStorageError = false)
        observeShelf()
    }

    private fun observeShelf() {
        observationJob?.cancel()
        observationJob = viewModelScope.launch {
            combine(
                bottleRepository.observeBottles(),
                transactionRepository.observeBottleCategorySpending(),
            ) { bottles, categoriesByBottle ->
                ShelfUiState(
                    bottles = bottles.map { bottle ->
                        ShelfBottle(
                            bottle = bottle,
                            categories = categoriesByBottle[bottle.id].orEmpty(),
                        )
                    }.sortedWith(
                        compareByDescending<ShelfBottle> { it.bottle.yearMonth }
                            .thenByDescending { it.bottle.id },
                    ),
                    isLoading = false,
                )
            }
                .catch { exception ->
                    if (exception is SQLiteException) {
                        emit(ShelfUiState(isLoading = false, hasStorageError = true))
                    } else {
                        throw exception
                    }
                }
                .collect { _uiState.value = it }
        }
    }

    /** Creates this ViewModel with its local repositories. */
    class Factory(
        private val bottleRepository: MonthlyBottleRepository,
        private val transactionRepository: TransactionRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ShelfViewModel::class.java))
            return ShelfViewModel(bottleRepository, transactionRepository) as T
        }
    }
}
