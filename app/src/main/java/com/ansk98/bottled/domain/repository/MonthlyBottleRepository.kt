package com.ansk98.bottled.domain.repository

import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.MonthlyBottle
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow

/** Provides domain-level access to the user's monthly bottles. */
interface MonthlyBottleRepository {
    /** Emits all bottles, newest month first. */
    fun observeBottles(): Flow<List<MonthlyBottle>>

    /** Emits one bottle by its stable database ID. */
    fun observeBottle(bottleId: Long): Flow<MonthlyBottle?>

    /** Finds the bottle assigned to [yearMonth], if one exists. */
    suspend fun findBottleForMonth(yearMonth: YearMonth): MonthlyBottle?

    /**
     * Creates and returns an open bottle for [yearMonth].
     *
     * @throws IllegalArgumentException if capacity is negative.
     * @throws BottleMonthAlreadyExistsException if that month already has a bottle.
     */
    suspend fun createOpenBottle(
        yearMonth: YearMonth,
        totalCapacityCents: EuroCents,
    ): MonthlyBottle

    /** Reassigns [bottleId] only when it is open, empty, and the month is unused. */
    suspend fun updateBottleYearMonth(bottleId: Long, yearMonth: YearMonth): Boolean

    /**
     * Seals [bottleId] and ensures a current-month bottle exists.
     *
     * @return the current-month bottle, or `null` when the requested bottle could not be sealed.
     */
    suspend fun sealBottleAndEnsureCurrentMonth(
        bottleId: Long,
        currentMonth: YearMonth,
    ): MonthlyBottle?

    /** Unseals [bottleId] without changing its transactions. */
    suspend fun unsealBottle(bottleId: Long): Boolean

    /** Permanently deletes an unsealed bottle and its transactions, returning whether it existed. */
    suspend fun deleteOpenBottle(bottleId: Long): Boolean

    /** Updates [bottleId]'s capacity, returning `false` when it is not open. */
    suspend fun updateBottleCapacity(bottleId: Long, totalCapacityCents: EuroCents): Boolean
}

/** Indicates that a bottle already exists for the requested month. */
class BottleMonthAlreadyExistsException :
    IllegalStateException("A bottle already exists for this month.")
