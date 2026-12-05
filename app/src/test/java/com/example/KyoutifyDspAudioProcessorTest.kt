package com.example

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.example.playback.KyoutifyDspAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KyoutifyDspAudioProcessorTest {

    @Test
    fun balanceFullLeftSilencesRightChannelOnPcm16() {
        val processor = KyoutifyDspAudioProcessor()
        val format = AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT)
        val configured = processor.configure(format)
        assertEquals(format, configured)

        processor.updateParameters(
            eqEnabled = false,
            bandCenterFreqsHz = listOf(60, 230, 910, 3600, 14000),
            bandLevelsMb = listOf(0, 0, 0, 0, 0),
            stereoBalance = -1.0f,
            isMono = false,
            preampDb = 0f,
            bassBoostStrength = 0,
            virtualizerStrength = 0,
            autoLevelEnabled = false
        )
        processor.flush()

        val input = ByteBuffer.allocateDirect(4 * 10).order(ByteOrder.nativeOrder())
        repeat(10) {
            input.putShort(12000)
            input.putShort(12000)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())

        while (output.remaining() >= 4) {
            val left = output.short.toInt()
            val right = output.short.toInt()
            assertTrue("Left channel should remain active, got $left", abs(left) > 10000)
            assertEquals("Right channel should be muted when balance = -1", 0, right)
        }
    }

    @Test
    fun bassBoostAmplifiesLowFrequencySineWave() {
        val processor = KyoutifyDspAudioProcessor()
        val format = AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT)
        processor.configure(format)

        processor.updateParameters(
            eqEnabled = true,
            bandCenterFreqsHz = listOf(60, 230, 910, 3600, 14000),
            bandLevelsMb = listOf(900, 0, 0, 0, 0),
            stereoBalance = 0f,
            isMono = false,
            preampDb = 0f,
            bassBoostStrength = 800,
            virtualizerStrength = 0,
            autoLevelEnabled = false
        )
        processor.flush()

        val sampleCount = 1024
        val input = ByteBuffer.allocateDirect(sampleCount * 4).order(ByteOrder.nativeOrder())
        var inputEnergy = 0.0
        for (i in 0 until sampleCount) {
            val sample = (sin(2.0 * PI * 65.0 * i / 44100.0) * 6000.0).toInt().toShort()
            inputEnergy += abs(sample.toDouble())
            input.putShort(sample)
            input.putShort(sample)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())
        var outputEnergy = 0.0
        while (output.remaining() >= 4) {
            val l = output.short.toDouble()
            output.short
            outputEnergy += abs(l)
        }

        assertTrue(
            "Boosted 65Hz energy ($outputEnergy) should exceed input energy ($inputEnergy)",
            outputEnergy > inputEnergy * 1.4
        )
    }

    @Test
    fun masterFadeGainAttenuatesOutputForSleepTimer() {
        val processor = KyoutifyDspAudioProcessor()
        val format = AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_FLOAT)
        processor.configure(format)

        processor.updateParameters(
            eqEnabled = false,
            bandCenterFreqsHz = listOf(60, 230, 910, 3600, 14000),
            bandLevelsMb = listOf(0, 0, 0, 0, 0),
            stereoBalance = 0f,
            isMono = false,
            preampDb = 0f,
            bassBoostStrength = 0,
            virtualizerStrength = 0,
            autoLevelEnabled = false
        )
        processor.masterFadeGain = 0.25f
        processor.flush()

        val input = ByteBuffer.allocateDirect(8 * 8).order(ByteOrder.nativeOrder())
        repeat(8) {
            input.putFloat(0.6f)
            input.putFloat(0.6f)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())

        while (output.remaining() >= 8) {
            val l = output.float
            val r = output.float
            assertEquals(0.15f, l, 0.01f)
            assertEquals(0.15f, r, 0.01f)
        }
    }

    @Test
    fun fftFrequencyVisualizerSeparatesLowAndHighFrequencies() {
        val processor = KyoutifyDspAudioProcessor()
        val format = AudioProcessor.AudioFormat(44100, 1, C.ENCODING_PCM_FLOAT)
        processor.configure(format)
        processor.updateParameters(
            eqEnabled = false,
            bandCenterFreqsHz = listOf(60, 230, 910, 3600, 14000),
            bandLevelsMb = listOf(0, 0, 0, 0, 0),
            stereoBalance = 0f,
            isMono = false,
            preampDb = 0f,
            bassBoostStrength = 0,
            virtualizerStrength = 0,
            autoLevelEnabled = false
        )
        processor.flush()

        // Feed 2048 frames of 160 Hz bass tone
        val bassBuf = ByteBuffer.allocateDirect(2048 * 4).order(ByteOrder.nativeOrder())
        for (i in 0 until 2048) {
            bassBuf.putFloat((sin(2.0 * PI * 160.0 * i / 44100.0) * 0.5).toFloat())
        }
        bassBuf.flip()
        processor.queueInput(bassBuf)
        val bassSpectrum = processor.visualizerBars.value
        val bassLowAvg = bassSpectrum.take(6).average()
        val bassHighAvg = bassSpectrum.takeLast(6).average()
        assertTrue("160Hz tone should peak in low bands ($bassLowAvg vs $bassHighAvg)", bassLowAvg > bassHighAvg * 1.5)

        // Reset and feed 2048 frames of 6000 Hz treble tone
        processor.reset()
        processor.configure(format)
        processor.flush()
        val trebleBuf = ByteBuffer.allocateDirect(2048 * 4).order(ByteOrder.nativeOrder())
        for (i in 0 until 2048) {
            trebleBuf.putFloat((sin(2.0 * PI * 6000.0 * i / 44100.0) * 0.5).toFloat())
        }
        trebleBuf.flip()
        processor.queueInput(trebleBuf)
        val trebleSpectrum = processor.visualizerBars.value
        val trebleLowAvg = trebleSpectrum.take(6).average()
        val trebleHighAvg = trebleSpectrum.takeLast(6).average()
        assertTrue("6kHz tone should peak in high bands ($trebleHighAvg vs $trebleLowAvg)", trebleHighAvg > trebleLowAvg * 1.5)
    }

    @Test
    fun replayGainAttenuatesHotTrackOutput() {
        val processor = KyoutifyDspAudioProcessor()
        val format = AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_FLOAT)
        processor.configure(format)
        processor.updateParameters(
            eqEnabled = false,
            bandCenterFreqsHz = listOf(60, 230, 910, 3600, 14000),
            bandLevelsMb = listOf(0, 0, 0, 0, 0),
            stereoBalance = 0f,
            isMono = false,
            preampDb = 0f,
            bassBoostStrength = 0,
            virtualizerStrength = 0,
            autoLevelEnabled = false,
            replayGainEnabled = true,
            replayGainPreampDb = 0f
        )
        processor.setActiveTrackReplayGainDb(-6.0f)
        processor.flush()

        val input = ByteBuffer.allocateDirect(8 * 8).order(ByteOrder.nativeOrder())
        repeat(8) {
            input.putFloat(0.8f)
            input.putFloat(0.8f)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())
        while (output.remaining() >= 8) {
            val l = output.float
            output.float
            assertEquals(0.4f, l, 0.03f)
        }
    }

    @Test
    fun windDownLowPassSoftensHighFrequencies() {
        val processor = KyoutifyDspAudioProcessor()
        val format = AudioProcessor.AudioFormat(44100, 1, C.ENCODING_PCM_FLOAT)
        processor.configure(format)
        processor.updateParameters(
            eqEnabled = false,
            bandCenterFreqsHz = listOf(60, 230, 910, 3600, 14000),
            bandLevelsMb = listOf(0, 0, 0, 0, 0),
            stereoBalance = 0f,
            isMono = false,
            preampDb = 0f,
            bassBoostStrength = 0,
            virtualizerStrength = 0,
            autoLevelEnabled = false,
            replayGainEnabled = false
        )
        processor.windDownAmount = 1.0f
        processor.flush()

        val frames = 1024
        val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.nativeOrder())
        var inputEnergy = 0.0
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * 9000.0 * i / 44100.0) * 0.5).toFloat()
            inputEnergy += abs(s)
            input.putFloat(s)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())
        var outputEnergy = 0.0
        while (output.remaining() >= 4) {
            outputEnergy += abs(output.float)
        }

        assertTrue(
            "Wind-down LPF should attenuate 9kHz treble ($outputEnergy vs $inputEnergy)",
            outputEnergy < inputEnergy * 0.4
        )
    }

    @Test
    fun defaultPlaybackWithoutAutoLevelPreservesExactAmplitudeWithoutVolumePumping() {
        val processor = KyoutifyDspAudioProcessor()
        val format = AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_FLOAT)
        processor.configure(format)
        processor.updateParameters(
            eqEnabled = true,
            bandCenterFreqsHz = listOf(60, 230, 910, 3600, 14000),
            bandLevelsMb = listOf(0, 0, 0, 0, 0),
            stereoBalance = 0f,
            isMono = false,
            preampDb = 0f,
            bassBoostStrength = 0,
            virtualizerStrength = 0,
            autoLevelEnabled = false,
            replayGainEnabled = true,
            replayGainPreampDb = 0f
        )
        processor.setActiveTrackReplayGainDb(null)
        processor.flush()

        val quietFrames = 1024
        val input = ByteBuffer.allocateDirect(quietFrames * 8).order(ByteOrder.nativeOrder())
        repeat(quietFrames) {
            input.putFloat(0.04f)
            input.putFloat(0.04f)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())
        while (output.remaining() >= 8) {
            val l = output.float
            val r = output.float
            assertEquals("Quiet section should not pump louder without Auto-Level", 0.04f, l, 0.002f)
            assertEquals(0.04f, r, 0.002f)
        }
    }
}
