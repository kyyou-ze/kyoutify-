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
import com.example.model.AudioMixerState
import com.example.model.AudioOutputType
import com.example.model.EqualizerPreset
import com.example.ui.theme.KyoutifyAccentTheme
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
        callback(s.playbackSpeed, s.playbackPitch)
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
                bandLevelsMb = levels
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
                bandLevelsMb = updated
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
        updateState { it.copy(playbackSpeed = snapped) }
    }

    fun setPlaybackPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.8f, 1.2f)
        val snapped = if (kotlin.math.abs(clamped - 1.0f) < 0.03f) 1.0f else clamped
        updateState { it.copy(playbackPitch = snapped) }
    }

    fun setAutoLevelEnabled(enabled: Boolean) = updateState { it.copy(autoLevelEnabled = enabled) }

    fun setCrossfadeSeconds(seconds: Int) = updateState { it.copy(crossfadeSeconds = seconds.coerceIn(0, 10)) }

    fun setAutoDeviceProfileEnabled(enabled: Boolean) = updateState { it.copy(autoDeviceProfileEnabled = enabled) }

    fun setAmbientRainVolume(vol: Float) = updateState { it.copy(ambientRainVolume = vol.coerceIn(0f, 1f)) }
    fun setAmbientCafeVolume(vol: Float) = updateState { it.copy(ambientCafeVolume = vol.coerceIn(0f, 1f)) }
    fun setAmbientFireVolume(vol: Float) = updateState { it.copy(ambientFireVolume = vol.coerceIn(0f, 1f)) }
    fun setAmbientVinylVolume(vol: Float) = updateState { it.copy(ambientVinylVolume = vol.coerceIn(0f, 1f)) }

    fun setAccentTheme(theme: KyoutifyAccentTheme) = updateState { it.copy(accentTheme = theme) }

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
            hardwareEqAvailable = true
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
            autoLevelEnabled = state.autoLevelEnabled
        )
        ambientEngine.updateVolumes(
            rain = state.ambientRainVolume,
            cafe = state.ambientCafeVolume,
            fire = state.ambientFireVolume,
            vinyl = state.ambientVinylVolume
        )
        onPlaybackParamsChanged?.invoke(state.playbackSpeed, state.playbackPitch)
    }

    fun release() {
        ambientEngine.stopSynthesis()
        runCatching { audioManager?.unregisterAudioDeviceCallback(deviceCallback) }
    }
}
