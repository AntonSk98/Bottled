package com.ansk98.bottled.domain.model

import java.time.YearMonth

/** One calendar month's bottle, with capacity stored as integer euro cents. */
data class MonthlyBottle(
    val id: Long,
    val yearMonth: YearMonth,
    val totalCapacityCents: EuroCents,
    val isSealed: Boolean,
)
