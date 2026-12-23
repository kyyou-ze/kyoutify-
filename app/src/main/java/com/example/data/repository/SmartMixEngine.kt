package com.example.data.repository

import com.example.model.Track
import java.util.Calendar
import kotlin.math.abs

data class DaylistMix(
    val title: String,
    val subtitle: String,
    val timeTag: String,
    val tracks: List<Track>
)

object SmartMixEngine {

    fun buildDaylist(
        tracks: List<Track>,
        favoriteIds: Set<Long>,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        dislikedIds: Set<Long> = emptySet()
    ): DaylistMix? {
        val eligibleTracks = if (dislikedIds.isEmpty()) tracks else tracks.filter { it.id !in dislikedIds }
        if (eligibleTracks.isEmpty()) return null

        val (title, subtitle, timeTag, preferredMoods) = when (hourOfDay) {
            in 5..10 -> Quad(
                "Daylist Pagi Jernih",
                "Nada ringan & cerah untuk memulai harimu",
                "PAGI",
                setOf("Semangat", "Santai")
            )
            in 11..15 -> Quad(
                "Daylist Fokus Siang",
                "Alur stabil menjaga konsentrasi tanpa distraksi",
                "SIANG",
                setOf("Fokus", "Santai")
            )
            in 16..19 -> Quad(
                "Daylist Senja Akustik",
                "Transisi hangat menjelang petang",
                "SENJA",
                setOf("Nostalgia", "Santai", "Hujan")
            )
            else -> Quad(
                "Daylist Larut Malam",
                "Frekuensi lembut untuk suasana sunyi",
                "MALAM",
                setOf("Larut Malam", "Hujan", "Fokus", "Nostalgia")
            )
        }

        val scored = eligibleTracks.map { track ->
            var score = 0
            if (track.moodTags.any { it in preferredMoods }) score += 45
            if (track.id in favoriteIds) score += 20
            if (track.isHiRes) score += 10
            score += (track.playCount.coerceAtMost(10) * 2)
            // Evening prefers calm / lossless / longer tracks; morning prefers crisp shorter ones
            if (hourOfDay >= 20 || hourOfDay < 5) {
                if (track.durationMs >= 210_000L) score += 8
            } else if (hourOfDay in 5..11) {
                if (track.durationMs in 120_000L..250_000L) score += 8
            }
            track to score
        }

        val ordered = scored
            .sortedWith(compareByDescending<Pair<Track, Int>> { it.second }.thenByDescending { it.first.playCount })
            .map { it.first }
            .take(20)

        return DaylistMix(
            title = title,
            subtitle = "$subtitle • ${ordered.size} lagu",
            timeTag = timeTag,
            tracks = ordered
        )
    }

    fun buildSongRadio(
        seedTrack: Track,
        allTracks: List<Track>,
        limit: Int = 25,
        dislikedIds: Set<Long> = emptySet()
    ): List<Track> {
        if (allTracks.isEmpty()) return listOf(seedTrack)

        val seedMoods = seedTrack.moodTags.toSet()
        val seedGenre = seedTrack.genre?.trim()?.lowercase().orEmpty()

        val candidates = allTracks
            .filter { it.id != seedTrack.id && it.id !in dislikedIds }
            .map { candidate ->
                var score = 0
                if (candidate.artist.equals(seedTrack.artist, ignoreCase = true) &&
                    !candidate.artist.contains("Tidak Diketahui", ignoreCase = true)
                ) {
                    score += 50
                }
                if (candidate.album.equals(seedTrack.album, ignoreCase = true) &&
                    candidate.album.isNotBlank()
                ) {
                    score += 35
                }
                val sharedMoods = candidate.moodTags.count { it in seedMoods }
                score += sharedMoods * 25

                val candGenre = candidate.genre?.trim()?.lowercase().orEmpty()
                if (seedGenre.isNotBlank() && candGenre.isNotBlank() &&
                    (candGenre.contains(seedGenre) || seedGenre.contains(candGenre))
                ) {
                    score += 22
                }
                if (candidate.isHiRes == seedTrack.isHiRes) score += 8
                if (abs(candidate.durationMs - seedTrack.durationMs) <= 45_000L) score += 6
                candidate to score
            }
            .sortedByDescending { it.second }
            .take((limit - 1).coerceAtLeast(0))
            .map { it.first }

        return listOf(seedTrack) + candidates
    }

    fun buildOnRepeat(tracks: List<Track>, limit: Int = 20): List<Track> {
        return tracks
            .filter { it.playCount > 0 }
            .sortedWith(compareByDescending<Track> { it.playCount }.thenByDescending { it.lastPlayedAt })
            .take(limit)
    }

    fun buildTimeCapsule(tracks: List<Track>, limit: Int = 20): List<Track> {
        if (tracks.isEmpty()) return emptyList()
        return tracks
            .sortedWith(compareBy<Track> { it.dateAdded }.thenByDescending { it.playCount })
            .take(limit)
    }

    private data class Quad(
        val first: String,
        val second: String,
        val third: String,
        val fourth: Set<String>
    )
}
