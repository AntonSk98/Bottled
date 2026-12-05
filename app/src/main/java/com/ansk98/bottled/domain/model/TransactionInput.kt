package com.ansk98.bottled.domain.model

import java.time.LocalDate
import java.time.YearMonth

/** Validation failures for adding or editing a transaction. */
enum class TransactionInputError {
    TITLE_REQUIRED,
    NON_POSITIVE_AMOUNT,
    DATE_OUTSIDE_BOTTLE_MONTH,
    CATEGORY_UNAVAILABLE,
}

/** A validated transaction amount, date, and active category. */
sealed interface TransactionInputResult {
    data class Valid(
        val amountCents: EuroCents,
        val date: LocalDate,
        val categoryId: Long,
    ) : TransactionInputResult

    data class Invalid(val error: TransactionInputError) : TransactionInputResult
}

/** Validates the transaction rules shared by add and edit flows. */
fun validateTransactionInput(
    amountCents: EuroCents,
    date: LocalDate,
    bottleMonth: YearMonth,
    categoryId: Long,
    availableCategoryIds: Set<Long>,
): TransactionInputResult {
    if (amountCents.cents <= 0) {
        return TransactionInputResult.Invalid(TransactionInputError.NON_POSITIVE_AMOUNT)
    }
    if (YearMonth.from(date) != bottleMonth) {
        return TransactionInputResult.Invalid(TransactionInputError.DATE_OUTSIDE_BOTTLE_MONTH)
    }
    if (categoryId !in availableCategoryIds) {
        return TransactionInputResult.Invalid(TransactionInputError.CATEGORY_UNAVAILABLE)
    }
    return TransactionInputResult.Valid(amountCents, date, categoryId)
}

/** Uses today when valid, otherwise clamps it to the nearest date in the bottle month. */
fun defaultTransactionDate(today: LocalDate, bottleMonth: YearMonth): LocalDate =
    today.coerceIn(bottleMonth.atDay(1), bottleMonth.atEndOfMonth())
