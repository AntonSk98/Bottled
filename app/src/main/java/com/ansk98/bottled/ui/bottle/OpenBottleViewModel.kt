package com.ansk98.bottled.ui.bottle

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ansk98.bottled.domain.model.BottleBalance
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.model.calculateBottleBalance
import com.ansk98.bottled.domain.repository.BottleMonthAlreadyExistsException
import com.ansk98.bottled.domain.repository.MonthlyBottleRepository
import com.ansk98.bottled.ui.formatting.EuroAmountInputError
import com.ansk98.bottled.ui.formatting.EuroAmountInputResult
import com.ansk98.bottled.ui.formatting.parseEuroAmountInput
import java.time.Clock
import java.time.YearMonth
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val BOTTLE_SMASH_DURATION_MILLIS = 800

enum class BottleMonthSelectionResult {
    EXISTING,
    CONFIRMATION_REQUIRED,
    CREATED,
    FUTURE_MONTH,
}

/** State of the bottle screen and the currently selected bottle. */
sealed interface OpenBottleUiState {
    data object Loading : OpenBottleUiState

    data class Setup(
        val validationError: EuroAmountInputError? = null,
        val storageError: Boolean = false,
        val isSaving: Boolean = false,
    ) : OpenBottleUiState

    data class Bottle(
        val bottle: MonthlyBottle,
        val balance: BottleBalance,
        val validationError: EuroAmountInputError? = null,
        val isSavingCapacity: Boolean = false,
        val isSealing: Boolean = false,
        val isUnsealing: Boolean = false,
        val isBreaking: Boolean = false,
        val sealError: Boolean = false,
    ) : OpenBottleUiState
}

