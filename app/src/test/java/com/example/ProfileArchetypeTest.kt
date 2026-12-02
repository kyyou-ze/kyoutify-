package com.example

import com.example.data.remote.CloudUserProfile
import com.example.model.Track
import com.example.ui.computeListenerArchetype
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileArchetypeTest {

    private fun sampleTrack(
        id: Long,
        artist: String = "YOASOBI",
        format: String = "MP3",
        hiRes: Boolean = false
    ) = Track(
        id = id,
        title = "Track $id",
        artist = artist,
        album = "Album",
        albumId = 1L,
        durationMs = 200_000L,
        contentUri = "content://media/external/audio/media/$id",
        artworkUri = null,
        folderName = "Music",
        dateAdded = 1_700_000_000L,
        formatLabel = format,
        isHiRes = hiRes
    )

    @Test
    fun `empty library yields Pengelana Baru archetype with 5 axes`() {
        val archetype = computeListenerArchetype(
            tracks = emptyList(),
            tracksWithLyrics = emptySet(),
            playlistCount = 0,
            totalMinutes = 0L
        )
        assertEquals("Pengelana Baru", archetype.title)
        assertEquals(5, archetype.axes.size)
        assertTrue(archetype.axes.all { it.second in 0f..1f })
    }

    @Test
    fun `hires heavy library yields Purist Akustik`() {
        val tracks = (1L..5L).map { sampleTrack(id = it, artist = "Artist A", format = "FLAC", hiRes = true) }
        val archetype = computeListenerArchetype(
            tracks = tracks,
            tracksWithLyrics = emptySet(),
            playlistCount = 0,
            totalMinutes = 10L
        )
        assertEquals("Purist Akustik", archetype.title)
    }

    @Test
    fun `cloud user profile has safe zero-arg defaults for Firestore`() {
        val model = CloudUserProfile()
        assertEquals("", model.id)
        assertEquals(50L, model.dailyGoalMinutes)
        assertEquals("SAGE", model.accentTheme)
    }
}
