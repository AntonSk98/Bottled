package com.ansk98.bottled.domain.model

/** Remaining capacity and overspending, derived from capacity and total spending. */
data class BottleBalance(
    val remainingCents: EuroCents,
    val overflowCents: EuroCents,
) {
    val isOverflowing: Boolean
        get() = overflowCents.cents > 0
}

/**
 * Calculates the bottle's remaining capacity and overflow without floating-point arithmetic.
 *
 * @throws IllegalArgumentException if either amount is negative.
 */
fun calculateBottleBalance(
    capacityCents: EuroCents,
    totalSpendingCents: EuroCents,
): BottleBalance {
    require(capacityCents.cents >= 0) { "Bottle capacity cannot be negative." }
    require(totalSpendingCents.cents >= 0) { "Total spending cannot be negative." }

    return if (totalSpendingCents.cents <= capacityCents.cents) {
        BottleBalance(
            remainingCents = EuroCents(capacityCents.cents - totalSpendingCents.cents),
            overflowCents = EuroCents(0),
        )
    } else {
        BottleBalance(
            remainingCents = EuroCents(0),
            overflowCents = EuroCents(totalSpendingCents.cents - capacityCents.cents),
        )
    }
}
