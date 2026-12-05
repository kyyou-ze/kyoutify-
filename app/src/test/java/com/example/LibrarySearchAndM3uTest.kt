package com.example

import com.example.data.repository.LibrarySearchAndM3u
import com.example.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibrarySearchAndM3uTest {

    private fun sampleTrack(
        id: Long,
        title: String,
        artist: String,
        durationMs: Long = 180_000L,
        filePath: String? = "/storage/Music/$title.mp3"
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = "Album",
        albumId = id,
        durationMs = durationMs,
        contentUri = "content://media/external/audio/media/$id",
        artworkUri = null,
        folderName = "Music",
        filePath = filePath
    )

    @Test
    fun fuzzyMatchHandlesExactTyposAndSubsequences() {
        assertTrue(LibrarySearchAndM3u.fuzzyMatchScore("yoru", "Yoru ni kakeru") >= 85)
        assertTrue("Typo should still match", LibrarySearchAndM3u.fuzzyMatchScore("yrou kakeru", "Yoru ni kakeru") >= 0)
        assertTrue("Subsequence should match", LibrarySearchAndM3u.fuzzyMatchScore("yrnkkr", "Yoru ni kakeru") >= 0)
        assertTrue("Punctuation-insensitive match", LibrarySearchAndM3u.fuzzyMatchScore("lofi", "Lo-Fi Chill") >= 80)
        assertEquals(-1, LibrarySearchAndM3u.fuzzyMatchScore("zzzzqqqq", "Yoru ni kakeru"))
        assertEquals("Short unrelated subsequence should not match", -1, LibrarySearchAndM3u.fuzzyMatchScore("era", "Memory Lane"))
        assertEquals("Distant 4-char word should not match", -1, LibrarySearchAndM3u.fuzzyMatchScore("love", "Home"))
    }

    @Test
    fun crossFieldTrackSearchMatchesArtistPlusTitle() {
        val idol = sampleTrack(1L, "Idol", "YOASOBI")
        val other = sampleTrack(2L, "Senja Tenang", "Kyoutify")
        val idolScore = LibrarySearchAndM3u.scoreTrackMatch("yoasobi idol", idol)
        val otherScore = LibrarySearchAndM3u.scoreTrackMatch("yoasobi idol", other)
        assertTrue("Combined artist + title query should match", idolScore >= 0)
        assertEquals(-1, otherScore)
    }

    @Test
    fun findDuplicateGroupsClustersNormalizedTitleArtistDuration() {
        val tracks = listOf(
            sampleTrack(1L, "Yoru ni Kakeru", "YOASOBI", durationMs = 258_000L),
            sampleTrack(2L, "Yoru ni Kakeru!", "yoasobi", durationMs = 259_000L, filePath = "/storage/Downloads/yoru.flac"),
            sampleTrack(3L, "Idol", "YOASOBI", durationMs = 213_000L)
        )

        val groups = LibrarySearchAndM3u.findDuplicateGroups(tracks)
        assertEquals(1, groups.size)
        assertEquals(2, groups[0].tracks.size)
        assertEquals(setOf(1L, 2L), groups[0].tracks.map { it.id }.toSet())
    }

    @Test
    fun m3u8BuildParseAndMatchRoundTripWorks() {
        val tracks = listOf(
            sampleTrack(10L, "Senja Tenang", "Kyoutify", durationMs = 200_000L, filePath = "/Music/senja.mp3"),
            sampleTrack(11L, "Hujan Sore", "Nadia", durationMs = 240_000L, filePath = "/Music/hujan.flac")
        )

        val m3u8 = LibrarySearchAndM3u.buildM3u8("Favorit Malam", tracks)
        assertTrue(m3u8.contains("#EXTM3U"))
        assertTrue(m3u8.contains("#PLAYLIST:Favorit Malam"))

        val (parsedName, entries) = LibrarySearchAndM3u.parseM3u(m3u8)
        assertEquals("Favorit Malam", parsedName)
        assertEquals(2, entries.size)
        assertEquals("Senja Tenang", entries[0].title)
        assertEquals("Kyoutify", entries[0].artist)

        val matched = LibrarySearchAndM3u.matchM3uEntriesToTracks(entries, tracks)
        assertEquals(listOf(10L, 11L), matched.map { it.id })
    }

    @Test
    fun searchMatchesPublisherAndComposerFieldsAndPrefixes() {
        val track = sampleTrack(20L, "Kasih Putih", "Glenn Fredly").copy(
            publisher = "Sony Music Indonesia",
            composer = "Yovie Widianto"
        )
        assertTrue(LibrarySearchAndM3u.scoreTrackMatch("Yovie Widianto", track) >= 0)
        assertTrue(LibrarySearchAndM3u.scoreTrackMatch("Sony Music Indonesia", track) >= 0)
        assertTrue(LibrarySearchAndM3u.scoreTrackMatch("penerbit: Sony Music", track) >= 0)
        assertTrue(LibrarySearchAndM3u.scoreTrackMatch("pembuat: Yovie", track) >= 0)
        assertEquals(-1, LibrarySearchAndM3u.scoreTrackMatch("penerbit: UnknownLabel", track))
    }
}
