package com.ansk98.bottled.data.repository

import com.ansk98.bottled.data.local.dao.MonthlyBottleDao
import com.ansk98.bottled.data.local.dao.TransactionDao
import com.ansk98.bottled.data.local.entity.MonthlyBottleEntity
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.repository.BottleMonthAlreadyExistsException
import com.ansk98.bottled.domain.repository.MonthlyBottleRepository
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed implementation that maps persisted bottle rows to domain models. */
class RoomMonthlyBottleRepository(
    private val dao: MonthlyBottleDao,
    private val transactionDao: TransactionDao,
) : MonthlyBottleRepository {
    override fun observeBottles(): Flow<List<MonthlyBottle>> =
        dao.observeBottles().map { entities -> entities.map { entity -> entity.toDomain() } }

    override fun observeBottle(bottleId: Long): Flow<MonthlyBottle?> =
        dao.observeBottle(bottleId).map { entity -> entity?.toDomain() }

    override suspend fun findBottleForMonth(yearMonth: YearMonth): MonthlyBottle? =
        dao.getBottleForYearMonth(yearMonth.toString())?.toDomain()

    override suspend fun createOpenBottle(
        yearMonth: YearMonth,
        totalCapacityCents: EuroCents,
    ): MonthlyBottle {
        require(totalCapacityCents.cents >= 0) { "Bottle capacity cannot be negative." }

        val entity = MonthlyBottleEntity(
            yearMonth = yearMonth.toString(),
            totalCapacityCents = totalCapacityCents.cents,
        )
        val id = dao.insertIfMonthAvailable(entity) ?: throw BottleMonthAlreadyExistsException()
        return entity.toDomain(id)
    }

    override suspend fun updateBottleYearMonth(bottleId: Long, yearMonth: YearMonth): Boolean =
        transactionDao.updateBottleYearMonthIfEmpty(bottleId, yearMonth.toString())

    override suspend fun sealBottleAndEnsureCurrentMonth(
        bottleId: Long,
        currentMonth: YearMonth,
    ): MonthlyBottle? =
        dao.sealBottleAndEnsureCurrentMonth(bottleId, currentMonth.toString())?.toDomain()

    override suspend fun unsealBottle(bottleId: Long): Boolean =
        dao.unsealBottle(bottleId) > 0

    override suspend fun deleteOpenBottle(bottleId: Long): Boolean =
        dao.deleteOpenBottle(bottleId) > 0

    override suspend fun updateBottleCapacity(
        bottleId: Long,
        totalCapacityCents: EuroCents,
    ): Boolean {
        require(totalCapacityCents.cents >= 0) { "Bottle capacity cannot be negative." }
        return dao.updateBottleCapacity(bottleId, totalCapacityCents.cents) > 0
    }

    private fun MonthlyBottleEntity.toDomain(id: Long = this.id) = MonthlyBottle(
        id = id,
        yearMonth = YearMonth.parse(yearMonth),
        totalCapacityCents = EuroCents(totalCapacityCents),
        isSealed = isSealed,
    )
}
