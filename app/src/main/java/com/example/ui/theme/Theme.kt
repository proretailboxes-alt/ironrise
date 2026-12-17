package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val IronRiseColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldLight,
    secondary = AmberReward,
    onSecondary = CharcoalBg,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberLight,
    tertiary = StatAgilityColor,
    onTertiary = CharcoalBg,
    background = CharcoalBg,
    onBackground = TextPrimary,
    surface = CharcoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CharcoalBg,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalCard,
    surfaceContainerHigh = CharcoalElevated,
    outline = CharcoalOutline,
    outlineVariant = CharcoalOutline,
    error = ErrorRed,
    onError = TextPrimary,
    errorContainer = ErrorContainer,
    onErrorContainer = TextPrimary
)

val IronRiseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun IronRiseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = IronRiseColorScheme,
        typography = IronRiseTypography,
        shapes = IronRiseShapes,
        content = content
    )
}
