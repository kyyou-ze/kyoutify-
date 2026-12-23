package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AudioLabPreset
import com.example.model.AudioMixerState
import com.example.model.EqualizerPreset
import com.example.ui.theme.KyoutifyAccentTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mixerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kyoutify_audio_mixer"
)

class MixerPreferencesDataStore(private val context: Context) {

    private object Keys {
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val PRESET = stringPreferencesKey("eq_preset")
        val BAND_LEVELS = stringPreferencesKey("band_levels")
        val STEREO_BALANCE = floatPreferencesKey("stereo_balance")
        val IS_MONO = booleanPreferencesKey("is_mono")
        val PREAMP_DB = floatPreferencesKey("preamp_db")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val SPEED = floatPreferencesKey("playback_speed")
        val PITCH = floatPreferencesKey("playback_pitch")
        val AUTO_LEVEL = booleanPreferencesKey("auto_level")
        val REPLAY_GAIN_ENABLED = booleanPreferencesKey("replay_gain_enabled")
        val REPLAY_GAIN_PREAMP = floatPreferencesKey("replay_gain_preamp")
        val GAPLESS_ENABLED = booleanPreferencesKey("gapless_enabled")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val WIND_DOWN_SLEEP = booleanPreferencesKey("wind_down_sleep")
        val AUTO_GENRE_TIME_EQ = booleanPreferencesKey("auto_genre_time_eq")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_seconds")
        val AUTO_DEVICE_PROFILE = booleanPreferencesKey("auto_device_profile")
        val AMBIENT_RAIN = floatPreferencesKey("ambient_rain")
        val AMBIENT_CAFE = floatPreferencesKey("ambient_cafe")
        val AMBIENT_FIRE = floatPreferencesKey("ambient_fire")
        val AMBIENT_VINYL = floatPreferencesKey("ambient_vinyl")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val DYNAMIC_ARTWORK_THEME = booleanPreferencesKey("dynamic_artwork_theme")
        val AMOLED_DARK = booleanPreferencesKey("amoled_dark")
        val BLACKLISTED_FOLDERS = stringSetPreferencesKey("blacklisted_folders")
        val PROFILE_ALIAS = stringPreferencesKey("profile_alias")
        val PROFILE_BIO = stringPreferencesKey("profile_bio")
        val PROFILE_SIGNATURE_TRACK_ID = longPreferencesKey("profile_signature_track_id")
        val PROFILE_DAILY_GOAL_MIN = intPreferencesKey("profile_daily_goal_min")
        val VOCAL_REDUCTION = floatPreferencesKey("vocal_reduction")
        val AUDIO_LAB_PRESET = stringPreferencesKey("audio_lab_preset")
        val REVERB_AMOUNT = floatPreferencesKey("reverb_amount")
        val SPATIAL_8D_AMOUNT = floatPreferencesKey("spatial_8d_amount")
        val VINYL_WARMTH_AMOUNT = floatPreferencesKey("vinyl_warmth_amount")
        val SKIPPED_UPDATE_TAG = stringPreferencesKey("skipped_update_tag")
        val CUSTOM_UPDATE_SOURCE = stringPreferencesKey("custom_update_source")
        val DISLIKED_TRACK_IDS = stringPreferencesKey("disliked_track_ids")
    }

