package com.ansk98.bottled.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size

enum class BottledIconType {
    ADD,
    SETTINGS,
    CATEGORY,
    TEMPLATE,
    BOTTLE,
    SEAL,
    SHELF,
    CAPACITY,
    HAMMER,
    EDIT,
    DELETE,
}

/** Small line icons used by the bottle header and bottom navigation. */
@Composable
fun BottledIcon(
    type: BottledIconType,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Canvas(modifier = modifier.size(24.dp)) {
        val unit = size.minDimension / 24f
        when (type) {
            BottledIconType.ADD -> {
                drawLine(tint, center.copy(x = center.x - 7 * unit), center.copy(x = center.x + 7 * unit), 2 * unit)
                drawLine(tint, center.copy(y = center.y - 7 * unit), center.copy(y = center.y + 7 * unit), 2 * unit)
            }
            BottledIconType.SETTINGS -> drawSettingsIcon(tint, unit)
            BottledIconType.CATEGORY -> drawCategoryIcon(tint, unit)
            BottledIconType.TEMPLATE -> drawTemplateIcon(tint, unit)
            BottledIconType.BOTTLE -> drawBottleIcon(tint, unit)
            BottledIconType.SEAL -> drawSealIcon(tint, unit)
            BottledIconType.SHELF -> drawShelfIcon(tint, unit)
            BottledIconType.HAMMER -> {
                val hammer = Path().apply {
                    moveTo(5 * unit, 4 * unit)
                    lineTo(9 * unit, 2 * unit)
                    lineTo(14 * unit, 7 * unit)
                    lineTo(11 * unit, 10 * unit)
                    lineTo(7 * unit, 6 * unit)
                    lineTo(5 * unit, 7 * unit)
                    close()
                    moveTo(10 * unit, 9 * unit)
                    lineTo(19 * unit, 20 * unit)
                    lineTo(21 * unit, 18 * unit)
                    lineTo(13 * unit, 7 * unit)
                }
                drawPath(hammer, tint, style = Stroke(width = 1.8f * unit))
            }
            BottledIconType.EDIT -> {
                val pencil = Path().apply {
                    moveTo(4 * unit, 20 * unit)
                    lineTo(5 * unit, 15 * unit)
                    lineTo(16 * unit, 4 * unit)
                    lineTo(20 * unit, 8 * unit)
                    lineTo(9 * unit, 19 * unit)
                    close()
                    moveTo(14 * unit, 6 * unit)
                    lineTo(18 * unit, 10 * unit)
                }
                drawPath(pencil, tint, style = Stroke(width = 1.8f * unit))
            }
            BottledIconType.DELETE -> {
                val bin = Path().apply {
                    moveTo(5 * unit, 7 * unit)
                    lineTo(19 * unit, 7 * unit)
                    moveTo(9 * unit, 7 * unit)
                    lineTo(9 * unit, 4 * unit)
                    lineTo(15 * unit, 4 * unit)
                    lineTo(15 * unit, 7 * unit)
                    moveTo(7 * unit, 7 * unit)
                    lineTo(8 * unit, 20 * unit)
                    lineTo(16 * unit, 20 * unit)
                    lineTo(17 * unit, 7 * unit)
                    moveTo(10 * unit, 10 * unit)
                    lineTo(10 * unit, 17 * unit)
                    moveTo(14 * unit, 10 * unit)
                    lineTo(14 * unit, 17 * unit)
                }
                drawPath(bin, tint, style = Stroke(width = 1.8f * unit))
            }
            BottledIconType.CAPACITY -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(3 * unit, 6 * unit),
                    size = Size(18 * unit, 14 * unit),
                    cornerRadius = CornerRadius(2 * unit),
                    style = Stroke(width = 1.8f * unit),
                )
                drawLine(tint, Offset(5 * unit, 6 * unit), Offset(17 * unit, 3 * unit), 1.8f * unit)
                drawLine(tint, Offset(14 * unit, 12 * unit), Offset(21 * unit, 12 * unit), 1.8f * unit)
                drawLine(tint, Offset(14 * unit, 12 * unit), Offset(14 * unit, 16 * unit), 1.8f * unit)
                drawLine(tint, Offset(14 * unit, 16 * unit), Offset(21 * unit, 16 * unit), 1.8f * unit)
                drawCircle(tint, radius = unit, center = Offset(17 * unit, 14 * unit))
            }
        }
    }
}

