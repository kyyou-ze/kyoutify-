package com.example.playback

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import com.example.data.local.DeviceAudioProfileEntity
import com.example.data.local.KyoutifyDao
import com.example.data.local.MixerPreferencesDataStore
import com.example.model.AudioLabPreset
import com.example.model.AudioMixerState
import com.example.model.AudioOutputType
import com.example.model.EqualizerPreset
import com.example.ui.theme.KyoutifyAccentTheme
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AudioMixerController(
    private val context: Context,
    private val preferences: MixerPreferencesDataStore,
    private val dao: KyoutifyDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val dspProcessor = KyoutifyDspAudioProcessor()
    val ambientEngine = AmbientSoundEngine()
    val visualizerBars: StateFlow<List<Float>> = dspProcessor.visualizerBars

    private val _state = MutableStateFlow(AudioMixerState())
    val state: StateFlow<AudioMixerState> = _state.asStateFlow()

    private var onPlaybackParamsChanged: ((Float, Float) -> Unit)? = null
    private var onSkipSilenceChanged: ((Boolean) -> Unit)? = null
    private var lastAppliedSpeed: Float? = null
    private var lastAppliedPitch: Float? = null
    private var lastAppliedSkipSilence: Boolean? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshOutputDeviceAndProfile()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshOutputDeviceAndProfile()
        }
    }

    init {
        scope.launch {
            val saved = preferences.mixerSettingsFlow.first()
            val detectedOutput = detectCurrentOutputType()
            _state.value = saved.copy(activeOutputType = detectedOutput)
            applyAll(_state.value)
            audioManager?.registerAudioDeviceCallback(
                deviceCallback,
                Handler(Looper.getMainLooper())
            )
            if (saved.autoDeviceProfileEnabled) {
                loadProfileForDevice(detectedOutput)
            }
        }
    }

    fun setPlaybackParamsCallback(callback: (speed: Float, pitch: Float) -> Unit) {
        onPlaybackParamsChanged = callback
        val s = _state.value
        lastAppliedSpeed = s.playbackSpeed
        lastAppliedPitch = s.playbackPitch
        callback(s.playbackSpeed, s.playbackPitch)
    }

    fun setSkipSilenceCallback(callback: (Boolean) -> Unit) {
        onSkipSilenceChanged = callback
        lastAppliedSkipSilence = _state.value.skipSilenceEnabled
        callback(_state.value.skipSilenceEnabled)
    }

    private fun detectCurrentOutputType(): AudioOutputType {
        val devices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        val hasBluetooth = devices.any {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }
        if (hasBluetooth) return AudioOutputType.BLUETOOTH

        val hasWired = devices.any {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        if (hasWired) return AudioOutputType.WIRED_HEADSET

        return AudioOutputType.SPEAKER
    }

    private fun refreshOutputDeviceAndProfile() {
        val newOutput = detectCurrentOutputType()
        val prevOutput = _state.value.activeOutputType
        if (newOutput == prevOutput) return

        val snapshot = _state.value
        scope.launch {
            if (snapshot.autoDeviceProfileEnabled) {
                saveProfileForDevice(prevOutput, snapshot)
                loadProfileForDevice(newOutput)
            } else {
                _state.value = _state.value.copy(activeOutputType = newOutput)
            }
        }
    }

    private suspend fun saveProfileForDevice(device: AudioOutputType, state: AudioMixerState) {
        dao.saveDeviceProfile(
            DeviceAudioProfileEntity(
                outputType = device.name,
                eqEnabled = state.eqEnabled,
                presetName = state.selectedPreset.name,
                bandLevelsCsv = state.bandLevelsMb.joinToString(","),
                stereoBalance = state.stereoBalance,
                isMono = state.isMono,
                preampDb = state.preampDb,
                bassBoostStrength = state.bassBoostStrength,
                virtualizerStrength = state.virtualizerStrength,
                autoLevelEnabled = state.autoLevelEnabled
            )
        )
    }

    private suspend fun loadProfileForDevice(device: AudioOutputType) {
        val profile = dao.getDeviceProfile(device.name)
        val updated = if (profile != null) {
            val preset = EqualizerPreset.entries.firstOrNull { it.name == profile.presetName }
                ?: EqualizerPreset.SOFT_NATURAL
            val bands = profile.bandLevelsCsv.split(",").mapNotNull { it.toIntOrNull() }
                .takeIf { it.isNotEmpty() } ?: preset.bandOffsetsMb
            _state.value.copy(
                activeOutputType = device,
                eqEnabled = profile.eqEnabled,
                selectedPreset = preset,
                bandLevelsMb = bands,
                stereoBalance = profile.stereoBalance,
                isMono = profile.isMono,
                preampDb = profile.preampDb,
                bassBoostStrength = profile.bassBoostStrength,
                virtualizerStrength = profile.virtualizerStrength,
                autoLevelEnabled = profile.autoLevelEnabled
            )
        } else {
            _state.value.copy(activeOutputType = device)
        }
        _state.value = updated
        applyAll(updated)
    }

    fun applyAutoGenreTimeEqIfEnabled(genre: String?) {
        val current = _state.value
        if (!current.autoGenreTimeEqEnabled) return

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val g = genre?.lowercase().orEmpty()
        val (preset, reason) = when {
            hour >= 22 || hour < 5 -> EqualizerPreset.LATE_NIGHT to "Mode Malam (${hour}:00)"
            g.contains("acoustic") || g.contains("folk") || g.contains("jazz") ||
                g.contains("indie") || g.contains("classical") ->
                EqualizerPreset.ACOUSTIC to "Genre ${genre ?: "Akustik"}"
            g.contains("rock") || g.contains("hip") || g.contains("rap") ||
                g.contains("electronic") || g.contains("edm") || g.contains("dance") ->
                EqualizerPreset.WARM_BASS to "Genre ${genre ?: "Beat"}"
            g.contains("pop") || g.contains("vocal") || g.contains("ballad") ||
                g.contains("j-pop") || g.contains("anime") || g.contains("r&b") ->
                EqualizerPreset.VOCAL_CLARITY to "Genre ${genre ?: "Vokal"}"
            else -> EqualizerPreset.SOFT_NATURAL to "Natural Seimbang"
        }

        val levels = current.bandLevelsMb.indices.map { idx ->
            preset.bandOffsetsMb.getOrElse(idx) { 0 }
                .coerceIn(current.minBandMb, current.maxBandMb)
        }
        updateState {
            it.copy(
                eqEnabled = true,
                selectedPreset = preset,
                bandLevelsMb = levels,
                activeAutoEqReason = reason
            )
        }
    }

    fun setEqEnabled(enabled: Boolean) = updateState { it.copy(eqEnabled = enabled) }

    fun selectPreset(preset: EqualizerPreset) {
        val current = _state.value
        val levels = if (preset == EqualizerPreset.CUSTOM) {
            current.bandLevelsMb
        } else {
            current.bandLevelsMb.indices.map { idx ->
                preset.bandOffsetsMb.getOrElse(idx) { 0 }
                    .coerceIn(current.minBandMb, current.maxBandMb)
            }
        }
        updateState {
            it.copy(
                eqEnabled = true,
                selectedPreset = preset,
                bandLevelsMb = levels,
                activeAutoEqReason = null
            )
        }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val current = _state.value
        if (bandIndex !in current.bandLevelsMb.indices) return
        val updated = current.bandLevelsMb.toMutableList().apply {
            this[bandIndex] = levelMb.coerceIn(current.minBandMb, current.maxBandMb)
        }
        updateState {
            it.copy(
                eqEnabled = true,
                selectedPreset = EqualizerPreset.CUSTOM,
                bandLevelsMb = updated,
                activeAutoEqReason = null
            )
        }
    }

    fun setStereoBalance(balance: Float) {
        val snapped = if (kotlin.math.abs(balance) < 0.04f) 0f else balance.coerceIn(-1f, 1f)
        updateState { it.copy(stereoBalance = snapped) }
    }

    fun setMono(isMono: Boolean) = updateState { it.copy(isMono = isMono) }

    fun setPreampDb(preampDb: Float) {
        val snapped = if (kotlin.math.abs(preampDb) < 0.25f) 0f else preampDb.coerceIn(-12f, 12f)
        updateState { it.copy(preampDb = snapped) }
    }

    fun setBassBoost(strength: Int) = updateState { it.copy(bassBoostStrength = strength.coerceIn(0, 1000)) }

    fun setVirtualizer(strength: Int) = updateState { it.copy(virtualizerStrength = strength.coerceIn(0, 1000)) }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.5f)
        val snapped = if (kotlin.math.abs(clamped - 1.0f) < 0.03f) 1.0f else clamped
        updateState { it.copy(playbackSpeed = snapped, audioLabPreset = AudioLabPreset.CUSTOM) }
    }

    fun setPlaybackPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.8f, 1.2f)
        val snapped = if (kotlin.math.abs(clamped - 1.0f) < 0.03f) 1.0f else clamped
        updateState { it.copy(playbackPitch = snapped, audioLabPreset = AudioLabPreset.CUSTOM) }
    }

    fun selectAudioLabPreset(preset: AudioLabPreset) {
        if (preset == AudioLabPreset.CUSTOM) {
            updateState { it.copy(audioLabPreset = preset) }
            return
        }
        updateState {
            it.copy(
                audioLabPreset = preset,
                playbackSpeed = preset.speed,
                playbackPitch = preset.pitch,
                reverbAmount = preset.reverbAmount,
                spatial8dAmount = preset.spatial8dAmount,
                vinylWarmthAmount = preset.vinylWarmthAmount
            )
        }
    }

    fun setReverbAmount(amount: Float) {
        val clamped = amount.coerceIn(0f, 1f)
        val snapped = if (clamped < 0.02f) 0f else clamped
        updateState { it.copy(reverbAmount = snapped, audioLabPreset = AudioLabPreset.CUSTOM) }
    }

    fun setSpatial8dAmount(amount: Float) {
        val clamped = amount.coerceIn(0f, 1f)
        val snapped = if (clamped < 0.02f) 0f else clamped
        updateState { it.copy(spatial8dAmount = snapped, audioLabPreset = AudioLabPreset.CUSTOM) }
    }

    fun setVinylWarmthAmount(amount: Float) {
        val clamped = amount.coerceIn(0f, 1f)
        val snapped = if (clamped < 0.02f) 0f else clamped
        updateState { it.copy(vinylWarmthAmount = snapped, audioLabPreset = AudioLabPreset.CUSTOM) }
    }

    fun setAutoLevelEnabled(enabled: Boolean) = updateState { it.copy(autoLevelEnabled = enabled) }

    fun setReplayGainEnabled(enabled: Boolean) = updateState { it.copy(replayGainEnabled = enabled) }

    fun setReplayGainPreampDb(db: Float) {
        val snapped = if (kotlin.math.abs(db) < 0.25f) 0f else db.coerceIn(-8f, 8f)
        updateState { it.copy(replayGainPreampDb = snapped) }
    }

    fun setGaplessEnabled(enabled: Boolean) = updateState {
        it.copy(
            gaplessEnabled = enabled,
            crossfadeSeconds = if (enabled && it.crossfadeSeconds > 0) 0 else it.crossfadeSeconds
        )
    }

    fun setSkipSilenceEnabled(enabled: Boolean) = updateState {
        it.copy(skipSilenceEnabled = enabled)
    }

    fun setWindDownOnSleepTimer(enabled: Boolean) = updateState {
        it.copy(windDownOnSleepTimer = enabled)
    }

    fun setAutoGenreTimeEqEnabled(enabled: Boolean) {
        updateState {
            it.copy(
                autoGenreTimeEqEnabled = enabled,
                activeAutoEqReason = if (!enabled) null else it.activeAutoEqReason
            )
        }
        if (enabled) applyAutoGenreTimeEqIfEnabled(null)
    }

    fun setCrossfadeSeconds(seconds: Int) = updateState {
        val sec = seconds.coerceIn(0, 10)
        it.copy(
            crossfadeSeconds = sec,
            gaplessEnabled = if (sec > 0) false else it.gaplessEnabled
        )
    }

    fun setAutoDeviceProfileEnabled(enabled: Boolean) = updateState { it.copy(autoDeviceProfileEnabled = enabled) }

    fun setAmbientRainVolume(vol: Float) = updateState { it.copy(ambientRainVolume = vol.coerceIn(0f, 1f)) }
    fun setAmbientCafeVolume(vol: Float) = updateState { it.copy(ambientCafeVolume = vol.coerceIn(0f, 1f)) }
    fun setAmbientFireVolume(vol: Float) = updateState { it.copy(ambientFireVolume = vol.coerceIn(0f, 1f)) }
    fun setAmbientVinylVolume(vol: Float) = updateState { it.copy(ambientVinylVolume = vol.coerceIn(0f, 1f)) }

    fun setAccentTheme(theme: KyoutifyAccentTheme) = updateState { it.copy(accentTheme = theme) }

    fun setDynamicArtworkThemeEnabled(enabled: Boolean) = updateState {
        it.copy(dynamicArtworkThemeEnabled = enabled)
    }

    fun setAmoledDarkEnabled(enabled: Boolean) = updateState {
        it.copy(amoledDarkEnabled = enabled)
    }

    fun toggleFolderBlacklisted(folderName: String) = updateState { current ->
        val updated = current.blacklistedFolders.toMutableSet()
        if (!updated.add(folderName)) {
            updated.remove(folderName)
        }
        current.copy(blacklistedFolders = updated)
    }

    fun setFolderBlacklisted(folderName: String, blacklisted: Boolean) = updateState { current ->
        val updated = current.blacklistedFolders.toMutableSet()
        if (blacklisted) updated.add(folderName) else updated.remove(folderName)
        current.copy(blacklistedFolders = updated)
    }

    fun updateProfileIdentity(alias: String, bio: String) = updateState {
        it.copy(
            profileAlias = alias.trim().take(36),
            profileBio = bio.trim().take(120).ifBlank { "Menikmati detail suara tanpa tergesa." }
        )
    }

    fun setProfileSignatureTrack(trackId: Long?) = updateState {
        it.copy(profileSignatureTrackId = trackId)
    }

    fun setProfileDailyGoalMinutes(minutes: Int) = updateState {
        it.copy(profileDailyGoalMinutes = minutes.coerceIn(10, 300))
    }

    fun setVocalReductionAmount(amount: Float) = updateState {
        val clamped = amount.coerceIn(0f, 1f)
        it.copy(vocalReductionAmount = if (clamped < 0.03f) 0f else clamped)
    }

    fun resetAll() {
        val current = _state.value
        val resetState = AudioMixerState(
            eqEnabled = true,
            selectedPreset = EqualizerPreset.SOFT_NATURAL,
            bandLevelsMb = List(current.bandLevelsMb.size) { 0 },
            bandCenterFreqsHz = current.bandCenterFreqsHz,
            minBandMb = current.minBandMb,
            maxBandMb = current.maxBandMb,
            activeOutputType = current.activeOutputType,
            autoDeviceProfileEnabled = current.autoDeviceProfileEnabled,
            accentTheme = current.accentTheme,
            dynamicArtworkThemeEnabled = current.dynamicArtworkThemeEnabled,
            blacklistedFolders = current.blacklistedFolders,
            hardwareEqAvailable = true,
            profileAlias = current.profileAlias,
            profileBio = current.profileBio,
            profileSignatureTrackId = current.profileSignatureTrackId,
            profileDailyGoalMinutes = current.profileDailyGoalMinutes
        )
        _state.value = resetState
        applyAll(resetState)
        scope.launch {
            preferences.saveMixerState(resetState)
            if (resetState.autoDeviceProfileEnabled) {
                saveProfileForDevice(resetState.activeOutputType, resetState)
            }
        }
    }

    private fun updateState(transform: (AudioMixerState) -> AudioMixerState) {
        val updated = transform(_state.value)
        _state.value = updated
        applyAll(updated)
        scope.launch {
            preferences.saveMixerState(updated)
            if (updated.autoDeviceProfileEnabled) {
                saveProfileForDevice(updated.activeOutputType, updated)
            }
        }
    }

    private fun applyAll(state: AudioMixerState) {
        dspProcessor.updateParameters(
            eqEnabled = state.eqEnabled,
            bandCenterFreqsHz = state.bandCenterFreqsHz,
            bandLevelsMb = state.bandLevelsMb,
            stereoBalance = state.stereoBalance,
            isMono = state.isMono,
            preampDb = state.preampDb,
            bassBoostStrength = state.bassBoostStrength,
            virtualizerStrength = state.virtualizerStrength,
            autoLevelEnabled = state.autoLevelEnabled,
            replayGainEnabled = state.replayGainEnabled,
            replayGainPreampDb = state.replayGainPreampDb,
            vocalReductionAmount = state.vocalReductionAmount,
            reverbAmount = state.reverbAmount,
            spatial8dAmount = state.spatial8dAmount,
            vinylWarmthAmount = state.vinylWarmthAmount
        )
        ambientEngine.updateVolumes(
            rain = state.ambientRainVolume,
            cafe = state.ambientCafeVolume,
            fire = state.ambientFireVolume,
            vinyl = state.ambientVinylVolume
        )
        if (lastAppliedSpeed != state.playbackSpeed || lastAppliedPitch != state.playbackPitch) {
            lastAppliedSpeed = state.playbackSpeed
            lastAppliedPitch = state.playbackPitch
            onPlaybackParamsChanged?.invoke(state.playbackSpeed, state.playbackPitch)
        }
        if (lastAppliedSkipSilence != state.skipSilenceEnabled) {
            lastAppliedSkipSilence = state.skipSilenceEnabled
            onSkipSilenceChanged?.invoke(state.skipSilenceEnabled)
        }
    }

    fun release() {
        ambientEngine.stopSynthesis()
        runCatching { audioManager?.unregisterAudioDeviceCallback(deviceCallback) }
    }
}
