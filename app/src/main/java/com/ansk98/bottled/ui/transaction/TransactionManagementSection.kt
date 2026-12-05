package com.ansk98.bottled.ui.transaction

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ansk98.bottled.R
import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.ExpenseTransaction
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.model.TransactionInputError
import com.ansk98.bottled.ui.formatting.EuroAmountInputError
import com.ansk98.bottled.ui.formatting.EuroAmountInputErrorText
import com.ansk98.bottled.ui.formatting.formatAsAmountInput
import com.ansk98.bottled.ui.formatting.formatForUi
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.launch

/** Displays open-bottle transactions and their add, edit, and confirmed-delete actions. */
@Composable
fun TransactionManagementSection(
    bottle: MonthlyBottle,
    viewModel: TransactionManagementViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    var editorTransaction by remember { mutableStateOf<ExpenseTransaction?>(null) }
    var isEditorOpen by rememberSaveable(bottle.id) { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ExpenseTransaction?>(null) }
    val coroutineScope = rememberCoroutineScope()

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.transactions_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Button(
                    modifier = Modifier.align(Alignment.End),
                    onClick = {
                        editorTransaction = null
                        viewModel.clearErrors()
                        isEditorOpen = true
                    },
                    enabled = state.bottle?.id == bottle.id && !state.isLoading && !state.isSaving,
                ) {
                    Text(stringResource(R.string.transaction_add))
                }
            }
            if (state.bottle?.id != bottle.id || state.isLoading) {
                Text(
                    text = stringResource(R.string.transactions_loading),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (state.transactions.isEmpty()) {
                Text(
                    text = stringResource(R.string.transactions_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val categoriesById = state.categories.associateBy(Category::id)
                state.transactions.forEach { transaction ->
                    TransactionRow(
                        transaction = transaction,
                        category = categoriesById[transaction.categoryId],
                        date = viewModel.localDate(transaction.timestamp),
                        locale = Locale.getDefault(),
                        enabled = !state.isSaving,
                        onEdit = {
                            editorTransaction = transaction
                            viewModel.clearErrors()
                            isEditorOpen = true
                        },
                        onDelete = { deleteCandidate = transaction },
                    )
                }
            }
            state.operationError?.let { error ->
                Text(
                    text = operationErrorText(error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    if (isEditorOpen) {
        TransactionEditorDialog(
            bottle = bottle,
            transaction = editorTransaction,
            categories = state.availableCategories,
            transactionDate = editorTransaction?.let { viewModel.localDate(it.timestamp) },
            defaultDate = viewModel.defaultDateForOpenBottle(bottle),
            amountError = state.amountError,
            inputError = state.inputError,
            operationError = state.operationError,
            isSaving = state.isSaving,
            onDismiss = { isEditorOpen = false },
            onInputChanged = viewModel::clearErrors,
            onSave = viewModel::saveTransaction,
        )
    }

    deleteCandidate?.let { transaction ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(stringResource(R.string.transaction_delete_title)) },
            text = { Text(stringResource(R.string.transaction_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            if (viewModel.deleteTransaction(transaction.id)) {
                                deleteCandidate = null
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.transaction_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(stringResource(R.string.category_cancel))
                }
            },
        )
    }
}

@Composable
private fun TransactionRow(
    transaction: ExpenseTransaction,
    category: Category?,
    date: LocalDate,
    locale: Locale,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            category?.let {
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .size(14.dp)
                        .background(Color(AndroidColor.parseColor(it.colorHex)), CircleShape),
                )
            }
            Text(
                text = category?.name ?: stringResource(R.string.transaction_unknown_category),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = transaction.amountCents.formatForUi(locale),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Text(
            text = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        transaction.note?.let { note ->
            Text(text = note, style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onEdit, enabled = enabled) {
                Text(stringResource(R.string.category_edit))
            }
            TextButton(onClick = onDelete, enabled = enabled) {
                Text(stringResource(R.string.transaction_delete))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TransactionEditorDialog(
    bottle: MonthlyBottle,
    transaction: ExpenseTransaction?,
    categories: List<Category>,
    transactionDate: LocalDate?,
    defaultDate: LocalDate,
    amountError: EuroAmountInputError?,
    inputError: TransactionInputError?,
    operationError: TransactionManagementError?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onInputChanged: () -> Unit,
    onSave: suspend (Long?, String, Long, LocalDate, String?, Locale) -> Boolean,
) {
    val locale = Locale.getDefault()
    val amountFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var amount by rememberSaveable(transaction?.id, bottle.id) {
        mutableStateOf(transaction?.amountCents?.formatAsAmountInput(locale) ?: "")
    }
    var note by rememberSaveable(transaction?.id, bottle.id) {
        mutableStateOf(transaction?.note.orEmpty())
    }
    var selectedCategoryId by rememberSaveable(transaction?.id, bottle.id) {
        mutableLongStateOf(
            transaction?.categoryId
                ?.takeIf { id -> categories.any { it.id == id } }
                ?: categories.firstOrNull()?.id
                ?: -1L,
        )
    }
    var selectedDateEpochDay by rememberSaveable(transaction?.id, bottle.id) {
        mutableLongStateOf((transactionDate ?: defaultDate).toEpochDay())
    }
    val selectedDate = LocalDate.ofEpochDay(selectedDateEpochDay)
    var isDatePickerOpen by rememberSaveable { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        amountFocusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (transaction == null) R.string.transaction_add_title
                    else R.string.transaction_edit_title,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth().focusRequester(amountFocusRequester),
                    value = amount,
                    onValueChange = {
                        amount = it
                        onInputChanged()
                    },
                    label = { Text(stringResource(R.string.transaction_amount_label)) },
                    isError = amountError != null ||
                        inputError == TransactionInputError.NON_POSITIVE_AMOUNT,
                    supportingText = when {
                        amountError != null -> {
                            { Text(EuroAmountInputErrorText(amountError)) }
                        }
                        inputError == TransactionInputError.NON_POSITIVE_AMOUNT -> {
                            { Text(stringResource(R.string.transaction_error_positive_amount)) }
                        }
                        else -> null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                Text(
                    text = stringResource(R.string.transaction_category_label),
                    style = MaterialTheme.typography.titleSmall,
                )
                Column(
                    modifier = Modifier.heightIn(max = 160.dp).verticalScroll(rememberScrollState()),
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        categories.forEach { category ->
                            FilterChip(
                                selected = selectedCategoryId == category.id,
                                onClick = {
                                    selectedCategoryId = category.id
                                    onInputChanged()
                                },
                                label = { Text(category.name) },
                                leadingIcon = {
                                    androidx.compose.foundation.layout.Box(
                                        Modifier
                                            .size(14.dp)
                                            .background(
                                                Color(AndroidColor.parseColor(category.colorHex)),
                                                CircleShape,
                                            ),
                                    )
                                },
                            )
                        }
                    }
                }
                if (categories.isEmpty()) {
                    Text(
                        text = stringResource(R.string.transaction_no_categories),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = {
                        focusManager.clearFocus()
                        isDatePickerOpen = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(
                            R.string.transaction_date_value,
                            selectedDate.format(
                                DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                                    .withLocale(locale),
                            ),
                        ),
                    )
                }
                if (inputError == TransactionInputError.DATE_OUTSIDE_BOTTLE_MONTH) {
                    Text(
                        text = stringResource(R.string.transaction_error_date),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (inputError == TransactionInputError.CATEGORY_UNAVAILABLE) {
                    Text(
                        text = stringResource(R.string.transaction_error_category),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = note,
                    onValueChange = {
                        note = it
                        onInputChanged()
                    },
                    label = { Text(stringResource(R.string.transaction_note_label)) },
                    singleLine = true,
                )
                operationError?.let { error ->
                    Text(
                        text = operationErrorText(error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    coroutineScope.launch {
                        if (
                            onSave(
                                transaction?.id,
                                amount,
                                selectedCategoryId,
                                selectedDate,
                                note,
                                locale,
                            )
                        ) {
                            onDismiss()
                        }
                    }
                },
                enabled = !isSaving,
            ) {
                Text(stringResource(R.string.transaction_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(stringResource(R.string.category_cancel))
            }
        },
    )

    if (isDatePickerOpen) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val date = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return date.year == bottle.yearMonth.year && date.month == bottle.yearMonth.month
                }

                override fun isSelectableYear(year: Int): Boolean = year == bottle.yearMonth.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { isDatePickerOpen = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { milliseconds ->
                            selectedDateEpochDay = Instant.ofEpochMilli(milliseconds)
                                .atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        }
                        onInputChanged()
                        isDatePickerOpen = false
                    },
                ) {
                    Text(stringResource(R.string.transaction_date_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { isDatePickerOpen = false }) {
                    Text(stringResource(R.string.category_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun operationErrorText(error: TransactionManagementError): String = stringResource(
    when (error) {
        TransactionManagementError.STORAGE -> R.string.transaction_error_storage
        TransactionManagementError.BOTTLE_NOT_OPEN -> R.string.transaction_error_bottle_closed
        TransactionManagementError.CATEGORY_UNAVAILABLE -> R.string.transaction_error_category
        TransactionManagementError.DATE_OUTSIDE_BOTTLE_MONTH -> R.string.transaction_error_date
        TransactionManagementError.TRANSACTION_NOT_FOUND -> R.string.transaction_error_not_found
    },
)
