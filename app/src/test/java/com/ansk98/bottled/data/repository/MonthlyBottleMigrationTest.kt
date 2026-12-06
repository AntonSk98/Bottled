package com.ansk98.bottled.data.repository

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Entity
import androidx.room.Index
import com.ansk98.bottled.data.local.BottledDatabase
import com.ansk98.bottled.data.local.entity.CategoryEntity
import com.ansk98.bottled.data.local.entity.MonthlyBottleEntity
import com.ansk98.bottled.data.local.entity.TransactionEntity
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

@Dao
interface LegacyMonthlyBottleV3Dao {
    @Insert
    fun insert(bottle: LegacyMonthlyBottleV3): Long
}

@Database(
    entities = [
        LegacyMonthlyBottleV3::class,
        CategoryEntity::class,
        TransactionEntity::class,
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
        legacyDatabase.monthlyBottleDao().insert(
            LegacyMonthlyBottleV3(
                yearMonth = YearMonth.of(2026, 12).toString(),
                totalCapacityCents = 25_000,
            ),
        )
        legacyDatabase.close()

        val upgradedDatabase = Room.databaseBuilder(
            context,
            BottledDatabase::class.java,
            databaseName,
        ).addMigrations(BottledDatabase.MIGRATION_3_4)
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
        } finally {
            upgradedDatabase.close()
            context.deleteDatabase(databaseName)
        }
    }
}
