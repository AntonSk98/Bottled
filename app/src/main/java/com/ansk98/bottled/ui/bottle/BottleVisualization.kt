package com.ansk98.bottled.ui.bottle

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ansk98.bottled.R
import com.ansk98.bottled.domain.model.BottleCategorySpending
import com.ansk98.bottled.domain.model.BottleLayer
import com.ansk98.bottled.domain.model.BottleVisualizationGeometry
import com.ansk98.bottled.ui.formatting.formatForUi
import java.util.Locale
import kotlin.math.sin

/**
 * Draws a responsive bottle and its category labels. [sealProgress] runs from open (0)
 * to sealed (1); [smashProgress] is null when idle or runs from 0 to 1 when breaking.
 * The bottle Canvas exposes [accessibilityDescription] and category transaction actions.
 */
@Composable
fun BottleVisualization(
    categories: List<BottleCategorySpending>,
    geometry: BottleVisualizationGeometry,
    isSealed: Boolean,
    accessibilityDescription: String,
    remainingLabel: String,
    remainingAmount: String,
    locale: Locale,
    onBottleClick: () -> Unit,
    onCategoryClick: (Long) -> Unit,
    sealProgress: Float = if (isSealed) 1f else 0f,
    smashProgress: Float? = null,
    modifier: Modifier = Modifier,
) {
    val labels = categories.asReversed()
    val colors = MaterialTheme.colorScheme
    val breakProgress = smashProgress?.coerceIn(0f, 1f)
    val shardProgress = breakProgress?.let { ((it - IMPACT_FRACTION) / (1f - IMPACT_FRACTION)).coerceIn(0f, 1f) } ?: 0f
    val labelAlpha = (1f - shardProgress * 3f).coerceIn(0f, 1f)
    val categoryActions = categories.map { category ->
        CustomAccessibilityAction(
            label = stringResource(
                R.string.bottle_show_category_transactions,
                category.name,
            ),
        ) {
            onCategoryClick(category.categoryId)
            true
        }
    }
    val openTransactionsLabel = stringResource(R.string.bottle_open_transactions)

    BoxWithConstraints(modifier = modifier) {
        val chartHeight = maxHeight
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val bottleHeight = minOf(chartHeight * 0.80f, maxWidth * 1.45f, 560.dp)
        val bottleWidth = minOf(maxWidth * 0.42f, bottleHeight * 0.34f)
        val bottleTop = (chartHeight - bottleHeight) / 2
        val fillTop = bottleHeight * FILL_TOP_FRACTION
        val fillBottom = bottleHeight * FILL_BOTTOM_FRACTION
        val surfaceY = fillBottom - (fillBottom - fillTop) * geometry.fillFraction.toFloat()
        val remainingCenterY = bottleTop + (fillTop + surfaceY) / 2
        val remainingHeight = 48.dp * fontScale
        val rowHeight = 60.dp * fontScale
        val labelSpacing = 4.dp
        val maxRemainingTop = (
            chartHeight - (rowHeight * labels.size + labelSpacing * labels.size + remainingHeight + 12.dp)
            ).coerceAtLeast(0.dp)
        val remainingTop = (remainingCenterY - remainingHeight / 2).coerceIn(0.dp, maxRemainingTop)
        val categoryTop = remainingTop + remainingHeight + 12.dp
        val labelWidth = maxWidth * 0.26f
        val labelStart = maxWidth - labelWidth

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(geometry, bottleWidth, bottleHeight, onBottleClick, onCategoryClick) {
                    detectTapGestures { point ->
                        val cx = size.width * BOTTLE_CENTER_FRACTION
                        val bottleWidthPx = bottleWidth.toPx()
                        val bottleHeightPx = bottleHeight.toPx()
                        val top = (size.height - bottleHeightPx) / 2f
                        val insideBottle =
                            point.x in (cx - bottleWidthPx * BODY_HALF_WIDTH)..(cx + bottleWidthPx * BODY_HALF_WIDTH) &&
                                point.y in top..(top + bottleHeightPx)
                        if (!insideBottle) return@detectTapGestures

                        val fillTop = top + bottleHeightPx * FILL_TOP_FRACTION
                        val fillBottom = top + bottleHeightPx * FILL_BOTTOM_FRACTION
                        val fraction = (fillBottom - point.y) / (fillBottom - fillTop)
                        val selectedLayer = geometry.layers.lastOrNull { layer ->
                            layer.category.spendingCents.cents > 0 &&
                                fraction >= layer.startFraction &&
                                fraction < layer.endFraction &&
                                fraction <= 1.0
                        }
                        if (selectedLayer == null) {
                            onBottleClick()
                        } else {
                            onCategoryClick(selectedLayer.category.categoryId)
                        }
                    }
                }
                .semantics {
                    contentDescription = accessibilityDescription
                    role = Role.Button
                    onClick(label = openTransactionsLabel) {
                        onBottleClick()
                        true
                    }
                    customActions = categoryActions
                },
        ) {
            val bottleWidthPx = bottleWidth.toPx()
            val bottleHeightPx = bottleHeight.toPx()
            val drawIntactBottle: DrawScope.() -> Unit = {
                drawBottle(
                    geometry = geometry,
                    sealProgress = sealProgress.coerceIn(0f, 1f),
                    bottleWidth = bottleWidthPx,
                    bottleHeight = bottleHeightPx,
                    vesselColor = Color(0xFFE5F0EF),
                    airColor = Color(0xFFEAF3F2),
                    outlineColor = colors.onSurface,
                    overflowColor = colors.error,
                    foamColor = Color(0xFFFFFEFA),
                    shadowColor = colors.outline,
                )
            }
            if (breakProgress != null && breakProgress >= IMPACT_FRACTION) {
                drawBrokenBottle(bottleWidthPx, bottleHeightPx, shardProgress, colors.onSurface, drawIntactBottle)
            } else {
                drawIntactBottle()
            }
            drawLeaderLines(
                categories = labels,
                layers = geometry.layers,
                fillFraction = geometry.fillFraction,
                bottleWidth = bottleWidth.toPx(),
                bottleHeight = bottleHeight.toPx(),
                labelStart = labelStart.toPx(),
                remainingTop = remainingTop.toPx(),
                remainingHeight = remainingHeight.toPx(),
                categoryTop = categoryTop.toPx(),
                rowHeight = rowHeight.toPx(),
                labelSpacing = labelSpacing.toPx(),
                lineColor = colors.outline.copy(alpha = labelAlpha),
            )
            if (breakProgress != null) {
                drawSmashHammer(bottleWidthPx, bottleHeightPx, breakProgress)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = remainingTop)
                .width(labelWidth)
                .height(chartHeight - remainingTop)
                .graphicsLayer { alpha = labelAlpha },
        ) {
            Column(
                modifier = Modifier.height(remainingHeight),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = remainingLabel,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = remainingAmount,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(labelSpacing)) {
                labels.forEach { category ->
                    Column(
                        modifier = Modifier
                            .width(labelWidth)
                            .height(rowHeight)
                            .clickable(role = Role.Button) { onCategoryClick(category.categoryId) }
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = category.spendingCents.formatForUi(locale),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Draws the bottle artwork at shelf scale, sharing the bottle screen's bands,
 * overflow, and sealed closure rendering.
 */
@Composable
fun BottleThumbnail(
    geometry: BottleVisualizationGeometry,
    isSealed: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier = modifier) {
        val bottleHeight = minOf(size.height * 0.74f, size.width * 1.45f)
        val bottleWidth = minOf(size.width * 0.72f, bottleHeight * 0.34f)
        drawBottle(
            geometry = geometry,
            sealProgress = if (isSealed) 1f else 0f,
            bottleWidth = bottleWidth,
            bottleHeight = bottleHeight,
            vesselColor = Color(0xFFE5F0EF),
            airColor = Color(0xFFEAF3F2),
            outlineColor = colors.onSurface,
            overflowColor = colors.error,
            foamColor = Color(0xFFFFFEFA),
            shadowColor = colors.outline,
            centerXFraction = 0.5f,
        )
    }
}

private fun DrawScope.drawBrokenBottle(
    bottleWidth: Float,
    bottleHeight: Float,
    progress: Float,
    outlineColor: Color,
    drawIntactBottle: DrawScope.() -> Unit,
) {
    val centerX = size.width * BOTTLE_CENTER_FRACTION
    val top = (size.height - bottleHeight) / 2f
    val hit = Offset(centerX + bottleWidth * 0.42f, top + bottleHeight * 0.46f)
    val left = centerX - bottleWidth * 0.65f - 10.dp.toPx()
    val right = centerX + bottleWidth * 0.65f + 10.dp.toPx()
    val upper = top - bottleHeight * 0.12f
    val lower = top + bottleHeight * 1.04f
    val rim = listOf(
        Offset(left, upper), Offset(centerX, upper), Offset(right, upper),
        Offset(right, hit.y), Offset(right, lower), Offset(centerX, lower),
        Offset(left, lower), Offset(left, hit.y),
    )
    val glassOutline = bottlePath(centerX, top, bottleWidth, bottleHeight)

    // Triangles fan out from the impact, clipping the original glass and colored layers.
    rim.forEachIndexed { index, start ->
        val end = rim[(index + 1) % rim.size]
        val shard = Path().apply {
            moveTo(hit.x, hit.y)
            lineTo(start.x, start.y)
            lineTo(end.x, end.y)
            close()
        }
        val midpoint = Offset((hit.x + start.x + end.x) / 3f, (hit.y + start.y + end.y) / 3f)
        val sideways = ((midpoint.x - centerX) / bottleWidth).coerceIn(-1f, 1f)
        withTransform({
            translate(
                left = sideways * bottleWidth * 0.38f * progress,
                top = bottleHeight * 0.32f * progress * progress,
            )
            rotate(degrees = sideways * 20f * progress, pivot = midpoint)
        }) {
            clipPath(shard) { drawIntactBottle() }
            clipPath(glassOutline) {
                drawPath(
                    shard,
                    outlineColor.copy(alpha = 0.55f),
                    style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }
}

private fun DrawScope.drawSmashHammer(bottleWidth: Float, bottleHeight: Float, progress: Float) {
    val centerX = size.width * BOTTLE_CENTER_FRACTION
    val top = (size.height - bottleHeight) / 2f
    val hit = Offset(centerX + bottleWidth * 0.42f, top + bottleHeight * 0.46f)
    val hammerSize = minOf(bottleWidth * 0.52f, 60.dp.toPx())
    val handleEnd = hit + Offset(hammerSize * 1.35f, hammerSize * 1.05f)
    val swing = (progress / IMPACT_FRACTION).coerceIn(0f, 1f)
    val angle = if (progress < IMPACT_FRACTION) {
        60f * (1f - swing * swing)
    } else {
        12f * ((progress - IMPACT_FRACTION) / (1f - IMPACT_FRACTION)).coerceIn(0f, 1f)
    }

    rotate(angle, pivot = handleEnd) {
        drawLine(
            color = Color(0xFF96765D),
            start = handleEnd,
            end = hit,
            strokeWidth = hammerSize * 0.14f,
            cap = StrokeCap.Round,
        )
        rotate(-52f, pivot = hit) {
            drawRoundRect(
                color = Color(0xFF555452),
                topLeft = Offset(hit.x - hammerSize * 0.34f, hit.y - hammerSize * 0.14f),
                size = Size(hammerSize * 0.68f, hammerSize * 0.28f),
                cornerRadius = CornerRadius(hammerSize * 0.04f),
            )
        }
    }
}

private fun DrawScope.drawLeaderLines(
    categories: List<BottleCategorySpending>,
    layers: List<BottleLayer>,
    fillFraction: Double,
    bottleWidth: Float,
    bottleHeight: Float,
    labelStart: Float,
    remainingTop: Float,
    remainingHeight: Float,
    categoryTop: Float,
    rowHeight: Float,
    labelSpacing: Float,
    lineColor: Color,
) {
    val centerX = size.width * BOTTLE_CENTER_FRACTION
    val top = (size.height - bottleHeight) / 2f
    val bodyRight = centerX + bottleWidth * BODY_HALF_WIDTH
    val fillTop = top + bottleHeight * FILL_TOP_FRACTION
    val fillBottom = top + bottleHeight * FILL_BOTTOM_FRACTION
    val layerById = layers.associateBy { it.category.categoryId }
    categories.forEachIndexed { index, category ->
        val rowCenter = categoryTop + index * (rowHeight + labelSpacing) + rowHeight / 2f
        val layer = layerById[category.categoryId]
        val layerCenter = layer?.let {
            ((it.startFraction + it.endFraction) / 2.0).coerceIn(0.0, 1.0).toFloat()
        } ?: 0f
        drawLabelLeader(
            start = Offset(bodyRight - bottleWidth * 0.12f, fillBottom - layerCenter * (fillBottom - fillTop)),
            end = Offset(labelStart - 6.dp.toPx(), rowCenter),
            color = lineColor,
        )
    }

    val surfaceY = fillBottom - fillFraction.toFloat() * (fillBottom - fillTop)
    val remainingY = top + (fillTop + surfaceY) / 2f
    val remainingRowCenter = remainingTop + remainingHeight / 2f
    drawLabelLeader(
        start = Offset(centerX + bottleWidth * 0.14f, remainingY),
        end = Offset(labelStart - 6.dp.toPx(), remainingRowCenter),
        color = lineColor,
    )
}

private fun DrawScope.drawLabelLeader(start: Offset, end: Offset, color: Color) {
    val elbowX = end.x - 8.dp.toPx()
    val path = Path().apply {
        moveTo(start.x, start.y)
        lineTo(elbowX, start.y)
        lineTo(elbowX, end.y)
        lineTo(end.x, end.y)
    }
    drawPath(path, color, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
    drawCircle(color, radius = 2.dp.toPx(), center = start)
}

private fun DrawScope.drawBottle(
    geometry: BottleVisualizationGeometry,
    sealProgress: Float,
    bottleWidth: Float,
    bottleHeight: Float,
    vesselColor: Color,
    airColor: Color,
    outlineColor: Color,
    overflowColor: Color,
    foamColor: Color,
    shadowColor: Color,
    centerXFraction: Float = BOTTLE_CENTER_FRACTION,
) {
    val centerX = size.width * centerXFraction
    val top = (size.height - bottleHeight) / 2f
    val bodyLeft = centerX - bottleWidth * BODY_HALF_WIDTH
    val bodyRight = centerX + bottleWidth * BODY_HALF_WIDTH
    val fillTop = top + bottleHeight * FILL_TOP_FRACTION
    val fillBottom = top + bottleHeight * FILL_BOTTOM_FRACTION
    val fillHeight = fillBottom - fillTop
    val path = bottlePath(centerX, top, bottleWidth, bottleHeight)
    val strokeWidth = 2.6.dp.toPx()
    val spilledColor = geometry.layers.lastOrNull { it.category.spendingCents.cents > 0 }
        ?.let { Color(AndroidColor.parseColor(it.category.colorHex)) } ?: overflowColor

    drawOval(
        color = if (geometry.isOverflowing) spilledColor.copy(alpha = 0.45f)
        else shadowColor.copy(alpha = 0.48f),
        topLeft = Offset(bodyLeft - 12.dp.toPx(), top + bottleHeight * 0.95f),
        size = Size(bottleWidth + 24.dp.toPx(), 16.dp.toPx()),
    )

    drawPath(path, vesselColor)
    clipPath(path) {
        drawRect(
            color = airColor,
            topLeft = Offset(bodyLeft, fillTop),
            size = Size(bodyRight - bodyLeft, fillHeight),
        )
        geometry.layers.forEachIndexed { index, layer ->
            if (layer.category.spendingCents.cents == 0L) return@forEachIndexed
            val bandTop = fillBottom - layer.endFraction.toFloat() * fillHeight
            val bandBottom = fillBottom - layer.startFraction.toFloat() * fillHeight
            if (bandBottom > fillTop && bandTop < fillBottom) {
                val color = Color(AndroidColor.parseColor(layer.category.colorHex))
                val bandPath = wavyBandPath(
                    left = bodyLeft,
                    right = bodyRight,
                    top = bandTop,
                    bottom = bandBottom,
                    topBoundary = index + 1,
                    bottomBoundary = index,
                    waveHeight = 3.5.dp.toPx(),
                )
                drawPath(bandPath, color)
                drawPath(
                    bandPath,
                    outlineColor.copy(alpha = 0.22f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
        if (geometry.fillFraction > 0.0) {
            val surfaceY = fillBottom - geometry.fillFraction.toFloat() * fillHeight
            drawLine(
                color = outlineColor.copy(alpha = 0.75f),
                start = Offset(bodyLeft + 5.dp.toPx(), surfaceY),
                end = Offset(bodyRight - 5.dp.toPx(), surfaceY),
                strokeWidth = 1.5.dp.toPx(),
            )
        }
        drawRoundRect(
            color = Color.White.copy(alpha = 0.42f),
            topLeft = Offset(bodyLeft + 12.dp.toPx(), fillTop + 10.dp.toPx()),
            size = Size(8.dp.toPx(), fillHeight * 0.68f),
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.25f),
            topLeft = Offset(bodyLeft + 26.dp.toPx(), fillTop + 18.dp.toPx()),
            size = Size(3.dp.toPx(), fillHeight * 0.42f),
        )
    }

    if (geometry.isOverflowing) {
        // The stream follows the neck and shoulder before falling along the glass.
        val stream = Path().apply {
            moveTo(centerX + bottleWidth * 0.12f, top + bottleHeight * 0.025f)
            cubicTo(centerX + bottleWidth * 0.29f, top + bottleHeight * 0.03f,
                centerX + bottleWidth * 0.22f, top + bottleHeight * 0.14f,
                centerX + bottleWidth * 0.30f, top + bottleHeight * 0.23f)
            cubicTo(centerX + bottleWidth * 0.37f, top + bottleHeight * 0.31f,
                centerX + bottleWidth * 0.49f, top + bottleHeight * 0.36f,
                centerX + bottleWidth * 0.49f, top + bottleHeight * 0.49f)
            cubicTo(centerX + bottleWidth * 0.49f, top + bottleHeight * 0.52f,
                centerX + bottleWidth * 0.44f, top + bottleHeight * 0.52f,
                centerX + bottleWidth * 0.44f, top + bottleHeight * 0.49f)
            cubicTo(centerX + bottleWidth * 0.44f, top + bottleHeight * 0.37f,
                centerX + bottleWidth * 0.31f, top + bottleHeight * 0.33f,
                centerX + bottleWidth * 0.24f, top + bottleHeight * 0.24f)
            cubicTo(centerX + bottleWidth * 0.15f, top + bottleHeight * 0.14f,
                centerX + bottleWidth * 0.22f, top + bottleHeight * 0.08f,
                centerX + bottleWidth * 0.12f, top + bottleHeight * 0.055f)
            close()
        }
        drawPath(stream, spilledColor.copy(alpha = 0.85f))

        val foamY = top + bottleHeight * 0.025f
        listOf(
            Triple(-0.17f, 0.00f, 0.085f),
            Triple(-0.08f, -0.012f, 0.10f),
            Triple(0.03f, -0.015f, 0.11f),
            Triple(0.15f, 0.00f, 0.085f),
        ).forEach { (x, y, radius) ->
            val bubbleCenter = Offset(centerX + bottleWidth * x, foamY + bottleHeight * y)
            drawCircle(foamColor, bottleWidth * radius, bubbleCenter)
            drawCircle(outlineColor.copy(alpha = 0.35f), bottleWidth * radius, bubbleCenter,
                style = Stroke(width = 1.dp.toPx()))
        }
        val crack = Path().apply {
            moveTo(centerX + bottleWidth * 0.47f, top + bottleHeight * 0.61f)
            lineTo(centerX + bottleWidth * 0.36f, top + bottleHeight * 0.64f)
            lineTo(centerX + bottleWidth * 0.40f, top + bottleHeight * 0.67f)
            lineTo(centerX + bottleWidth * 0.27f, top + bottleHeight * 0.71f)
            lineTo(centerX + bottleWidth * 0.30f, top + bottleHeight * 0.74f)
            moveTo(centerX + bottleWidth * 0.36f, top + bottleHeight * 0.64f)
            lineTo(centerX + bottleWidth * 0.25f, top + bottleHeight * 0.625f)
            moveTo(centerX + bottleWidth * 0.40f, top + bottleHeight * 0.67f)
            lineTo(centerX + bottleWidth * 0.47f, top + bottleHeight * 0.69f)
        }
        drawPath(
            path = crack,
            color = outlineColor.copy(alpha = 0.8f),
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
        )
        drawLine(
            color = spilledColor.copy(alpha = 0.8f),
            start = Offset(bodyRight, top + bottleHeight * 0.69f),
            end = Offset(bodyRight, top + bottleHeight * 0.93f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    drawPath(
        path = path,
        color = outlineColor,
        style = Stroke(width = strokeWidth),
    )
    drawOval(
        color = outlineColor,
        topLeft = Offset(centerX - bottleWidth * 0.22f, top + bottleHeight * 0.008f),
        size = Size(bottleWidth * 0.44f, bottleHeight * 0.03f),
        style = Stroke(width = 1.8.dp.toPx()),
    )
    drawLine(
        color = outlineColor.copy(alpha = 0.65f),
        start = Offset(centerX - bottleWidth * 0.22f, top + bottleHeight * 0.075f),
        end = Offset(centerX + bottleWidth * 0.22f, top + bottleHeight * 0.075f),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round,
    )
    if (sealProgress > 0f) {
        // The closure lifts away from the mouth as the bottle opens.
        val lift = minOf(bottleHeight * 0.16f, 48.dp.toPx()) * (1f - sealProgress)
        withTransform({
            translate(top = -lift)
        }) {
            drawBottleClosure(
                isOverflowing = geometry.isOverflowing,
                centerX = centerX,
                top = top,
                bottleWidth = bottleWidth,
                bottleHeight = bottleHeight,
                outlineColor = outlineColor,
                alpha = (sealProgress * 3f).coerceIn(0f, 1f),
            )
        }
    }
}

private fun DrawScope.drawBottleClosure(
    isOverflowing: Boolean,
    centerX: Float,
    top: Float,
    bottleWidth: Float,
    bottleHeight: Float,
    outlineColor: Color,
    alpha: Float,
) {
    if (isOverflowing) {
        // The tied bag covers the mouth and neck without obscuring the spending bands.
        val bag = Path().apply {
            moveTo(centerX - bottleWidth * 0.30f, top - bottleHeight * 0.07f)
            quadraticTo(centerX, top - bottleHeight * 0.10f, centerX + bottleWidth * 0.30f, top - bottleHeight * 0.07f)
            lineTo(centerX + bottleWidth * 0.33f, top + bottleHeight * 0.08f)
            lineTo(centerX + bottleWidth * 0.20f, top + bottleHeight * 0.15f)
            lineTo(centerX + bottleWidth * 0.26f, top + bottleHeight * 0.20f)
            quadraticTo(centerX, top + bottleHeight * 0.23f, centerX - bottleWidth * 0.26f, top + bottleHeight * 0.20f)
            lineTo(centerX - bottleWidth * 0.20f, top + bottleHeight * 0.15f)
            lineTo(centerX - bottleWidth * 0.33f, top + bottleHeight * 0.08f)
            close()
        }
        drawPath(bag, Color(0xFF202124).copy(alpha = alpha))
        drawLine(
            color = Color(0xFF858585).copy(alpha = alpha),
            start = Offset(centerX - bottleWidth * 0.21f, top + bottleHeight * 0.15f),
            end = Offset(centerX + bottleWidth * 0.21f, top + bottleHeight * 0.15f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color(0xFF5C5C5C).copy(alpha = alpha),
            start = Offset(centerX - bottleWidth * 0.16f, top - bottleHeight * 0.04f),
            end = Offset(centerX - bottleWidth * 0.08f, top + bottleHeight * 0.10f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
    } else {
        // The cork overlaps the mouth and extends above the bottle's outline.
        val cork = Path().apply {
            moveTo(centerX - bottleWidth * 0.20f, top - bottleHeight * 0.065f)
            lineTo(centerX + bottleWidth * 0.20f, top - bottleHeight * 0.065f)
            lineTo(centerX + bottleWidth * 0.16f, top + bottleHeight * 0.03f)
            lineTo(centerX - bottleWidth * 0.16f, top + bottleHeight * 0.03f)
            close()
        }
        drawPath(cork, Color(0xFFC4915D).copy(alpha = alpha))
        drawPath(cork, outlineColor.copy(alpha = alpha), style = Stroke(width = 1.8.dp.toPx()))
    }
}

private fun DrawScope.wavyBandPath(
    left: Float,
    right: Float,
    top: Float,
    bottom: Float,
    topBoundary: Int,
    bottomBoundary: Int,
    waveHeight: Float,
): Path {
    val width = right - left
    fun yAt(baseline: Float, fraction: Float, boundary: Int): Float =
        baseline + waveHeight * sin(fraction * Math.PI * 2.0 + boundary * 0.65).toFloat()

    return Path().apply {
        moveTo(left, yAt(bottom, 0f, bottomBoundary))
        lineTo(left, yAt(top, 0f, topBoundary))
        cubicTo(
            left + width * 0.32f,
            yAt(top, 0.32f, topBoundary),
            left + width * 0.68f,
            yAt(top, 0.68f, topBoundary),
            right,
            yAt(top, 1f, topBoundary),
        )
        lineTo(right, yAt(bottom, 1f, bottomBoundary))
        cubicTo(
            left + width * 0.68f,
            yAt(bottom, 0.68f, bottomBoundary),
            left + width * 0.32f,
            yAt(bottom, 0.32f, bottomBoundary),
            left,
            yAt(bottom, 0f, bottomBoundary),
        )
        close()
    }
}

private fun DrawScope.bottlePath(
    centerX: Float,
    top: Float,
    bottleWidth: Float,
    bottleHeight: Float,
): Path {
    val neckHalf = bottleWidth * 0.20f
    val bodyHalf = bottleWidth * BODY_HALF_WIDTH
    val bodyTop = top + bottleHeight * 0.48f
    val bottom = top + bottleHeight * 0.97f
    return Path().apply {
        moveTo(centerX - neckHalf * 1.1f, top + bottleHeight * 0.025f)
        cubicTo(
            centerX - neckHalf * 1.2f, top - bottleHeight * 0.01f,
            centerX + neckHalf * 1.2f, top - bottleHeight * 0.01f,
            centerX + neckHalf * 1.1f, top + bottleHeight * 0.025f,
        )
        quadraticTo(centerX + neckHalf * 1.05f, top + bottleHeight * 0.05f, centerX + neckHalf * 1.15f, top + bottleHeight * 0.065f)
        quadraticTo(centerX + neckHalf * 1.25f, top + bottleHeight * 0.09f, centerX + neckHalf, top + bottleHeight * 0.09f)
        lineTo(centerX + neckHalf, top + bottleHeight * 0.14f)
        cubicTo(
            centerX + neckHalf, top + bottleHeight * 0.29f,
            centerX + bodyHalf,
            top + bottleHeight * 0.31f,
            centerX + bodyHalf,
            bodyTop,
        )
        lineTo(centerX + bodyHalf, bottom - bottleHeight * 0.06f)
        quadraticTo(centerX + bodyHalf, bottom, centerX, bottom)
        quadraticTo(centerX - bodyHalf, bottom, centerX - bodyHalf, bottom - bottleHeight * 0.06f)
        lineTo(centerX - bodyHalf, bodyTop)
        cubicTo(
            centerX - bodyHalf,
            top + bottleHeight * 0.31f,
            centerX - neckHalf,
            top + bottleHeight * 0.29f,
            centerX - neckHalf,
            top + bottleHeight * 0.14f,
        )
        lineTo(centerX - neckHalf, top + bottleHeight * 0.09f)
        quadraticTo(centerX - neckHalf * 1.25f, top + bottleHeight * 0.09f, centerX - neckHalf * 1.15f, top + bottleHeight * 0.065f)
        quadraticTo(centerX - neckHalf * 1.05f, top + bottleHeight * 0.05f, centerX - neckHalf * 1.1f, top + bottleHeight * 0.025f)
        close()
    }
}

private const val BOTTLE_CENTER_FRACTION = 0.48f
private const val IMPACT_FRACTION = 0.43f
private const val BODY_HALF_WIDTH = 0.48f
private const val FILL_TOP_FRACTION = 0.30f
private const val FILL_BOTTOM_FRACTION = 0.91f
