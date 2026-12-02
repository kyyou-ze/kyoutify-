package com.example

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.example.data.repository.SmartMixEngine
import com.example.model.Track
import com.example.playback.KyoutifyDspAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartMixAndDspTest {

    private fun track(
        id: Long,
        artist: String = "Artist",
        album: String = "Album",
        genre: String? = null,
        moods: List<String> = emptyList(),
        playCount: Int = 0,
        dateAdded: Long = 1_700_000_000L,
        hiRes: Boolean = false
    ) = Track(
        id = id,
        title = "Song $id",
        artist = artist,
        album = album,
        albumId = id,
        durationMs = 210_000L,
        contentUri = "content://media/external/audio/media/$id",
        artworkUri = null,
        dateAdded = dateAdded,
        playCount = playCount,
        genre = genre,
        moodTags = moods,
        isHiRes = hiRes
    )

    @Test
    fun `song radio puts seed first and prioritizes same artist and moods`() {
        val seed = track(1L, artist = "YOASOBI", album = "THE BOOK", moods = listOf("Fokus", "Semangat"))
        val sameArtist = track(2L, artist = "YOASOBI", album = "THE BOOK 2", moods = listOf("Semangat"))
        val sharedMood = track(3L, artist = "Natori", album = "Theater", moods = listOf("Fokus", "Semangat"))
        val unrelated = track(4L, artist = "Other", album = "Other", moods = emptyList())

        val radio = SmartMixEngine.buildSongRadio(
            seedTrack = seed,
            allTracks = listOf(unrelated, sharedMood, seed, sameArtist)
        )

        assertEquals(4, radio.size)
        assertEquals(1L, radio.first().id)
        assertEquals(2L, radio[1].id)
        assertEquals(3L, radio[2].id)
    }

    @Test
    fun `daylist selects evening label and ranks matching moods`() {
        val calm = track(1L, moods = listOf("Larut Malam", "Hujan"), playCount = 3)
        val upbeat = track(2L, moods = listOf("Semangat"), playCount = 0)

        val mix = SmartMixEngine.buildDaylist(
            tracks = listOf(upbeat, calm),
            favoriteIds = setOf(1L),
            hourOfDay = 22
        )

        assertNotNull(mix)
        assertEquals("MALAM", mix!!.timeTag)
        assertEquals(1L, mix.tracks.first().id)
    }

    @Test
    fun `on repeat and time capsule filter and sort deterministically`() {
        val old = track(1L, dateAdded = 100L, playCount = 1)
        val unplayed = track(2L, dateAdded = 200L, playCount = 0)
        val top = track(3L, dateAdded = 300L, playCount = 12)

        val onRepeat = SmartMixEngine.buildOnRepeat(listOf(old, unplayed, top))
        assertEquals(listOf(3L, 1L), onRepeat.map { it.id })

        val capsule = SmartMixEngine.buildTimeCapsule(listOf(top, unplayed, old))
        assertEquals(listOf(1L, 2L, 3L), capsule.map { it.id })
    }

    @Test
    fun `karaoke vocal attenuation suppresses center stereo while preserving side stereo`() {
        val processor = KyoutifyDspAudioProcessor()
        processor.configure(AudioProcessor.AudioFormat(44100, 2, C.ENCODING_PCM_16BIT))
        processor.flush()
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
            replayGainPreampDb = 0f,
            vocalReductionAmount = 1.0f
        )

        // Frame 1: pure center vocal (L == R == 16000) -> should be heavily attenuated
        // Frame 2: pure side signal (L == 16000, R == -16000) -> should remain strong
        val input = ByteBuffer.allocateDirect(8).order(ByteOrder.nativeOrder()).apply {
            putShort(16000)
            putShort(16000)
            putShort(16000)
            putShort((-16000).toShort())
            flip()
        }
        processor.queueInput(input)
        val output = processor.output.order(ByteOrder.nativeOrder())

        val centerOutL = abs(output.short.toInt())
        val centerOutR = abs(output.short.toInt())
        val sideOutL = abs(output.short.toInt())
        val sideOutR = abs(output.short.toInt())

        assertTrue("Center channel should be attenuated, was $centerOutL", centerOutL < 3000)
        assertTrue("Center R channel should be attenuated, was $centerOutR", centerOutR < 3000)
        assertTrue("Side channel L should stay loud, was $sideOutL", sideOutL > 13000)
        assertTrue("Side channel R should stay loud, was $sideOutR", sideOutR > 13000)
    }
}
