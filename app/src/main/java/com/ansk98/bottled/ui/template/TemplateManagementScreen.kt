package com.ansk98.bottled.ui.template

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import com.ansk98.bottled.R
import com.ansk98.bottled.ui.formatting.formatAsAmountInput
import com.ansk98.bottled.ui.formatting.formatForUi
import androidx.core.graphics.toColorInt
import java.time.LocalDate
import java.time.YearMonth
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlinx.coroutines.launch

/** Allows managing recurring expenses and choosing their existing-bottle applications. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TemplateManagementScreen(
    viewModel: TemplateManagementViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    val locale = LocalConfiguration.current.locales[0]
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var title by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var startDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var interval by rememberSaveable { mutableStateOf("1") }
    var categoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var monthPickerOpen by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<TemplateActionResult?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun reset() {
        title = ""
        amount = ""
        startDate = LocalDate.now().toString()
        interval = "1"
        categoryId = null
        editingId = null
        error = null
    }

    fun scheduleStartDate(month: YearMonth, dayOfMonth: Int): LocalDate {
        return month.atDay(minOf(dayOfMonth, month.lengthOfMonth()))
    }

    fun parseStartDate(value: String): LocalDate = try {
        LocalDate.parse(value)
    } catch (_: DateTimeParseException) {
        try {
            YearMonth.parse(value).atDay(1)
        } catch (_: DateTimeParseException) {
            LocalDate.now()
        }
    }

    Column(
        modifier = modifier.fillMaxSize().imePadding().verticalScroll(scrollState).padding(20.dp)
            .widthIn(max = 640.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.templates_title), style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(title, { title = it; error = null }, Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.transaction_title_label)) }, singleLine = true)
        OutlinedTextField(amount, { amount = it; error = null }, Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.transaction_amount_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
        Text(stringResource(R.string.template_start_date), style = MaterialTheme.typography.titleSmall)
        OutlinedButton(onClick = { monthPickerOpen = true }) {
            Text(
                parseStartDate(startDate).format(
                    DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).withLocale(locale),
                ),
            )
        }
        OutlinedTextField(interval, { interval = it; error = null }, Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.template_interval)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        Text(stringResource(R.string.transaction_category_label), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.categories.forEach { category ->
                FilterChip(
                    selected = category.id == categoryId,
                    onClick = { categoryId = category.id; error = null },
                    label = { Text(category.name) },
                    leadingIcon = {
                        Box(
                            Modifier.size(14.dp).background(Color(category.colorHex.toColorInt()), CircleShape),
                        )
                    },
                )
            }
        }
        if (state.categories.isEmpty()) {
            Text(stringResource(R.string.template_no_categories))
        }
        error?.let { TemplateError(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = !saving, onClick = {
                saving = true
                scope.launch {
                    val result = viewModel.save(editingId, title, categoryId, amount, startDate, interval, locale)
                    if (result == TemplateActionResult.SUCCESS) reset() else error = result
                    saving = false
                }
            }) { Text(stringResource(R.string.transaction_save)) }
            if (editingId != null) {
                TextButton(enabled = !saving, onClick = { reset() }) {
                    Text(stringResource(R.string.category_cancel))
                }
            }
        }
        if (state.templates.isEmpty()) Text(stringResource(R.string.template_empty))
        state.templates.forEach { template ->
            val category = state.categories.firstOrNull { it.id == template.categoryId }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(template.title, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.template_amount_value, template.amount.formatForUi(locale)))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    category?.let {
                        Box(
                            Modifier.size(10.dp).background(Color(it.colorHex.toColorInt()), CircleShape),
                        )
                    }
                    Text(
                        stringResource(
                            R.string.template_category_value,
                            category?.name ?: stringResource(R.string.transaction_unknown_category),
                        ),
                    )
                }
                Text(
                    stringResource(
                        R.string.template_start_value,
                        scheduleStartDate(
                            month = template.schedule.startMonth,
                            dayOfMonth = template.schedule.startDayOfMonth,
                        ).format(
                            DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)
                                .withLocale(locale),
                        ),
                    ),
                )
                Text(pluralStringResource(
                    R.plurals.template_interval_value,
                    template.schedule.intervalMonths,
                    template.schedule.intervalMonths,
                ))
                Row {
                    TextButton(onClick = {
                        editingId = template.id
                        title = template.title
                        amount = template.amount.formatAsAmountInput(locale)
                        startDate = scheduleStartDate(
                            month = template.schedule.startMonth,
                            dayOfMonth = template.schedule.startDayOfMonth,
                        ).toString()
                        interval = template.schedule.intervalMonths.toString()
                        categoryId = template.categoryId
                        error = null
                        scope.launch { scrollState.animateScrollTo(0) }
                    }) { Text(stringResource(R.string.category_edit)) }
                    TextButton(onClick = { error = null; deletingId = template.id }) {
                        Text(stringResource(R.string.transaction_delete))
                    }
                }
            }
        }
    }

    deletingId?.let { id ->
        AlertDialog(
            onDismissRequest = { if (!saving) deletingId = null },
            title = { Text(stringResource(R.string.template_delete_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.template_delete_message))
                    error?.let { TemplateError(it) }
                }
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    saving = true
                    scope.launch {
                        val result = viewModel.delete(id)
                        if (result == TemplateActionResult.SUCCESS) {
                            deletingId = null
                            if (editingId == id) reset()
                        } else error = result
                        saving = false
                    }
                }) { Text(stringResource(R.string.transaction_delete)) }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { deletingId = null }) {
                    Text(stringResource(R.string.category_cancel))
                }
            },
        )
    }

    val choice = state.pending.firstOrNull()
    val template = state.templates.firstOrNull { it.id == choice?.templateId }
    val bottle = state.bottles.firstOrNull { it.id == choice?.bottleId }
    if (choice != null && template != null && bottle != null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.template_apply_title)) },
            text = {
                Column {
                    Text(
                        stringResource(
                            R.string.template_apply_message,
                            bottle.yearMonth.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                        ),
                    )
                    error?.let { TemplateError(it) }
                }
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    saving = true
                    scope.launch {
                        val result = viewModel.answer(choice, true)
                        error = result.takeUnless { it == TemplateActionResult.SUCCESS }
                        saving = false
                    }
                }) { Text(stringResource(R.string.template_yes)) }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = {
                    saving = true
                    scope.launch {
                        val result = viewModel.answer(choice, false)
                        error = result.takeUnless { it == TemplateActionResult.SUCCESS }
                        saving = false
                    }

                }) { Text(stringResource(R.string.template_no)) }
            },
        )
    }

    if (monthPickerOpen) {
        val selected = parseStartDate(startDate)
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = selected.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            yearRange = 1..9999,
        )
        DatePickerDialog(
            onDismissRequest = { monthPickerOpen = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { selectedMillis ->
                        startDate = Instant.ofEpochMilli(selectedMillis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    error = null
                    monthPickerOpen = false
                }) { Text(stringResource(R.string.transaction_date_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { monthPickerOpen = false }) {
                    Text(stringResource(R.string.category_cancel))
                }
            },
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun TemplateError(error: TemplateActionResult) {
    val message = when (error) {
        TemplateActionResult.INVALID_INPUT -> R.string.template_error
        TemplateActionResult.UNAVAILABLE -> R.string.template_unavailable
        TemplateActionResult.STORAGE_ERROR -> R.string.template_storage_error
        TemplateActionResult.SUCCESS -> return
    }
    Text(stringResource(message), color = MaterialTheme.colorScheme.error)
}
