package com.ansk98.bottled.domain.repository

import com.ansk98.bottled.domain.model.BottleCategorySpending
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.ExpenseTransaction
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** Recoverable reason a transaction write was rejected by current bottle or category state. */
enum class TransactionWriteError {
    TITLE_REQUIRED,
    BOTTLE_NOT_OPEN,
    CATEGORY_UNAVAILABLE,
    DATE_OUTSIDE_BOTTLE_MONTH,
}

/** Indicates that a transaction write no longer satisfies an open-bottle invariant. */
class TransactionWriteException(val error: TransactionWriteError) :
    IllegalStateException("Transaction write rejected: $error")

/** Provides access to transactions belonging to monthly bottles. */
interface TransactionRepository {
    /** Emits category totals for every bottle. */
    fun observeBottleCategorySpending(): Flow<Map<Long, List<BottleCategorySpending>>>

    /** Emits a bottle's transactions newest first. */
    fun observeTransactions(bottleId: Long): Flow<List<ExpenseTransaction>>

    /** Emits distinct non-empty titles used by transactions across all bottles. */
    fun observeTransactionTitles(): Flow<List<String>>

    /** Adds a positive expense with a non-blank title to an open bottle and category. */
    suspend fun createTransaction(
        bottleId: Long,
        categoryId: Long,
        amountCents: EuroCents,
        note: String?,
        date: LocalDate,
    ): ExpenseTransaction

    /** Updates an existing transaction while its bottle remains open. */
    suspend fun updateTransaction(
        transactionId: Long,
        bottleId: Long,
        categoryId: Long,
        amountCents: EuroCents,
        note: String?,
        date: LocalDate,
    ): Boolean

    /** Deletes a transaction while its bottle remains open. */
    suspend fun deleteTransaction(transactionId: Long): Boolean
}