/** Exposes bottle selection, lifecycle actions, capacity editing, and derived balance. */
class OpenBottleViewModel(
    private val repository: MonthlyBottleRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val _uiState = MutableStateFlow<OpenBottleUiState>(OpenBottleUiState.Loading)
    val uiState: StateFlow<OpenBottleUiState> = _uiState.asStateFlow()

    private val _selectedBottleId = MutableStateFlow<Long?>(null)
    val selectedBottleId: StateFlow<Long?> = _selectedBottleId.asStateFlow()

    private val _breakingBottleId = MutableStateFlow<Long?>(null)
    val breakingBottleId: StateFlow<Long?> = _breakingBottleId.asStateFlow()
    private val _breakError = MutableStateFlow(false)
    val breakError: StateFlow<Boolean> = _breakError.asStateFlow()

    private var totalSpendingCents = EuroCents(0)
    private var deletionCompleted = false

    init {
        viewModelScope.launch {
            repository.observeBottles().collect { observedBottles ->
                val selected = observedBottles.firstOrNull { it.id == _selectedBottleId.value }
                    ?: chooseInitialBottle(observedBottles)
                setSelectedBottle(selected)
                val breakingId = _breakingBottleId.value
                if (deletionCompleted && breakingId != null &&
                    observedBottles.none { it.id == breakingId }
                ) {
                    _breakingBottleId.value = null
                    deletionCompleted = false
                }
            }
        }
    }

    /** Selects a bottle supplied by the shelf, preserving its sealed editability state. */
    fun selectBottleFromShelf(bottle: MonthlyBottle) {
        setSelectedBottle(bottle)
    }

    /** Creates the first bottle for the current local month after validating the entered euros. */
    fun createFirstBottle(input: String, locale: Locale) {
        val currentState = _uiState.value as? OpenBottleUiState.Setup ?: return
        if (currentState.isSaving) return
        when (val result = parseEuroAmountInput(input, locale)) {
            is EuroAmountInputResult.Invalid -> {
                _uiState.value = currentState.copy(validationError = result.error)
            }
            is EuroAmountInputResult.Valid -> {
                _uiState.value = currentState.copy(
                    validationError = null,
                    storageError = false,
                    isSaving = true,
                )
                viewModelScope.launch {
                    val currentMonth = YearMonth.now(clock)
                    try {
                        try {
                            repository.createOpenBottle(
                                yearMonth = currentMonth,
                                totalCapacityCents = result.amount,
                            )
                        } catch (_: BottleMonthAlreadyExistsException) {
                            val existing = repository.findBottleForMonth(currentMonth)
                            if (existing == null) {
                                setSetupStorageError()
                            } else if (_uiState.value is OpenBottleUiState.Setup) {
                                setSelectedBottle(existing)
                            }
                        }
                    } catch (_: SQLiteException) {
                        setSetupStorageError()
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

    /** Updates the selected bottle's capacity after validating the entered euros. */
    fun updateCapacity(input: String, locale: Locale): Boolean {
        val currentState = _uiState.value as? OpenBottleUiState.Bottle ?: return false
        if (currentState.bottle.isSealed) return false
        return when (val result = parseEuroAmountInput(input, locale)) {
            is EuroAmountInputResult.Invalid -> {
                _uiState.value = currentState.copy(validationError = result.error)
                false
            }
            is EuroAmountInputResult.Valid -> {
                _uiState.value = currentState.copy(validationError = null, isSavingCapacity = true)
                viewModelScope.launch {
                    try {
                        repository.updateBottleCapacity(currentState.bottle.id, result.amount)
                    } finally {
                        _uiState.update { state ->
                            if (state is OpenBottleUiState.Bottle &&
                                state.bottle.id == currentState.bottle.id
                            ) {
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

    /** Selects an existing bottle or reports whether a missing month can be created. */
    suspend fun selectBottleForMonth(yearMonth: YearMonth): BottleMonthSelectionResult? {
        val existing = repository.findBottleForMonth(yearMonth)
        if (existing != null) {
            setSelectedBottle(existing)
            return BottleMonthSelectionResult.EXISTING
        }
        return if (yearMonth > YearMonth.now(clock)) {
            BottleMonthSelectionResult.FUTURE_MONTH
        } else {
            BottleMonthSelectionResult.CONFIRMATION_REQUIRED
        }
    }

    /** Creates the confirmed month, or selects it if another operation created it meanwhile. */
    suspend fun createBottleForMonth(yearMonth: YearMonth): BottleMonthSelectionResult? {
        val existing = repository.findBottleForMonth(yearMonth)
        if (existing != null) {
            setSelectedBottle(existing)
            return BottleMonthSelectionResult.EXISTING
        }
        if (yearMonth > YearMonth.now(clock)) return BottleMonthSelectionResult.FUTURE_MONTH
        val state = _uiState.value as? OpenBottleUiState.Bottle ?: return null
        val (selected, result) = try {
            repository.createOpenBottle(yearMonth, state.bottle.totalCapacityCents) to
                BottleMonthSelectionResult.CREATED
        } catch (_: BottleMonthAlreadyExistsException) {
            (repository.findBottleForMonth(yearMonth) ?: throw BottleMonthAlreadyExistsException()) to
                BottleMonthSelectionResult.EXISTING
        }
        setSelectedBottle(selected)
        return result
    }

    /** Seals the selected bottle without changing the selection. */
    suspend fun sealBottle(): Boolean {
        val currentState = _uiState.value as? OpenBottleUiState.Bottle ?: return false
        if (currentState.bottle.isSealed || currentState.isSealing) return false
        _uiState.value = currentState.copy(isSealing = true, sealError = false)
        return try {
            if (!repository.sealBottle(currentState.bottle.id)) {
                setSealError(currentState.bottle.id)
                false
            } else {
                _uiState.update { state ->
                    if (state is OpenBottleUiState.Bottle &&
                        state.bottle.id == currentState.bottle.id
                    ) {
                        state.copy(bottle = state.bottle.copy(isSealed = true))
                    } else {
                        state
                    }
                }
                true
            }
        } catch (_: SQLiteException) {
            setSealError(currentState.bottle.id)
            false
        } finally {
            _uiState.update { state ->
                if (state is OpenBottleUiState.Bottle && state.bottle.id == currentState.bottle.id) {
                    state.copy(isSealing = false)
                } else {
                    state
                }
            }
        }
    }

    /** Unseals the selected sealed bottle while retaining its transaction history. */
    suspend fun unsealBottle(): Boolean {
        val currentState = _uiState.value as? OpenBottleUiState.Bottle ?: return false
        if (!currentState.bottle.isSealed || currentState.isUnsealing) return false
        _uiState.value = currentState.copy(isUnsealing = true)
        return try {
            repository.unsealBottle(currentState.bottle.id)
        } catch (_: SQLiteException) {
            false
        } finally {
            _uiState.update { state ->
                if (state is OpenBottleUiState.Bottle && state.bottle.id == currentState.bottle.id) {
                    state.copy(isUnsealing = false)
                } else {
                    state
                }
            }
        }
    }

    /** Starts the smash, then deletes the confirmed bottle even if the screen is left. */
    fun breakBottle(bottleId: Long): Boolean {
        val state = _uiState.value as? OpenBottleUiState.Bottle ?: return false
        if (state.bottle.id != bottleId || _breakingBottleId.value != null) {
            return false
        }
        _breakingBottleId.value = bottleId
        _breakError.value = false
        _uiState.value = state.copy(isBreaking = true)
        viewModelScope.launch {
            var deleted = false
            try {
                delay(BOTTLE_SMASH_DURATION_MILLIS.toLong())
                deleted = repository.deleteBottle(bottleId)
                if (!deleted) _breakError.value = true
            } catch (_: SQLiteException) {
                _breakError.value = true
            } finally {
                if (deleted) {
                    deletionCompleted = true
                    if (_selectedBottleId.value != bottleId) {
                        _breakingBottleId.value = null
                        deletionCompleted = false
                    }
                } else {
                    _breakingBottleId.value = null
                    _uiState.update { current ->
                        if (current is OpenBottleUiState.Bottle && current.bottle.id == bottleId) {
                            current.copy(isBreaking = false)
                        } else {
                            current
                        }
                    }
                }
            }
        }
        return true
    }

    /** Clears a failed break notification after it is shown. */
    fun clearBreakError() {
        _breakError.value = false
    }

    /** Clears a failed sealing operation message before another attempt. */
    fun clearSealError() {
        _uiState.update { state ->
            if (state is OpenBottleUiState.Bottle) state.copy(sealError = false) else state
        }

    }

    /** Recalculates the visible balance when transaction data changes. */
    fun updateTotalSpending(totalSpendingCents: EuroCents) {
        require(totalSpendingCents.cents >= 0) { "Total spending cannot be negative." }
        this.totalSpendingCents = totalSpendingCents
        _uiState.update { state ->
            if (state is OpenBottleUiState.Bottle) {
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
                is OpenBottleUiState.Setup -> state.copy(validationError = null, storageError = false)
                is OpenBottleUiState.Bottle -> state.copy(validationError = null)
                OpenBottleUiState.Loading -> state
            }
        }
    }

    private fun chooseInitialBottle(observedBottles: List<MonthlyBottle>): MonthlyBottle? {
        val currentMonth = YearMonth.now(clock)
        return observedBottles.firstOrNull { it.yearMonth == currentMonth }
            ?: observedBottles.firstOrNull { !it.isSealed }
            ?: observedBottles.firstOrNull()
    }

    private fun setSelectedBottle(bottle: MonthlyBottle?) {
        if (bottle?.id != _selectedBottleId.value) {
            totalSpendingCents = EuroCents(0)
        }
        _selectedBottleId.value = bottle?.id
        _uiState.value = if (bottle == null) {
            OpenBottleUiState.Setup()
        } else {
            OpenBottleUiState.Bottle(
                bottle = bottle,
                balance = calculateBottleBalance(
                    capacityCents = bottle.totalCapacityCents,
                    totalSpendingCents = totalSpendingCents,
                ),
                isBreaking = bottle.id == _breakingBottleId.value,
            )
        }
    }

    private fun setSealError(bottleId: Long) {
        _uiState.update { state ->
            if (state is OpenBottleUiState.Bottle && state.bottle.id == bottleId) {
                state.copy(sealError = true)
            } else {
                state
            }
        }
    }

    private fun setSetupStorageError() {
        _uiState.update { state ->
            if (state is OpenBottleUiState.Setup) state.copy(storageError = true) else state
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
