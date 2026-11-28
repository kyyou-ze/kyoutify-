package com.example.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@OptIn(UnstableApi::class)
class KyoutifyDspAudioProcessor : BaseAudioProcessor() {

    @Volatile
    private var balance: Float = 0f

    @Volatile
    private var isMono: Boolean = false

    @Volatile
    private var preampDb: Float = 0f

    @Volatile
    private var eqEnabled: Boolean = true

    @Volatile
    private var bandCenterFreqsHz: List<Int> = listOf(60, 230, 910, 3600, 14000)

    @Volatile
    private var bandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0)

    @Volatile
    private var bassBoostStrength: Int = 0

    @Volatile
    private var virtualizerStrength: Int = 0

    @Volatile
    private var autoLevelEnabled: Boolean = false

    @Volatile
    var masterFadeGain: Float = 1.0f

    @Volatile
    private var coeffsDirty: Boolean = true

    private var eqFiltersL: Array<BiquadFilter> = emptyArray()
    private var eqFiltersR: Array<BiquadFilter> = emptyArray()
    private val bassShelfL = BiquadFilter()
    private val bassShelfR = BiquadFilter()

    // Auto-level RMS tracker (targets ~0.18 RMS)
    private var rmsEnvelope = 0.18
    private var currentAgcGain = 1.0

    // Real-time soft waveform / spectrum magnitudes (20 bars)
    private val _visualizerBars = MutableStateFlow(List(20) { 0f })
    val visualizerBars: StateFlow<List<Float>> = _visualizerBars.asStateFlow()
    private val smoothedBars = FloatArray(20)
    private var lastVisualPublishMs = 0L

    fun updateParameters(
        eqEnabled: Boolean,
        bandCenterFreqsHz: List<Int>,
        bandLevelsMb: List<Int>,
        stereoBalance: Float,
        isMono: Boolean,
        preampDb: Float,
        bassBoostStrength: Int,
        virtualizerStrength: Int,
        autoLevelEnabled: Boolean
    ) {
        this.eqEnabled = eqEnabled
        this.bandCenterFreqsHz = bandCenterFreqsHz
        this.bandLevelsMb = bandLevelsMb
        this.balance = stereoBalance.coerceIn(-1f, 1f)
        this.isMono = isMono
        this.preampDb = preampDb.coerceIn(-12f, 12f)
        this.bassBoostStrength = bassBoostStrength.coerceIn(0, 1000)
        this.virtualizerStrength = virtualizerStrength.coerceIn(0, 1000)
        this.autoLevelEnabled = autoLevelEnabled
        this.coeffsDirty = true
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val supportedEncoding = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val supportedChannels = inputAudioFormat.channelCount == 1 ||
            inputAudioFormat.channelCount == 2

        if (!supportedEncoding || !supportedChannels) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        coeffsDirty = true
        return inputAudioFormat
    }

    override fun onFlush() {
        eqFiltersL.forEach { it.resetState() }
        eqFiltersR.forEach { it.resetState() }
        bassShelfL.resetState()
        bassShelfR.resetState()
        rmsEnvelope = 0.18
        currentAgcGain = 1.0
    }

    override fun onReset() {
        eqFiltersL = emptyArray()
        eqFiltersR = emptyArray()
        bassShelfL.resetState()
        bassShelfR.resetState()
        _visualizerBars.value = List(20) { 0f }
    }

    private fun rebuildCoefficientsIfNeeded() {
        if (!coeffsDirty) return
        coeffsDirty = false

        val sampleRate = inputAudioFormat.sampleRate.takeIf { it > 0 }?.toDouble() ?: 44100.0
        val freqs = bandCenterFreqsHz
        val levels = bandLevelsMb

        if (eqFiltersL.size != freqs.size) {
            eqFiltersL = Array(freqs.size) { BiquadFilter() }
            eqFiltersR = Array(freqs.size) { BiquadFilter() }
        }

        for (i in freqs.indices) {
            val gainDb = if (eqEnabled) (levels.getOrElse(i) { 0 } / 100.0) else 0.0
            val clampedFreq = freqs[i].toDouble().coerceIn(20.0, sampleRate * 0.45)
            eqFiltersL[i].configurePeaking(sampleRate, clampedFreq, q = 1.0, gainDb = gainDb)
            eqFiltersR[i].configurePeaking(sampleRate, clampedFreq, q = 1.0, gainDb = gainDb)
        }

        val bassDb = (bassBoostStrength / 1000.0) * 10.0
        bassShelfL.configureLowShelf(sampleRate, freqHz = 95.0.coerceAtMost(sampleRate * 0.45), q = 0.707, gainDb = bassDb)
        bassShelfR.configureLowShelf(sampleRate, freqHz = 95.0.coerceAtMost(sampleRate * 0.45), q = 0.707, gainDb = bassDb)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        rebuildCoefficientsIfNeeded()

        val channels = inputAudioFormat.channelCount
        val isFloatPcm = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT

        val currentBalance = balance
        val monoMode = isMono
        val preampGain = 10.0.pow(preampDb / 20.0) * masterFadeGain.coerceIn(0f, 1f).toDouble()
        val widthBoost = (virtualizerStrength / 1000.0) * 0.95
        val agcOn = autoLevelEnabled

        val applyEq = eqEnabled && bandLevelsMb.any { it != 0 }
        val applyBass = bassBoostStrength > 0
        val applyWidener = channels == 2 && !monoMode && virtualizerStrength > 0

        val outBuffer = replaceOutputBuffer(remaining)

        // Accumulate 20 waveform buckets from this buffer
        val bucketSums = DoubleArray(20)
        val bucketCounts = IntArray(20)
        val bytesPerFrame = (if (isFloatPcm) 4 else 2) * channels
        val totalFrames = (remaining / bytesPerFrame).coerceAtLeast(1)
        var frameIdx = 0

        if (isFloatPcm) {
            if (channels == 2) {
                while (inputBuffer.remaining() >= 8) {
                    var l = inputBuffer.float.toDouble()
                    var r = inputBuffer.float.toDouble()

                    if (applyEq) {
                        for (i in eqFiltersL.indices) {
                            l = eqFiltersL[i].process(l)
                            r = eqFiltersR[i].process(r)
                        }
                    }
                    if (applyBass) {
                        l = bassShelfL.process(l)
                        r = bassShelfR.process(r)
                    }
                    if (applyWidener) {
                        val mid = (l + r) * 0.5
                        val side = (l - r) * 0.5 * (1.0 + widthBoost)
                        l = mid + side
                        r = mid - side
                    }
                    if (monoMode) {
                        val m = (l + r) * 0.5
                        l = m
                        r = m
                    }

                    val agc = if (agcOn) computeAgcGain(0.5 * (l * l + r * r)) else 1.0
                    val totalGain = preampGain * agc
                    val leftGain = if (currentBalance > 0f) (1.0 - currentBalance) * totalGain else totalGain
                    val rightGain = if (currentBalance < 0f) (1.0 + currentBalance) * totalGain else totalGain

                    val outL = softLimitNormalized(l * leftGain)
                    val outR = softLimitNormalized(r * rightGain)
                    outBuffer.putFloat(outL.toFloat())
                    outBuffer.putFloat(outR.toFloat())

                    val b = ((frameIdx * 20) / totalFrames).coerceIn(0, 19)
                    bucketSums[b] += abs(outL) + abs(outR)
                    bucketCounts[b] += 2
                    frameIdx++
                }
            } else {
                while (inputBuffer.remaining() >= 4) {
                    var s = inputBuffer.float.toDouble()
                    if (applyEq) {
                        for (i in eqFiltersL.indices) s = eqFiltersL[i].process(s)
                    }
                    if (applyBass) s = bassShelfL.process(s)
                    val agc = if (agcOn) computeAgcGain(s * s) else 1.0
                    val outS = softLimitNormalized(s * preampGain * agc)
                    outBuffer.putFloat(outS.toFloat())

                    val b = ((frameIdx * 20) / totalFrames).coerceIn(0, 19)
                    bucketSums[b] += abs(outS)
                    bucketCounts[b] += 1
                    frameIdx++
                }
            }
        } else {
            if (channels == 2) {
                while (inputBuffer.remaining() >= 4) {
                    var l = inputBuffer.short / 32768.0
                    var r = inputBuffer.short / 32768.0

                    if (applyEq) {
                        for (i in eqFiltersL.indices) {
                            l = eqFiltersL[i].process(l)
                            r = eqFiltersR[i].process(r)
                        }
                    }
                    if (applyBass) {
                        l = bassShelfL.process(l)
                        r = bassShelfR.process(r)
                    }
                    if (applyWidener) {
                        val mid = (l + r) * 0.5
                        val side = (l - r) * 0.5 * (1.0 + widthBoost)
                        l = mid + side
                        r = mid - side
                    }
                    if (monoMode) {
                        val m = (l + r) * 0.5
                        l = m
                        r = m
                    }

                    val agc = if (agcOn) computeAgcGain(0.5 * (l * l + r * r)) else 1.0
                    val totalGain = preampGain * agc
                    val leftGain = if (currentBalance > 0f) (1.0 - currentBalance) * totalGain else totalGain
                    val rightGain = if (currentBalance < 0f) (1.0 + currentBalance) * totalGain else totalGain

                    val outL = softLimitNormalized(l * leftGain)
                    val outR = softLimitNormalized(r * rightGain)

                    outBuffer.putShort(
                        (outL * 32767.0).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    )
                    outBuffer.putShort(
                        (outR * 32767.0).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    )

                    val b = ((frameIdx * 20) / totalFrames).coerceIn(0, 19)
                    bucketSums[b] += abs(outL) + abs(outR)
                    bucketCounts[b] += 2
                    frameIdx++
                }
            } else {
                while (inputBuffer.remaining() >= 2) {
                    var s = inputBuffer.short / 32768.0
                    if (applyEq) {
                        for (i in eqFiltersL.indices) s = eqFiltersL[i].process(s)
                    }
                    if (applyBass) s = bassShelfL.process(s)
                    val agc = if (agcOn) computeAgcGain(s * s) else 1.0
                    val outS = softLimitNormalized(s * preampGain * agc)
                    outBuffer.putShort(
                        (outS * 32767.0).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    )

                    val b = ((frameIdx * 20) / totalFrames).coerceIn(0, 19)
                    bucketSums[b] += abs(outS)
                    bucketCounts[b] += 1
                    frameIdx++
                }
            }
        }

        outBuffer.flip()
        publishVisualizerIfDue(bucketSums, bucketCounts)
    }

    private fun computeAgcGain(energy: Double): Double {
        rmsEnvelope = rmsEnvelope * 0.9994 + energy * 0.0006
        val rms = sqrt(rmsEnvelope.coerceAtLeast(1e-6))
        val targetRms = 0.18
        val desiredGain = (targetRms / rms).coerceIn(0.6, 2.2)
        currentAgcGain = currentAgcGain * 0.9992 + desiredGain * 0.0008
        return currentAgcGain
    }

    private fun publishVisualizerIfDue(bucketSums: DoubleArray, bucketCounts: IntArray) {
        val now = System.currentTimeMillis()
        if (now - lastVisualPublishMs < 40L) return
        lastVisualPublishMs = now

        for (i in 0 until 20) {
            val count = bucketCounts[i]
            val avg = if (count > 0) (bucketSums[i] / count).toFloat() else 0f
            val scaled = (avg * 2.4f).coerceIn(0.05f, 1f)
            smoothedBars[i] = smoothedBars[i] * 0.55f + scaled * 0.45f
        }
        _visualizerBars.value = smoothedBars.toList()
    }

    private fun softLimitNormalized(x: Double): Double {
        return if (abs(x) <= 0.88) {
            x
        } else {
            val sign = if (x >= 0.0) 1.0 else -1.0
            val excess = abs(x) - 0.88
            sign * (0.88 + 0.12 * tanh(excess / 0.12))
        }
    }

    private class BiquadFilter {
        private var b0 = 1.0
        private var b1 = 0.0
        private var b2 = 0.0
        private var a1 = 0.0
        private var a2 = 0.0

        private var x1 = 0.0
        private var x2 = 0.0
        private var y1 = 0.0
        private var y2 = 0.0

        private var bypass = true

        fun resetState() {
            x1 = 0.0
            x2 = 0.0
            y1 = 0.0
            y2 = 0.0
        }

        fun configurePeaking(sampleRate: Double, freqHz: Double, q: Double, gainDb: Double) {
            if (abs(gainDb) < 0.05) {
                bypass = true
                return
            }
            bypass = false
            val a = 10.0.pow(gainDb / 40.0)
            val omega = 2.0 * PI * freqHz / sampleRate
            val sn = sin(omega)
            val cs = cos(omega)
            val alpha = sn / (2.0 * q)

            val a0 = 1.0 + alpha / a
            b0 = (1.0 + alpha * a) / a0
            b1 = (-2.0 * cs) / a0
            b2 = (1.0 - alpha * a) / a0
            a1 = (-2.0 * cs) / a0
            a2 = (1.0 - alpha / a) / a0
        }

        fun configureLowShelf(sampleRate: Double, freqHz: Double, q: Double, gainDb: Double) {
            if (abs(gainDb) < 0.05) {
                bypass = true
                return
            }
            bypass = false
            val a = 10.0.pow(gainDb / 40.0)
            val omega = 2.0 * PI * freqHz / sampleRate
            val sn = sin(omega)
            val cs = cos(omega)
            val beta = sqrt(a) / q

            val a0 = (a + 1.0) + (a - 1.0) * cs + beta * sn
            b0 = (a * ((a + 1.0) - (a - 1.0) * cs + beta * sn)) / a0
            b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cs)) / a0
            b2 = (a * ((a + 1.0) - (a - 1.0) * cs - beta * sn)) / a0
            a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cs)) / a0
            a2 = ((a + 1.0) + (a - 1.0) * cs - beta * sn) / a0
        }

        fun process(input: Double): Double {
            if (bypass) return input
            val y = b0 * input + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1
            x1 = input
            y2 = y1
            y1 = y
            return y
        }
    }
}
