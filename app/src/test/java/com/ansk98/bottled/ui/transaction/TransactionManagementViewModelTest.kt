package com.ansk98.bottled.ui.transaction

import androidx.lifecycle.ViewModelStore
import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.BottleCategorySpending
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.ExpenseTransaction
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.model.TransactionInputError
import com.ansk98.bottled.domain.repository.CategoryRepository
import com.ansk98.bottled.domain.repository.MonthlyBottleRepository
import com.ansk98.bottled.domain.repository.TransactionRepository
import com.ansk98.bottled.domain.repository.TransactionWriteError
import com.ansk98.bottled.domain.repository.TransactionWriteException
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionManagementViewModelTest {
    @Test
    fun save_requiresTitleBeforeWritingAndDeleteFailureIsReported() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val bottle = MonthlyBottle(1, YearMonth.of(2026, 12), EuroCents(10_000), false)
            val category = Category(2, "Food", "#FF0000", null, false)
            val transactions = FakeTransactions()
            val viewModel = TransactionManagementViewModel(
                transactions,
                FakeCategories(category),
                FakeBottle(bottle),
                MutableStateFlow(bottle.id),
            )
            store.put("transactions", viewModel)
            runCurrent()

            assertFalse(viewModel.saveTransaction(null, "1.00", category.id, bottle.yearMonth.atDay(1), "  ", Locale.US))
            assertEquals(TransactionInputError.TITLE_REQUIRED, viewModel.uiState.value.inputError)
            assertEquals(0, transactions.writes)

            assertTrue(viewModel.saveTransaction(null, "1.00", category.id, bottle.yearMonth.atDay(1), "Lunch", Locale.US))
            assertEquals(1, transactions.writes)
            assertFalse(viewModel.deleteTransaction(1))
            assertEquals(TransactionManagementError.BOTTLE_NOT_OPEN, viewModel.uiState.value.operationError)
            assertFalse(viewModel.uiState.value.isSaving)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun edit_preservesExistingArchivedCategory() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val bottle = MonthlyBottle(1, YearMonth.of(2026, 12), EuroCents(10_000), false)
            val category = Category(2, "Food", "#FF0000", null, true)
            val date = bottle.yearMonth.atDay(1)
            val transaction = ExpenseTransaction(3, bottle.id, category.id, EuroCents(100), null,
                date.atStartOfDay(java.time.ZoneOffset.UTC).toInstant())
            val transactions = FakeTransactions(listOf(transaction))
            val viewModel = TransactionManagementViewModel(
                transactions,
                FakeCategories(category),
                FakeBottle(bottle),
                MutableStateFlow(bottle.id),
            )
            store.put("transactions", viewModel)
            runCurrent()

            assertTrue(viewModel.saveTransaction(transaction.id, "2.00", category.id, date, "Meal", Locale.US))
            assertEquals(1, transactions.writes)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun selectedBottleSealStateChanges_withoutLosingTransactions() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val bottle = MonthlyBottle(1, YearMonth.of(2026, 12), EuroCents(10_000), false)
            val category = Category(2, "Food", "#FF0000", null, false)
            val transaction = ExpenseTransaction(
                3, bottle.id, category.id, EuroCents(100), "Lunch",
                bottle.yearMonth.atDay(1).atStartOfDay(java.time.ZoneOffset.UTC).toInstant(),
            )
            val bottleRepository = FakeBottle(bottle)
            val viewModel = TransactionManagementViewModel(
                FakeTransactions(listOf(transaction)),
                FakeCategories(category),
                bottleRepository,
                MutableStateFlow(bottle.id),
            )
            store.put("transactions", viewModel)
            runCurrent()

            bottleRepository.bottleFlow.value = bottle.copy(isSealed = true)
            runCurrent()
            assertTrue(requireNotNull(viewModel.uiState.value.bottle).isSealed)
            assertEquals(listOf(transaction), viewModel.uiState.value.transactions)
            assertFalse(viewModel.uiState.value.isLoading)

            bottleRepository.bottleFlow.value = bottle
            runCurrent()
            assertFalse(requireNotNull(viewModel.uiState.value.bottle).isSealed)
            assertEquals(listOf(transaction), viewModel.uiState.value.transactions)
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    private class FakeTransactions(
        private val initialTransactions: List<ExpenseTransaction> = emptyList(),
    ) : TransactionRepository {
        var writes = 0
        override fun observeBottleCategorySpending() = flowOf(emptyMap<Long, List<BottleCategorySpending>>())
        override fun observeTransactions(bottleId: Long) = flowOf(initialTransactions)
        override suspend fun createTransaction(
            bottleId: Long, categoryId: Long, amountCents: EuroCents, note: String?, date: LocalDate,
        ): ExpenseTransaction {
            writes++
            return ExpenseTransaction(1, bottleId, categoryId, amountCents, note, date.atStartOfDay(java.time.ZoneOffset.UTC).toInstant())
        }
        override suspend fun updateTransaction(
            transactionId: Long, bottleId: Long, categoryId: Long, amountCents: EuroCents,
            note: String?, date: LocalDate,
        ): Boolean {
            writes++
            return true
        }
        override suspend fun deleteTransaction(transactionId: Long): Boolean =
            throw TransactionWriteException(TransactionWriteError.BOTTLE_NOT_OPEN)
    }

    private class FakeCategories(private val category: Category) : CategoryRepository {
        override fun observeCategories() = flowOf(listOf(category))
        override fun observeAvailableCategories() = flowOf(listOf(category))
        override suspend fun createCategory(name: String, colorHex: String): Category = error("Unexpected create")
        override suspend fun updateCategory(categoryId: Long, name: String, colorHex: String): Boolean = error("Unexpected update")
        override suspend fun archiveCategory(categoryId: Long): Boolean = error("Unexpected archive")
        override suspend fun restoreCategory(categoryId: Long): Boolean = error("Unexpected restore")
        override suspend fun checkDeletion(categoryId: Long): com.ansk98.bottled.domain.repository.CategoryDeletionResult = error("Unexpected check")
        override suspend fun deleteArchivedCategory(categoryId: Long): com.ansk98.bottled.domain.repository.CategoryDeletionResult = error("Unexpected delete")
    }

    private class FakeBottle(bottle: MonthlyBottle) : MonthlyBottleRepository {
        val bottleFlow = MutableStateFlow(bottle)
        override fun observeBottles() = bottleFlow.map { listOf(it) }
        override fun observeBottle(bottleId: Long) = bottleFlow.map { it.takeIf { bottle -> bottle.id == bottleId } }
        override suspend fun findBottleForMonth(yearMonth: YearMonth) =
            bottleFlow.value.takeIf { it.yearMonth == yearMonth }
        override suspend fun createOpenBottle(yearMonth: YearMonth, totalCapacityCents: EuroCents): MonthlyBottle =
            error("Unexpected create")
        override suspend fun updateBottleYearMonth(bottleId: Long, yearMonth: YearMonth): Boolean =
            error("Unexpected month update")
        override suspend fun sealBottleAndEnsureCurrentMonth(
            bottleId: Long,
            currentMonth: YearMonth,
        ): MonthlyBottle? =
            error("Unexpected seal")
        override suspend fun unsealBottle(bottleId: Long): Boolean =
            error("Unexpected unseal")
        override suspend fun deleteBottle(bottleId: Long): Boolean =
            error("Unexpected delete")
        override suspend fun updateBottleCapacity(
            bottleId: Long,
            totalCapacityCents: EuroCents,
        ): Boolean =
            error("Unexpected update")
    }
}
