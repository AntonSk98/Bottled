package com.ansk98.bottled.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ansk98.bottled.data.local.dao.CategoryDao
import com.ansk98.bottled.data.local.dao.MonthlyBottleDao
import com.ansk98.bottled.data.local.entity.CategoryEntity
import com.ansk98.bottled.data.local.entity.MonthlyBottleEntity

/** Local Room database for bottle persistence. */
@Database(
    entities = [MonthlyBottleEntity::class, CategoryEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class BottledDatabase : RoomDatabase() {
    /** Provides access to monthly bottle queries and writes. */
    abstract fun monthlyBottleDao(): MonthlyBottleDao

    /** Provides access to category queries and writes. */
    abstract fun categoryDao(): CategoryDao

    companion object {
        /** Adds the category table without modifying existing bottle data. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS categories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        colorHex TEXT NOT NULL,
                        icon TEXT,
                        isArchived INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent(),
                )
            }
        }
    }
}
