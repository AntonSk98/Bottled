package com.ansk98.bottled.data.repository

import com.ansk98.bottled.data.local.dao.MonthlyBottleDao
import com.ansk98.bottled.data.local.entity.MonthlyBottleEntity
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.repository.MonthlyBottleRepository
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed implementation that maps persisted bottle rows to domain models. */
class RoomMonthlyBottleRepository(
    private val dao: MonthlyBottleDao,
) : MonthlyBottleRepository {
    override fun observeOpenBottle(): Flow<MonthlyBottle?> =
        dao.observeOpenBottle().map { entity -> entity?.toDomain() }

    override suspend fun createOpenBottle(
        yearMonth: YearMonth,
        totalCapacityCents: EuroCents,
    ): MonthlyBottle {
        require(totalCapacityCents.cents >= 0) { "Bottle capacity cannot be negative." }

        val entity = MonthlyBottleEntity(
            yearMonth = yearMonth.toString(),
            totalCapacityCents = totalCapacityCents.cents,
        )
        val id = dao.insert(entity)
        return entity.toDomain(id)
    }

    override suspend fun updateOpenBottleCapacity(totalCapacityCents: EuroCents): Boolean {
        require(totalCapacityCents.cents >= 0) { "Bottle capacity cannot be negative." }
        return dao.updateOpenBottleCapacity(totalCapacityCents.cents) > 0
    }

    private fun MonthlyBottleEntity.toDomain(id: Long = this.id) = MonthlyBottle(
        id = id,
        yearMonth = YearMonth.parse(yearMonth),
        totalCapacityCents = EuroCents(totalCapacityCents),
        isSealed = isSealed,
    )
}
