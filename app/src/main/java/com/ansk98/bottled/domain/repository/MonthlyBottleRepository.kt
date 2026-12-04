package com.ansk98.bottled.domain.repository

import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.MonthlyBottle
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow

/** Provides domain-level access to the currently open monthly bottle. */
interface MonthlyBottleRepository {
    /** Emits the open bottle, or `null` while no bottle is open. */
    fun observeOpenBottle(): Flow<MonthlyBottle?>

    /**
     * Creates and returns an open bottle for [yearMonth].
     *
     * @throws IllegalArgumentException if capacity is negative.
     */
    suspend fun createOpenBottle(
        yearMonth: YearMonth,
        totalCapacityCents: EuroCents,
    ): MonthlyBottle

    /** Updates the open bottle's capacity, returning `false` when no bottle is open. */
    suspend fun updateOpenBottleCapacity(totalCapacityCents: EuroCents): Boolean
}
