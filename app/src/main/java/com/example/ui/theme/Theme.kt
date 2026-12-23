package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalAmoledDark = staticCompositionLocalOf { false }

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
    artworkUri: String? = null,
    dynamicArtworkEnabled: Boolean = true,
    amoledDarkEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val targetPalette = rememberArtworkAccentPalette(
        artworkUri = artworkUri,
        fallbackTheme = accentTheme,
        enabled = dynamicArtworkEnabled
    )

    val animSpec = tween<androidx.compose.ui.graphics.Color>(durationMillis = 600)
    val primary by animateColorAsState(targetPalette.primary, animSpec, label = "theme_primary")
    val onPrimary by animateColorAsState(targetPalette.onPrimary, animSpec, label = "theme_on_primary")
    val primaryContainer by animateColorAsState(targetPalette.primaryContainer, animSpec, label = "theme_primary_container")
    val onPrimaryContainer by animateColorAsState(targetPalette.onPrimaryContainer, animSpec, label = "theme_on_primary_container")
    val secondary by animateColorAsState(targetPalette.secondary, animSpec, label = "theme_secondary")
    val secondaryContainer by animateColorAsState(targetPalette.secondaryContainer, animSpec, label = "theme_secondary_container")
    val tertiary by animateColorAsState(targetPalette.tertiary, animSpec, label = "theme_tertiary")

    val background = if (amoledDarkEnabled) androidx.compose.ui.graphics.Color.Black else BgDeep
    val surface = if (amoledDarkEnabled) androidx.compose.ui.graphics.Color(0xFF050505) else SurfaceBase
    val surfaceVariant = if (amoledDarkEnabled) androidx.compose.ui.graphics.Color(0xFF101010) else SurfaceCard
    val surfaceHigh = if (amoledDarkEnabled) androidx.compose.ui.graphics.Color(0xFF161616) else SurfaceElevated
    val surfaceHighest = if (amoledDarkEnabled) androidx.compose.ui.graphics.Color(0xFF1D1D1D) else SurfaceHighest

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = background,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = TextPrimary,
        tertiary = tertiary,
        onTertiary = SlateOnTertiary,
        tertiaryContainer = SlateContainer,
        onTertiaryContainer = TextPrimary,
        background = background,
        onBackground = TextPrimary,
        surface = surface,
        onSurface = TextPrimary,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surfaceVariant,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHighest,
        outline = SoftOutline,
        outlineVariant = SoftOutlineVariant,
        error = SoftCoralError,
        onError = background
    )

    CompositionLocalProvider(LocalAmoledDark provides amoledDarkEnabled) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KyoutifyTypography,
            shapes = KyoutifyShapes,
            content = content
        )
    }
}
