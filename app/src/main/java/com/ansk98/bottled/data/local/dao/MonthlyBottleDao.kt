package com.ansk98.bottled.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ansk98.bottled.data.local.entity.MonthlyBottleEntity
import kotlinx.coroutines.flow.Flow

/** Database operations for monthly bottles. */
@Dao
interface MonthlyBottleDao {
    /** Emits the unsealed bottle, or `null` when no bottle is open. */
    @Query("SELECT * FROM monthly_bottles WHERE openSlot = 1 LIMIT 1")
    fun observeOpenBottle(): Flow<MonthlyBottleEntity?>

    /** Inserts a bottle and returns its generated database ID. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(bottle: MonthlyBottleEntity): Long

    @Query("UPDATE monthly_bottles SET totalCapacityCents = :capacityCents WHERE openSlot = 1")
    suspend fun updateOpenBottleCapacity(capacityCents: Long): Int
}
