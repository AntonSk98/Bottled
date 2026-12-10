package com.ansk98.bottled.domain.model

import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Repeats from a start month at a positive interval measured in calendar months. */
data class TemplateSchedule(
    val startMonth: YearMonth,
    val startDayOfMonth: Int = 1,
    val intervalMonths: Int = 1,
) {
    init {
        require(startDayOfMonth in 1..31) { "Template start day must be between 1 and 31." }
        require(intervalMonths > 0) { "Template interval must be positive." }
    }

    /** Returns whether the template applies to the given bottle month. */
    fun matches(month: YearMonth): Boolean {
        val monthsSinceStart = ChronoUnit.MONTHS.between(startMonth, month)
        return monthsSinceStart >= 0 && monthsSinceStart % intervalMonths == 0L
    }

    /** Returns the transaction day for a matching month, clamped to the month's length. */
    fun dayFor(month: YearMonth): Int = minOf(startDayOfMonth, month.lengthOfMonth())
}
