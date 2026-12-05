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
import kotlin.math.hypot
import kotlin.math.log10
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
    private var replayGainEnabled: Boolean = true

    @Volatile
    private var replayGainPreampDb: Float = 0f

    @Volatile
    private var activeTrackReplayGainDb: Float? = null

    @Volatile
    private var vocalReductionAmount: Float = 0f

    @Volatile
    private var reverbAmount: Float = 0f

    @Volatile
    private var spatial8dAmount: Float = 0f

    @Volatile
    private var vinylWarmthAmount: Float = 0f

    @Volatile
    var masterFadeGain: Float = 1.0f

    @Volatile
    var windDownAmount: Float = 0.0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (abs(field - clamped) > 0.01f) {
                field = clamped
                coeffsDirty = true
            }
        }

    @Volatile
    private var coeffsDirty: Boolean = true

    @Volatile
    private var hasNonZeroEqBand: Boolean = false

    @Volatile
    private var cachedPreampGainNoFade: Double = 1.0

    private var eqFiltersL: Array<BiquadFilter> = emptyArray()
    private var eqFiltersR: Array<BiquadFilter> = emptyArray()
    private val bassShelfL = BiquadFilter()
    private val bassShelfR = BiquadFilter()
    private val windDownLpL = BiquadFilter()
    private val windDownLpR = BiquadFilter()
    private val vinylLpL = BiquadFilter()
    private val vinylLpR = BiquadFilter()

    // 8D Spatial Orbit LFO state (~0.18 Hz)
    private var spatialOrbitPhase = 0.0

    // Lightweight stereo feedback delay network for Reverb (scalar outputs: nol alokasi Pair per sampel)
    private var reverbConfiguredSampleRate = 0
    private var reverbDelaysL: Array<DoubleArray> = emptyArray()
    private var reverbDelaysR: Array<DoubleArray> = emptyArray()
    private var reverbPosL = IntArray(4)
    private var reverbPosR = IntArray(4)
    private val reverbDampL = DoubleArray(4)
    private val reverbDampR = DoubleArray(4)
    private var reverbOutL = 0.0
    private var reverbOutR = 0.0

    // Vinyl warmth gentle PRNG crackle state
    private var vinylRng = 0x5EED1234
    private var crackleEnv = 0.0

    // Auto-level RMS tracker (hanya aktif jika autoLevelEnabled = true, bukan memompa volume default!)
    private var rmsEnvelope = 0.18
    private var currentAgcGain = 1.0

    // Real-time 512-point FFT frequency spectrum analyzer (24 log-spaced bands)
    // Semua tabel trig & batas bin diprakomputasi agar thread audio bebas `sin`/`cos`/`pow`!
    private val fftSize = 512
    private val bandCount = 24
    private val fftRing = DoubleArray(fftSize)
    private var fftRingWritePos = 0
    private var framesSinceFftPublish = 0
    private val fftReal = DoubleArray(fftSize)
    private val fftImag = DoubleArray(fftSize)
    private val hannWindow = DoubleArray(fftSize) { i ->
        0.5 * (1.0 - cos(2.0 * PI * i / (fftSize - 1)))
    }
    private val bitReversedIndices = IntArray(fftSize).apply {
        for (i in 0 until fftSize) {
            var x = i
            var rev = 0
            for (b in 0 until 9) {
                rev = (rev shl 1) or (x and 1)
                x = x ushr 1
            }
            this[i] = rev
        }
    }
    private val stageTwiddleCos = Array(9) { stage ->
        val halfLen = 1 shl stage
        val angleStep = -PI / halfLen
        DoubleArray(halfLen) { k -> cos(angleStep * k) }
    }
    private val stageTwiddleSin = Array(9) { stage ->
        val halfLen = 1 shl stage
        val angleStep = -PI / halfLen
        DoubleArray(halfLen) { k -> sin(angleStep * k) }
    }
    private var cachedBinSampleRate = 0
    private val bandBinLow = IntArray(bandCount)
    private val bandBinHigh = IntArray(bandCount)
    private val smoothedBars = FloatArray(bandCount)

    private val _visualizerBars = MutableStateFlow(List(bandCount) { 0f })
    val visualizerBars: StateFlow<List<Float>> = _visualizerBars.asStateFlow()

    fun updateParameters(
        eqEnabled: Boolean,
        bandCenterFreqsHz: List<Int>,
        bandLevelsMb: List<Int>,
        stereoBalance: Float,
        isMono: Boolean,
        preampDb: Float,
        bassBoostStrength: Int,
        virtualizerStrength: Int,
        autoLevelEnabled: Boolean,
        replayGainEnabled: Boolean = this.replayGainEnabled,
        replayGainPreampDb: Float = this.replayGainPreampDb,
        vocalReductionAmount: Float = this.vocalReductionAmount,
        reverbAmount: Float = this.reverbAmount,
        spatial8dAmount: Float = this.spatial8dAmount,
        vinylWarmthAmount: Float = this.vinylWarmthAmount
    ) {
        this.eqEnabled = eqEnabled
        this.bandCenterFreqsHz = bandCenterFreqsHz
        this.bandLevelsMb = bandLevelsMb
        this.hasNonZeroEqBand = bandLevelsMb.any { it != 0 }
        this.balance = stereoBalance.coerceIn(-1f, 1f)
        this.isMono = isMono
        this.preampDb = preampDb.coerceIn(-12f, 12f)
        this.bassBoostStrength = bassBoostStrength.coerceIn(0, 1000)
        this.virtualizerStrength = virtualizerStrength.coerceIn(0, 1000)
        this.autoLevelEnabled = autoLevelEnabled
        this.replayGainEnabled = replayGainEnabled
        this.replayGainPreampDb = replayGainPreampDb.coerceIn(-12f, 12f)
        this.vocalReductionAmount = vocalReductionAmount.coerceIn(0f, 1f)
        this.reverbAmount = reverbAmount.coerceIn(0f, 1f)
        this.spatial8dAmount = spatial8dAmount.coerceIn(0f, 1f)
        this.vinylWarmthAmount = vinylWarmthAmount.coerceIn(0f, 1f)
        refreshCachedPreampGain()
        this.coeffsDirty = true
    }

    fun setActiveTrackReplayGainDb(gainDb: Float?) {
        this.activeTrackReplayGainDb = gainDb?.coerceIn(-18f, 12f)
        refreshCachedPreampGain()
    }

    private fun refreshCachedPreampGain() {
        val replayGainStageDb = if (replayGainEnabled) {
            (activeTrackReplayGainDb ?: 0f) + replayGainPreampDb
        } else {
            0f
        }
        cachedPreampGainNoFade = 10.0.pow((preampDb + replayGainStageDb) / 20.0)
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val supportedEncoding = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val supportedChannels = inputAudioFormat.channelCount == 1 ||
            inputAudioFormat.channelCount == 2

        if (!supportedEncoding || !supportedChannels) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val sr = inputAudioFormat.sampleRate.takeIf { it > 0 } ?: 44100
        ensureReverbBuffers(sr)
        ensureFftBandBins(sr)
        coeffsDirty = true
        return inputAudioFormat
    }

    private fun ensureFftBandBins(sampleRate: Int) {
        val sr = sampleRate.coerceIn(8000, 192000)
        if (cachedBinSampleRate == sr) return
        cachedBinSampleRate = sr
        val srDouble = sr.toDouble()
        val minFreq = 55.0
        val maxFreq = 14000.0.coerceAtMost(srDouble * 0.45)
        val halfFft = fftSize / 2
        val binHz = srDouble / fftSize
        for (b in 0 until bandCount) {
            val fLow = minFreq * (maxFreq / minFreq).pow(b.toDouble() / bandCount)
            val fHigh = minFreq * (maxFreq / minFreq).pow((b + 1).toDouble() / bandCount)
            val low = (fLow / binHz).toInt().coerceIn(1, halfFft - 1)
            val high = (fHigh / binHz).toInt().coerceIn(low, halfFft - 1)
            bandBinLow[b] = low
            bandBinHigh[b] = high
        }
    }

    private fun ensureReverbBuffers(sampleRate: Int) {
        val sr = sampleRate.coerceIn(8000, 192000)
        if (reverbConfiguredSampleRate == sr && reverbDelaysL.size == 4) return
        reverbConfiguredSampleRate = sr
        val tapsMsL = intArrayOf(23, 37, 53, 79)
        val tapsMsR = intArrayOf(29, 43, 61, 89)
        reverbDelaysL = Array(4) { i -> DoubleArray(((sr * tapsMsL[i]) / 1000).coerceAtLeast(32)) }
        reverbDelaysR = Array(4) { i -> DoubleArray(((sr * tapsMsR[i]) / 1000).coerceAtLeast(32)) }
        reverbPosL.fill(0)
        reverbPosR.fill(0)
        reverbDampL.fill(0.0)
        reverbDampR.fill(0.0)
    }

    override fun onFlush() {
        eqFiltersL.forEach { it.resetState() }
        eqFiltersR.forEach { it.resetState() }
        bassShelfL.resetState()
        bassShelfR.resetState()
        windDownLpL.resetState()
        windDownLpR.resetState()
        vinylLpL.resetState()
        vinylLpR.resetState()
        reverbDelaysL.forEach { it.fill(0.0) }
        reverbDelaysR.forEach { it.fill(0.0) }
        reverbPosL.fill(0)
        reverbPosR.fill(0)
        reverbDampL.fill(0.0)
        reverbDampR.fill(0.0)
        crackleEnv = 0.0
        rmsEnvelope = 0.18
        currentAgcGain = 1.0
        fftRing.fill(0.0)
        fftRingWritePos = 0
        framesSinceFftPublish = 0
    }

    override fun onReset() {
        eqFiltersL = emptyArray()
        eqFiltersR = emptyArray()
        bassShelfL.resetState()
        bassShelfR.resetState()
        windDownLpL.resetState()
        windDownLpR.resetState()
        vinylLpL.resetState()
        vinylLpR.resetState()
        reverbDelaysL.forEach { it.fill(0.0) }
        reverbDelaysR.forEach { it.fill(0.0) }
        reverbDampL.fill(0.0)
        reverbDampR.fill(0.0)
        crackleEnv = 0.0
        spatialOrbitPhase = 0.0
        fftRing.fill(0.0)
        smoothedBars.fill(0f)
        _visualizerBars.value = List(bandCount) { 0f }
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

        val wd = windDownAmount.coerceIn(0f, 1f).toDouble()
        if (wd > 0.02) {
            val cutoffHz = (16000.0 * (1600.0 / 16000.0).pow(wd)).coerceIn(800.0, sampleRate * 0.45)
            windDownLpL.configureLowPass(sampleRate, cutoffHz, q = 0.707)
            windDownLpR.configureLowPass(sampleRate, cutoffHz, q = 0.707)
        } else {
            windDownLpL.disable()
            windDownLpR.disable()
        }

        val vinyl = vinylWarmthAmount.coerceIn(0f, 1f).toDouble()
        if (vinyl > 0.02) {
            val vinylCutoff = (14500.0 * (4200.0 / 14500.0).pow(vinyl)).coerceIn(2200.0, sampleRate * 0.45)
            vinylLpL.configureLowPass(sampleRate, vinylCutoff, q = 0.65)
            vinylLpR.configureLowPass(sampleRate, vinylCutoff, q = 0.65)
        } else {
            vinylLpL.disable()
            vinylLpR.disable()
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        rebuildCoefficientsIfNeeded()

        val channels = inputAudioFormat.channelCount
        val sampleRate = inputAudioFormat.sampleRate.takeIf { it > 0 } ?: 44100
        ensureFftBandBins(sampleRate)
        val isFloatPcm = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT

        val currentBalance = balance
        val monoMode = isMono
        val preampGain = cachedPreampGainNoFade * masterFadeGain.coerceIn(0f, 1f).toDouble()
        val widthBoost = (virtualizerStrength / 1000.0) * 0.95
        // Kritis: hanya aktifkan AGC dinamis ketika pengguna menyalakan Auto-Level secara eksplisit!
        // Mencegah volume naik-turun sendiri pada lagu online maupun lokal.
        val agcOn = autoLevelEnabled

        val applyEq = eqEnabled && hasNonZeroEqBand
        val applyBass = bassBoostStrength > 0
        val applyWindDown = windDownAmount > 0.02f
        val revAmt = reverbAmount.coerceIn(0f, 1f).toDouble()
        val applyReverb = revAmt > 0.02
        if (applyReverb) ensureReverbBuffers(sampleRate)
        val spatialAmt = spatial8dAmount.coerceIn(0f, 1f).toDouble()
        val applySpatial8d = channels == 2 && !monoMode && spatialAmt > 0.02
        val spatialStep = (2.0 * PI * 0.18) / sampleRate.toDouble()
        val vinylAmt = vinylWarmthAmount.coerceIn(0f, 1f).toDouble()
        val applyVinyl = vinylAmt > 0.02

        val vocalAtten = if (channels == 2 && !monoMode && vocalReductionAmount > 0.02f) {
            (1.0 - 0.88 * vocalReductionAmount.coerceIn(0f, 1f).toDouble())
        } else {
            1.0
        }
        val effectiveWidth = widthBoost + spatialAmt * 0.35
        val applyMidSide = channels == 2 && !monoMode && (effectiveWidth > 0.01 || vocalAtten < 0.99)

        val outBuffer = replaceOutputBuffer(remaining)
        var framesProcessed = 0

        val isNeutralPassThrough = !applyEq && !applyBass && !applyWindDown && !applyVinyl &&
            !applyMidSide && !applySpatial8d && !applyReverb && !monoMode && !agcOn &&
            abs(currentBalance) < 0.01f && abs(preampGain - 1.0) < 0.005

        if (isNeutralPassThrough) {
            if (isFloatPcm) {
                if (channels == 2) {
                    while (inputBuffer.remaining() >= 8) {
                        val l = inputBuffer.float
                        val r = inputBuffer.float
                        outBuffer.putFloat(l)
                        outBuffer.putFloat(r)
                        pushSampleToFft(((l + r) * 0.5).toDouble())
                        framesProcessed++
                    }
                } else {
                    while (inputBuffer.remaining() >= 4) {
                        val s = inputBuffer.float
                        outBuffer.putFloat(s)
                        pushSampleToFft(s.toDouble())
                        framesProcessed++
                    }
                }
            } else {
                if (channels == 2) {
                    while (inputBuffer.remaining() >= 4) {
                        val l = inputBuffer.short
                        val r = inputBuffer.short
                        outBuffer.putShort(l)
                        outBuffer.putShort(r)
                        pushSampleToFft((l + r) * (0.5 / 32768.0))
                        framesProcessed++
                    }
                } else {
                    while (inputBuffer.remaining() >= 2) {
                        val s = inputBuffer.short
                        outBuffer.putShort(s)
                        pushSampleToFft(s / 32768.0)
                        framesProcessed++
                    }
                }
            }
            outBuffer.flip()
            maybePublishFft(sampleRate, framesProcessed)
            return
        }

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
                    if (applyWindDown) {
                        l = windDownLpL.process(l)
                        r = windDownLpR.process(r)
                    }
                    if (applyVinyl) {
                        val crackle = nextVinylCrackle(vinylAmt)
                        l = applyVinylWarmthSample(vinylLpL.process(l), vinylAmt, crackle)
                        r = applyVinylWarmthSample(vinylLpR.process(r), vinylAmt, -crackle * 0.65)
                    }
                    if (applyMidSide) {
                        val mid = (l + r) * 0.5 * vocalAtten
                        val side = (l - r) * 0.5 * (1.0 + effectiveWidth)
                        l = mid + side
                        r = mid - side
                    }
                    if (applySpatial8d) {
                        val orbit = sin(spatialOrbitPhase)
                        spatialOrbitPhase += spatialStep
                        if (spatialOrbitPhase >= 2.0 * PI) spatialOrbitPhase -= 2.0 * PI
                        val panAngle = (orbit + 1.0) * (PI * 0.25)
                        val orbitL = (cos(panAngle) * 1.15).coerceAtLeast(0.32)
                        val orbitR = (sin(panAngle) * 1.15).coerceAtLeast(0.32)
                        l *= (1.0 - spatialAmt) + spatialAmt * orbitL
                        r *= (1.0 - spatialAmt) + spatialAmt * orbitR
                    }
                    if (applyReverb) {
                        processStereoReverb(l, r, revAmt)
                        l = reverbOutL
                        r = reverbOutR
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

                    pushSampleToFft((outL + outR) * 0.5)
                    framesProcessed++
                }
            } else {
                while (inputBuffer.remaining() >= 4) {
                    var s = inputBuffer.float.toDouble()
                    if (applyEq) {
                        for (i in eqFiltersL.indices) s = eqFiltersL[i].process(s)
                    }
                    if (applyBass) s = bassShelfL.process(s)
                    if (applyWindDown) s = windDownLpL.process(s)
                    if (applyVinyl) {
                        s = applyVinylWarmthSample(vinylLpL.process(s), vinylAmt, nextVinylCrackle(vinylAmt))
                    }
                    if (applyReverb) {
                        processStereoReverb(s, s, revAmt)
                        s = (reverbOutL + reverbOutR) * 0.5
                    }
                    val agc = if (agcOn) computeAgcGain(s * s) else 1.0
                    val outS = softLimitNormalized(s * preampGain * agc)
                    outBuffer.putFloat(outS.toFloat())

                    pushSampleToFft(outS)
                    framesProcessed++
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
                    if (applyWindDown) {
                        l = windDownLpL.process(l)
                        r = windDownLpR.process(r)
                    }
                    if (applyVinyl) {
                        val crackle = nextVinylCrackle(vinylAmt)
                        l = applyVinylWarmthSample(vinylLpL.process(l), vinylAmt, crackle)
                        r = applyVinylWarmthSample(vinylLpR.process(r), vinylAmt, -crackle * 0.65)
                    }
                    if (applyMidSide) {
                        val mid = (l + r) * 0.5 * vocalAtten
                        val side = (l - r) * 0.5 * (1.0 + effectiveWidth)
                        l = mid + side
                        r = mid - side
                    }
                    if (applySpatial8d) {
                        val orbit = sin(spatialOrbitPhase)
                        spatialOrbitPhase += spatialStep
                        if (spatialOrbitPhase >= 2.0 * PI) spatialOrbitPhase -= 2.0 * PI
                        val panAngle = (orbit + 1.0) * (PI * 0.25)
                        val orbitL = (cos(panAngle) * 1.15).coerceAtLeast(0.32)
                        val orbitR = (sin(panAngle) * 1.15).coerceAtLeast(0.32)
                        l *= (1.0 - spatialAmt) + spatialAmt * orbitL
                        r *= (1.0 - spatialAmt) + spatialAmt * orbitR
                    }
                    if (applyReverb) {
                        processStereoReverb(l, r, revAmt)
                        l = reverbOutL
                        r = reverbOutR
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

                    pushSampleToFft((outL + outR) * 0.5)
                    framesProcessed++
                }
            } else {
                while (inputBuffer.remaining() >= 2) {
                    var s = inputBuffer.short / 32768.0
                    if (applyEq) {
                        for (i in eqFiltersL.indices) s = eqFiltersL[i].process(s)
                    }
                    if (applyBass) s = bassShelfL.process(s)
                    if (applyWindDown) s = windDownLpL.process(s)
                    if (applyVinyl) {
                        s = applyVinylWarmthSample(vinylLpL.process(s), vinylAmt, nextVinylCrackle(vinylAmt))
                    }
                    if (applyReverb) {
                        processStereoReverb(s, s, revAmt)
                        s = (reverbOutL + reverbOutR) * 0.5
                    }
                    val agc = if (agcOn) computeAgcGain(s * s) else 1.0
                    val outS = softLimitNormalized(s * preampGain * agc)
                    outBuffer.putShort(
                        (outS * 32767.0).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    )

                    pushSampleToFft(outS)
                    framesProcessed++
                }
            }
        }

        outBuffer.flip()
        maybePublishFft(sampleRate, framesProcessed)
    }

    private fun maybePublishFft(sampleRate: Int, framesProcessed: Int) {
        framesSinceFftPublish += framesProcessed
        val publishThreshold = (sampleRate / 22).coerceAtLeast(fftSize)
        if (framesSinceFftPublish >= publishThreshold) {
            framesSinceFftPublish = 0
            computeAndPublishFrequencySpectrum()
        }
    }

    private fun processStereoReverb(inL: Double, inR: Double, amount: Double) {
        if (reverbDelaysL.size < 4 || reverbDelaysR.size < 4) {
            reverbOutL = inL
            reverbOutR = inR
            return
        }
        val feedback = (0.28 + 0.34 * amount).coerceAtMost(0.64)
        val damp = 0.42
        var wetL = 0.0
        var wetR = 0.0

        for (i in 0 until 4) {
            val bufL = reverbDelaysL[i]
            val posL = reverbPosL[i]
            val dL = bufL[posL]
            val filteredL = dL * (1.0 - damp) + reverbDampL[i] * damp
            reverbDampL[i] = filteredL
            wetL += filteredL
            bufL[posL] = (inL * 0.45 + filteredL * feedback).coerceIn(-1.5, 1.5)
            reverbPosL[i] = if (posL + 1 >= bufL.size) 0 else posL + 1

            val bufR = reverbDelaysR[i]
            val posR = reverbPosR[i]
            val dR = bufR[posR]
            val filteredR = dR * (1.0 - damp) + reverbDampR[i] * damp
            reverbDampR[i] = filteredR
            wetR += filteredR
            bufR[posR] = (inR * 0.45 + filteredR * feedback).coerceIn(-1.5, 1.5)
            reverbPosR[i] = if (posR + 1 >= bufR.size) 0 else posR + 1
        }

        wetL *= 0.25
        wetR *= 0.25
        val diffusedL = wetL * 0.78 + wetR * 0.22
        val diffusedR = wetR * 0.78 + wetL * 0.22
        val dryGain = 1.0 - 0.16 * amount
        val wetGain = 0.56 * amount
        reverbOutL = inL * dryGain + diffusedL * wetGain
        reverbOutR = inR * dryGain + diffusedR * wetGain
    }

    private fun nextVinylCrackle(vinylAmount: Double): Double {
        if (vinylAmount < 0.15) return 0.0
        var x = vinylRng
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        vinylRng = x
        val norm = (x ushr 16) / 65535.0
        if (norm > 0.99945) {
            crackleEnv = ((norm - 0.99945) / 0.00055) * 0.018 * vinylAmount
        } else {
            crackleEnv *= 0.85
        }
        return crackleEnv
    }

    private fun applyVinylWarmthSample(sample: Double, vinylAmount: Double, crackle: Double): Double {
        val drive = 1.0 + 0.55 * vinylAmount
        val warm = tanh(sample * drive) / (1.0 + 0.25 * vinylAmount)
        return sample * (1.0 - 0.65 * vinylAmount) + warm * (0.65 * vinylAmount) + crackle
    }

    private fun pushSampleToFft(sample: Double) {
        fftRing[fftRingWritePos] = sample
        fftRingWritePos = (fftRingWritePos + 1) and (fftSize - 1)
    }

    private fun computeAndPublishFrequencySpectrum() {
        for (i in 0 until fftSize) {
            val srcIdx = (fftRingWritePos + bitReversedIndices[i]) and (fftSize - 1)
            fftReal[i] = fftRing[srcIdx] * hannWindow[bitReversedIndices[i]]
            fftImag[i] = 0.0
        }

        for (stage in 0 until 9) {
            val halfLen = 1 shl stage
            val len = halfLen shl 1
            val cosTable = stageTwiddleCos[stage]
            val sinTable = stageTwiddleSin[stage]
            var start = 0
            while (start < fftSize) {
                for (k in 0 until halfLen) {
                    val wr = cosTable[k]
                    val wi = sinTable[k]
                    val evenIdx = start + k
                    val oddIdx = evenIdx + halfLen
                    val tReal = wr * fftReal[oddIdx] - wi * fftImag[oddIdx]
                    val tImag = wr * fftImag[oddIdx] + wi * fftReal[oddIdx]
                    fftReal[oddIdx] = fftReal[evenIdx] - tReal
                    fftImag[oddIdx] = fftImag[evenIdx] - tImag
                    fftReal[evenIdx] += tReal
                    fftImag[evenIdx] += tImag
                }
                start += len
            }
        }

        var changed = false
        for (b in 0 until bandCount) {
            val binLow = bandBinLow[b]
            val binHigh = bandBinHigh[b]
            var peakMag = 0.0
            for (bin in binLow..binHigh) {
                val mag = hypot(fftReal[bin], fftImag[bin]) / (fftSize * 0.25)
                if (mag > peakMag) peakMag = mag
            }

            val normalized = (log10(1.0 + peakMag * 16.0) / 1.25).toFloat().coerceIn(0.03f, 1.0f)
            val prev = smoothedBars[b]
            val coeff = if (normalized > prev) 0.72f else 0.30f
            val nextVal = prev * (1f - coeff) + normalized * coeff
            if (abs(nextVal - prev) > 0.008f) changed = true
            smoothedBars[b] = nextVal
        }

        if (changed) {
            _visualizerBars.value = smoothedBars.toList()
        }
    }

    private fun computeAgcGain(energy: Double): Double {
        rmsEnvelope = rmsEnvelope * 0.99985 + energy * 0.00015
        val rms = sqrt(rmsEnvelope.coerceAtLeast(1e-6))
        val targetRms = 0.18
        val desiredGain = (targetRms / rms).coerceIn(0.80, 1.38)
        currentAgcGain = currentAgcGain * 0.9997 + desiredGain * 0.0003
        return currentAgcGain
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

        fun disable() {
            bypass = true
        }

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

        fun configureLowPass(sampleRate: Double, freqHz: Double, q: Double) {
            bypass = false
            val omega = 2.0 * PI * freqHz / sampleRate
            val sn = sin(omega)
            val cs = cos(omega)
            val alpha = sn / (2.0 * q)

            val a0 = 1.0 + alpha
            b0 = ((1.0 - cs) * 0.5) / a0
            b1 = (1.0 - cs) / a0
            b2 = ((1.0 - cs) * 0.5) / a0
            a1 = (-2.0 * cs) / a0
            a2 = (1.0 - alpha) / a0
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
