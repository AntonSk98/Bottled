package com.ansk98.bottled.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** An unanswered choice to apply a newly created template to an existing bottle. */
@Entity(
    tableName = "pending_template_applications",
    primaryKeys = ["templateId", "bottleId"],
    foreignKeys = [
        ForeignKey(
            entity = TransactionTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MonthlyBottleEntity::class,
            parentColumns = ["id"],
            childColumns = ["bottleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("bottleId")],
)
data class PendingTemplateApplicationEntity(val templateId: Long, val bottleId: Long)
