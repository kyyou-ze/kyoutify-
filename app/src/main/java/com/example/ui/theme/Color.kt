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

// Soft Nocturnal Charcoal & Warm Palette (Easy on the eyes, zero neon)
val BgDeep = Color(0xFF121316)
val SurfaceBase = Color(0xFF1A1C20)
val SurfaceCard = Color(0xFF22252A)
val SurfaceElevated = Color(0xFF2B2F36)
val SurfaceHighest = Color(0xFF343942)

val TextPrimary = Color(0xFFEDEAE4)
val TextSecondary = Color(0xFFB5B0A8)
val TextMuted = Color(0xFF7D7972)

val SagePrimary = KyoutifyAccentTheme.SAGE.primary
val SageContainer = KyoutifyAccentTheme.SAGE.primaryContainer

val SandSecondary = Color(0xFFD4B499)
val SandContainer = Color(0xFF3A2D22)

val SlateTertiary = Color(0xFFA8B3C7)
val SlateOnTertiary = Color(0xFF1A2230)
val SlateContainer = Color(0xFF293242)

val SoftCoralError = Color(0xFFD98A82)
val SoftOutline = Color(0xFF363A42)
val SoftOutlineVariant = Color(0xFF282B31)
