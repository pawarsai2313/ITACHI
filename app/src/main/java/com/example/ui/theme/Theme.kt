package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ItachiDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = TextPrimary,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = CrimsonSoft,
    secondary = CrimsonGlow,
    onSecondary = ObsidianBg,
    secondaryContainer = UserBubblePlum,
    onSecondaryContainer = TextPrimary,
    tertiary = WarningAmber,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianHeader,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = PanelBorder,
    outlineVariant = HairlineCrimson,
    error = CrimsonGlow,
    onError = ObsidianBg,
    errorContainer = ErrorSurface,
    onErrorContainer = CrimsonSoft
)

private val ItachiShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ItachiAITheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ItachiDarkColorScheme,
        typography = ItachiTypography,
        shapes = ItachiShapes,
        content = content
    )
}
