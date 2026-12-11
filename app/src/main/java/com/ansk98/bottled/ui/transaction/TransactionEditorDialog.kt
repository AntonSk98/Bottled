package com.ansk98.bottled.ui.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.compose.ui.window.DialogProperties
import com.ansk98.bottled.R
import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.ExpenseTransaction
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.model.TransactionInputError
import com.ansk98.bottled.domain.model.matchingTransactionTitles
import com.ansk98.bottled.ui.BottledIcon
import com.ansk98.bottled.ui.BottledIconType
import com.ansk98.bottled.ui.formatting.EuroAmountInputError
import com.ansk98.bottled.ui.formatting.euroAmountInputErrorText
import com.ansk98.bottled.ui.formatting.formatAsAmountInput
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionEditorDialog(
    bottle: MonthlyBottle,
    transaction: ExpenseTransaction?,
    categories: List<Category>,
    titleSuggestions: List<String>,
    transactionDate: LocalDate?,
    defaultDate: LocalDate,
    amountError: EuroAmountInputError?,
    inputError: TransactionInputError?,
    operationError: TransactionManagementError?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onInputChanged: () -> Unit,
    onSave: suspend (Long?, String, Long, LocalDate, String?, Locale) -> Boolean,
    onManageCategories: (() -> Unit)? = null,
) {
    val locale = LocalConfiguration.current.locales[0]
    val focusManager = LocalFocusManager.current
    val titleFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var amount by rememberSaveable(transaction?.id, bottle.id) {
        mutableStateOf(transaction?.amountCents?.formatAsAmountInput(locale) ?: "")
    }
    var titleFieldValue by rememberSaveable(
        transaction?.id,
        bottle.id,
        stateSaver = TextFieldValue.Saver,
    ) {
        mutableStateOf(TextFieldValue(transaction?.note.orEmpty()))
    }
    var selectedCategoryId by rememberSaveable(transaction?.id, bottle.id) {
        mutableLongStateOf(
            transaction?.categoryId
                ?.takeIf { id -> categories.any { it.id == id } }
                ?: -1L,
        )
    }
    var selectedDateEpochDay by rememberSaveable(transaction?.id, bottle.id) {
        mutableLongStateOf((transactionDate ?: defaultDate).toEpochDay())
    }
    val selectedDate = LocalDate.ofEpochDay(selectedDateEpochDay)
    var isDatePickerOpen by rememberSaveable { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val matchingTitles = matchingTransactionTitles(titleSuggestions, titleFieldValue.text)

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        title = {
            Text(
                stringResource(
                    if (transaction == null) R.string.transaction_add_title
                    else R.string.transaction_edit_title,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth().focusRequester(titleFocusRequester),
                        value = titleFieldValue,
                        onValueChange = {
                            titleFieldValue = it
                            onInputChanged()
                        },
                        label = { Text(stringResource(R.string.transaction_title_label)) },
                        isError = inputError == TransactionInputError.TITLE_REQUIRED,
                        supportingText = if (inputError == TransactionInputError.TITLE_REQUIRED) {
                            { Text(stringResource(R.string.transaction_error_title)) }
                        } else {
                            null
                        },
                        singleLine = true,
                    )
                    if (matchingTitles.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            matchingTitles.forEach { title ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        titleFieldValue = TextFieldValue(
                                            text = title,
                                            selection = TextRange(title.length),
                                        )
                                        titleFocusRequester.requestFocus()
                                        keyboardController?.show()
                                        onInputChanged()
                                    },
                                    label = { Text(title) },
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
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
                            { Text(euroAmountInputErrorText(amountError)) }
                        }
                        inputError == TransactionInputError.NON_POSITIVE_AMOUNT -> {
                            { Text(stringResource(R.string.transaction_error_positive_amount)) }
                        }
                        else -> null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.transaction_category_label),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (categories.isEmpty() && onManageCategories != null) {
                        val actionLabel = stringResource(R.string.category_create)
                        IconButton(
                            onClick = {
                                focusManager.clearFocus()
                                onManageCategories()
                            },
                            enabled = !isSaving,
                            modifier = Modifier.semantics { contentDescription = actionLabel },
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp).background(
                                    if (isSaving) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                                    else MaterialTheme.colorScheme.primary,
                                    CircleShape,
                                ),
                                contentAlignment = Alignment.Center,
                            ) {
                                BottledIcon(
                                    BottledIconType.ADD,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (isSaving) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    else MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                }
                if (categories.isNotEmpty()) {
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
                                                Color(category.colorHex.toColorInt()),
                                                CircleShape,
                                            ),
                                    )
                                },
                            )
                        }
                    }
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
                operationError?.let { error ->
                    Text(
                        text = operationErrorText(error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    coroutineScope.launch {
                        if (
                            onSave(
                                transaction?.id,
                                amount,
                                selectedCategoryId,
                                selectedDate,
                                titleFieldValue.text,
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
internal fun operationErrorText(error: TransactionManagementError): String = stringResource(
    when (error) {
        TransactionManagementError.STORAGE -> R.string.transaction_error_storage
        TransactionManagementError.TITLE_REQUIRED -> R.string.transaction_error_title
        TransactionManagementError.BOTTLE_NOT_OPEN -> R.string.transaction_error_bottle_closed
        TransactionManagementError.CATEGORY_UNAVAILABLE -> R.string.transaction_error_category
        TransactionManagementError.DATE_OUTSIDE_BOTTLE_MONTH -> R.string.transaction_error_date
        TransactionManagementError.TRANSACTION_NOT_FOUND -> R.string.transaction_error_not_found
    },
)
