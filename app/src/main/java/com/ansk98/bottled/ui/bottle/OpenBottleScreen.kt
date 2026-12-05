package com.ansk98.bottled.ui.bottle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.ansk98.bottled.R
import com.ansk98.bottled.ui.BottledIcon
import com.ansk98.bottled.ui.BottledIconType
import com.ansk98.bottled.domain.model.BottleCategorySpending
import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.ExpenseTransaction
import com.ansk98.bottled.domain.model.calculateBottleVisualization
import com.ansk98.bottled.ui.formatting.EuroAmountInputErrorText
import com.ansk98.bottled.ui.formatting.EuroAmountInputError
import com.ansk98.bottled.ui.formatting.formatAsAmountInput
import com.ansk98.bottled.ui.formatting.formatForUi
import com.ansk98.bottled.ui.transaction.TransactionManagementUiState
import com.ansk98.bottled.ui.transaction.TransactionManagementViewModel
import com.ansk98.bottled.ui.transaction.TransactionEditorDialog
import com.ansk98.bottled.ui.transaction.operationErrorText
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

/** Displays setup when no bottle exists and live capacity/balance for the open bottle. */
@Composable
fun OpenBottleScreen(
    viewModel: OpenBottleViewModel,
    transactionViewModel: TransactionManagementViewModel,
    onManageCategories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val transactionState by transactionViewModel.uiState.collectAsState()
    val locale = Locale.getDefault()

    val openState = state as? OpenBottleUiState.Open
    LaunchedEffect(
        openState?.bottle?.id,
        transactionState.bottle?.id,
        transactionState.totalSpendingCents,
    ) {
        if (
            !transactionState.isLoading &&
            openState?.bottle?.id != null &&
            openState.bottle.id == transactionState.bottle?.id
        ) {
            viewModel.updateTotalSpending(transactionState.totalSpendingCents)
        }
    }

    when (val currentState = state) {
        OpenBottleUiState.Loading -> {
            Column(
                modifier = modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
            }
        }
        is OpenBottleUiState.Setup -> SetupContent(
            state = currentState,
            onAmountChanged = viewModel::clearValidationError,
            onCreateBottle = { amount -> viewModel.createFirstBottle(amount, locale) },
            modifier = modifier,
        )
        is OpenBottleUiState.Open -> OpenBottleContent(
            state = currentState,
            locale = locale,
            transactionViewModel = transactionViewModel,
            transactionState = transactionState,
            onAmountChanged = viewModel::clearValidationError,
            onSaveCapacity = { amount -> viewModel.updateCapacity(amount, locale) },
            onManageCategories = onManageCategories,
            modifier = modifier,
        )
    }
}

@Composable
private fun SetupContent(
    state: OpenBottleUiState.Setup,
    onAmountChanged: () -> Unit,
    onCreateBottle: (String) -> Unit,
    modifier: Modifier,
) {
    var amount by rememberSaveable { mutableStateOf("") }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.first_launch_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.first_launch_message),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = amount,
                    onValueChange = {
                        amount = it
                        onAmountChanged()
                    },
                    label = { Text(stringResource(R.string.capacity_input_label)) },
                    isError = state.validationError != null,
                    supportingText = state.validationError?.let { error ->
                        { Text(EuroAmountInputErrorText(error)) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                Button(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    onClick = { onCreateBottle(amount) },
                    enabled = !state.isSaving,
                ) {
                    Text(stringResource(R.string.create_bottle))
                }
            }
        }
    }
}

