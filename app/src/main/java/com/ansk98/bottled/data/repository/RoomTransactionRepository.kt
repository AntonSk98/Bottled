package com.ansk98.bottled.data.repository

import com.ansk98.bottled.data.local.dao.TransactionDao
import com.ansk98.bottled.data.local.entity.TransactionEntity
import com.ansk98.bottled.domain.model.BottleCategorySpending
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.ExpenseTransaction
import com.ansk98.bottled.domain.repository.TransactionRepository
import com.ansk98.bottled.domain.repository.TransactionWriteError
import com.ansk98.bottled.domain.repository.TransactionWriteException
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed transaction repository that enforces open-bottle date bounds. */
class RoomTransactionRepository(
    private val dao: TransactionDao,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : TransactionRepository {
    override fun observeBottleCategorySpending(): Flow<Map<Long, List<BottleCategorySpending>>> =
        dao.observeBottleCategoryTransactions().map { transactions ->
            transactions.groupBy { it.bottleId }.mapValues { (_, bottleTransactions) ->
                bottleTransactions.groupBy { it.categoryId }.map { (categoryId, categoryTransactions) ->
                    val first = categoryTransactions.first()
                    val totalCents = categoryTransactions.fold(0L) { total, transaction ->
                        if (Long.MAX_VALUE - total < transaction.amountCents) {
                            Long.MAX_VALUE
                        } else {
                            total + transaction.amountCents
                        }
                    }
                    BottleCategorySpending(
                        categoryId = categoryId,
                        name = first.name,
                        colorHex = first.colorHex,
                        spendingCents = EuroCents(totalCents),
                    )
                }
            }
        }

    override fun observeTransactions(bottleId: Long): Flow<List<ExpenseTransaction>> =
        dao.observeTransactions(bottleId).map { transactions ->
            transactions.map { transaction -> transaction.toDomain() }
        }

    override fun observeTransactionTitles(): Flow<List<String>> =
        dao.observeTransactionTitles()

    override suspend fun createTransaction(
        bottleId: Long,
        categoryId: Long,
        amountCents: EuroCents,
        note: String?,
        date: LocalDate,
    ): ExpenseTransaction {
        requirePositive(amountCents)
        val timestamp = timestampForOpenBottle(bottleId, date)
        val entity = TransactionEntity(
            bottleId = bottleId,
            categoryId = categoryId,
            amountCents = amountCents.cents,
            note = note.requireTitle(),
            timestampEpochMillis = timestamp,
        )
        return entity.toDomain(dao.insertIfAllowed(entity))
    }

    override suspend fun updateTransaction(
        transactionId: Long,
        bottleId: Long,
        categoryId: Long,
        amountCents: EuroCents,
        note: String?,
        date: LocalDate,
    ): Boolean {
        requirePositive(amountCents)
        val timestamp = timestampForOpenBottle(bottleId, date)
        return dao.updateIfAllowed(
            TransactionEntity(
                id = transactionId,
                bottleId = bottleId,
                categoryId = categoryId,
                amountCents = amountCents.cents,
                note = note.requireTitle(),
                timestampEpochMillis = timestamp,
            ),
        )
    }

    override suspend fun deleteTransaction(transactionId: Long): Boolean =
        dao.deleteIfAllowed(transactionId)

    private suspend fun timestampForOpenBottle(bottleId: Long, date: LocalDate): Long {
        val bottle = dao.getOpenBottle(bottleId)
        if (bottle == null) {
            throw TransactionWriteException(TransactionWriteError.BOTTLE_NOT_OPEN)
        }
        if (YearMonth.from(date) != YearMonth.parse(bottle.yearMonth)) {
            throw TransactionWriteException(TransactionWriteError.DATE_OUTSIDE_BOTTLE_MONTH)
        }
        return date.atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    private fun requirePositive(amountCents: EuroCents) {
        require(amountCents.cents > 0) { "Transaction amount must be positive." }
    }

    private fun String?.requireTitle(): String =
        this?.trim()?.takeIf(String::isNotEmpty)
            ?: throw TransactionWriteException(TransactionWriteError.TITLE_REQUIRED)

    private fun TransactionEntity.toDomain(id: Long = this.id) = ExpenseTransaction(
        id = id,
        bottleId = bottleId,
        categoryId = categoryId,
        amountCents = EuroCents(amountCents),
        note = note,
        timestamp = java.time.Instant.ofEpochMilli(timestampEpochMillis),
        isFromTemplate = isFromTemplate,
    )
}
