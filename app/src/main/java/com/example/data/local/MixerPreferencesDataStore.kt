package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AudioMixerState
import com.example.model.EqualizerPreset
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
    }

    val mixerSettingsFlow: Flow<AudioMixerState> = context.mixerDataStore.data.map { prefs ->
        val presetName = prefs[Keys.PRESET] ?: EqualizerPreset.SOFT_NATURAL.name
        val preset = EqualizerPreset.entries.firstOrNull { it.name == presetName }
            ?: EqualizerPreset.SOFT_NATURAL
        val bandsRaw = prefs[Keys.BAND_LEVELS]
        val bands = bandsRaw?.split(",")?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: preset.bandOffsetsMb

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
            playbackPitch = prefs[Keys.PITCH] ?: 1.0f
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
        }
    }
}
