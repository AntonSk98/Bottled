package com.ansk98.bottled.ui.introduction

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ansk98.bottled.R

private val pages = listOf(
    R.string.introduction_budget_title to R.string.introduction_budget_description,
    R.string.introduction_expenses_title to R.string.introduction_expenses_description,
    R.string.introduction_remaining_title to R.string.introduction_remaining_description,
    R.string.introduction_shelf_title to R.string.introduction_shelf_description,
)

/** Presents an illustrative walkthrough without depending on bottle data or screens. */
@Composable
internal fun IntroductionScreen(onComplete: () -> Boolean, onExit: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var saveError by rememberSaveable { mutableStateOf(false) }
    fun back() {
        if (page > 0) {
            page--
            saveError = false
        } else {
            onExit()
        }
    }
    BackHandler { back() }

    Box(
        modifier = Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                stringResource(R.string.introduction_progress, page + 1, pages.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            key(page) { IntroductionIllustration(page) }
            Text(
                stringResource(pages[page].first),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(pages[page].second),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (saveError) {
                Text(
                    stringResource(R.string.introduction_save_error),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(onClick = { back() }, enabled = page > 0, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.introduction_back))
                }
                Button(
                    onClick = {
                        if (page < pages.lastIndex) {
                            page++
                        } else {
                            saveError = !onComplete()
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(if (page == pages.lastIndex) R.string.introduction_finish else R.string.introduction_next))
                }
            }
        }
    }
}

@Composable
private fun IntroductionIllustration(page: Int) {
    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(800),
        label = "introduction illustration",
    )
    val background = MaterialTheme.colorScheme.primaryContainer
    Canvas(
        modifier = Modifier.fillMaxWidth().height(220.dp)
            .background(background, RoundedCornerShape(28.dp)),
    ) {
        val unit = minOf(size.width / 300f, size.height / 220f)
        if (page == 3) {
            val base = size.height * 0.79f
            drawLine(Color(0xFF48665A), Offset(size.width * 0.15f, base), Offset(size.width * 0.85f, base), 5f * unit)
            for (index in 0..2) {
                drawExampleBottle(
                    centerX = size.width * (0.3f + index * 0.2f),
                    top = size.height * 0.22f,
                    width = 46f * unit,
                    height = 125f * unit,
                    fill = (0.35f + index * 0.18f) * progress,
                    layered = true,
                )
            }
        } else {
            drawExampleBottle(
                centerX = size.width / 2f,
                top = size.height * 0.14f,
                width = 95f * unit,
                height = 160f * unit,
                fill = when (page) { 0 -> 0.18f; 1 -> 0.58f; else -> 0.92f } * progress,
                layered = page != 0,
            )
            if (page == 2) {
                drawCircle(
                    Color.White.copy(alpha = progress),
                    radius = 12f * unit,
                    center = Offset(size.width / 2f, size.height * 0.24f),
                )
                drawCircle(
                    Color(0xFF70BDA9).copy(alpha = progress),
                    radius = 8f * unit,
                    center = Offset(size.width / 2f + 52f * unit, size.height * 0.68f),
                )
                drawCircle(
                    Color(0xFF70BDA9).copy(alpha = progress),
                    radius = 5f * unit,
                    center = Offset(size.width / 2f + 42f * unit, size.height * 0.42f),
                )
            }
        }
    }
}

private fun DrawScope.drawExampleBottle(
    centerX: Float,
    top: Float,
    width: Float,
    height: Float,
    fill: Float,
    layered: Boolean,
) {
    val outline = Color(0xFF31594D)
    val bodyTop = top + height * 0.18f
    val bodyHeight = height * 0.82f
    val left = centerX - width / 2f
    val stroke = width * 0.04f
    val radius = CornerRadius(width * 0.16f)
    drawRoundRect(Color.White.copy(alpha = 0.75f), Offset(left, bodyTop), Size(width, bodyHeight), radius)
    val innerWidth = width - stroke * 2f
    val liquidHeight = (bodyHeight - stroke * 2f) * fill
    val liquidTop = bodyTop + bodyHeight - stroke - liquidHeight
    drawRoundRect(
        Color(0xFF70BDA9), Offset(left + stroke, liquidTop),
        Size(innerWidth, liquidHeight), CornerRadius(width * 0.08f),
    )
    if (layered && liquidHeight > 0f) {
        drawRect(
            Color(0xFFE6A77E),
            Offset(left + stroke, liquidTop + liquidHeight * 0.45f),
            Size(innerWidth, liquidHeight * 0.25f),
        )
    }
    drawRoundRect(outline, Offset(left, bodyTop), Size(width, bodyHeight), radius, style = Stroke(stroke))
    drawRoundRect(
        outline, Offset(centerX - width * 0.22f, top),
        Size(width * 0.44f, height * 0.2f), CornerRadius(width * 0.05f), style = Stroke(stroke),
    )
}
