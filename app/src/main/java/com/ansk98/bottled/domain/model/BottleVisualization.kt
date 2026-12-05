package com.ansk98.bottled.domain.model

/** Spending for one category, supplied in the order used to stack bottle layers. */
data class BottleCategorySpending(
    val categoryId: Long,
    val name: String,
    val colorHex: String,
    val spendingCents: EuroCents,
)

/** A category layer's vertical interval measured upward from the bottle's base. */
data class BottleLayer(
    val category: BottleCategorySpending,
    val startFraction: Double,
    val endFraction: Double,
)

/** Drawable proportions derived from integer-cent amounts. */
data class BottleVisualizationGeometry(
    val layers: List<BottleLayer>,
    val fillFraction: Double,
    val overflowCents: EuroCents,
) {
    val isOverflowing: Boolean
        get() = overflowCents.cents > 0
}

/**
 * Calculates layer heights against capacity; overflow extends beyond the bottle's fill area
 * and is clipped by the drawing surface.
 *
 * When capacity is zero, positive category totals share the bottle height proportionally.
 *
 * @throws IllegalArgumentException if capacity or any category total is negative.
 */
fun calculateBottleVisualization(
    capacityCents: EuroCents,
    categories: List<BottleCategorySpending>,
): BottleVisualizationGeometry {
    require(capacityCents.cents >= 0) { "Bottle capacity cannot be negative." }
    categories.forEach { category ->
        require(category.spendingCents.cents >= 0) { "Category spending cannot be negative." }
    }

    val totalSpending = categories.fold(0L) { total, category ->
        val amount = category.spendingCents.cents
        if (Long.MAX_VALUE - total < amount) Long.MAX_VALUE else total + amount
    }
    var cumulativeFraction = 0.0
    val zeroCapacityTotal = categories.sumOf { it.spendingCents.cents.toDouble() }
    val layers = categories.map { category ->
        val start = cumulativeFraction
        val amountFraction = when {
            capacityCents.cents > 0 ->
                category.spendingCents.cents.toDouble() / capacityCents.cents.toDouble()
            zeroCapacityTotal > 0 ->
                category.spendingCents.cents.toDouble() / zeroCapacityTotal
            else -> 0.0
        }
        cumulativeFraction += amountFraction
        BottleLayer(category, start, cumulativeFraction)
    }
    val fillFraction = when {
        capacityCents.cents == 0L -> if (totalSpending > 0L) 1.0 else 0.0
        else -> (totalSpending.toDouble() / capacityCents.cents.toDouble()).coerceAtMost(1.0)
    }

    return BottleVisualizationGeometry(
        layers = layers,
        fillFraction = fillFraction,
        overflowCents = calculateBottleBalance(
            capacityCents = capacityCents,
            totalSpendingCents = EuroCents(totalSpending),
        ).overflowCents,
    )
}
