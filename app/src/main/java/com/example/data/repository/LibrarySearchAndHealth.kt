package com.example.data.repository

import com.example.model.Track
import kotlin.math.min

data class DuplicateGroup(
    val signature: String,
    val tracks: List<Track>
)

data class LibraryHealthReport(
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val brokenTracks: List<Track> = emptyList(),
    val scannedCount: Int = 0
)

data class M3uEntry(
    val title: String?,
    val artist: String?,
    val durationSec: Int?,
    val location: String
)

object LibrarySearchAndM3u {

    /**
     * Returns a relevance score >= 0 if matched, or -1 if not matched.
     * Supports exact substring, fuzzy subsequence, and small-typo token similarity.
     */
    fun fuzzyMatchScore(queryRaw: String, targetRaw: String): Int {
        val query = queryRaw.trim().lowercase()
        val target = targetRaw.trim().lowercase()
        if (query.isEmpty()) return 100
        if (target.isEmpty()) return -1

        if (target.contains(query)) {
            return if (target.startsWith(query)) 100 else 85
        }

        // Token-by-token typo tolerance (Levenshtein distance <= 1 for short, <= 2 for 4+ chars)
        val qTokens = query.split(Regex("""\s+""")).filter { it.length >= 2 }
        val tTokens = target.split(Regex("""[\s\-_•.,()]+""")).filter { it.isNotBlank() }
        if (qTokens.isNotEmpty() && tTokens.isNotEmpty()) {
            val allTokensMatched = qTokens.all { qt ->
                val maxDist = if (qt.length >= 4) 2 else 1
                tTokens.any { tt ->
                    tt.contains(qt) ||
                        levenshtein(qt, tt) <= maxDist ||
                        (tt.length > qt.length + 1 && levenshtein(qt, tt.take(qt.length + 1)) <= maxDist)
                }
            }
            if (allTokensMatched) return 70
        }

        // Ordered subsequence match for queries >= 3 chars (e.g. "yrnkkr" -> "yoru ni kakeru")
        val compactQ = query.replace(" ", "")
        if (compactQ.length >= 3 && isSubsequence(compactQ, target)) {
            return 50
        }

        return -1
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        var ni = 0
        var hi = 0
        while (ni < needle.length && hi < haystack.length) {
            if (needle[ni] == haystack[hi]) ni++
            hi++
        }
        return ni == needle.length
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, prev.size)
        }
        return prev[b.length]
    }

    fun findDuplicateGroups(tracks: List<Track>): List<DuplicateGroup> {
        return tracks
            .groupBy { track ->
                val normTitle = track.title.lowercase().replace(Regex("""[^a-z0-9\p{L}]"""), "")
                val normArtist = track.artist.lowercase().replace(Regex("""[^a-z0-9\p{L}]"""), "")
                val durationBucket = (track.durationMs / 3000L)
                "$normTitle|$normArtist|$durationBucket"
            }
            .filter { (key, group) -> !key.startsWith("|") && group.size > 1 }
            .map { (sig, group) -> DuplicateGroup(signature = sig, tracks = group) }
    }

    fun buildM3u8(playlistName: String, tracks: List<Track>): String {
        return buildString {
            appendLine("#EXTM3U")
            appendLine("#PLAYLIST:$playlistName")
            tracks.forEach { track ->
                val sec = (track.durationMs / 1000L).coerceAtLeast(0L)
                appendLine("#EXTINF:$sec,${track.artist} - ${track.title}")
                appendLine(track.filePath?.takeIf { it.isNotBlank() } ?: track.contentUri)
            }
        }
    }

    fun parseM3u(rawText: String): Pair<String?, List<M3uEntry>> {
        var playlistTitle: String? = null
        var pendingTitle: String? = null
        var pendingArtist: String? = null
        var pendingDurSec: Int? = null
        val entries = mutableListOf<M3uEntry>()

        rawText.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            when {
                line.startsWith("#PLAYLIST:", ignoreCase = true) -> {
                    playlistTitle = line.substringAfter(':').trim().takeIf { it.isNotEmpty() }
                }
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val body = line.substringAfter(':')
                    val durPart = body.substringBefore(',').trim().toIntOrNull()
                    val labelPart = body.substringAfter(',', "").trim()
                    pendingDurSec = durPart
                    if (labelPart.contains(" - ")) {
                        pendingArtist = labelPart.substringBefore(" - ").trim()
                        pendingTitle = labelPart.substringAfter(" - ").trim()
                    } else {
                        pendingArtist = null
                        pendingTitle = labelPart.takeIf { it.isNotEmpty() }
                    }
                }
                line.startsWith("#") -> Unit
                else -> {
                    entries.add(
                        M3uEntry(
                            title = pendingTitle,
                            artist = pendingArtist,
                            durationSec = pendingDurSec,
                            location = line
                        )
                    )
                    pendingTitle = null
                    pendingArtist = null
                    pendingDurSec = null
                }
            }
        }
        return playlistTitle to entries
    }

    fun matchM3uEntriesToTracks(entries: List<M3uEntry>, library: List<Track>): List<Track> {
        val matched = mutableListOf<Track>()
        val seenIds = mutableSetOf<Long>()
        entries.forEach { entry ->
            val fileName = entry.location.substringAfterLast('/').substringAfterLast('\\')
            val found = library.firstOrNull { track ->
                track.contentUri == entry.location ||
                    (!track.filePath.isNullOrBlank() && (
                        track.filePath == entry.location ||
                            track.filePath.endsWith("/$fileName", ignoreCase = true)
                        ))
            } ?: library.firstOrNull { track ->
                val tMatch = !entry.title.isNullOrBlank() &&
                    track.title.equals(entry.title, ignoreCase = true)
                val aMatch = entry.artist.isNullOrBlank() ||
                    track.artist.contains(entry.artist, ignoreCase = true)
                tMatch && aMatch
            }
            if (found != null && seenIds.add(found.id)) {
                matched.add(found)
            }
        }
        return matched
    }
}
