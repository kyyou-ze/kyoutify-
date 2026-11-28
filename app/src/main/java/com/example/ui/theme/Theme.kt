package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

val KyoutifyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KyoutifyTheme(
    accentTheme: KyoutifyAccentTheme = KyoutifyAccentTheme.SAGE,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentTheme.primary,
        onPrimary = accentTheme.onPrimary,
        primaryContainer = accentTheme.primaryContainer,
        onPrimaryContainer = accentTheme.onPrimaryContainer,
        secondary = accentTheme.secondary,
        onSecondary = BgDeep,
        secondaryContainer = accentTheme.secondaryContainer,
        onSecondaryContainer = TextPrimary,
        tertiary = SlateTertiary,
        onTertiary = SlateOnTertiary,
        tertiaryContainer = SlateContainer,
        onTertiaryContainer = TextPrimary,
        background = BgDeep,
        onBackground = TextPrimary,
        surface = SurfaceBase,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceCard,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = BgDeep,
        surfaceContainerLow = SurfaceBase,
        surfaceContainer = SurfaceCard,
        surfaceContainerHigh = SurfaceElevated,
        surfaceContainerHighest = SurfaceHighest,
        outline = SoftOutline,
        outlineVariant = SoftOutlineVariant,
        error = SoftCoralError,
        onError = BgDeep
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KyoutifyTypography,
        shapes = KyoutifyShapes,
        content = content
    )
}
