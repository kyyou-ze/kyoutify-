package com.example

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.example.data.repository.SonicBlendEngine
import com.example.data.repository.SonicBlendProfile
import com.example.model.AudioLabPreset
import com.example.model.Track
import com.example.playback.KyoutifyDspAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioLabAndSonicBlendTest {

    @Test
    fun reverbTailContinuesDecayingAfterImpulse() {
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
            replayGainEnabled = false,
            reverbAmount = 0.75f
        )
        processor.flush()

        // Feed an impulse followed by silence (~4000 stereo frames = ~90ms)
        val totalFrames = 4096
        val input = ByteBuffer.allocateDirect(totalFrames * 8).order(ByteOrder.nativeOrder())
        for (i in 0 until totalFrames) {
            val s = if (i < 64) 0.75f else 0f
            input.putFloat(s)
            input.putFloat(s)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())

        var tailEnergy = 0.0
        var frameIdx = 0
        while (output.remaining() >= 8) {
            val l = output.float
            val r = output.float
            if (frameIdx >= 1000) {
                tailEnergy += abs(l.toDouble()) + abs(r.toDouble())
            }
            frameIdx++
        }

        assertTrue("Reverb tail should produce lingering echo energy ($tailEnergy)", tailEnergy > 5.0)

        // Reset should cleanly zero buffers without errors
        processor.onFlushOrResetTestCheck(format)
    }

    @Test
    fun spatial8dCreatesDynamicStereoPanningDifference() {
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
            replayGainEnabled = false,
            spatial8dAmount = 1.0f
        )
        processor.flush()

        // Feed 1.5 seconds of identical L/R sine tone so LFO orbits between left and right
        val frames = 66150
        val input = ByteBuffer.allocateDirect(frames * 8).order(ByteOrder.nativeOrder())
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * 440.0 * i / 44100.0) * 0.5).toFloat()
            input.putFloat(s)
            input.putFloat(s)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())

        var maxChannelDiff = 0f
        while (output.remaining() >= 8) {
            val l = output.float
            val r = output.float
            val diff = abs(l - r)
            if (diff > maxChannelDiff) maxChannelDiff = diff
        }

        assertTrue("8D Spatial should create L/R panning difference ($maxChannelDiff)", maxChannelDiff > 0.15f)
    }

    @Test
    fun vinylWarmthSoftensBrightTrebleAndPreservesStability() {
        val processor = KyoutifyDspAudioProcessor()
        val format = AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT)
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
            replayGainEnabled = false,
            vinylWarmthAmount = 0.9f
        )
        processor.flush()

        val frames = 2048
        val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.nativeOrder())
        var inputEnergy = 0.0
        for (i in 0 until frames) {
            val sample = (sin(2.0 * PI * 10000.0 * i / 44100.0) * 14000.0).toInt().toShort()
            inputEnergy += abs(sample.toDouble())
            input.putShort(sample)
            input.putShort(sample)
        }
        input.flip()

        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())
        var outputEnergy = 0.0
        while (output.remaining() >= 4) {
            outputEnergy += abs(output.short.toDouble())
            output.short
        }

        assertTrue(
            "Vinyl warmth should gently tame 10kHz harshness ($outputEnergy vs $inputEnergy)",
            outputEnergy < inputEnergy * 0.72
        )
    }

    @Test
    fun audioLabPresetSpecsMatchDistinctProfiles() {
        assertEquals(1.0f, AudioLabPreset.NORMAL.speed, 0.01f)
        assertTrue(AudioLabPreset.SLOWED_REVERB.speed < 0.9f)
        assertTrue(AudioLabPreset.SLOWED_REVERB.reverbAmount >= 0.5f)
        assertTrue(AudioLabPreset.SPATIAL_8D.spatial8dAmount >= 0.7f)
        assertTrue(AudioLabPreset.VINYL_WARMTH.vinylWarmthAmount >= 0.6f)
        assertTrue(AudioLabPreset.NIGHTCORE.speed > 1.15f)
        assertTrue(AudioLabPreset.NIGHTCORE.pitch > 1.05f)
    }

    @Test
    fun sonicBlendEncodeDecodeRoundTripAndValidation() {
        val mine = SonicBlendProfile(
            alias = "Raka Nocturne",
            archetypeTitle = "Purist Akustik",
            badgeCode = "KYO-HR",
            axisScores = listOf(0.72f, 0.54f, 0.85f, 0.91f, 0.60f),
            topArtist = "Nujabes",
            topMoods = listOf("Hujan", "Larut Malam"),
            signatureTitle = "Aruarian Dance",
            signatureArtist = "Nujabes",
            accentTheme = "EMERALD"
        )

        val encoded = SonicBlendEngine.encodeBlendCode(mine)
        assertTrue(encoded.startsWith("KYB1:"))
        assertFalse(SonicBlendEngine.looksLikeCloudBlendCode(encoded))

        val decoded = SonicBlendEngine.decodeBlendCode(encoded)
        assertNotNull(decoded)
        assertEquals("Raka Nocturne", decoded!!.alias)
        assertEquals("Purist Akustik", decoded.archetypeTitle)
        assertEquals("Nujabes", decoded.topArtist)
        assertEquals(listOf("Hujan", "Larut Malam"), decoded.topMoods)
        assertEquals(0.91f, decoded.axisScores[3], 0.02f)

        assertNull(SonicBlendEngine.decodeBlendCode("invalid-code"))
        assertNull(SonicBlendEngine.decodeBlendCode("KYB1:not-valid-base64!!!"))
    }

    @Test
    fun shortCloudBlendIdAndCompatibilityCalculationWorkDeterministically() {
        val id1 = SonicBlendEngine.shortBlendIdForUid("user_abc_123")
        val id2 = SonicBlendEngine.shortBlendIdForUid("user_abc_123")
        assertEquals(id1, id2)
        assertTrue(SonicBlendEngine.looksLikeCloudBlendCode(id1))

        val mine = SonicBlendProfile(
            alias = "Saya",
            archetypeTitle = "Puitis Sinkron",
            badgeCode = "KYO-EL",
            axisScores = listOf(0.8f, 0.85f, 0.7f, 0.6f, 0.75f),
            topArtist = "Lamp",
            topMoods = listOf("Hujan", "Santai"),
            signatureTitle = "Hatachi no Koi",
            signatureArtist = "Lamp"
        )
        val closeFriend = mine.copy(alias = "Rina")
        val distantFriend = SonicBlendProfile(
            alias = "Bima",
            archetypeTitle = "Kurator",
            badgeCode = "KYO-CR",
            axisScores = listOf(0.2f, 0.15f, 0.95f, 0.2f, 0.25f),
            topArtist = "OtherArtist",
            topMoods = listOf("Olahraga")
        )

        val tracks = listOf(
            Track(
                id = 1L,
                title = "Hatachi no Koi",
                artist = "Lamp",
                album = "For Lovers",
                albumId = 10L,
                durationMs = 240_000L,
                contentUri = "content://1",
                artworkUri = null,
                moodTags = listOf("Santai"),
                isHiRes = true
            ),
            Track(
                id = 2L,
                title = "Unrelated Track",
                artist = "Random",
                album = "Misc",
                albumId = 20L,
                durationMs = 180_000L,
                contentUri = "content://2",
                artworkUri = null
            )
        )

        val closeMatch = SonicBlendEngine.computeBlendMatch(mine, closeFriend, tracks)
        val distantMatch = SonicBlendEngine.computeBlendMatch(mine, distantFriend, tracks)

        assertTrue("Close taste match (${closeMatch.compatibilityPercent}) should exceed distant (${distantMatch.compatibilityPercent})",
            closeMatch.compatibilityPercent > distantMatch.compatibilityPercent)
        assertTrue(closeMatch.compatibilityPercent in 80..99)
        assertEquals(listOf("Lamp"), closeMatch.sharedArtists)
        assertEquals(listOf("Hujan", "Santai"), closeMatch.sharedMoods)
        assertEquals(1L, closeMatch.blendedTracks.first().id)
    }

    private fun KyoutifyDspAudioProcessor.onFlushOrResetTestCheck(format: AudioProcessor.AudioFormat) {
        flush()
        reset()
        configure(format)
    }
}
