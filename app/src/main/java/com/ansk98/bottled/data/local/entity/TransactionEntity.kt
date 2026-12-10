package com.ansk98.bottled.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Room representation of an expense stored as integer euro cents. */
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = MonthlyBottleEntity::class,
            parentColumns = ["id"],
            childColumns = ["bottleId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("bottleId"), Index("categoryId")],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val bottleId: Long,
    val categoryId: Long,
    val amountCents: Long,
    val note: String?,
    val timestampEpochMillis: Long,
    @ColumnInfo(defaultValue = "0")
    val isFromTemplate: Boolean = false,
)
