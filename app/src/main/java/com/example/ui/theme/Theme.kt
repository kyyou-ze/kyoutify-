package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KyoutifyDarkColorScheme = darkColorScheme(
    primary = SagePrimary,
    onPrimary = SageOnPrimary,
    primaryContainer = SageContainer,
    onPrimaryContainer = SageOnContainer,
    secondary = SandSecondary,
    onSecondary = SandOnSecondary,
    secondaryContainer = SandContainer,
    onSecondaryContainer = SandOnContainer,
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

val KyoutifyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KyoutifyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KyoutifyDarkColorScheme,
        typography = KyoutifyTypography,
        shapes = KyoutifyShapes,
        content = content
    )
}
