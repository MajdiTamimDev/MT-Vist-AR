package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MtVistDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = TextPrimary,
    primaryContainer = CardSurfaceElevated,
    onPrimaryContainer = CyanNeon,
    secondary = CyanNeon,
    onSecondary = DeepSpaceBg,
    secondaryContainer = TopBarStart,
    onSecondaryContainer = TextPrimary,
    tertiary = GoldAccent,
    onTertiary = DeepSpaceBg,
    background = DeepSpaceBg,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = CoralDanger,
    onError = Color.White,
    outline = CyanNeon
)

val MtVistShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun MtVistArTheme(
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MtVistDarkColorScheme,
        typography = mtTypography(isArabic),
        shapes = MtVistShapes,
        content = content
    )
}
