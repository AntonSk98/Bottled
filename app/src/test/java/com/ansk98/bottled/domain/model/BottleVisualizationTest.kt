package com.ansk98.bottled.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BottleVisualizationTest {
    @Test
    fun calculateBottleVisualization_handlesEmptyBottleAndCategories() {
        val geometry = calculateBottleVisualization(EuroCents(0), emptyList())

        assertEquals(0.0, geometry.fillFraction, 0.0)
        assertEquals(EuroCents(0), geometry.overflowCents)
        assertTrue(geometry.layers.isEmpty())
        assertFalse(geometry.isOverflowing)
    }

    @Test
    fun calculateBottleVisualization_scalesLayersAgainstCapacity() {
        val geometry = calculateBottleVisualization(
            EuroCents(100),
            listOf(category(1, 25), category(2, 50)),
        )

        assertEquals(0.5, geometry.layers[0].endFraction, 0.0)
        assertEquals(0.5, geometry.layers[1].startFraction, 0.0)
        assertEquals(0.75, geometry.layers[1].endFraction, 0.0)
        assertEquals(0.75, geometry.fillFraction, 0.0)
        assertEquals(EuroCents(0), geometry.overflowCents)
    }

    @Test
    fun calculateBottleVisualization_placesHighestSpendingCategoryAtBase() {
        val geometry = calculateBottleVisualization(
            EuroCents(100),
            listOf(category(1, 25), category(2, 50)),
        )

        assertEquals(listOf(2L, 1L), geometry.layers.map { it.category.categoryId })
        assertEquals(0.0, geometry.layers.first().startFraction, 0.0)
        assertEquals(0.5, geometry.layers.first().endFraction, 0.0)
    }

    @Test
    fun calculateBottleVisualization_preservesZeroAndManyCategoryLayers() {
        val categories = listOf(
            category(1, 0),
            category(2, 20),
            category(3, 30),
            category(4, 0),
        )
        val geometry = calculateBottleVisualization(EuroCents(100), categories)

        assertEquals(categories.size, geometry.layers.size)
        assertEquals(listOf(3L, 2L, 1L, 4L), geometry.layers.map { it.category.categoryId })
        assertEquals(0.0, geometry.layers[0].startFraction, 0.0)
        assertEquals(0.3, geometry.layers[0].endFraction, 0.0)
        assertEquals(0.3, geometry.layers[1].startFraction, 0.0)
        assertEquals(0.5, geometry.layers[1].endFraction, 0.0)
        assertEquals(0.5, geometry.layers[2].startFraction, 0.0)
        assertEquals(0.5, geometry.layers[3].startFraction, 0.0)
    }

    @Test
    fun calculateBottleVisualization_capsOverflowFillButKeepsLayerProportions() {
        val geometry = calculateBottleVisualization(
            EuroCents(100),
            listOf(category(1, 80), category(2, 70)),
        )

        assertEquals(0.8, geometry.layers[0].endFraction, 0.0)
        assertEquals(1.5, geometry.layers[1].endFraction, 0.0)
        assertEquals(1.0, geometry.fillFraction, 0.0)
        assertEquals(EuroCents(50), geometry.overflowCents)
        assertTrue(geometry.isOverflowing)
    }

    @Test
    fun calculateBottleVisualization_handlesZeroCapacityAndLargeAmounts() {
        val zeroCapacity = calculateBottleVisualization(
            EuroCents(0),
            listOf(category(1, 1), category(2, 3)),
        )
        assertEquals(0.75, zeroCapacity.layers[0].endFraction, 0.0)
        assertEquals(1.0, zeroCapacity.layers[1].endFraction, 0.0)
        assertEquals(1.0, zeroCapacity.fillFraction, 0.0)
        assertEquals(EuroCents(4), zeroCapacity.overflowCents)

        val largeAmount = calculateBottleVisualization(
            EuroCents(Long.MAX_VALUE),
            listOf(category(1, Long.MAX_VALUE)),
        )
        assertEquals(1.0, largeAmount.fillFraction, 0.0)
        assertEquals(EuroCents(0), largeAmount.overflowCents)
    }

    private fun category(id: Long, cents: Long) = BottleCategorySpending(
        categoryId = id,
        name = "Category $id",
        colorHex = "#AABBCC",
        spendingCents = EuroCents(cents),
    )
}
