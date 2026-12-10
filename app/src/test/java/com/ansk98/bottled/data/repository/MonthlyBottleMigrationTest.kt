package com.ansk98.bottled.data.repository

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Entity
import androidx.room.Index
import androidx.room.ForeignKey
import com.ansk98.bottled.data.local.BottledDatabase
import com.ansk98.bottled.data.local.entity.CategoryEntity
import com.ansk98.bottled.data.local.entity.MonthlyBottleEntity
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@Entity(
    tableName = "monthly_bottles",
    indices = [Index(value = ["openSlot"], unique = true)],
)
data class LegacyMonthlyBottleV3(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val yearMonth: String,
    val totalCapacityCents: Long,
    val isSealed: Boolean = false,
    val openSlot: Int? = if (isSealed) null else 1,
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(entity = LegacyMonthlyBottleV3::class, parentColumns = ["id"], childColumns = ["bottleId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("bottleId"), Index("categoryId")],
)
data class LegacyTransactionV3(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bottleId: Long,
    val categoryId: Long,
    val amountCents: Long,
    val note: String?,
    val timestampEpochMillis: Long,
)

@Dao
interface LegacyMonthlyBottleV3Dao {
    @Insert
    fun insert(bottle: LegacyMonthlyBottleV3): Long

    @Insert
    fun insertCategory(category: CategoryEntity): Long

    @Insert
    fun insertTransaction(transaction: LegacyTransactionV3): Long
}

@Database(
    entities = [
        LegacyMonthlyBottleV3::class,
        CategoryEntity::class,
        LegacyTransactionV3::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class LegacyBottledDatabaseV3 : RoomDatabase() {
    abstract fun monthlyBottleDao(): LegacyMonthlyBottleV3Dao
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MonthlyBottleMigrationTest {
    @Test
    fun migrationFromVersionThree_removesUniqueOpenBottleConstraint() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val databaseName = "monthly-bottle-v3-migration-test.db"
        context.deleteDatabase(databaseName)

        val legacyDatabase = Room.databaseBuilder(
            context,
            LegacyBottledDatabaseV3::class.java,
            databaseName,
        ).allowMainThreadQueries().build()
        val bottleId = legacyDatabase.monthlyBottleDao().insert(
            LegacyMonthlyBottleV3(
                yearMonth = YearMonth.of(2026, 12).toString(),
                totalCapacityCents = 25_000,
            ),
        )
        val categoryId = legacyDatabase.monthlyBottleDao().insertCategory(
            CategoryEntity(name = "Food", colorHex = "#AABBCC", isArchived = true),
        )
        legacyDatabase.monthlyBottleDao().insertTransaction(
            LegacyTransactionV3(
                bottleId = bottleId,
                categoryId = categoryId,
                amountCents = 1234,
                note = "Lunch",
                timestampEpochMillis = 1_800_000_000_000,
            ),
        )
        legacyDatabase.close()

        val upgradedDatabase = Room.databaseBuilder(
            context,
            BottledDatabase::class.java,
            databaseName,
        ).addMigrations(BottledDatabase.MIGRATION_3_4, BottledDatabase.MIGRATION_4_5)
            .addMigrations(BottledDatabase.MIGRATION_5_6)
            .allowMainThreadQueries()
            .build()
        try {
            upgradedDatabase.monthlyBottleDao().insert(
                MonthlyBottleEntity(
                    yearMonth = YearMonth.of(2027, 1).toString(),
                    totalCapacityCents = 25_000,
                ),
            )
            assertEquals(2, upgradedDatabase.monthlyBottleDao().observeBottles().first().size)
            val expense = upgradedDatabase.transactionDao().observeTransactions(bottleId).first().single()
            assertEquals("Lunch", expense.note)
            assertEquals(1234L, expense.amountCents)
            assertEquals(false, expense.isFromTemplate)
            val category = upgradedDatabase.categoryDao().observeCategories().first().single()
            assertEquals(categoryId, category.id)
            assertEquals("Food", category.name)
            assertEquals(false, category.isArchived)
        } finally {
            upgradedDatabase.close()
            context.deleteDatabase(databaseName)
        }
    }
}
