package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.example.data.local.MixerPreferencesDataStore
import com.example.model.AudioMixerState
import com.example.model.EqualizerPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AudioMixerController(
    private val preferences: MixerPreferencesDataStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val balanceProcessor = StereoBalanceAudioProcessor()

    private val _state = MutableStateFlow(AudioMixerState())
    val state: StateFlow<AudioMixerState> = _state.asStateFlow()

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var currentSessionId: Int = 0
    private var onPlaybackParamsChanged: ((Float, Float) -> Unit)? = null

    init {
        scope.launch {
            val saved = preferences.mixerSettingsFlow.first()
            _state.value = saved
            applyProcessorParams(saved)
        }
    }

    fun setPlaybackParamsCallback(callback: (speed: Float, pitch: Float) -> Unit) {
        onPlaybackParamsChanged = callback
        val s = _state.value
        callback(s.playbackSpeed, s.playbackPitch)
    }

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == currentSessionId) return
        releaseEffects()
        currentSessionId = audioSessionId

        var eqReady = false
        runCatching {
            val eq = Equalizer(0, audioSessionId)
            val bands = eq.numberOfBands.toInt().coerceAtLeast(1)
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val freqs = (0 until bands).map { band ->
                (eq.getCenterFreq(band.toShort()) / 1000).coerceAtLeast(20)
            }
            val currentLevels = _state.value.bandLevelsMb
            val normalizedLevels = (0 until bands).map { index ->
                currentLevels.getOrElse(index) { 0 }.coerceIn(minMb, maxMb)
            }

            equalizer = eq
            eqReady = true
            _state.value = _state.value.copy(
                bandCenterFreqsHz = freqs,
                bandLevelsMb = normalizedLevels,
                minBandMb = minMb,
                maxBandMb = maxMb,
                hardwareEqAvailable = true
            )
            applyEqualizerToDsp(_state.value)
        }.onFailure {
            _state.value = _state.value.copy(hardwareEqAvailable = false)
        }

        runCatching {
            val bb = BassBoost(0, audioSessionId)
            bassBoost = bb
            applyBassBoostToDsp(_state.value)
        }

        runCatching {
            val virt = Virtualizer(0, audioSessionId)
            virtualizer = virt
            applyVirtualizerToDsp(_state.value)
        }

        if (!eqReady) {
            applyProcessorParams(_state.value)
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        updateState { it.copy(eqEnabled = enabled) }
    }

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

    fun setMono(isMono: Boolean) {
        updateState { it.copy(isMono = isMono) }
    }

    fun setPreampDb(preampDb: Float) {
        val snapped = if (kotlin.math.abs(preampDb) < 0.2f) 0f else preampDb.coerceIn(-6f, 6f)
        updateState { it.copy(preampDb = snapped) }
    }

    fun setBassBoost(strength: Int) {
        updateState { it.copy(bassBoostStrength = strength.coerceIn(0, 1000)) }
    }

    fun setVirtualizer(strength: Int) {
        updateState { it.copy(virtualizerStrength = strength.coerceIn(0, 1000)) }
    }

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

    fun resetAll() {
        val current = _state.value
        val resetState = AudioMixerState(
            eqEnabled = true,
            selectedPreset = EqualizerPreset.SOFT_NATURAL,
            bandLevelsMb = List(current.bandLevelsMb.size) { 0 },
            bandCenterFreqsHz = current.bandCenterFreqsHz,
            minBandMb = current.minBandMb,
            maxBandMb = current.maxBandMb,
            hardwareEqAvailable = current.hardwareEqAvailable
        )
        _state.value = resetState
        applyAll(resetState)
        scope.launch { preferences.saveMixerState(resetState) }
    }

    private fun updateState(transform: (AudioMixerState) -> AudioMixerState) {
        val updated = transform(_state.value)
        _state.value = updated
        applyAll(updated)
        scope.launch { preferences.saveMixerState(updated) }
    }

    private fun applyAll(state: AudioMixerState) {
        applyProcessorParams(state)
        applyEqualizerToDsp(state)
        applyBassBoostToDsp(state)
        applyVirtualizerToDsp(state)
        onPlaybackParamsChanged?.invoke(state.playbackSpeed, state.playbackPitch)
    }

    private fun applyProcessorParams(state: AudioMixerState) {
        balanceProcessor.balance = state.stereoBalance
        balanceProcessor.isMono = state.isMono
        balanceProcessor.preampDb = state.preampDb
    }

    private fun applyEqualizerToDsp(state: AudioMixerState) {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = state.eqEnabled
                if (state.eqEnabled) {
                    val count = eq.numberOfBands.toInt()
                    for (i in 0 until count) {
                        val level = state.bandLevelsMb.getOrElse(i) { 0 }
                            .coerceIn(state.minBandMb, state.maxBandMb)
                        eq.setBandLevel(i.toShort(), level.toShort())
                    }
                }
            }
        }
    }

    private fun applyBassBoostToDsp(state: AudioMixerState) {
        runCatching {
            bassBoost?.let { bb ->
                val enabled = state.bassBoostStrength > 0
                bb.enabled = enabled
                if (enabled && bb.strengthSupported) {
                    bb.setStrength(state.bassBoostStrength.toShort())
                }
            }
        }
    }

    private fun applyVirtualizerToDsp(state: AudioMixerState) {
        runCatching {
            virtualizer?.let { virt ->
                val enabled = state.virtualizerStrength > 0
                virt.enabled = enabled
                if (enabled && virt.strengthSupported) {
                    virt.setStrength(state.virtualizerStrength.toShort())
                }
            }
        }
    }

    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        currentSessionId = 0
    }
}