    val mixerSettingsFlow: Flow<AudioMixerState> = context.mixerDataStore.data.map { prefs ->
        val presetName = prefs[Keys.PRESET] ?: EqualizerPreset.SOFT_NATURAL.name
        val preset = EqualizerPreset.entries.firstOrNull { it.name == presetName }
            ?: EqualizerPreset.SOFT_NATURAL
        val bandsRaw = prefs[Keys.BAND_LEVELS]
        val bands = bandsRaw?.split(",")?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: preset.bandOffsetsMb
        val themeName = prefs[Keys.ACCENT_THEME] ?: KyoutifyAccentTheme.SAGE.name
        val theme = KyoutifyAccentTheme.entries.firstOrNull { it.name == themeName }
            ?: KyoutifyAccentTheme.SAGE

        val labPresetName = prefs[Keys.AUDIO_LAB_PRESET] ?: AudioLabPreset.NORMAL.name
        val labPreset = AudioLabPreset.entries.firstOrNull { it.name == labPresetName }
            ?: AudioLabPreset.NORMAL

        AudioMixerState(
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            selectedPreset = preset,
            bandLevelsMb = bands,
            stereoBalance = prefs[Keys.STEREO_BALANCE] ?: 0f,
            isMono = prefs[Keys.IS_MONO] ?: false,
            preampDb = prefs[Keys.PREAMP_DB] ?: 0f,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
            virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 0,
            playbackSpeed = prefs[Keys.SPEED] ?: 1.0f,
            playbackPitch = prefs[Keys.PITCH] ?: 1.0f,
            audioLabPreset = labPreset,
            reverbAmount = (prefs[Keys.REVERB_AMOUNT] ?: 0f).coerceIn(0f, 1f),
            spatial8dAmount = (prefs[Keys.SPATIAL_8D_AMOUNT] ?: 0f).coerceIn(0f, 1f),
            vinylWarmthAmount = (prefs[Keys.VINYL_WARMTH_AMOUNT] ?: 0f).coerceIn(0f, 1f),
            autoLevelEnabled = prefs[Keys.AUTO_LEVEL] ?: false,
            replayGainEnabled = prefs[Keys.REPLAY_GAIN_ENABLED] ?: true,
            replayGainPreampDb = prefs[Keys.REPLAY_GAIN_PREAMP] ?: 0f,
            gaplessEnabled = prefs[Keys.GAPLESS_ENABLED] ?: true,
            skipSilenceEnabled = prefs[Keys.SKIP_SILENCE] ?: false,
            windDownOnSleepTimer = prefs[Keys.WIND_DOWN_SLEEP] ?: true,
            autoGenreTimeEqEnabled = prefs[Keys.AUTO_GENRE_TIME_EQ] ?: false,
            crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 0,
            autoDeviceProfileEnabled = prefs[Keys.AUTO_DEVICE_PROFILE] ?: true,
            ambientRainVolume = prefs[Keys.AMBIENT_RAIN] ?: 0f,
            ambientCafeVolume = prefs[Keys.AMBIENT_CAFE] ?: 0f,
            ambientFireVolume = prefs[Keys.AMBIENT_FIRE] ?: 0f,
            ambientVinylVolume = prefs[Keys.AMBIENT_VINYL] ?: 0f,
            accentTheme = theme,
            dynamicArtworkThemeEnabled = prefs[Keys.DYNAMIC_ARTWORK_THEME] ?: true,
            amoledDarkEnabled = prefs[Keys.AMOLED_DARK] ?: false,
            blacklistedFolders = prefs[Keys.BLACKLISTED_FOLDERS] ?: emptySet(),
            profileAlias = prefs[Keys.PROFILE_ALIAS] ?: "",
            profileBio = prefs[Keys.PROFILE_BIO] ?: "Menikmati detail suara tanpa tergesa.",
            profileSignatureTrackId = prefs[Keys.PROFILE_SIGNATURE_TRACK_ID]?.takeIf { it != 0L },
            profileDailyGoalMinutes = (prefs[Keys.PROFILE_DAILY_GOAL_MIN] ?: 50).coerceIn(10, 300),
            vocalReductionAmount = (prefs[Keys.VOCAL_REDUCTION] ?: 0f).coerceIn(0f, 1f)
        )
    }

