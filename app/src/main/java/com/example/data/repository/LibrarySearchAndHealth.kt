package com.example.data.repository

import com.example.model.Track
import java.text.Normalizer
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

    private val combiningMarksRegex = Regex("""\p{InCombiningDiacriticalMarks}+""")
    private val separatorRegex = Regex("""[\s\-_•.,()/\\\[\]:;'"!?]+""")

    private fun normalizeText(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim().lowercase(), Normalizer.Form.NFD)
        return combiningMarksRegex.replace(decomposed, "")
    }

    /**
     * Returns a relevance score >= 0 if matched, or -1 if not matched.
     * Prioritizes exact/prefix/word-start matches, then exact substrings,
     * punctuation-insensitive matches, tight Damerau-Levenshtein typos,
     * and constrained initials/subsequence matches.
     */
    fun fuzzyMatchScore(queryRaw: String, targetRaw: String): Int {
        val query = normalizeText(queryRaw)
        val target = normalizeText(targetRaw)
        if (query.isEmpty()) return 100
        if (target.isEmpty()) return -1

        if (target == query) return 120
        if (target.startsWith(query)) return 105

        val tTokens = target.split(separatorRegex).filter { it.isNotBlank() }
        if (tTokens.any { it.startsWith(query) }) {
            return 95
        }

        if (target.contains(query)) {
            return 85
        }

        // Handle punctuation differences like "lofi" <-> "Lo-Fi"
        val compactQ = query.replace(separatorRegex, "")
        val compactT = target.replace(separatorRegex, "")
        if (compactQ.length >= 2 && compactT.contains(compactQ)) {
            return if (compactT.startsWith(compactQ)) 92 else 82
        }

        // Token-by-token typo tolerance (Damerau-Levenshtein handles swapped letters at distance 1)
        val qTokens = query.split(separatorRegex).filter { it.isNotBlank() }
        if (qTokens.isNotEmpty() && tTokens.isNotEmpty()) {
            var tokenScoreSum = 0
            val allTokensMatched = qTokens.all { qt ->
                val maxDist = when {
                    qt.length <= 2 -> 0
                    qt.length <= 5 -> 1
                    else -> 2
                }
                var bestForToken = -1
                for (tt in tTokens) {
                    val s = when {
                        tt == qt -> 78
                        tt.startsWith(qt) -> 74
                        qt.length >= 3 && tt.contains(qt) -> 68
                        maxDist > 0 && kotlin.math.abs(tt.length - qt.length) <= maxDist -> {
                            val d = damerauLevenshtein(qt, tt)
                            if (d <= maxDist) 66 - (d * 8) else -1
                        }
                        else -> -1
                    }
                    if (s > bestForToken) bestForToken = s
                }
                if (bestForToken >= 0) {
                    tokenScoreSum += bestForToken
                    true
                } else {
                    false
                }
            }
            if (allTokensMatched) {
                return (tokenScoreSum / qTokens.size).coerceIn(52, 80)
            }
        }

        // Tight ordered subsequence match for >= 4 chars (e.g. "yrnkkr" -> "yoru ni kakeru")
        if (compactQ.length >= 4 && isBoundedSubsequence(compactQ, target)) {
            return 45
        }

        return -1
    }

    /**
     * Scores a track across title, artist, album, publisher/label, composer/creator,
     * folder, genre, mood tags, combined metadata, and lyrics.
     * Supports optional prefixes such as "penerbit:", "publisher:", "pembuat:", "pencipta:".
     */
    fun scoreTrackMatch(
        queryRaw: String,
        track: Track,
        lyricText: String? = null
    ): Int {
        val strippedPrefix = queryRaw.trim().replace(
            Regex("""^(?:penerbit|publisher|label|pembuat|pencipta|komposer|composer|writer|produser|producer|creator)\s*[:=]\s*""", RegexOption.IGNORE_CASE),
            ""
        ).trim()
        val hasCreatorPrefix = strippedPrefix.length < queryRaw.trim().length && strippedPrefix.isNotEmpty()
        val effectiveRaw = if (hasCreatorPrefix) strippedPrefix else queryRaw
        val q = normalizeText(effectiveRaw)
        if (q.isEmpty()) return 100

        val titleScore = fuzzyMatchScore(q, track.title).let { if (it >= 0) it + 25 else -1 }
        val artistScore = fuzzyMatchScore(q, track.artist).let { if (it >= 0) it + (if (hasCreatorPrefix) 26 else 18) else -1 }
        val publisherScore = track.publisher?.let { fuzzyMatchScore(q, it) }
            ?.let { if (it >= 0) it + (if (hasCreatorPrefix) 35 else 20) else -1 } ?: -1
        val composerScore = track.composer?.let { fuzzyMatchScore(q, it) }
            ?.let { if (it >= 0) it + (if (hasCreatorPrefix) 35 else 20) else -1 } ?: -1
        val albumScore = fuzzyMatchScore(q, track.album).let { if (it >= 0) it + 8 else -1 }
        val genreScore = track.genre?.let { fuzzyMatchScore(q, it) }?.let { if (it >= 0) it + 6 else -1 } ?: -1
        val moodScore = track.moodTags
            .map { fuzzyMatchScore(q, it) }
            .maxOrNull()
            ?.let { if (it >= 0) it + 10 else -1 } ?: -1
        val folderScore = fuzzyMatchScore(q, track.folderName)

        val combinedMeta = listOfNotNull(
            track.title,
            track.artist,
            track.publisher,
            track.composer,
            track.album
        ).joinToString(" ")
        val combinedScore = fuzzyMatchScore(q, combinedMeta).let { if (it >= 0) it + 4 else -1 }

        val lyricHit = if (q.length >= 2 && !lyricText.isNullOrBlank() && normalizeText(lyricText).contains(q)) {
            60
        } else {
            -1
        }

        return maxOf(
            titleScore,
            artistScore,
            publisherScore,
            composerScore,
            albumScore,
            genreScore,
            moodScore,
            folderScore,
            combinedScore,
            lyricHit
        )
    }

    private fun isBoundedSubsequence(needle: String, haystack: String): Boolean {
        var ni = 0
        var hi = 0
        var firstMatch = -1
        var lastMatch = -1
        while (ni < needle.length && hi < haystack.length) {
            if (needle[ni] == haystack[hi]) {
                if (firstMatch == -1) firstMatch = hi
                lastMatch = hi
                ni++
            }
            hi++
        }
        if (ni != needle.length) return false
        val span = lastMatch - firstMatch + 1
        return span <= (needle.length * 3 + 8)
    }

    private fun damerauLevenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val n = a.length
        val m = b.length
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) dp[i][0] = i
        for (j in 0..m) dp[0][j] = j
        for (i in 1..n) {
            for (j in 1..m) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, dp[i - 2][j - 2] + 1)
                }
                dp[i][j] = best
            }
        }
        return dp[n][m]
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
