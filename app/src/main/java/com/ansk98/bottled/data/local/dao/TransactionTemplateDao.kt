package com.ansk98.bottled.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ansk98.bottled.data.local.entity.MonthlyBottleEntity
import com.ansk98.bottled.data.local.entity.PendingTemplateApplicationEntity
import com.ansk98.bottled.data.local.entity.TransactionEntity
import com.ansk98.bottled.data.local.entity.TransactionTemplateEntity
import com.ansk98.bottled.domain.model.TemplateSchedule
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

/** Template and application operations that preserve bottle and category safety. */
@Dao
interface TransactionTemplateDao {
    /** Observes template definitions. */
    @Query("SELECT * FROM transaction_templates ORDER BY title COLLATE NOCASE, id")
    fun observeTemplates(): Flow<List<TransactionTemplateEntity>>

    @Query("SELECT * FROM transaction_templates WHERE id = :id")
    suspend fun getTemplate(id: Long): TransactionTemplateEntity?

    @Query("SELECT * FROM monthly_bottles WHERE isSealed = 0 AND openSlot = 1 ORDER BY yearMonth DESC, id DESC")
    suspend fun getOpenBottles(): List<MonthlyBottleEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM categories WHERE id = :categoryId)")
    suspend fun isCategoryAvailable(categoryId: Long): Boolean

    @Insert
    suspend fun insertTemplate(template: TransactionTemplateEntity): Long

    @Insert
    suspend fun insertPending(pending: List<PendingTemplateApplicationEntity>)

    @Update
    suspend fun updateTemplateRow(template: TransactionTemplateEntity): Int

    @Query(
        "SELECT b.* FROM monthly_bottles b " +
            "JOIN pending_template_applications p ON p.bottleId = b.id " +
            "WHERE p.templateId = :templateId",
    )
    suspend fun bottlesWithPending(templateId: Long): List<MonthlyBottleEntity>

    @Query("DELETE FROM transaction_templates WHERE id = :id")
    suspend fun deleteTemplate(id: Long): Int

    /** Creates a template and records choices for matching open bottles atomically. */
    @Transaction
    suspend fun createTemplate(template: TransactionTemplateEntity): Long {
        validateTemplate(template)
        require(isCategoryAvailable(template.categoryId)) { "Category is unavailable." }
        val schedule = TemplateSchedule(
            startMonth = YearMonth.parse(template.startMonth),
            startDayOfMonth = template.startDayOfMonth,
            intervalMonths = template.intervalMonths,
        )
        val id = insertTemplate(template)
        val pending = getOpenBottles()
            .filter { schedule.matches(YearMonth.parse(it.yearMonth)) }
            .map { PendingTemplateApplicationEntity(id, it.id) }
        insertPending(pending)
        return id
    }

    /** Updates a definition without modifying previously generated transactions. */
    @Transaction
    suspend fun updateTemplate(template: TransactionTemplateEntity): Boolean {
        validateTemplate(template)
        require(isCategoryAvailable(template.categoryId)) { "Category is unavailable." }
        if (updateTemplateRow(template) == 0) return false
        val schedule = TemplateSchedule(
            startMonth = YearMonth.parse(template.startMonth),
            startDayOfMonth = template.startDayOfMonth,
            intervalMonths = template.intervalMonths,
        )
        bottlesWithPending(template.id)
            .filterNot { schedule.matches(YearMonth.parse(it.yearMonth)) }
            .forEach { deletePending(template.id, it.id) }
        return true
    }

    @Query(
        "SELECT p.* FROM pending_template_applications p " +
            "JOIN monthly_bottles b ON b.id = p.bottleId " +
            "WHERE b.isSealed = 0 AND b.openSlot = 1 " +
            "ORDER BY p.templateId, b.yearMonth ASC, b.id ASC",
    )
    fun observePending(): Flow<List<PendingTemplateApplicationEntity>>

    @Query("SELECT * FROM monthly_bottles WHERE id = :id AND isSealed = 0 AND openSlot = 1")
    suspend fun getOpenBottle(id: Long): MonthlyBottleEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM pending_template_applications WHERE templateId = :templateId AND bottleId = :bottleId)")
    suspend fun hasPending(templateId: Long, bottleId: Long): Boolean

    @Query("DELETE FROM pending_template_applications WHERE templateId = :templateId AND bottleId = :bottleId")
    suspend fun deletePending(templateId: Long, bottleId: Long): Int

    @Insert
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    /** Records a choice and, when accepted, inserts its expense in the same transaction. */
    @Transaction
    suspend fun answerPending(templateId: Long, bottleId: Long, apply: Boolean, zoneId: ZoneId): Boolean {
        if (!hasPending(templateId, bottleId)) return false
        val bottle = getOpenBottle(bottleId) ?: return false
        val template = getTemplate(templateId) ?: return false
        if (apply) {
            require(isCategoryAvailable(template.categoryId)) { "Category is unavailable." }
            require(
                TemplateSchedule(
                    startMonth = YearMonth.parse(template.startMonth),
                    startDayOfMonth = template.startDayOfMonth,
                    intervalMonths = template.intervalMonths,
                ).matches(YearMonth.parse(bottle.yearMonth)),
            ) { "Bottle no longer matches the template." }
            insertTransaction(template.toTransaction(bottleId, YearMonth.parse(bottle.yearMonth), zoneId))
        }
        return deletePending(templateId, bottleId) > 0
    }
}

internal fun validateTemplate(template: TransactionTemplateEntity) {
    require(template.title.isNotBlank() && template.title == template.title.trim()) { "Title is required." }
    require(template.amountCents > 0) { "Amount must be positive." }
    TemplateSchedule(
        startMonth = YearMonth.parse(template.startMonth),
        startDayOfMonth = template.startDayOfMonth,
        intervalMonths = template.intervalMonths,
    )
}

internal fun TransactionTemplateEntity.toTransaction(
    bottleId: Long,
    month: YearMonth,
    zoneId: ZoneId,
) = TransactionEntity(
    bottleId = bottleId,
    categoryId = categoryId,
    amountCents = amountCents,
    note = title,
    timestampEpochMillis = month
        .atDay(
            TemplateSchedule(
                startMonth = YearMonth.parse(startMonth),
                startDayOfMonth = startDayOfMonth,
                intervalMonths = intervalMonths,
            ).dayFor(month),
        )
        .atStartOfDay(zoneId)
        .toInstant()
        .toEpochMilli(),
    isFromTemplate = true,
)
