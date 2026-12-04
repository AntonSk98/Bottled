package com.ansk98.bottled.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room representation of a monthly bottle, with capacity stored as integer euro cents.
 *
 * The unique nullable [openSlot] reserves one database-wide slot for an unsealed bottle.
 */
@Entity(
    tableName = "monthly_bottles",
    indices = [Index(value = ["openSlot"], unique = true)],
)
data class MonthlyBottleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val yearMonth: String,
    val totalCapacityCents: Long,
    val isSealed: Boolean = false,
    val openSlot: Int? = if (isSealed) null else 1,
)
