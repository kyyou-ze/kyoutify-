package com.example.playback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Procedural soothing ambient soundscape synthesizer (Rain, Cafe, Fireplace, Vinyl Crackle)
 * mixed cleanly via a lightweight streaming AudioTrack when any layer volume > 0.
 */
class AmbientSoundEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null

    @Volatile
    private var rainVol = 0f

    @Volatile
    private var cafeVol = 0f

    @Volatile
    private var fireVol = 0f

    @Volatile
    private var vinylVol = 0f

    fun updateVolumes(rain: Float, cafe: Float, fire: Float, vinyl: Float) {
        rainVol = rain.coerceIn(0f, 1f)
        cafeVol = cafe.coerceIn(0f, 1f)
        fireVol = fire.coerceIn(0f, 1f)
        vinylVol = vinyl.coerceIn(0f, 1f)

        val anyActive = rainVol > 0.01f || cafeVol > 0.01f || fireVol > 0.01f || vinylVol > 0.01f
        if (anyActive && playbackJob?.isActive != true) {
            startSynthesis()
        } else if (!anyActive && playbackJob?.isActive == true) {
            stopSynthesis()
        }
    }

    private fun startSynthesis() {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            val buffer = ShortArray(1024)
            var rainLp = 0.0
            var cafeLp1 = 0.0
            var cafeLp2 = 0.0
            var fireLp = 0.0
            var fireCrackleEnv = 0.0
            var vinylCrackleEnv = 0.0
            var phase = 0.0

            runCatching { track.play() }

            try {
                while (isActive && (rainVol > 0.01f || cafeVol > 0.01f || fireVol > 0.01f || vinylVol > 0.01f)) {
                    val rv = rainVol.toDouble()
                    val cv = cafeVol.toDouble()
                    val fv = fireVol.toDouble()
                    val vv = vinylVol.toDouble()

                    for (i in buffer.indices) {
                        val white = Random.nextDouble(-1.0, 1.0)
                        var mix = 0.0

                        // Rain: gentle pink/brown noise + soft droplet shimmer
                        if (rv > 0.01) {
                            rainLp = rainLp * 0.86 + white * 0.14
                            val droplet = if (Random.nextDouble() < 0.002) white * 0.35 else 0.0
                            mix += (rainLp * 1.45 + droplet) * rv * 0.42
                        }

                        // Cafe: warm low-mid ambient murmur
                        if (cv > 0.01) {
                            cafeLp1 = cafeLp1 * 0.96 + white * 0.04
                            cafeLp2 = cafeLp2 * 0.90 + cafeLp1 * 0.10
                            phase += 0.00018
                            val swell = 0.7 + 0.3 * sin(phase * 2.0 * PI)
                            mix += cafeLp2 * 3.2 * swell * cv * 0.48
                        }

                        // Fireplace: warm rumble + organic crackle pops
                        if (fv > 0.01) {
                            fireLp = fireLp * 0.95 + white * 0.05
                            if (Random.nextDouble() < 0.0014) {
                                fireCrackleEnv = Random.nextDouble(0.25, 0.75)
                            }
                            fireCrackleEnv *= 0.92
                            val crackle = white * fireCrackleEnv
                            mix += (fireLp * 2.4 + crackle * 0.55) * fv * 0.45
                        }

                        // Vinyl: nostalgic soft hiss + sparse analog dust pops
                        if (vv > 0.01) {
                            if (Random.nextDouble() < 0.0009) {
                                vinylCrackleEnv = Random.nextDouble(0.3, 0.8)
                            }
                            vinylCrackleEnv *= 0.82
                            val pop = white * vinylCrackleEnv * 0.7
                            val hiss = white * 0.035
                            mix += (hiss + pop) * vv * 0.45
                        }

                        val clamped = (mix * 32767.0).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[i] = clamped.toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.release()
                }
            }
        }
    }

    fun stopSynthesis() {
        playbackJob?.cancel()
        playbackJob = null
    }
}
