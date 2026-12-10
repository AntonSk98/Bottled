package com.ansk98.bottled.domain.model

import java.time.Instant

/**
 * An expense linked to one bottle and one category, stored in integer euro cents.
 * [note] holds its title and can be null for transactions created before titles were required.
 */
data class ExpenseTransaction(
    val id: Long,
    val bottleId: Long,
    val categoryId: Long,
    val amountCents: EuroCents,
    val note: String?,
    val timestamp: Instant,
    val isFromTemplate: Boolean = false,
)
