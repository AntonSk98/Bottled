package com.ansk98.bottled.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BottledColorScheme = lightColorScheme(
    primary = Color(0xFF865F54),
    onPrimary = Color.White,
    secondary = Color(0xFF806F65),
    primaryContainer = Color(0xFFF0DDD3),
    onPrimaryContainer = Color(0xFF38231C),
    background = Color(0xFFF7F6F0),
    onBackground = Color(0xFF302D2A),
    surface = Color(0xFFF7F6F0),
    onSurface = Color(0xFF302D2A),
    surfaceContainerLowest = Color(0xFFFFFEFA),
    surfaceContainerLow = Color(0xFFF9F7F1),
    surfaceContainer = Color(0xFFF2F0E9),
    surfaceContainerHigh = Color(0xFFECE9E1),
    surfaceContainerHighest = Color(0xFFE6E2DA),
    surfaceVariant = Color(0xFFECE8E0),
    onSurfaceVariant = Color(0xFF665D57),
    outline = Color(0xFF998B80),
)

@Composable
fun BottledTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BottledColorScheme,
        typography = Typography,
        content = content
    )
}