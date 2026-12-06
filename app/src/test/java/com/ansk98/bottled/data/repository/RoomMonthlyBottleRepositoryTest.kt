package com.ansk98.bottled.data.repository

import androidx.room.Room
import com.ansk98.bottled.data.local.BottledDatabase
import com.ansk98.bottled.data.local.entity.CategoryEntity
import com.ansk98.bottled.data.local.entity.TransactionEntity
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.repository.BottleMonthAlreadyExistsException
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomMonthlyBottleRepositoryTest {
    private lateinit var database: BottledDatabase
    private lateinit var repository: RoomMonthlyBottleRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            BottledDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = RoomMonthlyBottleRepository(database.monthlyBottleDao(), database.transactionDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createOpenBottle_persistsAndEmitsDomainBottle() = runBlocking {
        val expectedMonth = YearMonth.of(2026, 12)

        val created = repository.createOpenBottle(expectedMonth, EuroCents(25_000))
        val observed = repository.observeBottle(created.id).first()

        assertEquals(expectedMonth, created.yearMonth)
        assertEquals(EuroCents(25_000), created.totalCapacityCents)
        assertEquals(created, observed)
    }

    @Test
    fun createOpenBottle_rejectsNegativeCapacity() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(-1))
            }
        }
    }

    @Test
    fun createOpenBottle_rejectsDuplicateMonthButAllowsMultipleOpenBottles() = runBlocking {
        val month = YearMonth.of(2026, 12)
        val first = repository.createOpenBottle(month, EuroCents(10_000))
        val second = repository.createOpenBottle(YearMonth.of(2027, 1), EuroCents(15_000))

        assertNotEquals(first.id, second.id)
        assertEquals(2, repository.observeBottles().first().size)
        assertThrows(BottleMonthAlreadyExistsException::class.java) {
            runBlocking { repository.createOpenBottle(month, EuroCents(20_000)) }
        }
        Unit
    }

    @Test
    fun updateBottleCapacity_persistsOnlyForAnOpenBottle() = runBlocking {
        val bottle = repository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(10_000))

        assertTrue(repository.updateBottleCapacity(bottle.id, EuroCents(8_500)))
        assertEquals(EuroCents(8_500), repository.observeBottle(bottle.id).first()?.totalCapacityCents)
        assertFalse(repository.updateBottleCapacity(-1, EuroCents(8_500)))
    }

    @Test
    fun updateBottleYearMonth_requiresEmptyBottleAndUnusedMonth() = runBlocking {
        val originalMonth = YearMonth.of(2026, 12)
        val firstBottle = repository.createOpenBottle(originalMonth, EuroCents(10_000))
        val otherBottle = repository.createOpenBottle(YearMonth.of(2027, 1), EuroCents(10_000))
        val selectedMonth = YearMonth.of(2027, 2)

        assertTrue(repository.updateBottleYearMonth(firstBottle.id, selectedMonth))
        assertEquals(selectedMonth, repository.observeBottle(firstBottle.id).first()?.yearMonth)
        assertFalse(repository.updateBottleYearMonth(firstBottle.id, otherBottle.yearMonth))

        val categoryId = database.categoryDao().insert(
            CategoryEntity(name = "Food", colorHex = "#AABBCC"),
        )
        database.transactionDao().insert(
            TransactionEntity(
                bottleId = firstBottle.id,
                categoryId = categoryId,
                amountCents = 1_000,
                note = "Lunch",
                timestampEpochMillis = 1_800_000_000_000,
            ),
        )

        assertFalse(repository.updateBottleYearMonth(firstBottle.id, YearMonth.of(2027, 3)))
        assertEquals(selectedMonth, repository.observeBottle(firstBottle.id).first()?.yearMonth)
    }

    @Test
    fun sealBottle_selectsExistingCurrentMonthInsteadOfCreatingDuplicate() = runBlocking {
        val original = repository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(25_000))
        val current = repository.createOpenBottle(YearMonth.of(2027, 1), EuroCents(18_000))

        val selected = repository.sealBottleAndEnsureCurrentMonth(original.id, current.yearMonth)

        assertEquals(current, selected)
        assertEquals(2, repository.observeBottles().first().size)
        assertEquals(true, repository.observeBottle(original.id).first()?.isSealed)
    }

    @Test
    fun sealBottle_createsCurrentMonthBottleOnlyWhenAbsent() = runBlocking {
        val original = repository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(25_000))
        val currentMonth = YearMonth.of(2027, 1)

        val selected = repository.sealBottleAndEnsureCurrentMonth(original.id, currentMonth)

        assertEquals(currentMonth, selected?.yearMonth)
        assertEquals(EuroCents(25_000), selected?.totalCapacityCents)
        assertNotEquals(original.id, selected?.id)
        assertEquals(2, repository.observeBottles().first().size)
        assertEquals(true, repository.observeBottle(original.id).first()?.isSealed)
    }

    @Test
    fun unsealBottle_preservesTransactionsAndAllowsMultipleOpenBottles() = runBlocking {
        val original = repository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(25_000))
        val categoryId = database.categoryDao().insert(
            CategoryEntity(name = "Food", colorHex = "#AABBCC"),
        )
        val transactionId = database.transactionDao().insert(
            TransactionEntity(
                bottleId = original.id,
                categoryId = categoryId,
                amountCents = 1_000,
                note = "Lunch",
                timestampEpochMillis = 1_798_761_600_000,
            ),
        )
        val currentMonth = YearMonth.of(2027, 1)
        val replacement = repository.sealBottleAndEnsureCurrentMonth(original.id, currentMonth)
        assertNotNull(replacement)

        val unsealed = repository.findBottleForMonth(original.yearMonth)
        assertTrue(repository.unsealBottle(requireNotNull(unsealed).id))

        assertFalse(repository.observeBottle(original.id).first()?.isSealed ?: true)
        assertEquals(
            transactionId,
            database.transactionDao().observeTransactions(original.id).first().single().id,
        )
        assertEquals(2, repository.observeBottles().first().count { !it.isSealed })
    }

    @Test
    fun createAnotherMonth_preservesSealedBottleAndItsTransactions() = runBlocking {
        val december = repository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(25_000))
        val categoryId = database.categoryDao().insert(
            CategoryEntity(name = "Food", colorHex = "#AABBCC"),
        )
        val transactionId = database.transactionDao().insert(
            TransactionEntity(
                bottleId = december.id,
                categoryId = categoryId,
                amountCents = 1_000,
                note = "Lunch",
                timestampEpochMillis = 1_798_761_600_000,
            ),
        )
        repository.sealBottleAndEnsureCurrentMonth(december.id, december.yearMonth)

        val november = repository.createOpenBottle(YearMonth.of(2026, 11), december.totalCapacityCents)

        assertTrue(requireNotNull(repository.observeBottle(december.id).first()).isSealed)
        assertEquals(transactionId, database.transactionDao().observeTransactions(december.id).first().single().id)
        assertEquals(emptyList<TransactionEntity>(), database.transactionDao().observeTransactions(november.id).first())
        assertEquals(december.totalCapacityCents, november.totalCapacityCents)
        assertEquals(2, repository.observeBottles().first().size)
    }

    @Test
    fun sealBottle_returnsNullWhenRequestedBottleIsNotOpen() = runBlocking {
        assertNull(
            repository.sealBottleAndEnsureCurrentMonth(
                bottleId = -1,
                currentMonth = YearMonth.of(2027, 1),
            ),
        )
    }

    @Test
    fun deleteOpenBottle_removesOnlyItsTransactionsAndKeepsCategories() = runBlocking {
        val deleted = repository.createOpenBottle(YearMonth.of(2026, 11), EuroCents(10_000))
        val kept = repository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(20_000))
        val categoryId = database.categoryDao().insert(CategoryEntity(name = "Food", colorHex = "#AABBCC"))
        val expense = TransactionEntity(
            bottleId = deleted.id,
            categoryId = categoryId,
            amountCents = 1_000,
            note = "Lunch",
            timestampEpochMillis = 1_800_000_000_000,
        )
        database.transactionDao().insert(expense)
        val keptExpenseId = database.transactionDao().insert(expense.copy(bottleId = kept.id))

        assertTrue(repository.deleteOpenBottle(deleted.id))

        assertNull(repository.observeBottle(deleted.id).first())
        assertTrue(database.transactionDao().observeTransactions(deleted.id).first().isEmpty())
        assertEquals(keptExpenseId, database.transactionDao().observeTransactions(kept.id).first().single().id)
        assertEquals(categoryId, database.categoryDao().observeCategories().first().single().id)
        assertEquals(listOf(kept), repository.observeBottles().first())
        assertFalse(repository.deleteOpenBottle(deleted.id))
    }

    @Test
    fun deleteOpenBottle_rejectsSealedBottleAndRetainsExpenses() = runBlocking {
        val bottle = repository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(10_000))
        val categoryId = database.categoryDao().insert(CategoryEntity(name = "Food", colorHex = "#AABBCC"))
        database.transactionDao().insert(
            TransactionEntity(
                bottleId = bottle.id,
                categoryId = categoryId,
                amountCents = 100,
                note = "Lunch",
                timestampEpochMillis = 1_800_000_000_000,
            ),
        )
        repository.sealBottleAndEnsureCurrentMonth(bottle.id, bottle.yearMonth)

        assertFalse(repository.deleteOpenBottle(bottle.id))
        assertTrue(requireNotNull(repository.observeBottle(bottle.id).first()).isSealed)
        assertEquals(1, database.transactionDao().observeTransactions(bottle.id).first().size)
        assertFalse(repository.deleteOpenBottle(-1))
    }
}