    suspend fun saveMixerState(state: AudioMixerState) {
        context.mixerDataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = state.eqEnabled
            prefs[Keys.PRESET] = state.selectedPreset.name
            prefs[Keys.BAND_LEVELS] = state.bandLevelsMb.joinToString(",")
            prefs[Keys.STEREO_BALANCE] = state.stereoBalance
            prefs[Keys.IS_MONO] = state.isMono
            prefs[Keys.PREAMP_DB] = state.preampDb
            prefs[Keys.BASS_BOOST] = state.bassBoostStrength
            prefs[Keys.VIRTUALIZER] = state.virtualizerStrength
            prefs[Keys.SPEED] = state.playbackSpeed
            prefs[Keys.PITCH] = state.playbackPitch
            prefs[Keys.AUTO_LEVEL] = state.autoLevelEnabled
            prefs[Keys.REPLAY_GAIN_ENABLED] = state.replayGainEnabled
            prefs[Keys.REPLAY_GAIN_PREAMP] = state.replayGainPreampDb
            prefs[Keys.GAPLESS_ENABLED] = state.gaplessEnabled
            prefs[Keys.SKIP_SILENCE] = state.skipSilenceEnabled
            prefs[Keys.WIND_DOWN_SLEEP] = state.windDownOnSleepTimer
            prefs[Keys.AUTO_GENRE_TIME_EQ] = state.autoGenreTimeEqEnabled
            prefs[Keys.CROSSFADE_SEC] = state.crossfadeSeconds
            prefs[Keys.AUTO_DEVICE_PROFILE] = state.autoDeviceProfileEnabled
            prefs[Keys.AMBIENT_RAIN] = state.ambientRainVolume
            prefs[Keys.AMBIENT_CAFE] = state.ambientCafeVolume
            prefs[Keys.AMBIENT_FIRE] = state.ambientFireVolume
            prefs[Keys.AMBIENT_VINYL] = state.ambientVinylVolume
            prefs[Keys.ACCENT_THEME] = state.accentTheme.name
            prefs[Keys.DYNAMIC_ARTWORK_THEME] = state.dynamicArtworkThemeEnabled
            prefs[Keys.AMOLED_DARK] = state.amoledDarkEnabled
            prefs[Keys.BLACKLISTED_FOLDERS] = state.blacklistedFolders
            prefs[Keys.PROFILE_ALIAS] = state.profileAlias
            prefs[Keys.PROFILE_BIO] = state.profileBio
            if (state.profileSignatureTrackId != null) {
                prefs[Keys.PROFILE_SIGNATURE_TRACK_ID] = state.profileSignatureTrackId
            } else {
                prefs.remove(Keys.PROFILE_SIGNATURE_TRACK_ID)
            }
            prefs[Keys.PROFILE_DAILY_GOAL_MIN] = state.profileDailyGoalMinutes
            prefs[Keys.VOCAL_REDUCTION] = state.vocalReductionAmount
            prefs[Keys.AUDIO_LAB_PRESET] = state.audioLabPreset.name
            prefs[Keys.REVERB_AMOUNT] = state.reverbAmount
            prefs[Keys.SPATIAL_8D_AMOUNT] = state.spatial8dAmount
            prefs[Keys.VINYL_WARMTH_AMOUNT] = state.vinylWarmthAmount
        }
    }

    val skippedUpdateTagFlow: Flow<String> = context.mixerDataStore.data.map { prefs ->
        prefs[Keys.SKIPPED_UPDATE_TAG].orEmpty()
    }

    val customUpdateSourceFlow: Flow<String> = context.mixerDataStore.data.map { prefs ->
        prefs[Keys.CUSTOM_UPDATE_SOURCE].orEmpty()
    }

    suspend fun setSkippedUpdateTag(tag: String) {
        context.mixerDataStore.edit { prefs ->
            prefs[Keys.SKIPPED_UPDATE_TAG] = tag.trim()
        }
    }

    suspend fun setCustomUpdateSource(source: String) {
        context.mixerDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_UPDATE_SOURCE] = source.trim()
        }
    }

    /** Lagu yang ditandai "Jangan rekomendasikan" agar tidak muncul di Daylist & Song Radio. */
    val dislikedTrackIdsFlow: Flow<Set<Long>> = context.mixerDataStore.data.map { prefs ->
        prefs[Keys.DISLIKED_TRACK_IDS].orEmpty()
            .split(',')
            .mapNotNull { it.trim().toLongOrNull() }
            .toSet()
    }

    /** Mengembalikan true jika lagu kini ditandai tidak direkomendasikan. */
    suspend fun toggleDislikedTrack(trackId: Long): Boolean {
        var nowDisliked = false
        context.mixerDataStore.edit { prefs ->
            val current = prefs[Keys.DISLIKED_TRACK_IDS].orEmpty()
                .split(',')
                .mapNotNull { it.trim().toLongOrNull() }
                .toMutableSet()
            if (current.remove(trackId)) {
                nowDisliked = false
            } else {
                current.add(trackId)
                nowDisliked = true
            }
            prefs[Keys.DISLIKED_TRACK_IDS] = current.joinToString(",")
        }
        return nowDisliked
    }
}
