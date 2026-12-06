package com.ansk98.bottled.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BottledColorScheme = lightColorScheme(
    primary = Color(0xFF68483B),
    onPrimary = Color.White,
    secondary = Color(0xFF927348),
    tertiary = Color(0xFF66715B),
    primaryContainer = Color(0xFFECE0D5),
    onPrimaryContainer = Color(0xFF38291F),
    secondaryContainer = Color(0xFFF0E6D0),
    onSecondaryContainer = Color(0xFF463820),
    background = Color(0xFFF5F1E8),
    onBackground = Color(0xFF29251F),
    surface = Color(0xFFF5F1E8),
    onSurface = Color(0xFF29251F),
    surfaceContainerLowest = Color(0xFFFFFDF8),
    surfaceContainerLow = Color(0xFFFAF7F0),
    surfaceContainer = Color(0xFFF0EBE1),
    surfaceContainerHigh = Color(0xFFE9E2D6),
    surfaceContainerHighest = Color(0xFFE2D9CB),
    surfaceVariant = Color(0xFFECE5D9),
    onSurfaceVariant = Color(0xFF665D52),
    outline = Color(0xFF9B8C7D),
    outlineVariant = Color(0xFFD8CCBD),
    error = Color(0xFFA13F33),
    onError = Color.White,
)

private val BottledShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun BottledTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BottledColorScheme,
        typography = Typography,
        shapes = BottledShapes,
        content = content
    )
}
