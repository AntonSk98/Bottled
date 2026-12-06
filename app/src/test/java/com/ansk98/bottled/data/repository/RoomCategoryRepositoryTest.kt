package com.ansk98.bottled.data.repository

import androidx.room.Room
import androidx.room.Database
import androidx.room.RoomDatabase
import com.ansk98.bottled.data.local.BottledDatabase
import com.ansk98.bottled.data.local.dao.MonthlyBottleDao
import com.ansk98.bottled.data.local.entity.MonthlyBottleEntity
import com.ansk98.bottled.domain.model.CategoryColor
import com.ansk98.bottled.domain.model.CategoryColorAlreadyAssignedException
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.ExpenseTransaction
import java.time.Instant
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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

@Database(entities = [MonthlyBottleEntity::class], version = 1, exportSchema = false)
abstract class LegacyBottledDatabase : RoomDatabase() {
    abstract fun monthlyBottleDao(): MonthlyBottleDao
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomCategoryRepositoryTest {
    private lateinit var database: BottledDatabase
    private lateinit var repository: RoomCategoryRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            BottledDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = RoomCategoryRepository(database.categoryDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun observeCategories_startsEmpty() = runBlocking {
        assertTrue(repository.observeCategories().first().isEmpty())
        assertTrue(repository.observeAvailableCategories().first().isEmpty())
    }

    @Test
    fun createAndUpdateCategory_normalizesValuesAndPreservesId() = runBlocking {
        val created = repository.createCategory("  Groceries  ", CategoryColor.CORAL.hex)
        val updated = repository.updateCategory(
            created.id,
            " Food ",
            CategoryColor.SAGE.hex,
        )

        assertTrue(updated)
        assertEquals(
            created.copy(name = "Food", colorHex = CategoryColor.SAGE.hex),
            repository.observeCategories().first().single(),
        )
    }

    @Test
    fun archiveCategory_keepsHistoricalReferenceAndHidesCategoryFromNewTransactions() = runBlocking {
        val category = repository.createCategory("Travel", CategoryColor.BLUE.hex)
        val historicalTransaction = ExpenseTransaction(
            id = 42,
            bottleId = 7,
            categoryId = category.id,
            amountCents = EuroCents(1_250),
            note = null,
            timestamp = Instant.parse("2026-12-01T10:00:00Z"),
        )

        assertTrue(repository.archiveCategory(category.id))

        val archived = repository.observeCategories().first().single()
        assertEquals(category.copy(isArchived = true), archived)
        assertEquals(category.id, historicalTransaction.categoryId)
        assertTrue(repository.observeAvailableCategories().first().isEmpty())
    }

    @Test
    fun restoreCategory_makesTheSameCategoryAvailableAgain() = runBlocking {
        val category = repository.createCategory("Travel", CategoryColor.BLUE.hex)
        repository.archiveCategory(category.id)

        assertTrue(repository.restoreCategory(category.id))
        assertEquals(category, repository.observeAvailableCategories().first().single())
    }

    @Test
    fun updateArchivedCategory_preservesArchiveStateAndHistoricalId() = runBlocking {
        val category = repository.createCategory("Travel", CategoryColor.BLUE.hex)
        repository.archiveCategory(category.id)

        assertTrue(
            repository.updateCategory(category.id, "Trips", CategoryColor.SAGE.hex),
        )

        assertEquals(
            category.copy(name = "Trips", colorHex = CategoryColor.SAGE.hex, isArchived = true),
            repository.observeCategories().first().single(),
        )
        assertFalse(repository.observeAvailableCategories().first().any { it.id == category.id })
    }

    @Test
    fun categoryColor_isUniqueAndRemainsReservedWhenArchived() = runBlocking {
        val category = repository.createCategory("Travel", CategoryColor.CORAL.hex)

        assertTrue(repository.updateCategory(category.id, "Trips", CategoryColor.CORAL.hex))
        assertThrows(CategoryColorAlreadyAssignedException::class.java) {
            runBlocking {
                repository.createCategory("Food", CategoryColor.CORAL.hex)
            }
        }

        assertTrue(repository.archiveCategory(category.id))
        assertThrows(CategoryColorAlreadyAssignedException::class.java) {
            runBlocking {
                repository.createCategory("Food", CategoryColor.CORAL.hex)
            }
        }

        val other = repository.createCategory("Food", CategoryColor.PEACH.hex)
        assertThrows(CategoryColorAlreadyAssignedException::class.java) {
            runBlocking {
                repository.updateCategory(other.id, "Food", CategoryColor.CORAL.hex)
            }
        }
        assertEquals(
            CategoryColor.PEACH.hex,
            repository.observeCategories().first().first { it.id == other.id }.colorHex,
        )
    }

    @Test
    fun concurrentCategoryCreation_cannotAssignOneColorTwice() = runBlocking {
        val outcomes = coroutineScope {
            listOf("Travel", "Food").map { name ->
                async(Dispatchers.IO) {
                    runCatching {
                        repository.createCategory(name, CategoryColor.CORAL.hex)
                    }
                }
            }.awaitAll()
        }

        assertEquals(1, outcomes.count { it.isSuccess })
        assertEquals(
            1,
            outcomes.count { it.exceptionOrNull() is CategoryColorAlreadyAssignedException },
        )
    }

    @Test
    fun archiveAndRestore_returnFalseWhenCategoryIsAlreadyInRequestedState() = runBlocking {
        val category = repository.createCategory("Travel", CategoryColor.BLUE.hex)

        assertFalse(repository.archiveCategory(-1))
        assertTrue(repository.archiveCategory(category.id))
        assertFalse(repository.archiveCategory(category.id))
        assertFalse(repository.restoreCategory(-1))
        assertTrue(repository.restoreCategory(category.id))
        assertFalse(repository.restoreCategory(category.id))
    }

    @Test
    fun migrationFromVersionOne_preservesBottleAndCreatesCategoryTable() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val databaseName = "category-migration-test.db"
        context.deleteDatabase(databaseName)

        val legacyDatabase = Room.databaseBuilder(
            context,
            LegacyBottledDatabase::class.java,
            databaseName,
        ).allowMainThreadQueries().build()
        legacyDatabase.monthlyBottleDao().insert(
            MonthlyBottleEntity(
                yearMonth = YearMonth.of(2026, 12).toString(),
                totalCapacityCents = 25_000,
            ),
        )
        legacyDatabase.close()

        val upgradedDatabase = Room.databaseBuilder(
            context,
            BottledDatabase::class.java,
            databaseName,
        ).addMigrations(
            BottledDatabase.MIGRATION_1_2,
            BottledDatabase.MIGRATION_2_3,
            BottledDatabase.MIGRATION_3_4,
        ).allowMainThreadQueries().build()
        try {
            val bottle = upgradedDatabase.monthlyBottleDao().observeBottles().first().singleOrNull()
            val upgradedRepository = RoomCategoryRepository(upgradedDatabase.categoryDao())
            val category = upgradedRepository.createCategory("Food", CategoryColor.SAGE.hex)

            assertEquals(YearMonth.of(2026, 12), YearMonth.parse(requireNotNull(bottle).yearMonth))
            assertEquals(EuroCents(25_000).cents, bottle?.totalCapacityCents)
            assertEquals("Food", upgradedRepository.observeCategories().first().single().name)
            assertTrue(category.id > 0)
        } finally {
            upgradedDatabase.close()
            context.deleteDatabase(databaseName)
        }
    }
}
