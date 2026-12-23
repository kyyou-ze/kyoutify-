package com.example.model

import com.example.ui.theme.KyoutifyAccentTheme

enum class EqualizerPreset(
    val displayName: String,
    val bandOffsetsMb: List<Int>
) {
    SOFT_NATURAL("Natural", listOf(0, 0, 0, 0, 0)),
    WARM_BASS("Warm Bass", listOf(750, 480, 0, -220, 180)),
    VOCAL_CLARITY("Vokal", listOf(-320, -120, 560, 680, 300)),
    ACOUSTIC("Akustik", listOf(420, 220, 140, 380, 480)),
    LATE_NIGHT("Malam Tenang", listOf(340, 160, -180, -340, -480)),
    CUSTOM("Kustom", listOf(0, 0, 0, 0, 0))
}

enum class AudioOutputType(val label: String) {
    SPEAKER("Speaker Perangkat"),
    WIRED_HEADSET("Earphone Kabel"),
    BLUETOOTH("Audio Bluetooth")
}

enum class AudioLabPreset(
    val displayName: String,
    val subtitle: String,
    val speed: Float,
    val pitch: Float,
    val reverbAmount: Float,
    val spatial8dAmount: Float,
    val vinylWarmthAmount: Float
) {
    NORMAL(
        displayName = "Normal",
        subtitle = "Pemutaran jernih tanpa pewarnaan tambahan",
        speed = 1.0f,
        pitch = 1.0f,
        reverbAmount = 0f,
        spatial8dAmount = 0f,
        vinylWarmthAmount = 0f
    ),
    SLOWED_REVERB(
        displayName = "Slowed + Reverb",
        subtitle = "Tempo lambat sinematik & gema ruang luas",
        speed = 0.84f,
        pitch = 0.88f,
        reverbAmount = 0.72f,
        spatial8dAmount = 0.15f,
        vinylWarmthAmount = 0.18f
    ),
    SPATIAL_8D(
        displayName = "8D Spatial",
        subtitle = "Orbit suara 360° mengelilingi kepala",
        speed = 1.0f,
        pitch = 1.0f,
        reverbAmount = 0.36f,
        spatial8dAmount = 0.88f,
        vinylWarmthAmount = 0f
    ),
    VINYL_WARMTH(
        displayName = "Vinyl Warmth",
        subtitle = "Kehangatan analog lembut & sentuhan lo-fi",
        speed = 0.98f,
        pitch = 0.99f,
        reverbAmount = 0.18f,
        spatial8dAmount = 0f,
        vinylWarmthAmount = 0.78f
    ),
    NIGHTCORE(
        displayName = "Nightcore",
        subtitle = "Tempo cepat bertenaga dengan nada lebih tinggi",
        speed = 1.18f,
        pitch = 1.14f,
        reverbAmount = 0.12f,
        spatial8dAmount = 0f,
        vinylWarmthAmount = 0f
    ),
    CUSTOM(
        displayName = "Kustom Lab",
        subtitle = "Kombinasi efek DSP racikanmu sendiri",
        speed = 1.0f,
        pitch = 1.0f,
        reverbAmount = 0f,
        spatial8dAmount = 0f,
        vinylWarmthAmount = 0f
    )
}

data class AudioMixerState(
    val eqEnabled: Boolean = true,
    val selectedPreset: EqualizerPreset = EqualizerPreset.SOFT_NATURAL,
    val bandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bandCenterFreqsHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val minBandMb: Int = -1200,
    val maxBandMb: Int = 1200,
    val stereoBalance: Float = 0f,
    val isMono: Boolean = false,
    val preampDb: Float = 0f,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val audioLabPreset: AudioLabPreset = AudioLabPreset.NORMAL,
    val reverbAmount: Float = 0f,
    val spatial8dAmount: Float = 0f,
    val vinylWarmthAmount: Float = 0f,
    val autoLevelEnabled: Boolean = false,
    val replayGainEnabled: Boolean = true,
    val replayGainPreampDb: Float = 0f,
    val gaplessEnabled: Boolean = true,
    val skipSilenceEnabled: Boolean = false,
    val windDownOnSleepTimer: Boolean = true,
    val autoGenreTimeEqEnabled: Boolean = false,
    val activeAutoEqReason: String? = null,
    val crossfadeSeconds: Int = 0,
    val autoDeviceProfileEnabled: Boolean = true,
    val activeOutputType: AudioOutputType = AudioOutputType.SPEAKER,
    val ambientRainVolume: Float = 0f,
    val ambientCafeVolume: Float = 0f,
    val ambientFireVolume: Float = 0f,
    val ambientVinylVolume: Float = 0f,
    val accentTheme: KyoutifyAccentTheme = KyoutifyAccentTheme.SAGE,
    val dynamicArtworkThemeEnabled: Boolean = true,
    val amoledDarkEnabled: Boolean = false,
    val blacklistedFolders: Set<String> = emptySet(),
    val hardwareEqAvailable: Boolean = true,
    val profileAlias: String = "",
    val profileBio: String = "Menikmati detail suara tanpa tergesa.",
    val profileSignatureTrackId: Long? = null,
    val profileDailyGoalMinutes: Int = 50,
    val vocalReductionAmount: Float = 0f
)
