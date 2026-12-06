package com.ansk98.bottled.data.local.entity

/** Transaction fields joined with its category for shelf bottle visualization. */
data class BottleCategoryTransactionEntity(
    val bottleId: Long,
    val categoryId: Long,
    val name: String,
    val colorHex: String,
    val isArchived: Boolean,
    val amountCents: Long,
)
