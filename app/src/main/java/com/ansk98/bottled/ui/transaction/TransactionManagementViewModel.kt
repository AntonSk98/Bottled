package com.ansk98.bottled.ui.transaction

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.ExpenseTransaction
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.model.TransactionInputError
import com.ansk98.bottled.domain.model.TransactionInputResult
import com.ansk98.bottled.domain.model.defaultTransactionDate
import com.ansk98.bottled.domain.model.validateTransactionInput
import com.ansk98.bottled.domain.repository.CategoryRepository
import com.ansk98.bottled.domain.repository.MonthlyBottleRepository
import com.ansk98.bottled.domain.repository.TransactionRepository
import com.ansk98.bottled.domain.repository.TransactionWriteError
import com.ansk98.bottled.domain.repository.TransactionWriteException
import com.ansk98.bottled.ui.formatting.EuroAmountInputError
import com.ansk98.bottled.ui.formatting.EuroAmountInputResult
import com.ansk98.bottled.ui.formatting.parseEuroAmountInput
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Recoverable failures from transaction persistence operations. */
enum class TransactionManagementError {
    STORAGE,
    TITLE_REQUIRED,
    BOTTLE_NOT_OPEN,
    CATEGORY_UNAVAILABLE,
    DATE_OUTSIDE_BOTTLE_MONTH,
    TRANSACTION_NOT_FOUND,
}

/** State for the open bottle's transactions and available transaction categories. */
data class TransactionManagementUiState(
    val bottle: MonthlyBottle? = null,
    val categories: List<Category> = emptyList(),
    val transactions: List<ExpenseTransaction> = emptyList(),
    val titleSuggestions: List<String> = emptyList(),
    val amountError: EuroAmountInputError? = null,
    val inputError: TransactionInputError? = null,
    val operationError: TransactionManagementError? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
) {
    /** Categories that may be assigned to new or edited transactions. */
    val availableCategories: List<Category>
        get() = categories

    /** Sum of positive transaction cents, saturated to avoid wrapping a [Long]. */
    val totalSpendingCents: EuroCents
        get() = EuroCents(
            transactions.fold(0L) { total, transaction ->
                if (Long.MAX_VALUE - total < transaction.amountCents.cents) {
                    Long.MAX_VALUE
                } else {
                    total + transaction.amountCents.cents
                }
            },
        )
}

