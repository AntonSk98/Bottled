package com.ansk98.bottled.ui.bottle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ansk98.bottled.R
import com.ansk98.bottled.ui.formatting.EuroAmountInputErrorText
import com.ansk98.bottled.ui.formatting.EuroAmountInputError
import com.ansk98.bottled.ui.formatting.formatAsAmountInput
import com.ansk98.bottled.ui.formatting.formatForUi
import com.ansk98.bottled.ui.transaction.TransactionManagementSection
import com.ansk98.bottled.ui.transaction.TransactionManagementViewModel
import java.time.format.TextStyle
import java.util.Locale

/** Displays setup when no bottle exists and live capacity/balance for the open bottle. */
@Composable
fun OpenBottleScreen(
    viewModel: OpenBottleViewModel,
    transactionViewModel: TransactionManagementViewModel,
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
            onAmountChanged = viewModel::clearValidationError,
            onSaveCapacity = { amount -> viewModel.updateCapacity(amount, locale) },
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
    onAmountChanged: () -> Unit,
    onSaveCapacity: (String) -> Unit,
    modifier: Modifier,
) {
    var amount by rememberSaveable(state.bottle.id, state.bottle.totalCapacityCents, locale) {
        mutableStateOf(state.bottle.totalCapacityCents.formatAsAmountInput(locale))
    }
    val month = state.bottle.yearMonth.month.getDisplayName(TextStyle.FULL, locale)
    val isOverflowing = state.balance.isOverflowing
    val balanceContainer = if (isOverflowing) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val balanceContent = if (isOverflowing) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.open_bottle_title, "$month ${state.bottle.yearMonth.year}"),
            style = MaterialTheme.typography.titleLarge,
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = balanceContainer),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.remaining_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = balanceContent,
                )
                Text(
                    text = state.balance.remainingCents.formatForUi(locale),
                    style = MaterialTheme.typography.displaySmall,
                    color = balanceContent,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricCard(
                label = stringResource(R.string.capacity_metric_label),
                amount = state.bottle.totalCapacityCents.formatForUi(locale),
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                label = stringResource(R.string.overflow_label),
                amount = state.balance.overflowCents.formatForUi(locale),
                modifier = Modifier.weight(1f),
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.capacity_edit_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(R.string.capacity_edit_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                    onClick = { onSaveCapacity(amount) },
                    enabled = !state.isSavingCapacity,
                ) {
                    Text(stringResource(R.string.save_capacity))
                }
            }
        }
        TransactionManagementSection(
            bottle = state.bottle,
            viewModel = transactionViewModel,
        )
    }
}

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
