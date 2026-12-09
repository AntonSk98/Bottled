package com.ansk98.bottled.ui.bottle

import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.ExpenseTransaction
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionPopupDialogTest {
    @Test
    fun latestDateUsesRemainingExpensesRegardlessOfOrder() {
        val older = ExpenseTransaction(1, 1, 1, EuroCents(100), "Older", Instant.parse("2026-11-02T12:00:00Z"))
        val newer = older.copy(id = 2, timestamp = Instant.parse("2026-11-15T12:00:00Z"))

        assertEquals(newer.timestamp, latestTransactionTimestamp(listOf(newer, older)))
        assertEquals(older.timestamp, latestTransactionTimestamp(listOf(older)))
        assertNull(latestTransactionTimestamp(emptyList()))
    }

    @Test
    fun reassigningLastTransactionRemovesSourceCategory() {
        val source = Category(1, "Food", "#FF0000", null, false)
        val target = Category(2, "Travel", "#0000FF", null, false)
        val transaction = ExpenseTransaction(
            id = 10,
            bottleId = 20,
            categoryId = target.id,
            amountCents = EuroCents(500),
            note = "Train",
            timestamp = Instant.EPOCH,
        )

        val groups = buildTransactionPopupGroups(
            categories = listOf(source, target),
            transactions = listOf(transaction),
            unknownCategoryName = "Unknown",
        )

        assertEquals(listOf(target.id), groups.map(TransactionPopupGroup::categoryId))
    }

    @Test
    fun deletingLastTransactionLeavesCategoryListEmpty() {
        val category = Category(1, "Food", "#FF0000", null, false)

        val groups = buildTransactionPopupGroups(
            categories = listOf(category),
            transactions = emptyList(),
            unknownCategoryName = "Unknown",
        )

        assertTrue(groups.isEmpty())
    }
}
