package com.ansk98.bottled.ui.bottle

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ansk98.bottled.R
import com.ansk98.bottled.ui.BottledIcon
import com.ansk98.bottled.ui.BottledIconType
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class TransactionSwipePosition { DELETE, CLOSED, EDIT }

/** Reveals explicit actions without performing them as a side effect of swiping. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SwipeableTransactionRow(
    title: String,
    details: String,
    templateLabel: String?,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actionWidth = 64.dp
    val actionWidthPx = with(LocalDensity.current) { actionWidth.toPx() }
    val swipeState = remember(actionWidthPx) {
        AnchoredDraggableState(
            initialValue = TransactionSwipePosition.CLOSED,
            anchors = DraggableAnchors {
                TransactionSwipePosition.DELETE at -actionWidthPx
                TransactionSwipePosition.CLOSED at 0f
                TransactionSwipePosition.EDIT at actionWidthPx
            },
        )
    }
    val editLabel = stringResource(R.string.transaction_edit_action)
    val deleteLabel = stringResource(R.string.transaction_delete_action)
    val showEditLabel = stringResource(R.string.transaction_show_edit_action)
    val showDeleteLabel = stringResource(R.string.transaction_show_delete_action)
    val coroutineScope = rememberCoroutineScope()
    val showSwipeAction by remember(swipeState, enabled) {
        derivedStateOf { enabled && swipeState.offset != 0f }
    }
    val isEditAction by remember(swipeState) {
        derivedStateOf { swipeState.offset > 0f }
    }

    Box(modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))) {
        if (showSwipeAction) {
            val actionLabel = if (isEditAction) editLabel else deleteLabel
            Box(
                modifier = Modifier.matchParentSize().background(
                    if (isEditAction) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.errorContainer,
                ),
            ) {
                IconButton(
                    onClick = if (isEditAction) onEdit else onDelete,
                    modifier = Modifier
                        .align(if (isEditAction) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight)
                        .width(actionWidth)
                        .semantics { contentDescription = actionLabel },
                ) {
                    BottledIcon(
                        type = if (isEditAction) BottledIconType.EDIT else BottledIconType.DELETE,
                        tint = if (isEditAction) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .absoluteOffset { IntOffset(swipeState.requireOffset().roundToInt(), 0) }
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(
                    if (enabled) {
                        Modifier
                            .anchoredDraggable(
                                state = swipeState,
                                orientation = Orientation.Horizontal,
                                reverseDirection = false,
                            )
                            .semantics {
                                customActions = listOf(
                                    CustomAccessibilityAction(showEditLabel) {
                                        coroutineScope.launch {
                                            swipeState.animateTo(TransactionSwipePosition.EDIT)
                                        }
                                        true
                                    },
                                    CustomAccessibilityAction(showDeleteLabel) {
                                        coroutineScope.launch {
                                            swipeState.animateTo(TransactionSwipePosition.DELETE)
                                        }
                                        true
                                    },
                                )
                            }
                    } else {
                        Modifier
                    },
                )
                .heightIn(min = 48.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (templateLabel != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            BottledIcon(
                                type = BottledIconType.TEMPLATE,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            Text(
                                text = templateLabel,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
            Text(
                details,
                style = MaterialTheme.typography.bodySmall,
                color = if (templateLabel == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.tertiary
                },
            )
        }
    }
}