@Composable
private fun OpenBottleContent(
    state: OpenBottleUiState.Open,
    locale: Locale,
    transactionViewModel: TransactionManagementViewModel,
    transactionState: TransactionManagementUiState,
    onAmountChanged: () -> Unit,
    onSaveCapacity: (String) -> Boolean,
    onManageCategories: () -> Unit,
    modifier: Modifier,
) {
    val month = state.bottle.yearMonth.month.getDisplayName(TextStyle.FULL, locale)
    val categorySpending = remember(transactionState.categories, transactionState.transactions) {
        val totalsByCategory = transactionState.transactions.fold(mutableMapOf<Long, Long>()) { totals, transaction ->
            val current = totals[transaction.categoryId] ?: 0L
            val amount = transaction.amountCents.cents
            totals[transaction.categoryId] = if (Long.MAX_VALUE - current < amount) {
                Long.MAX_VALUE
            } else {
                current + amount
            }
            totals
        }
        transactionState.categories.mapNotNull { category ->
            totalsByCategory[category.id]?.let { categoryTotal ->
                BottleCategorySpending(
                    categoryId = category.id,
                    name = category.name,
                    colorHex = category.colorHex,
                    spendingCents = EuroCents(categoryTotal),
                )
            }
        }
    }
    val visualization = remember(categorySpending, state.bottle.totalCapacityCents) {
        calculateBottleVisualization(state.bottle.totalCapacityCents, categorySpending)
    }
    var isPopupOpen by rememberSaveable(state.bottle.id) { mutableStateOf(false) }
    var expandedCategoryId by rememberSaveable(state.bottle.id) { mutableStateOf<Long?>(null) }
    var isAddDialogOpen by rememberSaveable(state.bottle.id) { mutableStateOf(false) }
    var isSettingsMenuOpen by rememberSaveable(state.bottle.id) { mutableStateOf(false) }
    var isCapacityDialogOpen by rememberSaveable(state.bottle.id) { mutableStateOf(false) }
    var capacityInput by rememberSaveable(state.bottle.id, state.bottle.totalCapacityCents, locale) {
        mutableStateOf(state.bottle.totalCapacityCents.formatAsAmountInput(locale))
    }
    val addActionDescription = stringResource(R.string.transaction_add)
    val settingsDescription = stringResource(R.string.settings_menu_label)

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(96.dp))
            BoxWithConstraints(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val header = stringResource(
                    R.string.bottle_month_header,
                    month.uppercase(locale),
                    state.bottle.yearMonth.year,
                )
                val headerStyle = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Medium,
                )
                val textMeasurer = rememberTextMeasurer()
                val minimumWidth = textMeasurer.measure(
                    text = header,
                    style = headerStyle.copy(fontSize = 10.sp),
                    maxLines = 1,
                    softWrap = false,
                ).size.width
                val availableWidth = with(LocalDensity.current) { maxWidth.toPx() }
                Text(
                    text = header,
                    style = headerStyle,
                    textAlign = TextAlign.Center,
                    maxLines = if (minimumWidth > availableWidth) 2 else 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 22.sp),
                )
            }
            IconButton(
                onClick = {
                    transactionViewModel.clearErrors()
                    isAddDialogOpen = true
                },
                modifier = Modifier.semantics {
                    contentDescription = addActionDescription
                },
                enabled = !transactionState.isLoading && !transactionState.isSaving,
            ) {
                BottledIcon(BottledIconType.ADD, tint = MaterialTheme.colorScheme.primary)
            }
            Box {
                IconButton(
                    onClick = { isSettingsMenuOpen = true },
                    modifier = Modifier
                        .width(48.dp)
                        .semantics {
                            contentDescription = settingsDescription
                        },
                ) {
                    BottledIcon(BottledIconType.SETTINGS, tint = MaterialTheme.colorScheme.primary)
                }
                DropdownMenu(
                    expanded = isSettingsMenuOpen,
                    onDismissRequest = { isSettingsMenuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.settings_manage_categories)) },
                        leadingIcon = { BottledIcon(BottledIconType.CATEGORY) },
                        onClick = {
                            isSettingsMenuOpen = false
                            onManageCategories()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.settings_adjust_capacity)) },
                        leadingIcon = { BottledIcon(BottledIconType.CAPACITY) },
                        onClick = {
                            isSettingsMenuOpen = false
                            capacityInput = state.bottle.totalCapacityCents.formatAsAmountInput(locale)
                            onAmountChanged()
                            isCapacityDialogOpen = true
                        },
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            val chartHeight = maxOf(maxHeight, 180.dp + 64.dp * fontScale * categorySpending.size)
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            ) {
                BottleVisualization(
                    categories = categorySpending,
                    geometry = visualization,
                    remainingLabel = stringResource(R.string.remaining_label),
                    remainingAmount = state.balance.remainingCents.formatForUi(locale),
                    locale = locale,
                    onBottleClick = {
                        expandedCategoryId = null
                        isPopupOpen = true
                    },
                    onCategoryClick = { categoryId ->
                        expandedCategoryId = categoryId
                        isPopupOpen = true
                    },
                    modifier = Modifier.fillMaxWidth().height(chartHeight),
                )
            }
        }
    }

    if (isAddDialogOpen) {
        TransactionEditorDialog(
            bottle = state.bottle,
            transaction = null,
            categories = transactionState.availableCategories,
            transactionDate = null,
            defaultDate = transactionViewModel.defaultDateForOpenBottle(state.bottle),
            amountError = transactionState.amountError,
            inputError = transactionState.inputError,
            operationError = transactionState.operationError,
            isSaving = transactionState.isSaving,
            onDismiss = { isAddDialogOpen = false },
            onInputChanged = transactionViewModel::clearErrors,
            onSave = transactionViewModel::saveTransaction,
        )
    }
    if (isCapacityDialogOpen) {
        AlertDialog(
            onDismissRequest = { isCapacityDialogOpen = false },
            title = { Text(stringResource(R.string.capacity_edit_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.capacity_edit_description),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = capacityInput,
                        onValueChange = {
                            capacityInput = it
                            onAmountChanged()
                        },
                        label = { Text(stringResource(R.string.capacity_input_label)) },
                        isError = state.validationError != null,
                        supportingText = state.validationError?.let { error ->
                            { Text(EuroAmountInputErrorText(error)) }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (onSaveCapacity(capacityInput)) {
                            isCapacityDialogOpen = false
                        }
                    },
                    enabled = !state.isSavingCapacity,
                ) {
                    Text(stringResource(R.string.save_capacity))
                }
            },
            dismissButton = {
                TextButton(onClick = { isCapacityDialogOpen = false }) {
                    Text(stringResource(R.string.category_cancel))
                }
            },
        )
    }
    if (isPopupOpen) {
        TransactionPopupDialog(
            state = transactionState,
            viewModel = transactionViewModel,
            locale = locale,
            expandedCategoryId = expandedCategoryId,
            onCategoryClick = { categoryId ->
                expandedCategoryId = if (expandedCategoryId == categoryId) null else categoryId
            },
            onDismiss = { isPopupOpen = false },
        )
    }
}

