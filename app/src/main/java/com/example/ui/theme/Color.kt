package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class KyoutifyAccentTheme(
    val displayName: String,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color
) {
    SAGE(
        displayName = "Sage Tenang",
        primary = Color(0xFF9DB8A0),
        onPrimary = Color(0xFF19261B),
        primaryContainer = Color(0xFF2A3A2D),
        onPrimaryContainer = Color(0xFFD6E6D8),
        secondary = Color(0xFFD4B499),
        secondaryContainer = Color(0xFF3A2D22)
    ),
    SAND(
        displayName = "Pasir Hangat",
        primary = Color(0xFFD4B499),
        onPrimary = Color(0xFF2B1F15),
        primaryContainer = Color(0xFF3D2F23),
        onPrimaryContainer = Color(0xFFEFDEC9),
        secondary = Color(0xFF9DB8A0),
        secondaryContainer = Color(0xFF2A3A2D)
    ),
    LAVENDER(
        displayName = "Lavender Senja",
        primary = Color(0xFFB7ABC9),
        onPrimary = Color(0xFF211B2B),
        primaryContainer = Color(0xFF332B40),
        onPrimaryContainer = Color(0xFFE4DCF0),
        secondary = Color(0xFFD4B499),
        secondaryContainer = Color(0xFF3A2D22)
    ),
    SLATE(
        displayName = "Biru Malam",
        primary = Color(0xFF99B4C9),
        onPrimary = Color(0xFF16222B),
        primaryContainer = Color(0xFF253440),
        onPrimaryContainer = Color(0xFFD6E4F0),
        secondary = Color(0xFFB8C2AE),
        secondaryContainer = Color(0xFF2C3328)
    )
}

// Obsidian Midnight Glass Palette (High legibility over translucent layers, zero neon)
val BgDeep = Color(0xFF0B0D12)
val SurfaceBase = Color(0xFF13161C)
val SurfaceCard = Color(0xFF1B1F27)
val SurfaceElevated = Color(0xFF242934)
val SurfaceHighest = Color(0xFF2E3442)

val TextPrimary = Color(0xFFF3F0EA)
val TextSecondary = Color(0xFFC5C0B8)
val TextMuted = Color(0xFF9C9890)

val SagePrimary = KyoutifyAccentTheme.SAGE.primary
val SageContainer = KyoutifyAccentTheme.SAGE.primaryContainer

val SandSecondary = Color(0xFFD4B499)
val SandContainer = Color(0xFF3A2D22)

val SlateTertiary = Color(0xFFA8B3C7)
val SlateOnTertiary = Color(0xFF1A2230)
val SlateContainer = Color(0xFF293242)

val SoftCoralError = Color(0xFFE0928A)
val SoftOutline = Color(0xFF3F4552)
val SoftOutlineVariant = Color(0xFF2D323C)

// Warna aset splash/loading (SVG + Lottie Kyoutify)
val SplashBg = Color(0xFF0B0F14)
val SplashGlow = Color(0xFF1B302D)
val SplashDoodle = Color(0xFFA8E6C1)
val SplashBarStart = Color(0xFFC9F2D4)
val SplashBarEnd = Color(0xFF6FBF94)
