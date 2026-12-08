package com.ansk98.bottled.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MintPrimary = Color(0xFF006B52)

internal val BottledColorScheme = lightColorScheme(
    primary = MintPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8EED8),
    onPrimaryContainer = Color(0xFF002115),
    inversePrimary = Color(0xFF8DD5BA),
    secondary = Color(0xFF42665A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC5ECDD),
    onSecondaryContainer = Color(0xFF002117),
    tertiary = Color(0xFF37656F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFBAEBF3),
    onTertiaryContainer = Color(0xFF001F25),
    background = Color(0xFFF3FAF5),
    onBackground = Color(0xFF17241E),
    surface = Color(0xFFF3FAF5),
    surfaceTint = MintPrimary,
    onSurface = Color(0xFF17241E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDF7F0),
    surfaceContainer = Color(0xFFE6F1E9),
    surfaceContainerHigh = Color(0xFFDEEBE2),
    surfaceContainerHighest = Color(0xFFD6E5DA),
    surfaceVariant = Color(0xFFDAEAE0),
    onSurfaceVariant = Color(0xFF3F5148),
    outline = Color(0xFF6F8177),
    outlineVariant = Color(0xFFBFCFC4),
    inverseSurface = Color(0xFF2C322E),
    inverseOnSurface = Color(0xFFEAF2EB),
    error = Color(0xFFA13F33),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD4),
    onErrorContainer = Color(0xFF410002),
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
