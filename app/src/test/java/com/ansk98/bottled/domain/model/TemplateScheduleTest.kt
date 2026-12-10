package com.ansk98.bottled.domain.model

import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateScheduleTest {
    @Test
    fun defaultScheduleMatchesEveryMonthStartingAtStartMonth() {
        val schedule = TemplateSchedule(YearMonth.of(2026, 12))

        assertFalse(schedule.matches(YearMonth.of(2026, 11)))
        assertTrue(schedule.matches(YearMonth.of(2026, 12)))
        assertTrue(schedule.matches(YearMonth.of(2027, 1)))
        assertTrue(schedule.matches(YearMonth.of(2028, 2)))
    }

    @Test
    fun scheduleMatchesAtIntervalAcrossYearBoundaries() {
        val schedule = TemplateSchedule(
            startMonth = YearMonth.of(2026, 11),
            intervalMonths = 3,
        )

        assertFalse(schedule.matches(YearMonth.of(2026, 8)))
        assertTrue(schedule.matches(YearMonth.of(2026, 11)))
        assertFalse(schedule.matches(YearMonth.of(2027, 1)))
        assertTrue(schedule.matches(YearMonth.of(2027, 2)))
        assertTrue(schedule.matches(YearMonth.of(2027, 5)))
    }

    @Test
    fun scheduleRejectsNonPositiveIntervals() {
        listOf(0, -1).forEach { interval ->
            assertThrows(IllegalArgumentException::class.java) {
                TemplateSchedule(
                    startMonth = YearMonth.of(2026, 1),
                    intervalMonths = interval,
                )
            }
        }
    }

    @Test
    fun scheduleClampsStartDayForShortMonths() {
        val schedule = TemplateSchedule(
            startMonth = YearMonth.of(2026, 1),
            startDayOfMonth = 31,
            intervalMonths = 1,
        )

        assertEquals(31, schedule.dayFor(YearMonth.of(2026, 1)))
        assertEquals(28, schedule.dayFor(YearMonth.of(2026, 2)))
        assertEquals(30, schedule.dayFor(YearMonth.of(2026, 4)))
    }

    @Test
    fun scheduleRejectsInvalidStartDay() {
        listOf(0, 32).forEach { day ->
            assertThrows(IllegalArgumentException::class.java) {
                TemplateSchedule(YearMonth.of(2026, 1), day, 1)
            }
        }
    }
}
