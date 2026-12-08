package com.ansk98.bottled.ui.formatting

import com.ansk98.bottled.domain.model.EuroCents
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class EuroAmountInputTest {
    @Test
    fun parseEuroAmountInput_acceptsEitherDecimalSeparatorInEveryLocale() {
        listOf(Locale.US, Locale.GERMANY, Locale.forLanguageTag("de-CH")).forEach { locale ->
            listOf("250.96", "250,96").forEach { input ->
                assertEquals(
                    "$locale: $input",
                    EuroAmountInputResult.Valid(EuroCents(25_096)),
                    parseEuroAmountInput(input, locale),
                )
            }
        }
    }

    @Test
    fun parseEuroAmountInput_rejectsGroupingInEveryLocale() {
        listOf(Locale.US, Locale.GERMANY).forEach { locale ->
            listOf("1,234.56", "1.234,56", "1..234", "1,23.456").forEach { input ->
                assertEquals(
                    "$locale: $input",
                    EuroAmountInputResult.Invalid(EuroAmountInputError.INVALID_FORMAT),
                    parseEuroAmountInput(input, locale),
                )
            }
            listOf("1.234", "1,234").forEach { input ->
                assertEquals(
                    "$locale: $input",
                    EuroAmountInputResult.Invalid(EuroAmountInputError.TOO_PRECISE),
                    parseEuroAmountInput(input, locale),
                )
            }
        }
        assertEquals(
            EuroAmountInputResult.Invalid(EuroAmountInputError.NEGATIVE),
            parseEuroAmountInput("-1234,56", Locale.GERMANY),
        )
    }

    @Test
    fun parseEuroAmountInput_acceptsFormattedAmountsForOtherLocales() {
        val locale = Locale.forLanguageTag("ar-EG")
        val amount = EuroCents(123_456)
        assertEquals(
            EuroAmountInputResult.Valid(amount),
            parseEuroAmountInput(amount.formatAsAmountInput(locale), locale),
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
