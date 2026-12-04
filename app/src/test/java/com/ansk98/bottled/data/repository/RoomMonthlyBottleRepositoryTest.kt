package com.ansk98.bottled.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import com.ansk98.bottled.data.local.BottledDatabase
import com.ansk98.bottled.domain.model.EuroCents
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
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
        repository = RoomMonthlyBottleRepository(database.monthlyBottleDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createOpenBottle_persistsAndEmitsDomainBottle() = runBlocking {
        val expectedMonth = YearMonth.of(2026, 12)

        val created = repository.createOpenBottle(expectedMonth, EuroCents(25_000))
        val observed = repository.observeOpenBottle().first()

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
    fun databaseRejectsSecondOpenBottle() {
        runBlocking {
            repository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(10_000))
        }

        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking {
                repository.createOpenBottle(YearMonth.of(2027, 1), EuroCents(10_000))
            }
        }
    }

    @Test
    fun updateOpenBottleCapacity_persistsAndEmitsNewCapacity() = runBlocking {
        repository.createOpenBottle(YearMonth.of(2026, 12), EuroCents(10_000))

        assertEquals(true, repository.updateOpenBottleCapacity(EuroCents(8_500)))
        assertEquals(EuroCents(8_500), repository.observeOpenBottle().first()?.totalCapacityCents)
    }

    @Test
    fun updateOpenBottleCapacity_returnsFalseWhenNoBottleIsOpen() = runBlocking {
        assertEquals(false, repository.updateOpenBottleCapacity(EuroCents(8_500)))
    }
}
