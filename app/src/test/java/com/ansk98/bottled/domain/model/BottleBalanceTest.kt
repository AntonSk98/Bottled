package com.ansk98.bottled.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BottleBalanceTest {
    @Test
    fun calculateBottleBalance_handlesZeroAmounts() {
        assertEquals(
            BottleBalance(EuroCents(0), EuroCents(0)),
            calculateBottleBalance(EuroCents(0), EuroCents(0)),
        )
    }

    @Test
    fun calculateBottleBalance_handlesOneCentAndExactCapacity() {
        assertEquals(
            BottleBalance(EuroCents(1), EuroCents(0)),
            calculateBottleBalance(EuroCents(2), EuroCents(1)),
        )
        assertFalse(calculateBottleBalance(EuroCents(1), EuroCents(1)).isOverflowing)
    }

    @Test
    fun calculateBottleBalance_handlesOverspending() {
        val balance = calculateBottleBalance(EuroCents(10_000), EuroCents(10_025))

        assertEquals(EuroCents(0), balance.remainingCents)
        assertEquals(EuroCents(25), balance.overflowCents)
        assertTrue(balance.isOverflowing)
    }

    @Test
    fun calculateBottleBalance_handlesManyCapacityAndSpendingCombinations() {
        val cases = listOf(
            Triple(5L, 0L, BottleBalance(EuroCents(5), EuroCents(0))),
            Triple(5L, 3L, BottleBalance(EuroCents(2), EuroCents(0))),
            Triple(5L, 5L, BottleBalance(EuroCents(0), EuroCents(0))),
            Triple(5L, 8L, BottleBalance(EuroCents(0), EuroCents(3))),
        )

        cases.forEach { (capacity, spending, expected) ->
            assertEquals(
                expected,
                calculateBottleBalance(EuroCents(capacity), EuroCents(spending)),
            )
        }
    }

    @Test
    fun calculateBottleBalance_handlesVeryLargeLongValuesWithoutOverflow() {
        assertEquals(
            BottleBalance(EuroCents(Long.MAX_VALUE - 1), EuroCents(0)),
            calculateBottleBalance(EuroCents(Long.MAX_VALUE), EuroCents(1)),
        )
        assertEquals(
            BottleBalance(EuroCents(0), EuroCents(Long.MAX_VALUE - 1)),
            calculateBottleBalance(EuroCents(1), EuroCents(Long.MAX_VALUE)),
        )
    }
}
