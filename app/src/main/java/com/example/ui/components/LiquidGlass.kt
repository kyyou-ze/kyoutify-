package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BgDeep
import com.example.ui.theme.LocalAmoledDark
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

/**
 * Latar belakang Liquid Glass ambient berlapis:
 * bola cahaya terbias lembut dan kilau optik di balik panel kaca transparan.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val amoledDark = LocalAmoledDark.current
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(64.dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (amoledDark) {
                        listOf(Color.Black, Color(0xFF050505), Color.Black)
                    } else {
                        listOf(BgDeep, Color(0xFF10131A), BgDeep)
                    }
                )
            )
    ) {
        if (!amoledDark) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-64).dp, y = (-42).dp)
                    .size(300.dp)
                    .then(blurModifier)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                primary.copy(alpha = 0.28f),
                                primary.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 76.dp, y = 130.dp)
                    .size(260.dp)
                    .then(blurModifier)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                secondary.copy(alpha = 0.22f),
                                secondary.copy(alpha = 0.05f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-90).dp, y = 140.dp)
                    .size(240.dp)
                    .then(blurModifier)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                tertiary.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(x = 24.dp, y = 96.dp)
                    .size(320.dp)
                    .then(blurModifier)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                primary.copy(alpha = 0.18f),
                                tertiary.copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )
        }
    }
}

/**
 * Permukaan kartu Liquid Glass dengan lapisan frosted smoke,
 * sorotan spekular tepi atas, dan kontras teks terjamin.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tintColor: Color = MaterialTheme.colorScheme.primary,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val amoledDark = LocalAmoledDark.current
    val baseTop = if (amoledDark) {
        (if (elevated) Color(0xFF141414) else Color(0xFF0D0D0D)).copy(alpha = 0.92f)
    } else if (elevated) {
        SurfaceElevated.copy(alpha = 0.62f)
    } else {
        SurfaceCard.copy(alpha = 0.54f)
    }
    val baseBottom = if (amoledDark) Color.Black.copy(alpha = 0.94f) else BgDeep.copy(alpha = 0.62f)
    val sheenScale = if (amoledDark) 0.18f else 1f
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = (if (elevated) 0.36f else 0.26f) * sheenScale),
            tintColor.copy(alpha = (if (elevated) 0.32f else 0.20f) * sheenScale),
            Color.White.copy(alpha = 0.07f * sheenScale)
        )
    )
    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = (if (elevated) 0.14f else 0.09f) * sheenScale),
            tintColor.copy(alpha = (if (elevated) 0.09f else 0.05f) * sheenScale),
            baseTop,
            baseBottom
        )
    )

    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = Color.Transparent,
        contentColor = TextPrimary,
        border = BorderStroke(1.dp, rimBrush)
    ) {
        Column(
            modifier = Modifier.background(fillBrush),
            content = content
        )
    }
}

@Composable
fun LiquidGlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tintColor: Color = MaterialTheme.colorScheme.primary,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val amoledDark = LocalAmoledDark.current
    val baseTop = if (amoledDark) {
        (if (elevated) Color(0xFF141414) else Color(0xFF0D0D0D)).copy(alpha = 0.92f)
    } else if (elevated) {
        SurfaceElevated.copy(alpha = 0.64f)
    } else {
        SurfaceCard.copy(alpha = 0.54f)
    }
    val baseBottom = if (amoledDark) Color.Black.copy(alpha = 0.94f) else BgDeep.copy(alpha = 0.64f)
    val sheenScale = if (amoledDark) 0.18f else 1f
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = (if (elevated) 0.38f else 0.28f) * sheenScale),
            tintColor.copy(alpha = (if (elevated) 0.34f else 0.22f) * sheenScale),
            Color.White.copy(alpha = 0.08f * sheenScale)
        )
    )
    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = (if (elevated) 0.15f else 0.09f) * sheenScale),
            tintColor.copy(alpha = (if (elevated) 0.09f else 0.05f) * sheenScale),
            baseTop,
            baseBottom
        )
    )

    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = Color.Transparent,
        contentColor = TextPrimary,
        border = BorderStroke(1.dp, rimBrush)
    ) {
        Box(
            modifier = Modifier.background(fillBrush),
            content = content
        )
    }
}

@Composable
fun LiquidGlassPill(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    cornerRadius: Dp = 50.dp,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val rimBrush = if (selected) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.52f),
                accentColor.copy(alpha = 0.72f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.07f)
            )
        )
    }
    val amoledDark = LocalAmoledDark.current
    val fillBrush = if (selected) {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.34f),
                accentColor.copy(alpha = 0.16f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (amoledDark) 0.02f else 0.10f),
                if (amoledDark) Color(0xFF101010).copy(alpha = 0.86f) else SurfaceCard.copy(alpha = 0.54f)
            )
        )
    }

    Surface(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        contentColor = if (selected) TextPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(1.dp, rimBrush)
    ) {
        Box(
            modifier = Modifier
                .background(fillBrush)
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Tombol utama & sekunder bergaya Liquid Glass untuk menggantikan tombol datar standar.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    prominent: Boolean = true,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(18.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val rimBrush = if (prominent) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.55f),
                accentColor.copy(alpha = 0.78f),
                Color.White.copy(alpha = 0.18f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.28f),
                accentColor.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    }
    val fillBrush = if (prominent) {
        Brush.verticalGradient(
            listOf(
                accentColor.copy(alpha = 0.46f),
                accentColor.copy(alpha = 0.26f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.10f),
                SurfaceElevated.copy(alpha = 0.56f)
            )
        )
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        contentColor = TextPrimary,
        border = BorderStroke(1.dp, rimBrush)
    ) {
        Row(
            modifier = Modifier
                .background(fillBrush)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalContentColor provides TextPrimary) {
                content()
            }
        }
    }
}

@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    shape: Shape = CircleShape,
    tintColor: Color = MaterialTheme.colorScheme.primary,
    active: Boolean = false,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val rimBrush = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (active) 0.50f else 0.30f),
            tintColor.copy(alpha = if (active) 0.60f else 0.22f),
            Color.White.copy(alpha = 0.08f)
        )
    )
    val fillBrush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (active) 0.16f else 0.10f),
            if (active) tintColor.copy(alpha = 0.28f) else SurfaceElevated.copy(alpha = 0.56f)
        )
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        contentColor = if (active) tintColor else TextPrimary,
        border = BorderStroke(1.dp, rimBrush)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(fillBrush),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun LiquidGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: (@Composable () -> Unit)? = null,
    label: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        label = label,
        supportingText = supportingText,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = textStyle,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(20.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedPlaceholderColor = TextMuted,
            unfocusedPlaceholderColor = TextMuted,
            focusedLabelColor = accentColor,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedContainerColor = SurfaceElevated.copy(alpha = 0.56f),
            unfocusedContainerColor = SurfaceCard.copy(alpha = 0.46f),
            focusedBorderColor = accentColor.copy(alpha = 0.80f),
            unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
            cursorColor = accentColor
        ),
        modifier = modifier.fillMaxWidth()
    )
}
