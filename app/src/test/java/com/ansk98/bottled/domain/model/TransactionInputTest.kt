package com.ansk98.bottled.domain.model

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionInputTest {
    private val month = YearMonth.of(2026, 12)

    @Test
    fun validateTransactionInput_acceptsPositiveAmountAndDateAtMonthBounds() {
        val categories = setOf(7L)

        assertEquals(
            TransactionInputResult.Valid(
                amountCents = EuroCents(1),
                date = month.atDay(1),
                categoryId = 7,
            ),
            validateTransactionInput(
                EuroCents(1),
                month.atDay(1),
                month,
                categoryId = 7,
                availableCategoryIds = categories,
            ),
        )
        assertEquals(
            TransactionInputResult.Valid(
                amountCents = EuroCents(Long.MAX_VALUE),
                date = month.atEndOfMonth(),
                categoryId = 7,
            ),
            validateTransactionInput(
                EuroCents(Long.MAX_VALUE),
                month.atEndOfMonth(),
                month,
                categoryId = 7,
                availableCategoryIds = categories,
            ),
        )
    }

    @Test
    fun validateTransactionInput_rejectsNonPositiveAmounts() {
        listOf(0L, -1L).forEach { cents ->
            assertEquals(
                TransactionInputResult.Invalid(TransactionInputError.NON_POSITIVE_AMOUNT),
                validateTransactionInput(
                    EuroCents(cents),
                    month.atDay(1),
                    month,
                    categoryId = 7,
                    availableCategoryIds = setOf(7),
                ),
            )
        }
    }

    @Test
    fun validateTransactionInput_rejectsDatesOutsideBottleMonthAndUnavailableCategories() {
        assertEquals(
            TransactionInputResult.Invalid(TransactionInputError.DATE_OUTSIDE_BOTTLE_MONTH),
            validateTransactionInput(
                EuroCents(100),
                LocalDate.of(2027, 1, 1),
                month,
                categoryId = 7,
                availableCategoryIds = setOf(7),
            ),
        )
        assertEquals(
            TransactionInputResult.Invalid(TransactionInputError.CATEGORY_UNAVAILABLE),
            validateTransactionInput(
                EuroCents(100),
                month.atDay(1),
                month,
                categoryId = 8,
                availableCategoryIds = setOf(7),
            ),
        )
        assertEquals(
            TransactionInputResult.Invalid(TransactionInputError.CATEGORY_UNAVAILABLE),
            validateTransactionInput(
                EuroCents(100),
                month.atDay(1),
                month,
                categoryId = -1,
                availableCategoryIds = setOf(7),
            ),
        )
    }

    @Test
    fun defaultTransactionDate_usesTodayOrClampsToNearestMonthDate() {
        assertEquals(
            month.atDay(12),
            defaultTransactionDate(month.atDay(12), month),
        )
        assertEquals(
            month.atEndOfMonth(),
            defaultTransactionDate(LocalDate.of(2027, 1, 3), month),
        )
        assertEquals(
            month.atDay(1),
            defaultTransactionDate(LocalDate.of(2026, 11, 30), month),
        )
    }

    @Test
    fun matchingTransactionTitles_returnsUniqueCaseInsensitiveSubstringMatches() {
        assertEquals(
            listOf("Edeka", "Edelweiss", "Restaurant PL"),
            matchingTransactionTitles(
                listOf("Edeka", "Edeka", "edeka", "Edelweiss", "Restaurant PL", ""),
                "e",
            ),
        )
        assertEquals(
            listOf("Restaurant PL"),
            matchingTransactionTitles(listOf("Edeka", "Restaurant PL"), "pl"),
        )
    }

    @Test
    fun matchingTransactionTitles_omitsEmptyAndAlreadyCompletedInput() {
        assertTrue(matchingTransactionTitles(listOf("Edeka", "Restaurant PL"), "").isEmpty())
        assertTrue(matchingTransactionTitles(listOf("Edeka"), " edeka ").isEmpty())
    }
}
