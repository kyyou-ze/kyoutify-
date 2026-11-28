package com.example.model

enum class EqualizerPreset(
    val displayName: String,
    val bandOffsetsMb: List<Int>
) {
    SOFT_NATURAL("Natural", listOf(0, 0, 0, 0, 0)),
    WARM_BASS("Warm Bass", listOf(420, 260, 0, -120, 120)),
    VOCAL_CLARITY("Vokal", listOf(-180, -60, 320, 380, 180)),
    ACOUSTIC("Akustik", listOf(240, 120, 80, 220, 280)),
    LATE_NIGHT("Malam Tenang", listOf(180, 80, -100, -180, -240)),
    CUSTOM("Kustom", listOf(0, 0, 0, 0, 0))
}

data class AudioMixerState(
    val eqEnabled: Boolean = true,
    val selectedPreset: EqualizerPreset = EqualizerPreset.SOFT_NATURAL,
    val bandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bandCenterFreqsHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val minBandMb: Int = -1500,
    val maxBandMb: Int = 1500,
    val stereoBalance: Float = 0f,
    val isMono: Boolean = false,
    val preampDb: Float = 0f,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val hardwareEqAvailable: Boolean = true
)
