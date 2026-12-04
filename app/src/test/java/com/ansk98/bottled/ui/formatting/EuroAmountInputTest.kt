package com.ansk98.bottled.ui.formatting

import com.ansk98.bottled.domain.model.EuroCents
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class EuroAmountInputTest {
    @Test
    fun parseEuroAmountInput_usesLocaleDecimalAndGroupingSeparators() {
        assertEquals(
            EuroAmountInputResult.Valid(EuroCents(123_456)),
            parseEuroAmountInput("1,234.56", Locale.US),
        )
        assertEquals(
            EuroAmountInputResult.Valid(EuroCents(123_456)),
            parseEuroAmountInput("1.234,56", Locale.GERMANY),
        )
    }

    @Test
    fun parseEuroAmountInput_rejectsInvalidAmounts() {
        assertEquals(
            EuroAmountInputResult.Invalid(EuroAmountInputError.EMPTY),
            parseEuroAmountInput(" ", Locale.US),
        )
        assertEquals(
            EuroAmountInputResult.Invalid(EuroAmountInputError.INVALID_FORMAT),
            parseEuroAmountInput("12x", Locale.US),
        )
        assertEquals(
            EuroAmountInputResult.Invalid(EuroAmountInputError.NEGATIVE),
            parseEuroAmountInput("-0.01", Locale.US),
        )
        assertEquals(
            EuroAmountInputResult.Invalid(EuroAmountInputError.TOO_PRECISE),
            parseEuroAmountInput("1.001", Locale.US),
        )
        assertEquals(
            EuroAmountInputResult.Invalid(EuroAmountInputError.TOO_LARGE),
            parseEuroAmountInput("92233720368547758.08", Locale.US),
        )
    }

    @Test
    fun formatAsAmountInput_usesLocaleWithoutCurrencySymbol() {
        assertEquals("1234,56", EuroCents(123_456).formatAsAmountInput(Locale.GERMANY))
    }
}
