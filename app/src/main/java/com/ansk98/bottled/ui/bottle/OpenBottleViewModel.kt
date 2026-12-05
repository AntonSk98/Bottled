package com.ansk98.bottled.ui.bottle

import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ansk98.bottled.domain.model.BottleBalance
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.model.calculateBottleBalance
import com.ansk98.bottled.domain.repository.MonthlyBottleRepository
import com.ansk98.bottled.ui.formatting.EuroAmountInputError
import com.ansk98.bottled.ui.formatting.EuroAmountInputResult
import com.ansk98.bottled.ui.formatting.parseEuroAmountInput
import java.time.Clock
import java.time.YearMonth
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State of the open-bottle screen while its bottle data is being observed. */
sealed interface OpenBottleUiState {
    data object Loading : OpenBottleUiState

    data class Setup(
        val validationError: EuroAmountInputError? = null,
        val isSaving: Boolean = false,
    ) : OpenBottleUiState

    data class Open(
        val bottle: MonthlyBottle,
        val balance: BottleBalance,
        val validationError: EuroAmountInputError? = null,
        val isSavingCapacity: Boolean = false,
    ) : OpenBottleUiState
}

/** Exposes bottle setup, capacity editing, and derived balance as UI state. */
class OpenBottleViewModel(
    private val repository: MonthlyBottleRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val _uiState = MutableStateFlow<OpenBottleUiState>(OpenBottleUiState.Loading)
    val uiState: StateFlow<OpenBottleUiState> = _uiState.asStateFlow()

    private var currentBottleId: Long? = null
    private var totalSpendingCents = EuroCents(0)

    init {
        viewModelScope.launch {
            repository.observeOpenBottle().collect { bottle ->
                if (bottle?.id != currentBottleId) {
                    currentBottleId = bottle?.id
                    totalSpendingCents = EuroCents(0)
                }
                _uiState.value = if (bottle == null) {
                    OpenBottleUiState.Setup()
                } else {
                    OpenBottleUiState.Open(
                        bottle = bottle,
                        balance = calculateBottleBalance(
                            capacityCents = bottle.totalCapacityCents,
                            totalSpendingCents = totalSpendingCents,
                        ),
                    )
                }
            }
        }
    }

    /** Creates the first bottle for the current local month after validating the entered euros. */
    fun createFirstBottle(input: String, locale: Locale) {
        val currentState = _uiState.value as? OpenBottleUiState.Setup ?: return
        when (val result = parseEuroAmountInput(input, locale)) {
            is EuroAmountInputResult.Invalid -> {
                _uiState.value = currentState.copy(validationError = result.error)
            }
            is EuroAmountInputResult.Valid -> {
                _uiState.value = currentState.copy(validationError = null, isSaving = true)
                viewModelScope.launch {
                    try {
                        repository.createOpenBottle(
                            yearMonth = YearMonth.now(clock),
                            totalCapacityCents = result.amount,
                        )
                    } catch (_: SQLiteConstraintException) {
                        _uiState.update { state ->
                            if (state is OpenBottleUiState.Setup) {
                                state.copy(validationError = EuroAmountInputError.OPEN_BOTTLE_EXISTS)
                            } else {
                                state
                            }
                        }
                    } finally {
                        _uiState.update { state ->
                            if (state is OpenBottleUiState.Setup) {
                                state.copy(isSaving = false)
                            } else {
                                state
                            }
                        }
                    }
                }
            }
        }
    }

    /** Updates the current open bottle's capacity after validating the entered euros. */
    fun updateCapacity(input: String, locale: Locale): Boolean {
        val currentState = _uiState.value as? OpenBottleUiState.Open ?: return false
        return when (val result = parseEuroAmountInput(input, locale)) {
            is EuroAmountInputResult.Invalid -> {
                _uiState.value = currentState.copy(validationError = result.error)
                false
            }
            is EuroAmountInputResult.Valid -> {
                _uiState.value = currentState.copy(validationError = null, isSavingCapacity = true)
                viewModelScope.launch {
                    try {
                        repository.updateOpenBottleCapacity(result.amount)
                    } finally {
                        _uiState.update { state ->
                            if (state is OpenBottleUiState.Open) {
                                state.copy(isSavingCapacity = false)
                            } else {
                                state
                            }
                        }
                    }
                }
                true
            }
        }
    }

    /** Recalculates the visible balance when transaction data changes. */
    fun updateTotalSpending(totalSpendingCents: EuroCents) {
        require(totalSpendingCents.cents >= 0) { "Total spending cannot be negative." }
        this.totalSpendingCents = totalSpendingCents
        _uiState.update { state ->
            if (state is OpenBottleUiState.Open) {
                state.copy(
                    balance = calculateBottleBalance(
                        capacityCents = state.bottle.totalCapacityCents,
                        totalSpendingCents = totalSpendingCents,
                    ),
                )
            } else {
                state
            }
        }
    }

    /** Clears a validation message while the user corrects the amount. */
    fun clearValidationError() {
        _uiState.update { state ->
            when (state) {
                is OpenBottleUiState.Setup -> state.copy(validationError = null)
                is OpenBottleUiState.Open -> state.copy(validationError = null)
                OpenBottleUiState.Loading -> state
            }
        }
    }

    /** Creates this ViewModel with its repository dependency. */
    class Factory(
        private val repository: MonthlyBottleRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(OpenBottleViewModel::class.java))
            return OpenBottleViewModel(repository) as T
        }
    }
}
