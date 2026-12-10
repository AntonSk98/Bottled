package com.ansk98.bottled.data.repository

import androidx.room.Room
import com.ansk98.bottled.data.local.BottledDatabase
import com.ansk98.bottled.data.local.dao.CategoryDeletionCheck
import com.ansk98.bottled.data.local.entity.CategoryEntity
import com.ansk98.bottled.data.local.entity.TransactionTemplateEntity
import com.ansk98.bottled.domain.model.EuroCents
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomTransactionTemplateTest {
    private lateinit var db: BottledDatabase
    private lateinit var bottles: RoomMonthlyBottleRepository
    private var categoryId = 0L

    @Before
    fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), BottledDatabase::class.java)
            .allowMainThreadQueries().build()
        bottles = RoomMonthlyBottleRepository(db.monthlyBottleDao(), db.transactionDao())
        categoryId = db.categoryDao().insert(CategoryEntity(name = "Rent", colorHex = "#AABBCC"))
    }

    @After
    fun teardown() = db.close()

    private fun template(startMonth: String = "2026-01", startDayOfMonth: Int = 1, interval: Int = 2) =
        TransactionTemplateEntity(
            title = "Rent", categoryId = categoryId, amountCents = 12_345,
            startMonth = startMonth, startDayOfMonth = startDayOfMonth, intervalMonths = interval,
        )

    @Test
    fun creationPromptsOnlyForMatchingOpenBottlesAndRecordsEachChoiceOnce() = runBlocking {
        val january = bottles.createOpenBottle(YearMonth.of(2026, 1), EuroCents(50_000))
        val february = bottles.createOpenBottle(YearMonth.of(2026, 2), EuroCents(50_000))
        val march = bottles.createOpenBottle(YearMonth.of(2026, 3), EuroCents(50_000))
        val may = bottles.createOpenBottle(YearMonth.of(2026, 5), EuroCents(50_000))
        bottles.sealBottle(may.id)

        val id = db.transactionTemplateDao().createTemplate(template(startDayOfMonth = 5))
        val choices = db.transactionTemplateDao().observePending().first()
        assertEquals(setOf(january.id, march.id), choices.map { it.bottleId }.toSet())
        assertTrue(db.transactionTemplateDao().answerPending(id, january.id, true, ZoneId.systemDefault()))
        assertFalse(db.transactionTemplateDao().answerPending(id, january.id, true, ZoneId.systemDefault()))
        assertTrue(db.transactionTemplateDao().answerPending(id, march.id, false, ZoneId.systemDefault()))
        val transaction = db.transactionDao().observeTransactions(january.id).first().single()
        assertEquals(12_345L, transaction.amountCents)
        assertEquals("Rent", transaction.note)
        assertTrue(transaction.isFromTemplate)
        assertEquals(
            YearMonth.of(2026, 1).atDay(5).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            transaction.timestampEpochMillis,
        )
        assertTrue(db.transactionDao().observeTransactions(february.id).first().isEmpty())
        assertTrue(db.transactionDao().observeTransactions(march.id).first().isEmpty())
        assertTrue(db.transactionDao().observeTransactions(may.id).first().isEmpty())
    }

    @Test
    fun newBottlesApplyMatchingTemplatesAndPreserveGeneratedExpenses() = runBlocking {
        val dao = db.transactionTemplateDao()
        val id = dao.createTemplate(template())
        val references = db.categoryDao().checkDeletion(categoryId, true) as CategoryDeletionCheck.Referenced
        assertTrue(references.bottles.isEmpty())
        assertEquals(listOf("Rent"), references.templates)
        val first = bottles.createOpenBottle(YearMonth.of(2026, 3), EuroCents(50_000))
        val nonmatching = bottles.createOpenBottle(YearMonth.of(2026, 4), EuroCents(50_000))
        assertEquals(1, db.transactionDao().observeTransactions(first.id).first().size)
        assertTrue(db.transactionDao().observeTransactions(nonmatching.id).first().isEmpty())

        assertTrue(db.categoryDao().checkDeletion(categoryId, true) is CategoryDeletionCheck.Referenced)
        val next = bottles.createOpenBottle(YearMonth.of(2026, 5), EuroCents(50_000))
        assertEquals(1, db.transactionDao().observeTransactions(next.id).first().size)

        assertTrue(dao.updateTemplate(template().copy(id = id, title = "Updated")))
        assertEquals("Rent", db.transactionDao().observeTransactions(first.id).first().single().note)
        assertEquals(1, dao.deleteTemplate(id))
        assertTrue(db.transactionDao().observeTransactions(first.id).first().single().isFromTemplate)
        val expense = db.transactionDao().observeTransactions(first.id).first().single()
        assertTrue(
            RoomTransactionRepository(db.transactionDao()).updateTransaction(
                expense.id, first.id, categoryId, EuroCents(10_000), "Edited", first.yearMonth.atDay(2),
            ),
        )
        assertTrue(db.transactionDao().observeTransactions(first.id).first().single().isFromTemplate)
    }

    @Test
    fun sealedBottlePreventsAcceptedApplication() = runBlocking {
        val first = bottles.createOpenBottle(YearMonth.of(2026, 1), EuroCents(50_000))
        val id = db.transactionTemplateDao().createTemplate(template())
        bottles.sealBottle(first.id)
        assertFalse(db.transactionTemplateDao().answerPending(id, first.id, true, ZoneId.systemDefault()))
        assertTrue(db.transactionDao().observeTransactions(first.id).first().isEmpty())
    }

    @Test
    fun editingScheduleRemovesChoicesThatNoLongerMatch() = runBlocking {
        val january = bottles.createOpenBottle(YearMonth.of(2026, 1), EuroCents(50_000))
        val march = bottles.createOpenBottle(YearMonth.of(2026, 3), EuroCents(50_000))
        val dao = db.transactionTemplateDao()
        val id = dao.createTemplate(template())

        assertTrue(dao.updateTemplate(template(startMonth = "2026-03").copy(id = id)))
        assertEquals(listOf(march.id), dao.observePending().first().map { it.bottleId })
        assertFalse(dao.answerPending(id, january.id, true, ZoneId.systemDefault()))
    }

    @Test
    fun invalidTemplatesAreRejectedWithoutCreatingChoices() = runBlocking {
        val dao = db.transactionTemplateDao()
        listOf(
            template().copy(title = " "),
            template().copy(amountCents = 0),
            template().copy(intervalMonths = 0),
            template().copy(startDayOfMonth = 0),
            template().copy(categoryId = -1),
        ).forEach { invalid ->
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { dao.createTemplate(invalid) }
            }
        }
        assertTrue(dao.observeTemplates().first().isEmpty())
        assertTrue(dao.observePending().first().isEmpty())
    }

    @Test
    fun bottleCreationRollsBackWhenApplyingAStoredTemplateFails() = runBlocking {
        db.transactionTemplateDao().insertTemplate(template().copy(intervalMonths = 0))
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                bottles.createOpenBottle(YearMonth.of(2026, 1), EuroCents(50_000))
            }
        }
        assertTrue(bottles.observeBottles().first().isEmpty())
    }
}
