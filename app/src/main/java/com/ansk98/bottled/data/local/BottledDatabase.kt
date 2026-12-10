package com.ansk98.bottled.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ansk98.bottled.data.local.dao.CategoryDao
import com.ansk98.bottled.data.local.dao.MonthlyBottleDao
import com.ansk98.bottled.data.local.dao.TransactionDao
import com.ansk98.bottled.data.local.dao.TransactionTemplateDao
import com.ansk98.bottled.data.local.entity.CategoryEntity
import com.ansk98.bottled.data.local.entity.MonthlyBottleEntity
import com.ansk98.bottled.data.local.entity.TransactionEntity
import com.ansk98.bottled.data.local.entity.TransactionTemplateEntity
import com.ansk98.bottled.data.local.entity.PendingTemplateApplicationEntity

/** Local Room database for bottle persistence. */
@Database(
    entities = [
        MonthlyBottleEntity::class, CategoryEntity::class, TransactionEntity::class,
        TransactionTemplateEntity::class, PendingTemplateApplicationEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class BottledDatabase : RoomDatabase() {
    /** Provides access to monthly bottle queries and writes. */
    abstract fun monthlyBottleDao(): MonthlyBottleDao

    /** Provides access to category queries and writes. */
    abstract fun categoryDao(): CategoryDao

    /** Provides access to transaction queries and writes. */
    abstract fun transactionDao(): TransactionDao

    /** Provides template definitions and pending application choices. */
    abstract fun transactionTemplateDao(): TransactionTemplateDao

    companion object {
        /** Adds templates and preserves transaction origin independently of templates. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN isFromTemplate INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE categories SET isArchived = 0 WHERE isArchived != 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transaction_templates (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        categoryId INTEGER NOT NULL,
                        amountCents INTEGER NOT NULL,
                        startMonth TEXT NOT NULL,
                        intervalMonths INTEGER NOT NULL,
                        FOREIGN KEY(categoryId) REFERENCES categories(id)
                            ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_templates_categoryId ON transaction_templates(categoryId)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pending_template_applications (
                        templateId INTEGER NOT NULL,
                        bottleId INTEGER NOT NULL,
                        PRIMARY KEY(templateId, bottleId),
                        FOREIGN KEY(templateId) REFERENCES transaction_templates(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(bottleId) REFERENCES monthly_bottles(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pending_template_applications_bottleId ON pending_template_applications(bottleId)")
            }
        }

        /** Stores the template start day used to timestamp generated transactions. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE transaction_templates " +
                        "ADD COLUMN startDayOfMonth INTEGER NOT NULL DEFAULT 1",
                )
            }
        }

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

        /** Adds transaction storage with category references and bottle-owned cleanup. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transactions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        bottleId INTEGER NOT NULL,
                        categoryId INTEGER NOT NULL,
                        amountCents INTEGER NOT NULL,
                        note TEXT,
                        timestampEpochMillis INTEGER NOT NULL,
                        FOREIGN KEY(bottleId) REFERENCES monthly_bottles(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(categoryId) REFERENCES categories(id)
                            ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_transactions_bottleId " +
                        "ON transactions(bottleId)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_transactions_categoryId " +
                        "ON transactions(categoryId)",
                )
            }
        }

        /** Allows multiple unsealed bottles and indexes month-based selection. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS index_monthly_bottles_openSlot")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_monthly_bottles_openSlot " +
                        "ON monthly_bottles(openSlot)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_monthly_bottles_yearMonth " +
                        "ON monthly_bottles(yearMonth)",
                )
            }
        }
    }
}
