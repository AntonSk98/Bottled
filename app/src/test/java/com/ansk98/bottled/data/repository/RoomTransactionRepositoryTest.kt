package com.ansk98.bottled.data.repository

import androidx.room.Room
import com.ansk98.bottled.data.local.BottledDatabase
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
        bottleRepository = RoomMonthlyBottleRepository(database.monthlyBottleDao())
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
    fun createTransaction_persistsCentsDateAndNormalizedOptionalNote() = runBlocking {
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
                    null,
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
    fun createTransaction_rejectsArchivedCategory() = runBlocking {
        val bottle = bottleRepository.createOpenBottle(
            YearMonth.of(2026, 12),
            EuroCents(25_000),
        )
        val category = categoryRepository.createCategory("Food", CategoryColor.CORAL.hex)
        categoryRepository.archiveCategory(category.id)

        val exception = assertThrows(TransactionWriteException::class.java) {
            runBlocking {
                repository.createTransaction(
                    bottle.id,
                    category.id,
                    EuroCents(100),
                    null,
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
            null,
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
            null,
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
}
