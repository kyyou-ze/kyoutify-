package com.example.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.pow

@OptIn(UnstableApi::class)
class StereoBalanceAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var balance: Float = 0f // -1.0 (full left) .. 0.0 (center) .. +1.0 (full right)

    @Volatile
    var isMono: Boolean = false

    @Volatile
    var preampDb: Float = 0f // -6.0 .. +6.0 dB

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return if (inputAudioFormat.channelCount == 1 || inputAudioFormat.channelCount == 2) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val currentBalance = balance.coerceIn(-1f, 1f)
        val monoMode = isMono
        val preampGain = 10f.pow(preampDb.coerceIn(-12f, 12f) / 20f)

        val leftGain = if (currentBalance > 0f) {
            (1f - currentBalance) * preampGain
        } else {
            preampGain
        }
        val rightGain = if (currentBalance < 0f) {
            (1f + currentBalance) * preampGain
        } else {
            preampGain
        }

        val outBuffer = replaceOutputBuffer(remaining)
        val channels = inputAudioFormat.channelCount

        if (channels == 2) {
            while (inputBuffer.remaining() >= 4) {
                val left = inputBuffer.short.toFloat()
                val right = inputBuffer.short.toFloat()
                val outL: Float
                val outR: Float
                if (monoMode) {
                    val monoSample = (left + right) * 0.5f
                    outL = monoSample * leftGain
                    outR = monoSample * rightGain
                } else {
                    outL = left * leftGain
                    outR = right * rightGain
                }
                outBuffer.putShort(outL.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
                outBuffer.putShort(outR.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
            }
        } else {
            while (inputBuffer.remaining() >= 2) {
                val sample = inputBuffer.short.toFloat() * preampGain
                outBuffer.putShort(sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
            }
        }

        outBuffer.flip()
    }
}
