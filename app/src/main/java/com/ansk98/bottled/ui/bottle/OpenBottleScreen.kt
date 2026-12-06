package com.ansk98.bottled.ui.bottle

import android.database.sqlite.SQLiteException
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import com.ansk98.bottled.R
import com.ansk98.bottled.ui.BottledIcon
import com.ansk98.bottled.ui.BottledIconType
import com.ansk98.bottled.domain.model.BottleCategorySpending
import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.ExpenseTransaction
import com.ansk98.bottled.domain.model.calculateBottleVisualization
import com.ansk98.bottled.domain.repository.BottleMonthAlreadyExistsException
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
import java.time.Month
import java.time.YearMonth
import java.util.Locale
import kotlinx.coroutines.launch

/** Displays setup when no bottle exists and the currently selected bottle otherwise. */
@Composable
fun OpenBottleScreen(
    viewModel: OpenBottleViewModel,
    transactionViewModel: TransactionManagementViewModel,
    onManageCategories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val transactionState by transactionViewModel.uiState.collectAsState()
    val breakError by viewModel.breakError.collectAsState()
    val context = LocalContext.current
    val breakErrorMessage = stringResource(R.string.break_bottle_error)
    val locale = Locale.getDefault()

    LaunchedEffect(breakError) {
        if (breakError) {
            Toast.makeText(context, breakErrorMessage, Toast.LENGTH_SHORT).show()
            viewModel.clearBreakError()
        }
    }

    val openState = state as? OpenBottleUiState.Bottle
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
        is OpenBottleUiState.Bottle -> OpenBottleContent(
            state = currentState,
            isBreaking = currentState.isBreaking,
            viewModel = viewModel,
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
                if (state.storageError) {
                    Text(
                        text = stringResource(R.string.first_launch_storage_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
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
    state: OpenBottleUiState.Bottle,
    isBreaking: Boolean,
    viewModel: OpenBottleViewModel,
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
    val bottleStatus = stringResource(
        if (state.bottle.isSealed) R.string.bottle_status_sealed else R.string.bottle_status_active,
    )
    val bottleCondition = stringResource(
        if (visualization.isOverflowing) R.string.bottle_status_overflowing
        else R.string.bottle_status_within_capacity,
    )
    val remainingAmount = state.balance.remainingCents.formatForUi(locale)
    val bottleAccessibilityDescription = stringResource(
        R.string.bottle_visualization_accessibility,
        month,
        state.bottle.yearMonth.year,
        bottleStatus,
        bottleCondition,
        stringResource(R.string.remaining_label),
        remainingAmount,
    )
    var isPopupOpen by rememberSaveable(state.bottle.id) { mutableStateOf(false) }
    var expandedCategoryId by rememberSaveable(state.bottle.id) { mutableStateOf<Long?>(null) }
    var isAddDialogOpen by rememberSaveable(state.bottle.id) { mutableStateOf(false) }
    var isSealConfirmationOpen by rememberSaveable(state.bottle.id) { mutableStateOf(false) }
    var isMonthPickerOpen by rememberSaveable(state.bottle.id) { mutableStateOf(false) }
    var isMonthUpdateInProgress by rememberSaveable(state.bottle.id) { mutableStateOf(false) }
    var pendingBottleMonth by rememberSaveable(state.bottle.id) { mutableStateOf<String?>(null) }
    var isSettingsMenuOpen by rememberSaveable(state.bottle.id) { mutableStateOf(false) }
    var settingsMenuIsSealed by rememberSaveable(state.bottle.id) {
        mutableStateOf(state.bottle.isSealed)
    }
    var isCapacityDialogOpen by rememberSaveable(state.bottle.id) { mutableStateOf(false) }
    var isBreakConfirmationOpen by rememberSaveable(state.bottle.id) { mutableStateOf(false) }
    val smashProgress = remember(state.bottle.id) { Animatable(0f) }
    val sealProgress = remember(state.bottle.id) {
        Animatable(if (state.bottle.isSealed) 1f else 0f)
    }
    var capacityInput by rememberSaveable(state.bottle.id, state.bottle.totalCapacityCents, locale) {
        mutableStateOf(state.bottle.totalCapacityCents.formatAsAmountInput(locale))
    }
    val addActionDescription = stringResource(R.string.transaction_add)
    val settingsDescription = stringResource(R.string.settings_menu_label)
    val monthPickerDescription = stringResource(R.string.bottle_month_picker_description)
    val monthChangeErrorMessage = stringResource(R.string.bottle_month_change_error)
    val unsealErrorMessage = stringResource(R.string.unseal_bottle_error)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    BackHandler(enabled = isBreaking) {}
    LaunchedEffect(isBreaking) {
        smashProgress.snapTo(0f)
        if (isBreaking) {
            smashProgress.animateTo(1f, tween(BOTTLE_SMASH_DURATION_MILLIS, easing = LinearEasing))
        }
    }
    LaunchedEffect(state.bottle.id, state.bottle.isSealed) {
        val target = if (state.bottle.isSealed) 1f else 0f
        if (sealProgress.value != target) sealProgress.animateTo(target, tween(500))
    }
    LaunchedEffect(state.bottle.isSealed) {
        if (isSettingsMenuOpen && settingsMenuIsSealed != state.bottle.isSealed) {
            isSettingsMenuOpen = false
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(96.dp))
            BoxWithConstraints(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val header = stringResource(
                    R.string.bottle_month_header,
                    month,
                    state.bottle.yearMonth.year,
                )
                val headerStyle = MaterialTheme.typography.headlineSmall
                val textMeasurer = rememberTextMeasurer()
                val minimumWidth = textMeasurer.measure(
                    text = header,
                    style = headerStyle.copy(fontSize = 10.sp),
                    maxLines = 1,
                    softWrap = false,
                ).size.width
                val availableWidth = with(LocalDensity.current) { maxWidth.toPx() }
                TextButton(
                    onClick = {
                        isMonthPickerOpen = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerLow,
                            MaterialTheme.shapes.large,
                        )
                        .semantics { contentDescription = monthPickerDescription },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    enabled = !transactionState.isLoading &&
                        transactionState.bottle?.id == state.bottle.id &&
                        !isMonthUpdateInProgress && !isBreaking,
                ) {
                    Text(
                        text = header,
                        style = headerStyle,
                        textAlign = TextAlign.Center,
                        maxLines = if (minimumWidth > availableWidth) 2 else 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 24.sp),
                    )
                }
            }
            if (state.bottle.isSealed) {
                Spacer(Modifier.width(48.dp))
            } else {
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        transactionViewModel.clearErrors()
                        isAddDialogOpen = true
                    },
                    modifier = Modifier.semantics {
                        contentDescription = addActionDescription
                    }.background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    enabled = !transactionState.isLoading && !transactionState.isSaving && !isBreaking,
                ) {
                    BottledIcon(BottledIconType.ADD, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.width(8.dp))
            Box {
                IconButton(
                    onClick = {
                        settingsMenuIsSealed = state.bottle.isSealed
                        isSettingsMenuOpen = true
                    },
                    enabled = !isBreaking,
                    modifier = Modifier
                        .width(48.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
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
                    if (settingsMenuIsSealed) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.settings_unseal_bottle)) },
                            leadingIcon = { BottledIcon(BottledIconType.BOTTLE) },
                            enabled = !state.isUnsealing || !isSettingsMenuOpen,
                            onClick = {
                                isSettingsMenuOpen = false
                                coroutineScope.launch {
                                    if (!viewModel.unsealBottle()) {
                                        Toast.makeText(
                                            context,
                                            unsealErrorMessage,
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                            },
                        )
                    } else {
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
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.settings_seal_bottle)) },
                            leadingIcon = { BottledIcon(BottledIconType.SEAL) },
                            enabled = !state.isSealing &&
                                !transactionState.isLoading &&
                                !transactionState.isSaving,
                            onClick = {
                                isSettingsMenuOpen = false
                                viewModel.clearSealError()
                                isSealConfirmationOpen = true
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.settings_break_bottle)) },
                        leadingIcon = { BottledIcon(BottledIconType.HAMMER) },
                        enabled = !state.isSealing &&
                            !state.isUnsealing &&
                            !state.isSavingCapacity &&
                            !transactionState.isLoading &&
                            !transactionState.isSaving,
                        onClick = {
                            isSettingsMenuOpen = false
                            isBreakConfirmationOpen = true
                        },
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            val density = LocalDensity.current
            val fontScale = density.fontScale.coerceAtLeast(1f)
            val chartHeight = maxOf(maxHeight, 180.dp + 64.dp * fontScale * categorySpending.size)
            val chartScrollState = rememberScrollState()
            LaunchedEffect(isBreaking, sealProgress.isRunning, chartHeight, maxHeight) {
                if (isBreaking) {
                    chartScrollState.scrollTo(with(density) { ((chartHeight - maxHeight) / 2).roundToPx() })
                } else if (sealProgress.isRunning) {
                    val bottleHeight = minOf(chartHeight * 0.80f, maxWidth * 1.45f, 560.dp)
                    val neckPosition = (chartHeight - bottleHeight) / 2
                    val scrollTarget = (neckPosition - maxHeight * 0.25f).coerceAtLeast(0.dp)
                    chartScrollState.scrollTo(with(density) { scrollTarget.roundToPx() })
                }
            }
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(chartScrollState),
            ) {
                BottleVisualization(
                    categories = categorySpending,
                    geometry = visualization,
                    isSealed = state.bottle.isSealed,
                    accessibilityDescription = bottleAccessibilityDescription,
                    sealProgress = sealProgress.value,
                    remainingLabel = stringResource(R.string.remaining_label),
                    remainingAmount = remainingAmount,
                    locale = locale,
                    onBottleClick = {
                        if (!isBreaking) {
                            expandedCategoryId = null
                            isPopupOpen = true
                        }
                    },
                    onCategoryClick = { categoryId ->
                        if (!isBreaking) {
                            expandedCategoryId = categoryId
                            isPopupOpen = true
                        }
                    },
                    smashProgress = if (isBreaking) smashProgress.value else null,
                    modifier = Modifier.fillMaxWidth().height(chartHeight),
                )
            }
        }
    }

    if (isAddDialogOpen && !state.bottle.isSealed) {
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
    if (isSealConfirmationOpen) {
        AlertDialog(
            onDismissRequest = {
                if (!state.isSealing) isSealConfirmationOpen = false
            },
            title = { Text(stringResource(R.string.seal_bottle_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.seal_bottle_message))
                    if (state.sealError) {
                        Text(
                            text = stringResource(R.string.seal_bottle_error),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isSealing,
                    onClick = {
                        viewModel.clearSealError()
                        coroutineScope.launch {
                            if (viewModel.sealBottle()) {
                                isSealConfirmationOpen = false
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.seal_bottle_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isSealing,
                    onClick = { isSealConfirmationOpen = false },
                ) {
                    Text(stringResource(R.string.category_cancel))
                }
            },
        )
    }
    if (isBreakConfirmationOpen) {
        AlertDialog(
            onDismissRequest = { isBreakConfirmationOpen = false },
            title = { Text(stringResource(R.string.break_bottle_title)) },
            text = { Text(stringResource(R.string.break_bottle_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        isBreakConfirmationOpen = false
                        if (!viewModel.breakBottle(state.bottle.id)) {
                            Toast.makeText(context, R.string.break_bottle_error, Toast.LENGTH_SHORT).show()
                        }
                    },
                ) { Text(stringResource(R.string.settings_break_bottle)) }
            },
            dismissButton = {
                TextButton(onClick = { isBreakConfirmationOpen = false }) {
                    Text(stringResource(R.string.category_cancel))
                }
            },
        )
    }
    if (isMonthPickerOpen) {
        BottleMonthPickerDialog(
            currentMonth = state.bottle.yearMonth,
            locale = locale,
            onDismiss = { isMonthPickerOpen = false },
            onMonthSelected = { selectedMonth ->
                isMonthPickerOpen = false
                isMonthUpdateInProgress = true
                coroutineScope.launch {
                    try {
                        when (viewModel.selectBottleForMonth(selectedMonth)) {
                            BottleMonthSelectionResult.EXISTING -> Unit
                            BottleMonthSelectionResult.CONFIRMATION_REQUIRED ->
                                pendingBottleMonth = selectedMonth.toString()
                            BottleMonthSelectionResult.CREATED -> Unit
                            null -> Toast.makeText(
                                context,
                                monthChangeErrorMessage,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    } catch (_: SQLiteException) {
                        Toast.makeText(
                            context,
                            monthChangeErrorMessage,
                            Toast.LENGTH_SHORT,
                        ).show()
                    } catch (_: BottleMonthAlreadyExistsException) {
                        Toast.makeText(
                            context,
                            monthChangeErrorMessage,
                            Toast.LENGTH_SHORT,
                        ).show()
                    } finally {
                        isMonthUpdateInProgress = false
                    }
                }
            },
        )
    }
    pendingBottleMonth?.let { monthValue ->
        val month = YearMonth.parse(monthValue)
        val monthLabel = stringResource(
            R.string.bottle_month_header,
            month.month.getDisplayName(TextStyle.FULL, locale),
            month.year,
        )
        AlertDialog(
            onDismissRequest = { pendingBottleMonth = null },
            title = { Text(stringResource(R.string.bottle_month_create_title, monthLabel)) },
            confirmButton = {
                TextButton(
                    enabled = !isMonthUpdateInProgress,
                    onClick = {
                        pendingBottleMonth = null
                        isMonthUpdateInProgress = true
                        coroutineScope.launch {
                            try {
                                if (viewModel.createBottleForMonth(month) == null) {
                                    Toast.makeText(
                                        context,
                                        monthChangeErrorMessage,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            } catch (_: SQLiteException) {
                                Toast.makeText(
                                    context,
                                    monthChangeErrorMessage,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } catch (_: BottleMonthAlreadyExistsException) {
                                Toast.makeText(
                                    context,
                                    monthChangeErrorMessage,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } finally {
                                isMonthUpdateInProgress = false
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.create_bottle))
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isMonthUpdateInProgress,
                    onClick = { pendingBottleMonth = null },
                ) {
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
private fun BottleMonthPickerDialog(
    currentMonth: YearMonth,
    locale: Locale,
    onDismiss: () -> Unit,
    onMonthSelected: (YearMonth) -> Unit,
) {
    var selectedYear by rememberSaveable(currentMonth) {
        mutableIntStateOf(currentMonth.year)
    }
    val previousYearDescription = stringResource(R.string.bottle_month_picker_previous_year)
    val nextYearDescription = stringResource(R.string.bottle_month_picker_next_year)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bottle_month_picker_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = { selectedYear -= 1 },
                        enabled = selectedYear > 1,
                        modifier = Modifier.semantics {
                            contentDescription = previousYearDescription
                        },
                    ) {
                        Text("‹")
                    }
                    Text(
                        text = selectedYear.toString(),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    IconButton(
                        onClick = { selectedYear += 1 },
                        enabled = selectedYear < 9999,
                        modifier = Modifier.semantics {
                            contentDescription = nextYearDescription
                        },
                    ) {
                        Text("›")
                    }
                }
                Month.values().toList().chunked(3).forEach { monthRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        monthRow.forEach { month ->
                            val onClick = {
                                onMonthSelected(YearMonth.of(selectedYear, month.value))
                            }
                            val monthLabel = month.getDisplayName(TextStyle.SHORT, locale)
                            if (
                                selectedYear == currentMonth.year &&
                                month == currentMonth.month
                            ) {
                                Button(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    onClick = onClick,
                                ) {
                                    Text(monthLabel)
                                }
                            } else {
                                TextButton(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    onClick = onClick,
                                ) {
                                    Text(monthLabel)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.category_cancel))
            }
        },
    )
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
                        val categoryStateDescription = stringResource(
                            if (expandedCategoryId == group.categoryId) {
                                R.string.transactions_category_expanded
                            } else {
                                R.string.transactions_category_collapsed
                            },
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .semantics { stateDescription = categoryStateDescription }
                                .clickable(role = Role.Button) { onCategoryClick(group.categoryId) },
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