@Composable
private fun TransactionPopupDialog(
    state: TransactionManagementUiState,
    viewModel: TransactionManagementViewModel,
    locale: Locale,
    expandedCategoryId: Long?,
    onCategoryClick: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var editorTransaction by remember { mutableStateOf<ExpenseTransaction?>(null) }
    var deleteCandidate by remember { mutableStateOf<ExpenseTransaction?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val canEdit = state.bottle?.isSealed == false && !state.isLoading && !state.isSaving
    val categoriesById = state.categories.associateBy(Category::id)
    val transactionsByCategory = state.transactions.groupBy(ExpenseTransaction::categoryId)
    val groups = state.categories
        .filter { category ->
            transactionsByCategory.containsKey(category.id) || category.id == expandedCategoryId
        }
        .map { category ->
            TransactionPopupGroup(
                categoryId = category.id,
                name = category.name,
                colorHex = category.colorHex,
                transactions = transactionsByCategory[category.id].orEmpty(),
            )
        }
        .plus(
            transactionsByCategory
                .filterKeys { categoryId -> categoriesById[categoryId] == null }
                .map { (categoryId, transactions) ->
                    TransactionPopupGroup(
                        categoryId = categoryId,
                        name = stringResource(R.string.transaction_unknown_category),
                        colorHex = null,
                        transactions = transactions,
                    )
                },
        )
        .sortedBy(TransactionPopupGroup::name)
    val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)

    if (editorTransaction == null && deleteCandidate == null) AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.transactions_title)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.isLoading) {
                    Text(stringResource(R.string.transactions_loading))
                } else if (groups.isEmpty()) {
                    Text(stringResource(R.string.transactions_empty))
                } else {
                    groups.forEach { group ->
                        val categoryTotal = group.transactions.fold(0L) { total, transaction ->
                            val cents = transaction.amountCents.cents
                            if (Long.MAX_VALUE - total < cents) Long.MAX_VALUE else total + cents
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onCategoryClick(group.categoryId) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            group.colorHex?.let { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(
                                            Color(android.graphics.Color.parseColor(hex)),
                                            CircleShape,
                                        ),
                                )
                            }
                            Text(
                                text = group.name,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = EuroCents(categoryTotal).formatForUi(locale),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        if (expandedCategoryId == group.categoryId) {
                            if (group.transactions.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.transactions_empty),
                                    modifier = Modifier.padding(start = 20.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            } else {
                                group.transactions.forEach { transaction ->
                                    key(transaction.id) {
                                        SwipeableTransactionRow(
                                            title = transaction.note?.takeIf(String::isNotBlank)
                                                ?: stringResource(R.string.transaction_untitled),
                                            details = stringResource(
                                                R.string.transaction_popup_row,
                                                dateFormatter.format(viewModel.localDate(transaction.timestamp)),
                                                transaction.amountCents.formatForUi(locale),
                                            ),
                                            enabled = canEdit,
                                            onEdit = {
                                                viewModel.clearErrors()
                                                editorTransaction = transaction
                                            },
                                            onDelete = {
                                                viewModel.clearErrors()
                                                deleteCandidate = transaction
                                            },
                                            modifier = Modifier.padding(start = 20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )

    editorTransaction?.let { transaction ->
        state.bottle?.let { bottle ->
            val currentArchivedCategory = state.categories
                .firstOrNull { it.id == transaction.categoryId && it.isArchived }
            TransactionEditorDialog(
                bottle = bottle,
                transaction = transaction,
                categories = state.availableCategories + listOfNotNull(currentArchivedCategory),
                transactionDate = viewModel.localDate(transaction.timestamp),
                defaultDate = viewModel.defaultDateForOpenBottle(bottle),
                amountError = state.amountError,
                inputError = state.inputError,
                operationError = state.operationError,
                isSaving = state.isSaving,
                onDismiss = { editorTransaction = null },
                onInputChanged = viewModel::clearErrors,
                onSave = viewModel::saveTransaction,
            )
        }
    }

    deleteCandidate?.let { transaction ->
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) deleteCandidate = null },
            title = { Text(stringResource(R.string.transaction_delete_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.transaction_delete_message))
                    state.operationError?.let { error ->
                        Text(operationErrorText(error), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isSaving,
                    onClick = {
                        coroutineScope.launch {
                            if (viewModel.deleteTransaction(transaction.id)) {
                                deleteCandidate = null
                            }
                        }
                    },
                ) { Text(stringResource(R.string.transaction_delete)) }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isSaving,
                    onClick = { deleteCandidate = null },
                ) { Text(stringResource(R.string.category_cancel)) }
            },
        )
    }
}

private data class TransactionPopupGroup(
    val categoryId: Long,
    val name: String,
    val colorHex: String?,
    val transactions: List<ExpenseTransaction>,
)

@Composable
private fun MetricCard(
    label: String,
    amount: String,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}
