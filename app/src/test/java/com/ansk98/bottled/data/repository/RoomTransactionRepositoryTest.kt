package com.ansk98.bottled.data.repository

import androidx.room.Room
import com.ansk98.bottled.data.local.BottledDatabase
import com.ansk98.bottled.domain.model.BottleCategorySpending
import com.ansk98.bottled.domain.model.CategoryColor
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.repository.TransactionWriteError
import com.ansk98.bottled.domain.repository.TransactionWriteException
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class RoomTransactionRepositoryTest {
    private lateinit var database: BottledDatabase
    private lateinit var bottleRepository: RoomMonthlyBottleRepository
    private lateinit var categoryRepository: RoomCategoryRepository
    private lateinit var repository: RoomTransactionRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            BottledDatabase::class.java,
        ).allowMainThreadQueries().build()
        bottleRepository = RoomMonthlyBottleRepository(
            database.monthlyBottleDao(),
            database.transactionDao(),
        )
        categoryRepository = RoomCategoryRepository(database.categoryDao())
        repository = RoomTransactionRepository(
            database.transactionDao(),
            ZoneId.of("America/Los_Angeles"),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createTransaction_persistsCentsDateAndNormalizedTitle() = runBlocking {
        val bottle = bottleRepository.createOpenBottle(
            YearMonth.of(2026, 3),
            EuroCents(25_000),
        )
        val category = categoryRepository.createCategory("Food", CategoryColor.CORAL.hex)

        val created = repository.createTransaction(
            bottleId = bottle.id,
            categoryId = category.id,
            amountCents = EuroCents(1_234),
            note = "  Lunch  ",
            date = LocalDate.of(2026, 3, 8),
        )

        assertEquals(EuroCents(1_234), created.amountCents)
        assertEquals("Lunch", created.note)
        assertEquals(LocalDate.of(2026, 3, 8), created.timestamp.atZone(ZoneId.of("America/Los_Angeles")).toLocalDate())
        assertEquals(created, repository.observeTransactions(bottle.id).first().single())
    }

    @Test
    fun observeBottleCategorySpending_groupsAcrossBottles() = runBlocking {
        val january = bottleRepository.createOpenBottle(YearMonth.of(2026, 1), EuroCents(1_000))
        val february = bottleRepository.createOpenBottle(YearMonth.of(2026, 2), EuroCents(1_000))
        val food = categoryRepository.createCategory("Food", CategoryColor.CORAL.hex)
        val travel = categoryRepository.createCategory("Travel", CategoryColor.BLUE.hex)
        repository.createTransaction(january.id, food.id, EuroCents(300), "Lunch", LocalDate.of(2026, 1, 1))
        repository.createTransaction(january.id, food.id, EuroCents(500), "Dinner", LocalDate.of(2026, 1, 2))
        repository.createTransaction(january.id, travel.id, EuroCents(100), "Bus", LocalDate.of(2026, 1, 3))
        repository.createTransaction(february.id, food.id, EuroCents(50), "Coffee", LocalDate.of(2026, 2, 1))

        val totals = repository.observeBottleCategorySpending().first()

        assertEquals(
            listOf(
                BottleCategorySpending(food.id, "Food", CategoryColor.CORAL.hex, EuroCents(800)),
                BottleCategorySpending(travel.id, "Travel", CategoryColor.BLUE.hex, EuroCents(100)),
            ),
            totals[january.id],
        )
        assertEquals(
            listOf(
                BottleCategorySpending(food.id, "Food", CategoryColor.CORAL.hex, EuroCents(50)),
            ),
            totals[february.id],
        )
    }

    @Test
    fun observeTransactionTitles_emitsDistinctTitlesAcrossBottles() = runBlocking {
        val january = bottleRepository.createOpenBottle(YearMonth.of(2026, 1), EuroCents(1_000))
        val february = bottleRepository.createOpenBottle(YearMonth.of(2026, 2), EuroCents(1_000))
        val food = categoryRepository.createCategory("Food", CategoryColor.CORAL.hex)
        repository.createTransaction(january.id, food.id, EuroCents(300), "Edeka", LocalDate.of(2026, 1, 1))
        repository.createTransaction(january.id, food.id, EuroCents(500), "Restaurant PL", LocalDate.of(2026, 1, 2))
        repository.createTransaction(february.id, food.id, EuroCents(100), "Edeka", LocalDate.of(2026, 2, 1))

        assertEquals(
            listOf("Edeka", "Restaurant PL"),
            repository.observeTransactionTitles().first(),
        )
    }

    @Test
    fun createTransaction_rejectsNonPositiveAmountsAndDatesOutsideBottleMonth() = runBlocking {
        val bottle = bottleRepository.createOpenBottle(
            YearMonth.of(2026, 12),
            EuroCents(25_000),
        )
        val category = categoryRepository.createCategory("Food", CategoryColor.CORAL.hex)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.createTransaction(
                    bottle.id,
                    category.id,
                    EuroCents(0),
                    "Lunch",
                    LocalDate.of(2026, 12, 1),
                )
            }
        }
        val exception = assertThrows(TransactionWriteException::class.java) {
            runBlocking {
                repository.createTransaction(
                    bottle.id,
                    category.id,
                    EuroCents(100),
                    null,
                    LocalDate.of(2027, 1, 1),
                )
            }
        }

        assertEquals(TransactionWriteError.DATE_OUTSIDE_BOTTLE_MONTH, exception.error)
        assertTrue(repository.observeTransactions(bottle.id).first().isEmpty())
    }

    @Test
    fun createTransaction_rejectsDeletedCategory() = runBlocking {
        val bottle = bottleRepository.createOpenBottle(
            YearMonth.of(2026, 12),
            EuroCents(25_000),
        )
        val category = categoryRepository.createCategory("Food", CategoryColor.CORAL.hex)
        categoryRepository.deleteCategory(category.id)

        val exception = assertThrows(TransactionWriteException::class.java) {
            runBlocking {
                repository.createTransaction(
                    bottle.id,
                    category.id,
                    EuroCents(100),
                    "Lunch",
                    LocalDate.of(2026, 12, 1),
                )
            }
        }

        assertEquals(TransactionWriteError.CATEGORY_UNAVAILABLE, exception.error)
    }

    @Test
    fun updateAndDelete_modifyOnlyOpenBottleTransactions() = runBlocking {
        val bottle = bottleRepository.createOpenBottle(
            YearMonth.of(2026, 12),
            EuroCents(25_000),
        )
        val category = categoryRepository.createCategory("Food", CategoryColor.CORAL.hex)
        val created = repository.createTransaction(
            bottle.id,
            category.id,
            EuroCents(100),
            "Lunch",
            LocalDate.of(2026, 12, 1),
        )

        assertTrue(
            repository.updateTransaction(
                created.id,
                bottle.id,
                category.id,
                EuroCents(250),
                "Updated",
                LocalDate.of(2026, 12, 31),
            ),
        )
        val updated = repository.observeTransactions(bottle.id).first().single()
        assertEquals(EuroCents(250), updated.amountCents)
        assertEquals("Updated", updated.note)
        assertEquals(
            LocalDate.of(2026, 12, 31),
            updated.timestamp.atZone(ZoneId.of("America/Los_Angeles")).toLocalDate(),
        )

        assertTrue(repository.deleteTransaction(created.id))
        assertFalse(repository.deleteTransaction(created.id))
        assertTrue(repository.observeTransactions(bottle.id).first().isEmpty())
    }

    @Test
    fun sealedBottleTransactions_areReadOnly() = runBlocking {
        val bottle = bottleRepository.createOpenBottle(
            YearMonth.of(2026, 12),
            EuroCents(25_000),
        )
        val category = categoryRepository.createCategory("Food", CategoryColor.CORAL.hex)
        val transaction = repository.createTransaction(
            bottle.id,
            category.id,
            EuroCents(100),
            "Lunch",
            LocalDate.of(2026, 12, 1),
        )
        database.openHelper.writableDatabase.execSQL(
            "UPDATE monthly_bottles SET isSealed = 1, openSlot = NULL WHERE id = ?",
            arrayOf(bottle.id),
        )

        assertThrows(TransactionWriteException::class.java) {
            runBlocking {
                repository.updateTransaction(
                    transaction.id,
                    bottle.id,
                    category.id,
                    EuroCents(200),
                    null,
                    LocalDate.of(2026, 12, 2),
                )
            }
        }
        assertThrows(TransactionWriteException::class.java) {
            runBlocking { repository.deleteTransaction(transaction.id) }
        }
        assertEquals(transaction, repository.observeTransactions(bottle.id).first().single())
    }

    @Test
    fun createAndUpdate_rejectBlankTitlesWithoutChangingTransactions() = runBlocking {
        val bottle = bottleRepository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(25_000))
        val category = categoryRepository.createCategory("Food", CategoryColor.CORAL.hex)
        val date = LocalDate.of(2026, 12, 1)

        listOf(null, "", "   ").forEach { title ->
            val error = assertThrows(TransactionWriteException::class.java) {
                runBlocking {
                    repository.createTransaction(bottle.id, category.id, EuroCents(100), title, date)
                }
            }
            assertEquals(TransactionWriteError.TITLE_REQUIRED, error.error)
        }
        val created = repository.createTransaction(bottle.id, category.id, EuroCents(100), "Lunch", date)
        val error = assertThrows(TransactionWriteException::class.java) {
            runBlocking {
                repository.updateTransaction(created.id, bottle.id, category.id, EuroCents(200), " ", date)
            }
        }
        assertEquals(TransactionWriteError.TITLE_REQUIRED, error.error)
        assertEquals(created, repository.observeTransactions(bottle.id).first().single())
    }

    @Test
    fun legacyUntitledTransaction_remainsVisibleAndCanBeTitled() = runBlocking {
        val bottle = bottleRepository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(25_000))
        val category = categoryRepository.createCategory("Food", CategoryColor.CORAL.hex)
        val date = LocalDate.of(2026, 12, 1)
        val created = repository.createTransaction(bottle.id, category.id, EuroCents(100), "Lunch", date)
        database.openHelper.writableDatabase.execSQL(
            "UPDATE transactions SET note = NULL WHERE id = ?",
            arrayOf(created.id),
        )

        assertEquals(null, repository.observeTransactions(bottle.id).first().single().note)
        assertTrue(repository.updateTransaction(created.id, bottle.id, category.id, EuroCents(100), "  Meal  ", date))
        assertEquals("Meal", repository.observeTransactions(bottle.id).first().single().note)
    }

    @Test
    fun updateTransaction_rejectsMissingCategory() = runBlocking {
        val bottle = bottleRepository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(25_000))
        val original = categoryRepository.createCategory("Food", CategoryColor.CORAL.hex)
        val other = categoryRepository.createCategory("Travel", CategoryColor.BLUE.hex)
        val date = LocalDate.of(2026, 12, 1)
        val created = repository.createTransaction(bottle.id, original.id, EuroCents(100), "Lunch", date)
        categoryRepository.deleteCategory(other.id)

        assertTrue(repository.updateTransaction(created.id, bottle.id, original.id, EuroCents(200), "Meal", date))
        val error = assertThrows(TransactionWriteException::class.java) {
            runBlocking {
                repository.updateTransaction(created.id, bottle.id, other.id, EuroCents(200), "Meal", date)
            }
        }
        assertEquals(TransactionWriteError.CATEGORY_UNAVAILABLE, error.error)
        val updated = repository.observeTransactions(bottle.id).first().single()
        assertEquals(original.id, updated.categoryId)
        assertEquals("Meal", updated.note)
    }
}
