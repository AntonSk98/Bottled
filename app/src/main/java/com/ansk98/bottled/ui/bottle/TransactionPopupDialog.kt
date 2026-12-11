package com.ansk98.bottled.ui.bottle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.ansk98.bottled.R
import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.EuroCents
import com.ansk98.bottled.domain.model.ExpenseTransaction
import com.ansk98.bottled.ui.formatting.formatForUi
import com.ansk98.bottled.ui.transaction.TransactionEditorDialog
import com.ansk98.bottled.ui.transaction.TransactionManagementUiState
import com.ansk98.bottled.ui.transaction.TransactionManagementViewModel
import com.ansk98.bottled.ui.transaction.operationErrorText
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Shows transactions grouped by category with editing and deletion for open bottles. */
@Composable
internal fun TransactionPopupDialog(
    state: TransactionManagementUiState,
    viewModel: TransactionManagementViewModel,
    locale: Locale,
    expandedCategoryId: Long?,
    onCategoryClick: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var editorTransaction by remember { mutableStateOf<ExpenseTransaction?>(null) }
    var deleteCandidate by remember { mutableStateOf<ExpenseTransaction?>(null) }
    var categoryToReveal by remember { mutableStateOf<Long?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val canEdit = state.bottle?.isSealed == false && !state.isLoading && !state.isSaving
    val transactionsByCategory = state.transactions.groupBy(ExpenseTransaction::categoryId)
    val groups = buildTransactionPopupGroups(
        categories = state.categories,
        transactions = state.transactions,
        unknownCategoryName = stringResource(R.string.transaction_unknown_category),
    )
    LaunchedEffect(expandedCategoryId, transactionsByCategory) {
        if (expandedCategoryId != null &&
            !transactionsByCategory.containsKey(expandedCategoryId)
        ) {
            onCategoryClick(expandedCategoryId)
        }
    }
    val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)

    if (editorTransaction == null && deleteCandidate == null) AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.transactions_title))
                latestTransactionTimestamp(state.transactions)?.let { timestamp ->
                    Text(
                        text = stringResource(
                            R.string.transactions_latest_date,
                            dateFormatter.format(viewModel.localDate(timestamp)),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            @Composable
            fun TransactionRow(transaction: ExpenseTransaction) {
                SwipeableTransactionRow(
                    title = transaction.note?.takeIf(String::isNotBlank)
                        ?: stringResource(R.string.transaction_untitled),
                    templateLabel = if (transaction.isFromTemplate) {
                        stringResource(R.string.transaction_template_badge)
                    } else {
                        null
                    },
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
                        val categoryTotal = group.totalSpendingCents
                        val isExpanded = expandedCategoryId == group.categoryId
                        val bringIntoViewRequester = remember(group.categoryId) {
                            BringIntoViewRequester()
                        }
                        var isPlaced by remember(group.categoryId, isExpanded) {
                            mutableStateOf(false)
                        }
                        LaunchedEffect(group.categoryId, isExpanded, categoryToReveal) {
                            if (isExpanded && categoryToReveal == group.categoryId) {
                                snapshotFlow { isPlaced }.first { it }
                                bringIntoViewRequester.bringIntoView()
                                categoryToReveal = null
                            }
                        }
                        val categoryStateDescription = stringResource(
                            if (isExpanded) {
                                R.string.transactions_category_expanded
                            } else {
                                R.string.transactions_category_collapsed
                            },
                        )
                        val categoryActionLabel = stringResource(
                            if (isExpanded) {
                                R.string.transactions_category_collapse
                            } else {
                                R.string.transactions_category_expand
                            },
                        )
                        key(group.categoryId, isExpanded) {
                            Column(
                                modifier = Modifier
                                    .bringIntoViewRequester(bringIntoViewRequester)
                                    .onGloballyPositioned { isPlaced = true },
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .semantics { stateDescription = categoryStateDescription }
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = categoryActionLabel,
                                        ) {
                                            categoryToReveal =
                                                if (isExpanded) null else group.categoryId
                                            onCategoryClick(group.categoryId)
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    group.colorHex?.let { hex ->
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .background(Color(hex.toColorInt()), CircleShape),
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
                                    val indicatorColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    Canvas(modifier = Modifier.size(20.dp)) {
                                        val upper = size.height * if (isExpanded) 0.62f else 0.38f
                                        val lower = size.height * if (isExpanded) 0.38f else 0.62f
                                        drawLine(
                                            color = indicatorColor,
                                            start = Offset(size.width * 0.25f, upper),
                                            end = Offset(size.width * 0.5f, lower),
                                            strokeWidth = 2.dp.toPx(),
                                            cap = StrokeCap.Round,
                                        )
                                        drawLine(
                                            color = indicatorColor,
                                            start = Offset(size.width * 0.5f, lower),
                                            end = Offset(size.width * 0.75f, upper),
                                            strokeWidth = 2.dp.toPx(),
                                            cap = StrokeCap.Round,
                                        )
                                    }
                                }
                                if (isExpanded) {
                                    group.transactions.firstOrNull()?.let { transaction ->
                                        key(transaction.id) { TransactionRow(transaction) }
                                    }
                                }
                            }
                        }
                        if (isExpanded) {
                            group.transactions.drop(1).forEach { transaction ->
                                key(transaction.id) {
                                    TransactionRow(transaction)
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
            TransactionEditorDialog(
                bottle = bottle,
                transaction = transaction,
                categories = state.availableCategories,
                titleSuggestions = state.titleSuggestions,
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

internal data class TransactionPopupGroup(
    val categoryId: Long,
    val name: String,
    val colorHex: String?,
    val transactions: List<ExpenseTransaction>,
    val totalSpendingCents: Long,
)

internal fun latestTransactionTimestamp(transactions: List<ExpenseTransaction>): Instant? =
    transactions.maxOfOrNull(ExpenseTransaction::timestamp)

internal fun buildTransactionPopupGroups(
    categories: List<Category>,
    transactions: List<ExpenseTransaction>,
    unknownCategoryName: String,
): List<TransactionPopupGroup> {
    val transactionsByCategory = transactions.groupBy(ExpenseTransaction::categoryId)
    val categoriesById = categories.associateBy(Category::id)
    fun totalSpendingCents(groupedTransactions: List<ExpenseTransaction>): Long =
        groupedTransactions.fold(0L) { total, transaction ->
            val cents = transaction.amountCents.cents
            if (Long.MAX_VALUE - total < cents) Long.MAX_VALUE else total + cents
        }

    return categories
        .filter { category -> transactionsByCategory.containsKey(category.id) }
        .map { category ->
            val categoryTransactions = transactionsByCategory.getValue(category.id)
            TransactionPopupGroup(
                categoryId = category.id,
                name = category.name,
                colorHex = category.colorHex,
                transactions = categoryTransactions,
                totalSpendingCents = totalSpendingCents(categoryTransactions),
            )
        }
        .plus(
            transactionsByCategory
                .filterKeys { categoryId -> categoriesById[categoryId] == null }
                .map { (categoryId, groupedTransactions) ->
                    TransactionPopupGroup(
                        categoryId = categoryId,
                        name = unknownCategoryName,
                        colorHex = null,
                        transactions = groupedTransactions,
                        totalSpendingCents = totalSpendingCents(groupedTransactions),
                    )
                },
        )
        .sortedWith(
            compareBy<TransactionPopupGroup> { it.totalSpendingCents }
                .thenByDescending(TransactionPopupGroup::name)
                .thenByDescending(TransactionPopupGroup::categoryId),
        )
}
