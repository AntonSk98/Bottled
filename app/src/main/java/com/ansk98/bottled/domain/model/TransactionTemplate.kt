package com.ansk98.bottled.domain.model

/** Reusable expense details and their monthly recurrence. */
data class TransactionTemplate(
    val id: Long = 0,
    val title: String,
    val categoryId: Long,
    val amount: EuroCents,
    val schedule: TemplateSchedule,
)

/** An unanswered choice to apply a template to an existing bottle. */
data class PendingTemplateApplication(val templateId: Long, val bottleId: Long)
