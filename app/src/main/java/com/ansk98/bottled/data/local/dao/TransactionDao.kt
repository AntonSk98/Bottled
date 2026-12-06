package com.ansk98.bottled.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.ansk98.bottled.data.local.entity.BottleCategoryTransactionEntity
import com.ansk98.bottled.data.local.entity.TransactionEntity
import com.ansk98.bottled.domain.repository.TransactionWriteError
import com.ansk98.bottled.domain.repository.TransactionWriteException
import kotlinx.coroutines.flow.Flow

/** Database operations for transactions, guarded by their bottle and category state. */
@Dao
interface TransactionDao {
    /** Emits categorized transactions across all bottles in display order. */
    @Query(
        "SELECT t.bottleId, c.id AS categoryId, c.name, c.colorHex, c.isArchived, " +
            "t.amountCents FROM transactions t " +
            "JOIN categories c ON c.id = t.categoryId " +
            "ORDER BY t.bottleId ASC, c.isArchived ASC, c.name COLLATE NOCASE ASC, " +
            "c.id ASC, t.id ASC",
    )
    fun observeBottleCategoryTransactions(): Flow<List<BottleCategoryTransactionEntity>>

    /** Emits a bottle's transactions newest first. */
    @Query(
        "SELECT * FROM transactions WHERE bottleId = :bottleId " +
            "ORDER BY timestampEpochMillis DESC, id DESC",
    )
    fun observeTransactions(bottleId: Long): Flow<List<TransactionEntity>>

    /** Returns the requested bottle only while it is unsealed. */
    @Query(
        "SELECT * FROM monthly_bottles " +
            "WHERE id = :bottleId AND openSlot = 1 AND isSealed = 0 LIMIT 1",
    )
    suspend fun getOpenBottle(bottleId: Long): com.ansk98.bottled.data.local.entity.MonthlyBottleEntity?

    /** Changes one empty bottle's month only when the target month is unused. */
    @Transaction
    suspend fun updateBottleYearMonthIfEmpty(bottleId: Long, yearMonth: String): Boolean {
        if (!isBottleOpen(bottleId)) return false
        if (getBottleYearMonth(bottleId) == yearMonth) return true
        if (hasTransactionsForBottle(bottleId) || monthExists(yearMonth)) return false
        return updateBottleYearMonth(bottleId, yearMonth) > 0
    }

    /** Inserts a transaction only while its bottle and category remain writable. */
    @Transaction
    suspend fun insertIfAllowed(transaction: TransactionEntity): Long {
        require(transaction.amountCents > 0) { "Transaction amount must be positive." }
        if (!isBottleOpen(transaction.bottleId)) {
            throw TransactionWriteException(TransactionWriteError.BOTTLE_NOT_OPEN)
        }
        if (!isCategoryAvailable(transaction.categoryId)) {
            throw TransactionWriteException(TransactionWriteError.CATEGORY_UNAVAILABLE)
        }
        return insert(transaction)
    }

    /** Updates a transaction only while its original bottle and selected category are writable. */
    @Transaction
    suspend fun updateIfAllowed(transaction: TransactionEntity): Boolean {
        require(transaction.amountCents > 0) { "Transaction amount must be positive." }
        if (!transactionExists(transaction.id)) return false
        if (!isTransactionInOpenBottle(transaction.id, transaction.bottleId)) {
            throw TransactionWriteException(TransactionWriteError.BOTTLE_NOT_OPEN)
        }
        if (!isCategoryAvailable(transaction.categoryId) &&
            !hasCategory(transaction.id, transaction.categoryId)
        ) {
            throw TransactionWriteException(TransactionWriteError.CATEGORY_UNAVAILABLE)
        }
        return update(
            transactionId = transaction.id,
            categoryId = transaction.categoryId,
            amountCents = transaction.amountCents,
            note = transaction.note,
            timestampEpochMillis = transaction.timestampEpochMillis,
        ) > 0
    }

    /** Deletes a transaction only while its bottle is still open. */
    @Transaction
    suspend fun deleteIfAllowed(transactionId: Long): Boolean {
        if (!transactionExists(transactionId)) return false
        if (!isTransactionInOpenBottle(transactionId)) {
            throw TransactionWriteException(TransactionWriteError.BOTTLE_NOT_OPEN)
        }
        return delete(transactionId) > 0
    }

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity): Long

    @Query(
        "UPDATE transactions SET categoryId = :categoryId, amountCents = :amountCents, " +
            "note = :note, timestampEpochMillis = :timestampEpochMillis " +
            "WHERE id = :transactionId",
    )
    suspend fun update(
        transactionId: Long,
        categoryId: Long,
        amountCents: Long,
        note: String?,
        timestampEpochMillis: Long,
    ): Int

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    suspend fun delete(transactionId: Long): Int

    @Query(
        "SELECT EXISTS(SELECT 1 FROM monthly_bottles " +
            "WHERE id = :bottleId AND openSlot = 1 AND isSealed = 0)",
    )
    suspend fun isBottleOpen(bottleId: Long): Boolean

    @Query(
        "SELECT EXISTS(SELECT 1 FROM transactions t JOIN monthly_bottles b ON b.id = t.bottleId " +
            "WHERE t.id = :transactionId AND b.openSlot = 1 AND b.isSealed = 0)",
    )
    suspend fun isTransactionInOpenBottle(transactionId: Long): Boolean

    @Query(
        "SELECT EXISTS(SELECT 1 FROM transactions t JOIN monthly_bottles b ON b.id = t.bottleId " +
            "WHERE t.id = :transactionId AND t.bottleId = :bottleId " +
            "AND b.openSlot = 1 AND b.isSealed = 0)",
    )
    suspend fun isTransactionInOpenBottle(transactionId: Long, bottleId: Long): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM categories WHERE id = :categoryId AND isArchived = 0)")
    suspend fun isCategoryAvailable(categoryId: Long): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE id = :transactionId AND categoryId = :categoryId)")
    suspend fun hasCategory(transactionId: Long, categoryId: Long): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE id = :transactionId)")
    suspend fun transactionExists(transactionId: Long): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE bottleId = :bottleId)")
    suspend fun hasTransactionsForBottle(bottleId: Long): Boolean

    @Query(
        "SELECT yearMonth FROM monthly_bottles WHERE id = :bottleId LIMIT 1",
    )
    suspend fun getBottleYearMonth(bottleId: Long): String?

    @Query("SELECT EXISTS(SELECT 1 FROM monthly_bottles WHERE yearMonth = :yearMonth)")
    suspend fun monthExists(yearMonth: String): Boolean

    @Query(
        "UPDATE monthly_bottles SET yearMonth = :yearMonth " +
            "WHERE id = :bottleId AND openSlot = 1 AND isSealed = 0",
    )
    suspend fun updateBottleYearMonth(bottleId: Long, yearMonth: String): Int
}
