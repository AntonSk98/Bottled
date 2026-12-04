package com.ansk98.bottled.ui.formatting

import com.ansk98.bottled.domain.model.EuroCents
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.NumberFormat
import java.text.ParsePosition
import java.util.Locale

/** Validation failures returned when parsing a user-entered euro amount. */
enum class EuroAmountInputError {
    EMPTY,
    INVALID_FORMAT,
    NEGATIVE,
    TOO_PRECISE,
    TOO_LARGE,
    OPEN_BOTTLE_EXISTS,
}

/** Result of parsing a locale-formatted euro amount into integer cents. */
sealed interface EuroAmountInputResult {
    data class Valid(val amount: EuroCents) : EuroAmountInputResult
    data class Invalid(val error: EuroAmountInputError) : EuroAmountInputResult
}

/**
 * Parses a locale-formatted euro amount without rounding or using floating point.
 *
 * Amounts with more than two fractional digits or values outside the `Long` cents range are
 * rejected.
 */
fun parseEuroAmountInput(input: String, locale: Locale): EuroAmountInputResult {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return EuroAmountInputResult.Invalid(EuroAmountInputError.EMPTY)

    val format = NumberFormat.getNumberInstance(locale) as? DecimalFormat
        ?: return EuroAmountInputResult.Invalid(EuroAmountInputError.INVALID_FORMAT)
    format.isParseBigDecimal = true
    val position = ParsePosition(0)
    val parsed = format.parse(trimmed, position) as? BigDecimal
    if (parsed == null || position.index != trimmed.length) {
        return EuroAmountInputResult.Invalid(EuroAmountInputError.INVALID_FORMAT)
    }
    if (parsed.signum() < 0) {
        return EuroAmountInputResult.Invalid(EuroAmountInputError.NEGATIVE)
    }
    if (parsed.scale() > 2) {
        return EuroAmountInputResult.Invalid(EuroAmountInputError.TOO_PRECISE)
    }

    return try {
        EuroAmountInputResult.Valid(EuroCents(parsed.movePointRight(2).longValueExact()))
    } catch (_: ArithmeticException) {
        EuroAmountInputResult.Invalid(EuroAmountInputError.TOO_LARGE)
    }
}

/** Formats cents as a locale-specific decimal amount without a currency symbol for editing. */
fun EuroCents.formatAsAmountInput(locale: Locale): String =
    NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
        isGroupingUsed = false
    }.format(BigDecimal.valueOf(cents, 2))
