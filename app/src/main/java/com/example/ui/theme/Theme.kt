package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KokDarkColorScheme = darkColorScheme(
    primary = KokElectricViolet,
    onPrimary = Color.White,
    primaryContainer = KokVelvetIndigo,
    onPrimaryContainer = KokTextPrimary,
    secondary = KokGold,
    onSecondary = KokObsidian,
    secondaryContainer = Color(0xFF34225E),
    onSecondaryContainer = KokGoldLight,
    tertiary = KokNeonCyan,
    onTertiary = KokObsidian,
    tertiaryContainer = Color(0xFF0A2E4D),
    onTertiaryContainer = KokNeonCyan,
    background = KokObsidian,
    onBackground = KokTextPrimary,
    surface = KokDeepNavy,
    onSurface = KokTextPrimary,
    surfaceVariant = KokSurfaceCard,
    onSurfaceVariant = KokTextSecondary,
    outline = KokSurfaceBorder,
    outlineVariant = Color(0xFF252D63),
    error = KokErrorCoral,
    onError = Color.White
)

val KokShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KokVoiceChatTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KokDarkColorScheme,
        typography = KokTypography,
        shapes = KokShapes,
        content = content
    )
}
