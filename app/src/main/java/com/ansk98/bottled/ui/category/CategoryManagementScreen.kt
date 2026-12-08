package com.ansk98.bottled.ui.category

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.ansk98.bottled.R
import com.ansk98.bottled.domain.model.Category
import com.ansk98.bottled.domain.model.CategoryColor
import com.ansk98.bottled.domain.model.CategoryInputError
import java.time.format.TextStyle

/** Full-screen editor for creating, editing, archiving, and restoring categories. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryManagementScreen(
    viewModel: CategoryManagementViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val locale = LocalConfiguration.current.locales[0]
    var isColorPickerOpen by rememberSaveable { mutableStateOf(false) }

    if (state.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = 640.dp).fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.category_management_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        item {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = state.name,
                onValueChange = viewModel::updateName,
                label = { Text(stringResource(R.string.category_name_label)) },
                isError = state.inputError == CategoryInputError.EMPTY_NAME,
                supportingText = if (state.inputError == CategoryInputError.EMPTY_NAME) {
                    { Text(stringResource(R.string.category_error_empty_name)) }
                } else {
                    null
                },
                singleLine = true,
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.category_color_label),
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.selectedColor?.let { color ->
                        FilterChip(
                            selected = true,
                            onClick = { isColorPickerOpen = true },
                            label = { Text(categoryColorName(color)) },
                            leadingIcon = { ColorSwatch(color) },
                        )
                    }
                    if (state.selectedColor == null) {
                        TextButton(
                            onClick = { isColorPickerOpen = true },
                            enabled = state.availableColors.isNotEmpty(),
                        ) {
                            Text(stringResource(R.string.category_color_choose))
                        }
                    }
                }
                if (state.availableColors.isEmpty()) {
                    Text(
                        text = stringResource(R.string.category_error_no_colors),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        state.inputError?.takeIf { it != CategoryInputError.EMPTY_NAME }?.let { error ->
            item {
                Text(
                    text = categoryInputErrorText(error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        state.operationError?.let { error ->
            item {
                Text(
                    text = operationErrorText(error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = viewModel::saveCategory,
                    enabled = !state.isSaving && state.selectedColor != null,
                ) {
                    Text(
                        stringResource(
                            if (state.editingCategoryId == null) {
                                R.string.category_create
                            } else {
                                R.string.category_save
                            },
                        ),
                    )
                }
                if (state.editingCategoryId != null) {
                    TextButton(
                        onClick = viewModel::cancelEditing,
                        enabled = !state.isSaving,
                    ) {
                        Text(stringResource(R.string.category_cancel))
                    }
                }
            }
        }
        item {
            Text(
                text = stringResource(R.string.category_list_title),
                style = MaterialTheme.typography.titleLarge,
            )
        }
        if (state.categories.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.category_list_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(state.categories, key = Category::id) { category ->
                CategoryRow(
                    category = category,
                    enabled = !state.isSaving,
                    onEdit = { viewModel.editCategory(category) },
                    onArchive = { viewModel.archiveCategory(category.id) },
                    onRestore = { viewModel.restoreCategory(category.id) },
                    onDelete = { viewModel.requestDeletion(category) },
                )
            }
        }
    }

    state.deletionDialog?.let { dialog ->
        val hasReferences = dialog.referencingBottles.isNotEmpty()
        AlertDialog(
            onDismissRequest = viewModel::dismissDeletion,
            title = {
                Text(stringResource(if (hasReferences) R.string.category_in_use_title else R.string.category_delete_title))
            },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        stringResource(
                            if (hasReferences) R.string.category_in_use_message else R.string.category_delete_message,
                            dialog.category.name,
                        ),
                    )
                    if (dialog.referencingBottles.any { it.isSealed }) {
                        Text(stringResource(R.string.category_in_use_unseal))
                    }
                    dialog.referencingBottles.forEach { bottle ->
                        val month = bottle.yearMonth.month.getDisplayName(TextStyle.FULL, locale)
                        Text(
                            stringResource(
                                R.string.category_in_use_bottle,
                                month,
                                bottle.yearMonth.year,
                                stringResource(
                                    if (bottle.isSealed) R.string.bottle_status_sealed else R.string.shelf_status_active,
                                ),
                            ),
                        )
                    }
                    state.operationError?.let { error ->
                        Text(operationErrorText(error), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                if (hasReferences) {
                    TextButton(onClick = viewModel::dismissDeletion) {
                        Text(stringResource(R.string.category_close))
                    }
                } else {
                    TextButton(onClick = viewModel::confirmDeletion, enabled = !state.isSaving) {
                        Text(stringResource(R.string.category_delete))
                    }
                }
            },
            dismissButton = if (!hasReferences) {
                {
                    TextButton(onClick = viewModel::dismissDeletion, enabled = !state.isSaving) {
                        Text(stringResource(R.string.category_cancel))
                    }
                }
            } else {
                null
            },
        )
    }

    if (isColorPickerOpen) {
        AlertDialog(
            onDismissRequest = { isColorPickerOpen = false },
            title = { Text(stringResource(R.string.category_color_label)) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.availableColors.forEach { color ->
                            FilterChip(
                                selected = state.selectedColor == color,
                                onClick = {
                                    viewModel.selectColor(color)
                                    isColorPickerOpen = false
                                },
                                label = { Text(categoryColorName(color)) },
                                leadingIcon = { ColorSwatch(color) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { isColorPickerOpen = false }) {
                    Text(stringResource(R.string.category_cancel))
                }
            },
        )
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun CategoryRow(
    category: Category,
    enabled: Boolean,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(Color(category.colorHex.toColorInt()), CircleShape),
                )
                Text(
                    text = category.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (category.isArchived) {
                    Text(
                        text = stringResource(R.string.category_archived_label),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (category.isArchived) {
                    TextButton(onClick = onRestore, enabled = enabled) {
                        Text(stringResource(R.string.category_restore))
                    }
                    TextButton(onClick = onDelete, enabled = enabled) {
                        Text(stringResource(R.string.category_delete))
                    }
                } else {
                    TextButton(onClick = onEdit, enabled = enabled) {
                        Text(stringResource(R.string.category_edit))
                    }
                    TextButton(onClick = onArchive, enabled = enabled) {
                        Text(stringResource(R.string.category_archive))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(color: CategoryColor) {
    Box(
        modifier = Modifier
            .size(16.dp)
            .background(Color(color.hex.toColorInt()), CircleShape),
    )
}

@Composable
private fun categoryColorName(color: CategoryColor): String = stringResource(
    when (color) {
        CategoryColor.CORAL -> R.string.category_color_coral
        CategoryColor.PEACH -> R.string.category_color_peach
        CategoryColor.APRICOT -> R.string.category_color_apricot
        CategoryColor.SALMON -> R.string.category_color_salmon
        CategoryColor.MELON -> R.string.category_color_melon
        CategoryColor.BLUSH -> R.string.category_color_blush
        CategoryColor.ROSE -> R.string.category_color_rose
        CategoryColor.BERRY -> R.string.category_color_berry
        CategoryColor.TANGERINE -> R.string.category_color_tangerine
        CategoryColor.AMBER -> R.string.category_color_amber
        CategoryColor.HONEY -> R.string.category_color_honey
        CategoryColor.BUTTER -> R.string.category_color_butter
        CategoryColor.CUSTARD -> R.string.category_color_custard
        CategoryColor.LEMON -> R.string.category_color_lemon
        CategoryColor.CHARTREUSE -> R.string.category_color_chartreuse
        CategoryColor.OLIVE -> R.string.category_color_olive
        CategoryColor.SAGE -> R.string.category_color_sage
        CategoryColor.MINT -> R.string.category_color_mint
        CategoryColor.PISTACHIO -> R.string.category_color_pistachio
        CategoryColor.FERN -> R.string.category_color_fern
        CategoryColor.MOSS -> R.string.category_color_moss
        CategoryColor.CELADON -> R.string.category_color_celadon
        CategoryColor.SEAFOAM -> R.string.category_color_seafoam
        CategoryColor.TURQUOISE -> R.string.category_color_turquoise
        CategoryColor.TEAL -> R.string.category_color_teal
        CategoryColor.AQUA -> R.string.category_color_aqua
        CategoryColor.CYAN -> R.string.category_color_cyan
        CategoryColor.ICE -> R.string.category_color_ice
        CategoryColor.SKY -> R.string.category_color_sky
        CategoryColor.DENIM -> R.string.category_color_denim
        CategoryColor.BLUE -> R.string.category_color_blue
        CategoryColor.PERIWINKLE -> R.string.category_color_periwinkle
        CategoryColor.SLATE_BLUE -> R.string.category_color_slate_blue
        CategoryColor.LAVENDER -> R.string.category_color_lavender
        CategoryColor.LILAC -> R.string.category_color_lilac
        CategoryColor.VIOLET -> R.string.category_color_violet
        CategoryColor.IRIS -> R.string.category_color_iris
        CategoryColor.ORCHID -> R.string.category_color_orchid
        CategoryColor.MAUVE -> R.string.category_color_mauve
        CategoryColor.PLUM -> R.string.category_color_plum
        CategoryColor.SAND -> R.string.category_color_sand
        CategoryColor.BEIGE -> R.string.category_color_beige
        CategoryColor.LATTE -> R.string.category_color_latte
        CategoryColor.COCOA -> R.string.category_color_cocoa
        CategoryColor.STONE -> R.string.category_color_stone
        CategoryColor.SILVER -> R.string.category_color_silver
        CategoryColor.SLATE -> R.string.category_color_slate
        CategoryColor.FOG -> R.string.category_color_fog
    },
)

@Composable
private fun categoryInputErrorText(error: CategoryInputError): String = stringResource(
    when (error) {
        CategoryInputError.EMPTY_NAME -> R.string.category_error_empty_name
        CategoryInputError.COLOR_NOT_IN_PALETTE -> R.string.category_error_color
        CategoryInputError.COLOR_ALREADY_ASSIGNED -> R.string.category_error_color_assigned
        CategoryInputError.NO_COLORS_AVAILABLE -> R.string.category_error_no_colors
    },
)

@Composable
private fun operationErrorText(error: CategoryManagementError): String = stringResource(
    when (error) {
        CategoryManagementError.STORAGE -> R.string.category_error_storage
        CategoryManagementError.CATEGORY_NOT_FOUND -> R.string.category_error_not_found
        CategoryManagementError.COLOR_ALREADY_ASSIGNED -> R.string.category_error_color_assigned
    },
)
