package com.ansk98.bottled.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.ansk98.bottled.data.local.dao.MonthlyBottleDao
import com.ansk98.bottled.data.local.entity.MonthlyBottleEntity

/** Local Room database for bottle persistence. */
@Database(
    entities = [MonthlyBottleEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class BottledDatabase : RoomDatabase() {
    /** Provides access to monthly bottle queries and writes. */
    abstract fun monthlyBottleDao(): MonthlyBottleDao
}
