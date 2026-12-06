package com.ansk98.bottled.ui.shelf

import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ansk98.bottled.R
import com.ansk98.bottled.domain.model.MonthlyBottle
import com.ansk98.bottled.domain.model.calculateBottleVisualization
import com.ansk98.bottled.ui.BottledIcon
import com.ansk98.bottled.ui.BottledIconType
import com.ansk98.bottled.ui.bottle.BottleThumbnail
import java.time.format.TextStyle
import java.util.Locale

/** Shows every bottle in year groups and selects a bottle when its card is tapped. */
@Composable
fun ShelfScreen(
    viewModel: ShelfViewModel,
    locale: Locale,
    onBottleSelected: (MonthlyBottle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    when {
        state.isLoading -> Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }

        state.hasStorageError -> Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(R.string.shelf_storage_error))
            Button(onClick = viewModel::retry, modifier = Modifier.padding(top = 12.dp)) {
                Text(stringResource(R.string.retry))
            }
        }

        state.bottles.isEmpty() -> Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BottledIcon(BottledIconType.SHELF, modifier = Modifier.padding(bottom = 16.dp))
            Text(
                text = stringResource(R.string.shelf_empty),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        else -> {
            val yearSections = state.bottles.groupBy { it.bottle.yearMonth.year }.toList()
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.navigation_shelf),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                items(yearSections, key = { (year, _) -> year }) { (year, bottles) ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = year.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        bottles.chunked(3).forEach { rowBottles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowBottles.forEach { shelfBottle ->
                                    ShelfBottleCard(
                                        shelfBottle = shelfBottle,
                                        locale = locale,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onBottleSelected(shelfBottle.bottle) },
                                    )
                                }
                                repeat(3 - rowBottles.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelfBottleCard(
    shelfBottle: ShelfBottle,
    locale: Locale,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val bottle = shelfBottle.bottle
    val geometry = calculateBottleVisualization(bottle.totalCapacityCents, shelfBottle.categories)
    val monthName = bottle.yearMonth.month.getDisplayName(TextStyle.FULL, locale)
    val monthShort = bottle.yearMonth.month.getDisplayName(TextStyle.SHORT, locale)
    val status = stringResource(
        if (bottle.isSealed) R.string.shelf_status_sealed else R.string.shelf_status_active,
    )
    val condition = stringResource(
        if (geometry.isOverflowing) R.string.shelf_status_overflowing
        else R.string.shelf_status_within_capacity,
    )
    val accessibilityDescription = stringResource(
        R.string.shelf_bottle_accessibility,
        monthName,
        bottle.yearMonth.year,
        status,
        condition,
    )

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .semantics { contentDescription = accessibilityDescription }
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BottleThumbnail(
                geometry = geometry,
                isSealed = bottle.isSealed,
                modifier = Modifier.size(width = 64.dp, height = 82.dp),
            )
            Text(
                text = monthShort,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = condition,
                style = MaterialTheme.typography.labelSmall,
                color = if (geometry.isOverflowing) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