/** Coordinates transaction validation, persistence, and observation for the open bottle. */
@OptIn(ExperimentalCoroutinesApi::class)
class TransactionManagementViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val bottleRepository: MonthlyBottleRepository,
    private val selectedBottleId: StateFlow<Long?>,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(TransactionManagementUiState())
    val uiState: StateFlow<TransactionManagementUiState> = _uiState.asStateFlow()
    private var transactionCollection: Job? = null

    init {
        viewModelScope.launch {
            categoryRepository.observeCategories().collect { categories ->
                _uiState.update { it.copy(categories = categories) }
            }
        }
        viewModelScope.launch {
            transactionRepository.observeTransactionTitles().collect { titles ->
                _uiState.update { it.copy(titleSuggestions = titles) }
            }
        }
        viewModelScope.launch {
            selectedBottleId.flatMapLatest { bottleId ->
                if (bottleId == null) flowOf(null) else bottleRepository.observeBottle(bottleId)
            }
                .distinctUntilChanged()
                .collect { bottle ->
                val previous = _uiState.value.bottle
                if (bottle != null && previous?.id == bottle.id &&
                    previous.yearMonth == bottle.yearMonth
                ) {
                    _uiState.update { it.copy(bottle = bottle) }
                    return@collect
                }
                transactionCollection?.cancel()
                _uiState.update {
                    it.copy(
                        bottle = bottle,
                        transactions = emptyList(),
                        isLoading = bottle != null,
                    )
                }
                if (bottle == null) {
                    _uiState.update { it.copy(isLoading = false) }
                } else {
                    transactionCollection = viewModelScope.launch {
                        transactionRepository.observeTransactions(bottle.id).collect { transactions ->
                            _uiState.update { state ->
                                if (state.bottle?.id == bottle.id) {
                                    state.copy(transactions = transactions, isLoading = false)
                                } else {
                                    state
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** Clears stale input and persistence errors as the form changes. */
    fun clearErrors() {
        _uiState.update {
            it.copy(amountError = null, inputError = null, operationError = null)
        }
    }

    /** Returns the current date clamped to the month of the open bottle. */
    fun defaultDateForOpenBottle(bottle: MonthlyBottle): LocalDate =
        defaultTransactionDate(LocalDate.now(clock), bottle.yearMonth)

    /** Converts a transaction timestamp to the device-local calendar date. */
    fun localDate(timestamp: Instant): LocalDate = timestamp.atZone(clock.zone).toLocalDate()

    /** Validates and creates or updates the selected transaction. */
    suspend fun saveTransaction(
        transactionId: Long?,
        amountInput: String,
        categoryId: Long,
        date: LocalDate,
        note: String?,
        locale: Locale,
    ): Boolean {
        val state = _uiState.value
        val bottle = state.bottle ?: return false
        if (state.isLoading || state.isSaving) return false
        if (note.isNullOrBlank()) {
            _uiState.update {
                it.copy(amountError = null, inputError = TransactionInputError.TITLE_REQUIRED, operationError = null)
            }
            return false
        }
        val existingCategoryId = state.transactions
            .firstOrNull { it.id == transactionId }
            ?.categoryId
        val parsedAmount = parseEuroAmountInput(amountInput, locale)
        val amount = when (parsedAmount) {
            is EuroAmountInputResult.Invalid -> {
                _uiState.update {
                    it.copy(amountError = parsedAmount.error, inputError = null, operationError = null)
                }
                return false
            }
            is EuroAmountInputResult.Valid -> {
                when (
                    val input = validateTransactionInput(
                        amountCents = parsedAmount.amount,
                        date = date,
                        bottleMonth = bottle.yearMonth,
                        categoryId = categoryId,
                        availableCategoryIds = state.availableCategories.map(Category::id).toSet() +
                            listOfNotNull(existingCategoryId),
                    )
                ) {
                    is TransactionInputResult.Invalid -> {
                        _uiState.update {
                            it.copy(amountError = null, inputError = input.error, operationError = null)
                        }
                        return false
                    }
                    is TransactionInputResult.Valid -> parsedAmount.amount
                }
            }
        }

        _uiState.update {
            it.copy(
                amountError = null,
                inputError = null,
                operationError = null,
                isSaving = true,
            )
        }
        return try {
            if (transactionId == null) {
                transactionRepository.createTransaction(
                    bottleId = bottle.id,
                    categoryId = categoryId,
                    amountCents = amount,
                    note = note,
                    date = date,
                )
                true
            } else {
                val updated = transactionRepository.updateTransaction(
                    transactionId = transactionId,
                    bottleId = bottle.id,
                    categoryId = categoryId,
                    amountCents = amount,
                    note = note,
                    date = date,
                )
                if (!updated) {
                    _uiState.update {
                        it.copy(operationError = TransactionManagementError.TRANSACTION_NOT_FOUND)
                    }
                }
                updated
            }
        } catch (exception: TransactionWriteException) {
            _uiState.update { it.copy(operationError = exception.toManagementError()) }
            false
        } catch (_: SQLiteException) {
            _uiState.update { it.copy(operationError = TransactionManagementError.STORAGE) }
            false
        } finally {
            _uiState.update { it.copy(isSaving = false) }
        }
    }

    /** Deletes a transaction after the UI has obtained explicit confirmation. */
    suspend fun deleteTransaction(transactionId: Long): Boolean {
        if (_uiState.value.isSaving) return false
        _uiState.update { it.copy(operationError = null, isSaving = true) }
        return try {
            val deleted = transactionRepository.deleteTransaction(transactionId)
            if (!deleted) {
                _uiState.update {
                    it.copy(operationError = TransactionManagementError.TRANSACTION_NOT_FOUND)
                }
            }
            deleted
        } catch (exception: TransactionWriteException) {
            _uiState.update { it.copy(operationError = exception.toManagementError()) }
            false
        } catch (_: SQLiteException) {
            _uiState.update { it.copy(operationError = TransactionManagementError.STORAGE) }
            false
        } finally {
            _uiState.update { it.copy(isSaving = false) }
        }
    }

    /** Creates this ViewModel with transaction, category, and bottle repositories. */
    class Factory(
        private val transactionRepository: TransactionRepository,
        private val categoryRepository: CategoryRepository,
        private val bottleRepository: MonthlyBottleRepository,
        private val selectedBottleId: StateFlow<Long?>,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(TransactionManagementViewModel::class.java))
            return TransactionManagementViewModel(
                transactionRepository = transactionRepository,
                categoryRepository = categoryRepository,
                bottleRepository = bottleRepository,
                selectedBottleId = selectedBottleId,
            ) as T
        }
    }
}

private fun TransactionWriteException.toManagementError() = when (error) {
    TransactionWriteError.TITLE_REQUIRED -> TransactionManagementError.TITLE_REQUIRED
    TransactionWriteError.BOTTLE_NOT_OPEN -> TransactionManagementError.BOTTLE_NOT_OPEN
    TransactionWriteError.CATEGORY_UNAVAILABLE -> TransactionManagementError.CATEGORY_UNAVAILABLE
    TransactionWriteError.DATE_OUTSIDE_BOTTLE_MONTH ->
        TransactionManagementError.DATE_OUTSIDE_BOTTLE_MONTH
}
