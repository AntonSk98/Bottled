package com.ansk98.bottled.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.ansk98.bottled.data.local.entity.MonthlyBottleEntity
import com.ansk98.bottled.data.local.entity.TransactionEntity
import com.ansk98.bottled.data.local.entity.TransactionTemplateEntity
import com.ansk98.bottled.domain.model.TemplateSchedule
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

/** Database operations for monthly bottles. */
@Dao
interface MonthlyBottleDao {
    /** Emits all bottles with the most recent months first. */
    @Query("SELECT * FROM monthly_bottles ORDER BY yearMonth DESC, id DESC")
    fun observeBottles(): Flow<List<MonthlyBottleEntity>>

    /** Emits the requested bottle, or `null` after it is removed. */
    @Query("SELECT * FROM monthly_bottles WHERE id = :bottleId LIMIT 1")
    fun observeBottle(bottleId: Long): Flow<MonthlyBottleEntity?>

    /** Returns the existing bottle for a month, preferring an unsealed bottle. */
    @Query(
        "SELECT * FROM monthly_bottles WHERE yearMonth = :yearMonth " +
            "ORDER BY isSealed ASC, id DESC LIMIT 1",
    )
    suspend fun getBottleForYearMonth(yearMonth: String): MonthlyBottleEntity?

    /** Inserts a bottle only when its month is not already represented. */
    @Transaction
    suspend fun insertIfMonthAvailable(bottle: MonthlyBottleEntity): Long? {
        if (getBottleForYearMonth(bottle.yearMonth) != null) return null
        val id = insert(bottle)
        val month = YearMonth.parse(bottle.yearMonth)
        val zone = ZoneId.systemDefault()
        val transactions = getTemplates()
            .filter {
                TemplateSchedule(
                    startMonth = YearMonth.parse(it.startMonth),
                    startDayOfMonth = it.startDayOfMonth,
                    intervalMonths = it.intervalMonths,
                ).matches(month)
            }
            .map { it.toTransaction(id, month, zone) }
        insertTemplateTransactions(transactions)
        return id
    }

    @Query(
        "SELECT * FROM transaction_templates",
    )
    suspend fun getTemplates(): List<TransactionTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTemplateTransactions(transactions: List<TransactionEntity>)

    /** Inserts a bottle and returns its generated database ID. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(bottle: MonthlyBottleEntity): Long

    /** Updates capacity only while the requested bottle is unsealed. */
    @Query(
        "UPDATE monthly_bottles SET totalCapacityCents = :capacityCents " +
            "WHERE id = :bottleId AND openSlot = 1 AND isSealed = 0",
    )
    suspend fun updateBottleCapacity(bottleId: Long, capacityCents: Long): Int

    /** Seals only the requested open bottle. */
    @Query(
        "UPDATE monthly_bottles SET isSealed = 1, openSlot = NULL " +
            "WHERE id = :bottleId AND openSlot = 1 AND isSealed = 0",
    )
    suspend fun sealBottle(bottleId: Long): Int

    /** Marks a sealed bottle editable without changing its transactions. */
    /** Unseals only when no other bottle represents the same month. */
    @Transaction
    suspend fun unsealBottle(bottleId: Long): Int {
        val bottle = getBottleForUnsealing(bottleId) ?: return 0
        if (hasOtherBottleInMonth(bottleId, bottle.yearMonth)) return 0
        return unsealBottleRow(bottleId)
    }

    @Query("SELECT * FROM monthly_bottles WHERE id = :bottleId AND isSealed = 1 LIMIT 1")
    suspend fun getBottleForUnsealing(bottleId: Long): MonthlyBottleEntity?

    @Query(
        "SELECT EXISTS(SELECT 1 FROM monthly_bottles " +
            "WHERE yearMonth = :yearMonth AND id != :bottleId)",
    )
    suspend fun hasOtherBottleInMonth(bottleId: Long, yearMonth: String): Boolean

    @Query(
        "UPDATE monthly_bottles SET isSealed = 0, openSlot = 1 " +
            "WHERE id = :bottleId AND isSealed = 1 AND openSlot IS NULL",
    )
    suspend fun unsealBottleRow(bottleId: Long): Int

    /** Deletes a bottle; its transactions are removed by the foreign key. */
    @Query("DELETE FROM monthly_bottles WHERE id = :bottleId")
    suspend fun deleteBottle(bottleId: Long): Int

    /** Changes a bottle's month while it is unsealed. */
    @Query(
        "UPDATE monthly_bottles SET yearMonth = :yearMonth " +
            "WHERE id = :bottleId AND openSlot = 1 AND isSealed = 0",
    )
    suspend fun updateBottleYearMonth(bottleId: Long, yearMonth: String): Int
}
