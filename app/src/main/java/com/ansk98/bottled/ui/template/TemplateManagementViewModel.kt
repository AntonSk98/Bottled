package com.ansk98.bottled.ui.template

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ansk98.bottled.data.repository.RoomTransactionTemplateRepository
import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.model.PendingTemplateApplication
import com.ansk98.bottled.domain.model.TemplateSchedule
import com.ansk98.bottled.domain.model.TransactionTemplate
import com.ansk98.bottled.domain.repository.CategoryRepository
import com.ansk98.bottled.domain.repository.MonthlyBottleRepository
import com.ansk98.bottled.ui.formatting.EuroAmountInputResult
import com.ansk98.bottled.ui.formatting.parseEuroAmountInput
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeParseException
import java.util.Locale
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Template definitions, categories, and existing-bottle application choices. */
data class TemplateManagementState(
    val templates: List<TransactionTemplate> = emptyList(),
    val categories: List<Category> = emptyList(),
    val bottles: List<MonthlyBottle> = emptyList(),
    val pending: List<PendingTemplateApplication> = emptyList(),
)

/** Outcome of a template action, suitable for displaying localized feedback. */
enum class TemplateActionResult { SUCCESS, INVALID_INPUT, UNAVAILABLE, STORAGE_ERROR }

/** Validates template input and manages persistent template operations. */
class TemplateManagementViewModel(
    private val templates: RoomTransactionTemplateRepository,
    categories: CategoryRepository,
    bottles: MonthlyBottleRepository,
) : ViewModel() {
    val state = combine(
        templates.observeTemplates(), categories.observeCategories(),
        bottles.observeBottles(), templates.observePending(),
    ) { definitions, categoryList, bottleList, pending ->
        TemplateManagementState(definitions, categoryList, bottleList, pending)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TemplateManagementState())

    /** Validates and saves the requested template, reporting recoverable failures. */
    suspend fun save(
        id: Long?,
        title: String,
        categoryId: Long?,
        amount: String,
        startDate: String,
        interval: String,
        locale: Locale,
    ): TemplateActionResult {
        val trimmed = title.trim()
        val cents = parseEuroAmountInput(amount, locale) as? EuroAmountInputResult.Valid
            ?: return TemplateActionResult.INVALID_INPUT
        val dateInput = startDate.trim()
        val date = try {
            LocalDate.parse(dateInput)
        } catch (_: DateTimeParseException) {
            try {
                YearMonth.parse(dateInput).atDay(1)
            } catch (_: DateTimeParseException) {
                return TemplateActionResult.INVALID_INPUT
            }
        }
        val months = interval.toIntOrNull()?.takeIf { it > 0 }
            ?: return TemplateActionResult.INVALID_INPUT
        if (trimmed.isEmpty() || cents.amount.cents <= 0 ||
            state.value.categories.none { it.id == categoryId }
        ) return TemplateActionResult.INVALID_INPUT
        val template = TransactionTemplate(
            id = id ?: 0,
            title = trimmed,
            categoryId = requireNotNull(categoryId),
            amount = cents.amount,
            schedule = TemplateSchedule(
                startMonth = YearMonth.from(date),
                startDayOfMonth = date.dayOfMonth,
                intervalMonths = months,
            ),
        )
        return try {
            if (id == null) {
                templates.create(template)
                TemplateActionResult.SUCCESS
            } else {
                if (templates.update(template)) TemplateActionResult.SUCCESS else TemplateActionResult.UNAVAILABLE
            }
        } catch (_: SQLiteException) {
            TemplateActionResult.STORAGE_ERROR
        } catch (_: IllegalArgumentException) {
            TemplateActionResult.UNAVAILABLE
        }
    }

    /** Deletes a template while leaving its past expenses intact. */
    suspend fun delete(id: Long): TemplateActionResult = try {
        if (templates.delete(id)) TemplateActionResult.SUCCESS else TemplateActionResult.UNAVAILABLE
    } catch (_: SQLiteException) {
        TemplateActionResult.STORAGE_ERROR
    }

    /** Applies or declines one pending bottle choice. */
    suspend fun answer(choice: PendingTemplateApplication, apply: Boolean): TemplateActionResult = try {
        if (templates.answer(choice, apply)) TemplateActionResult.SUCCESS else TemplateActionResult.UNAVAILABLE
    } catch (_: SQLiteException) {
        TemplateActionResult.STORAGE_ERROR
    } catch (_: IllegalArgumentException) {
        TemplateActionResult.UNAVAILABLE
    }

    /** Creates the template editor ViewModel. */
    class Factory(
        private val templates: RoomTransactionTemplateRepository,
        private val categories: CategoryRepository,
        private val bottles: MonthlyBottleRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(TemplateManagementViewModel::class.java))
            return TemplateManagementViewModel(templates, categories, bottles) as T
        }
    }
}
