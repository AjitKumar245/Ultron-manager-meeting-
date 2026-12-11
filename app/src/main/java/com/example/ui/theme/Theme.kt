package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val UltronDarkColorScheme = darkColorScheme(
    primary = CyanCore,
    onPrimary = VoidNavy,
    primaryContainer = Color(0xFF003B4D),
    onPrimaryContainer = CyanBright,
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = ElevatedHudBlue,
    onSecondaryContainer = TextPrimary,
    tertiary = NeuralViolet,
    onTertiary = Color.White,
    background = VoidNavy,
    onBackground = TextPrimary,
    surface = DeepHudNavy,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedHudBlue,
    onSurfaceVariant = TextSecondary,
    outline = HudBorderCyan,
    outlineVariant = Color(0xFF1D3557),
    error = StatusDanger,
    onError = Color.White
)

private val UltronShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun UltronTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = UltronDarkColorScheme,
        typography = UltronTypography,
        shapes = UltronShapes,
        content = content
    )
}