private fun DrawScope.drawSettingsIcon(color: Color, unit: Float) {
    val gear = Path().apply {
        fillType = PathFillType.EvenOdd
        repeat(8) { tooth ->
            val step = Math.PI / 4.0
            listOf(-0.5 to 7.5f, -0.32 to 7.5f, -0.24 to 10.5f,
                0.24 to 10.5f, 0.32 to 7.5f, 0.5 to 7.5f).forEachIndexed { index, (offset, radius) ->
                val angle = (tooth + offset) * step
                val x = center.x + kotlin.math.cos(angle).toFloat() * radius * unit
                val y = center.y + kotlin.math.sin(angle).toFloat() * radius * unit
                if (tooth == 0 && index == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        close()
        addOval(Rect(center = center, radius = 3.2f * unit))
    }
    drawPath(gear, color)
}

private fun DrawScope.drawCategoryIcon(color: Color, unit: Float) {
    val left = center.x - 9 * unit
    val top = center.y - 8 * unit
    repeat(3) { row ->
        val y = top + row * 7 * unit
        drawRect(color, topLeft = androidx.compose.ui.geometry.Offset(left, y), size = androidx.compose.ui.geometry.Size(4 * unit, 4 * unit))
        drawLine(
            color,
            androidx.compose.ui.geometry.Offset(left + 7 * unit, y + 2 * unit),
            androidx.compose.ui.geometry.Offset(left + 17 * unit, y + 2 * unit),
            1.8f * unit,
        )
    }
}

private fun DrawScope.drawTemplateIcon(color: Color, unit: Float) {
    // Calendar proportions tuned to match the visual weight of the other line icons.
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - 8.5f * unit, center.y - 8f * unit),
        size = Size(17f * unit, 16.5f * unit),
        cornerRadius = CornerRadius(2.2f * unit),
        style = Stroke(width = 1.8f * unit),
    )
    drawLine(
        color = color,
        start = Offset(center.x - 8.5f * unit, center.y - 3f * unit),
        end = Offset(center.x + 8.5f * unit, center.y - 3f * unit),
        strokeWidth = 1.8f * unit,
    )
    drawCircle(color = color, radius = 1.05f * unit, center = Offset(center.x - 4.5f * unit, center.y - 8f * unit))
    drawCircle(color = color, radius = 1.05f * unit, center = Offset(center.x + 4.5f * unit, center.y - 8f * unit))
    drawLine(
        color,
        Offset(center.x - 5.2f * unit, center.y + 1f * unit),
        Offset(center.x + 5.2f * unit, center.y + 1f * unit),
        1.5f * unit,
    )
    drawLine(
        color,
        Offset(center.x - 5.2f * unit, center.y + 4.8f * unit),
        Offset(center.x + 5.2f * unit, center.y + 4.8f * unit),
        1.5f * unit,
    )
    drawLine(
        color,
        Offset(center.x - 1.7f * unit, center.y - 1f * unit),
        Offset(center.x - 1.7f * unit, center.y + 7f * unit),
        1.5f * unit,
    )
    drawLine(
        color,
        Offset(center.x + 1.8f * unit, center.y - 1f * unit),
        Offset(center.x + 1.8f * unit, center.y + 7f * unit),
        1.5f * unit,
    )
}

private fun DrawScope.drawBottleIcon(color: Color, unit: Float) {
    val path = Path().apply {
        moveTo(center.x - 3 * unit, center.y - 10 * unit)
        lineTo(center.x + 3 * unit, center.y - 10 * unit)
        lineTo(center.x + 3 * unit, center.y - 5 * unit)
        cubicTo(
            center.x + 3 * unit,
            center.y - 3 * unit,
            center.x + 8 * unit,
            center.y - 2 * unit,
            center.x + 8 * unit,
            center.y + 2 * unit,
        )
        lineTo(center.x + 8 * unit, center.y + 9 * unit)
        quadraticTo(center.x + 8 * unit, center.y + 11 * unit, center.x, center.y + 11 * unit)
        quadraticTo(center.x - 8 * unit, center.y + 11 * unit, center.x - 8 * unit, center.y + 9 * unit)
        lineTo(center.x - 8 * unit, center.y + 2 * unit)
        cubicTo(
            center.x - 8 * unit,
            center.y - 2 * unit,
            center.x - 3 * unit,
            center.y - 3 * unit,
            center.x - 3 * unit,
            center.y - 5 * unit,
        )
        close()
    }
    drawPath(path, color, style = Stroke(width = 1.8f * unit))
}

private fun DrawScope.drawSealIcon(color: Color, unit: Float) {
    drawBottleIcon(color, unit)
    val check = Path().apply {
        moveTo(center.x - 3 * unit, center.y + 2 * unit)
        lineTo(center.x - unit, center.y + 5 * unit)
        lineTo(center.x + 4 * unit, center.y - unit)
    }
    drawPath(check, color, style = Stroke(width = 1.8f * unit))
}

private fun DrawScope.drawShelfIcon(color: Color, unit: Float) {
    repeat(2) { row ->
        val y = center.y - 7 * unit + row * 10 * unit
        drawLine(
            color,
            androidx.compose.ui.geometry.Offset(center.x - 9 * unit, y + 4 * unit),
            androidx.compose.ui.geometry.Offset(center.x + 9 * unit, y + 4 * unit),
            1.6f * unit,
        )
        drawRect(
            color,
            topLeft = androidx.compose.ui.geometry.Offset(center.x - 8 * unit, y - 1 * unit),
            size = androidx.compose.ui.geometry.Size(4 * unit, 5 * unit),
            style = Stroke(width = 1.5f * unit),
        )
        drawRect(
            color,
            topLeft = androidx.compose.ui.geometry.Offset(center.x - 2 * unit, y - 1 * unit),
            size = androidx.compose.ui.geometry.Size(4 * unit, 5 * unit),
            style = Stroke(width = 1.5f * unit),
        )
    }
}
