package com.ansk98.bottled.data.repository

import com.ansk98.bottled.data.local.dao.TransactionTemplateDao
import com.ansk98.bottled.data.local.entity.TransactionTemplateEntity
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.PendingTemplateApplication
import com.ansk98.bottled.domain.model.TemplateSchedule
import com.ansk98.bottled.domain.model.TransactionTemplate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.map

/** Stores template definitions and pending choices in Room. */
class RoomTransactionTemplateRepository(private val dao: TransactionTemplateDao) {
    /** Observes all templates. */
    fun observeTemplates() = dao.observeTemplates().map { templates ->
        templates.map {
            TransactionTemplate(
                it.id, it.title, it.categoryId, EuroCents(it.amountCents),
                TemplateSchedule(
                    startMonth = YearMonth.parse(it.startMonth),
                    startDayOfMonth = it.startDayOfMonth,
                    intervalMonths = it.intervalMonths,
                ),
            )
        }
    }

    /** Observes unanswered application choices for open bottles. */
    fun observePending() = dao.observePending().map { choices ->
        choices.map { PendingTemplateApplication(it.templateId, it.bottleId) }
    }

    /** Creates a template and records choices for matching existing bottles. */
    suspend fun create(template: TransactionTemplate): Long = dao.createTemplate(template.toEntity())

    /** Changes a template without changing expenses already created from it. */
    suspend fun update(template: TransactionTemplate): Boolean = dao.updateTemplate(template.toEntity())

    /** Deletes a template without deleting generated expenses. */
    suspend fun delete(id: Long): Boolean = dao.deleteTemplate(id) > 0

    /** Records the user's choice for one existing bottle. */
    suspend fun answer(choice: PendingTemplateApplication, apply: Boolean): Boolean =
        dao.answerPending(choice.templateId, choice.bottleId, apply, ZoneId.systemDefault())

    private fun TransactionTemplate.toEntity() = TransactionTemplateEntity(
        id,
        title,
        categoryId,
        amount.cents,
        schedule.startMonth.toString(),
        schedule.startDayOfMonth,
        schedule.intervalMonths,
    )
}
