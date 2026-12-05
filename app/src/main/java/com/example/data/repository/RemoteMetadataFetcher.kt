package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.model.LyricsRomanizer
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class RemoteMetadataFetchResult(
    val syncedOrPlainLyrics: String? = null,
    val isSyncedLyrics: Boolean = false,
    val downloadedArtworkUri: String? = null
)

internal data class NormalizedTrackQuery(
    val title: String,
    val artist: String,
    val album: String,
    val fallbackTitleOnly: String,
    val reversedSplitCandidate: Pair<String, String>? = null,
    val alternateTitle: String? = null,
    val embeddedArtistTitlePairs: List<Pair<String, String>> = emptyList()
)

object RemoteMetadataFetcher {

    private val NOISE_PARENS_REGEX = Regex(
        """\s*[\[(【「](?=[^\]】」)]*(?:official|video|audio|lyric|lirik|mv|pv|hd|hq|4k|live|remaster|slowed|reverb|nightcore|sped\s*up|speed\s*up|8d|bass\s*boost|karaoke|instrumental|cover|remix|acoustic|lofi|lo-fi|tv\s*size|short\s*ver|full\s*ver|version|ver\.|feat\.?|ft\.?|kbps|flac|mp3|explicit|clean|radio\s*edit|1\s*hour|loop|amv|ost|opening|ending|tiktok|tik\s*tok|prod\.?|romaji|sub\s*indo|eng\s*sub))[^\]】」)]*[\])】」]""",
        RegexOption.IGNORE_CASE
    )
    private val ANY_BRACKETS_REGEX = Regex("""\s*[\[(【「].*?[\])】」]""")
    private val FIRST_BRACKET_CAPTURE = Regex("""[\[(]([^\]\)]{2,60})[\])]""")
    private val EXTENSION_REGEX = Regex("""\.(mp3|flac|m4a|wav|ogg|opus|aac|wma|webm|alac)$""", RegexOption.IGNORE_CASE)
    private val LEADING_TRACK_NUM_REGEX = Regex("""^\s*(?:\[\d{1,3}\]|\d{1,3}[\s.)-]+)(?=\S)""")
    private val FEAT_TAIL_REGEX = Regex("""\s+(?:feat\.?|ft\.?|featuring)\s+.*$""", RegexOption.IGNORE_CASE)
    private val TRAILING_NOISE_REGEX = Regex(
        """\s*[-|•]\s*(?:official\s*(?:music\s*)?(?:video|audio)|lyric\s*video|audio\s*only|topic|vevo|nightcore|slowed\s*\+?\s*reverb|sped\s*up)\s*$""",
        RegexOption.IGNORE_CASE
    )

    private val PLACEHOLDER_VALUES = setOf(
        "",
        "tidak diketahui",
        "artis tidak diketahui",
        "album tidak diketahui",
        "unknown",
        "unknown artist",
        "<unknown>",
        "internet archive",
        "artis audius",
        "lagu online",
        "various artists",
        "artist",
        "none",
        "null",
        "n/a"
    )

    internal fun normalizeTrackMetadata(
        rawTitle: String,
        rawArtist: String,
        rawAlbum: String = ""
    ): NormalizedTrackQuery {
        val cleanedArtistBase = cleanArtistTerm(rawArtist)
        var cleanedTitleBase = cleanTitleTerm(rawTitle, stripAllBrackets = false)
        var inferredArtist = cleanedArtistBase
        var reversedPair: Pair<String, String>? = null
        val embeddedPairs = mutableListOf<Pair<String, String>>()

        // Selalu deteksi pola "Artis - Judul" / "Judul / Artis" dari judul mentah (karena lagu online
        // Audius/Archive sering memakai nama akun pengunggah di field artist, bukan artis asli).
        val titleSplit = splitArtistTitle(cleanedTitleBase)
        if (titleSplit != null) {
            val partAArtist = cleanArtistTerm(titleSplit.first)
            val partBTitle = cleanTitleTerm(titleSplit.second, stripAllBrackets = true)
            val partATitle = cleanTitleTerm(titleSplit.first, stripAllBrackets = true)
            val partBArtist = cleanArtistTerm(titleSplit.second)
            if (partAArtist.isNotBlank() && partBTitle.isNotBlank()) {
                embeddedPairs.add(partAArtist to partBTitle)
            }
            if (partBArtist.isNotBlank() && partATitle.isNotBlank()) {
                embeddedPairs.add(partBArtist to partATitle)
            }
            if (inferredArtist.isBlank()) {
                inferredArtist = partAArtist
                cleanedTitleBase = cleanTitleTerm(titleSplit.second, stripAllBrackets = false)
                reversedPair = partATitle to partBArtist
            }
        }

        val fallbackTitleOnly = cleanTitleTerm(cleanedTitleBase, stripAllBrackets = true)
            .ifBlank { cleanTitleTerm(rawTitle, stripAllBrackets = true) }
        val alternateTitle = extractAlternateTitle(cleanedTitleBase, fallbackTitleOnly)
        val cleanAlbum = cleanAlbumTerm(rawAlbum)

        return NormalizedTrackQuery(
            title = cleanedTitleBase.ifBlank { fallbackTitleOnly },
            artist = inferredArtist,
            album = cleanAlbum,
            fallbackTitleOnly = fallbackTitleOnly,
            reversedSplitCandidate = reversedPair,
            alternateTitle = alternateTitle,
            embeddedArtistTitlePairs = embeddedPairs.distinct()
        )
    }

    private fun extractAlternateTitle(withBrackets: String, withoutBrackets: String): String? {
        val match = FIRST_BRACKET_CAPTURE.find(withBrackets) ?: return null
        val inside = match.groupValues[1].trim()
        if (inside.length < 2 || inside.equals(withoutBrackets, ignoreCase = true)) return null
        val lower = inside.lowercase()
        val noiseHints = listOf(
            "official", "video", "audio", "lyric", "mv", "hd", "hq", "4k",
            "live", "remaster", "slowed", "reverb", "nightcore", "sped up", "speed up",
            "cover", "remix", "instrumental", "feat", "ver", "version", "explicit",
            "1 hour", "loop", "amv", "ost", "opening", "ending", "tiktok", "prod", "romaji"
        )
        if (noiseHints.any { lower.contains(it) }) return null
        return inside
    }

    private fun splitArtistTitle(raw: String): Pair<String, String>? {
        val separators = listOf(" - ", " – ", " — ", " | ", " / ", " ~ ")
        for (sep in separators) {
            val idx = raw.indexOf(sep)
            if (idx >= 2) {
                val left = raw.substring(0, idx).trim()
                val right = raw.substring(idx + sep.length).trim()
                if (left.length >= 2 && right.length >= 2) {
                    return left to right
                }
            }
        }
        return null
    }

    private fun cleanTitleTerm(raw: String, stripAllBrackets: Boolean): String {
        var s = raw.trim()
            .replace('_', ' ')
            .replace(EXTENSION_REGEX, "")
            .replace(LEADING_TRACK_NUM_REGEX, "")
            .replace(TRAILING_NOISE_REGEX, "")
        s = if (stripAllBrackets) {
            s.replace(ANY_BRACKETS_REGEX, "")
        } else {
            s.replace(NOISE_PARENS_REGEX, "")
        }
        s = s.replace(FEAT_TAIL_REGEX, "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
        return s
    }

    private fun cleanArtistTerm(raw: String): String {
        val trimmed = raw.trim().replace('_', ' ')
        if (trimmed.lowercase() in PLACEHOLDER_VALUES) return ""
        if (trimmed.contains("Tidak Diketahui", ignoreCase = true)) return ""
        return trimmed
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .replace(FEAT_TAIL_REGEX, "")
            .replace(ANY_BRACKETS_REGEX, "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .takeUnless { it.lowercase() in PLACEHOLDER_VALUES }
            .orEmpty()
    }

    private fun cleanAlbumTerm(raw: String): String {
        val trimmed = raw.trim().replace('_', ' ')
        if (trimmed.lowercase() in PLACEHOLDER_VALUES) return ""
        if (trimmed.contains("Tidak Diketahui", ignoreCase = true)) return ""
        return trimmed.replace(NOISE_PARENS_REGEX, "").replace(Regex("""\s{2,}"""), " ").trim()
    }

    suspend fun fetchLyricsAndCover(
        context: Context,
        trackId: Long,
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        needLyrics: Boolean,
        needCover: Boolean
    ): RemoteMetadataFetchResult = withContext(Dispatchers.IO) {
        val normalized = normalizeTrackMetadata(title, artist, album)

        var lyricsResult: Pair<String, Boolean>? = null
        var artworkUri: String? = null

        if (needLyrics && normalized.title.isNotBlank()) {
            lyricsResult = fetchFromLrcLib(
                normalized = normalized,
                durationSec = (durationMs / 1000L).toInt()
            )
        }

        if (needCover && normalized.title.isNotBlank()) {
            artworkUri = fetchCoverFromItunes(
                context = context,
                trackId = trackId,
                title = normalized.fallbackTitleOnly.ifBlank { normalized.title },
                artist = normalized.artist
            )
        }

        RemoteMetadataFetchResult(
            syncedOrPlainLyrics = lyricsResult?.first,
            isSyncedLyrics = lyricsResult?.second == true,
            downloadedArtworkUri = artworkUri
        )
    }

    private fun fetchFromLrcLib(
        normalized: NormalizedTrackQuery,
        durationSec: Int
    ): Pair<String, Boolean>? {
        val coreTitle = normalized.fallbackTitleOnly.ifBlank { normalized.title }
        val allTitleCandidates = buildList {
            add(coreTitle)
            normalized.alternateTitle?.takeIf { it.isNotBlank() }?.let { add(it) }
            normalized.embeddedArtistTitlePairs.forEach { (_, t) ->
                if (t.isNotBlank()) add(t)
            }
            normalized.reversedSplitCandidate?.first?.takeIf { it.isNotBlank() }?.let { add(it) }
        }.distinct()
        val allArtistCandidates = buildList {
            if (normalized.artist.isNotBlank()) add(normalized.artist)
            normalized.embeddedArtistTitlePairs.forEach { (a, _) ->
                if (a.isNotBlank()) add(a)
            }
            normalized.reversedSplitCandidate?.second?.takeIf { it.isNotBlank() }?.let { add(it) }
        }.distinct()

        // 1. Exact endpoint saat artis dan durasi tersedia
        if (normalized.artist.isNotBlank() && durationSec > 5) {
            val getUrl = buildString {
                append("https://lrclib.net/api/get?track_name=")
                append(enc(coreTitle))
                append("&artist_name=")
                append(enc(normalized.artist))
                if (normalized.album.isNotBlank()) {
                    append("&album_name=")
                    append(enc(normalized.album))
                }
                append("&duration=")
                append(durationSec)
            }
            httpGetString(getUrl)
                ?.let { runCatching { JSONObject(it) }.getOrNull() }
                ?.let { extractLrcLibObject(it) }
                ?.let { return it }
        }

        // 2. Pencarian terstruktur track_name + artist_name
        if (normalized.artist.isNotBlank()) {
            val structuredUrl = buildString {
                append("https://lrclib.net/api/search?track_name=")
                append(enc(coreTitle))
                append("&artist_name=")
                append(enc(normalized.artist))
            }
            searchLrcLibArray(
                url = structuredUrl,
                expectedTitle = coreTitle,
                expectedArtist = normalized.artist,
                durationSec = durationSec,
                alternateTitles = allTitleCandidates,
                alternateArtists = allArtistCandidates
            )?.let { return it }
        }

        // 3. Jika judul lagu online berbentuk "Artis - Judul", cari pasangan artis+judul asli dari judul
        for ((splitArtist, splitTitle) in normalized.embeddedArtistTitlePairs) {
            val splitStructuredUrl = buildString {
                append("https://lrclib.net/api/search?track_name=")
                append(enc(splitTitle))
                append("&artist_name=")
                append(enc(splitArtist))
            }
            searchLrcLibArray(
                url = splitStructuredUrl,
                expectedTitle = splitTitle,
                expectedArtist = splitArtist,
                durationSec = durationSec,
                alternateTitles = allTitleCandidates,
                alternateArtists = allArtistCandidates
            )?.let { return it }

            val splitFreeQ = "$splitArtist $splitTitle".replace(Regex("""\s+"""), " ").trim()
            searchLrcLibArray(
                url = "https://lrclib.net/api/search?q=${enc(splitFreeQ)}",
                expectedTitle = splitTitle,
                expectedArtist = splitArtist,
                durationSec = durationSec,
                alternateTitles = allTitleCandidates,
                alternateArtists = allArtistCandidates
            )?.let { return it }
        }

        // 4. Pencarian bebas gabungan artis + judul (tanpa tanda hubung yang mempersempit hasil)
        val combinedQ = listOf(normalized.artist, coreTitle)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .replace(Regex("""\s[-–—|/]+\s"""), " ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
        if (combinedQ.isNotBlank()) {
            searchLrcLibArray(
                url = "https://lrclib.net/api/search?q=${enc(combinedQ)}",
                expectedTitle = coreTitle,
                expectedArtist = normalized.artist,
                durationSec = durationSec,
                alternateTitles = allTitleCandidates,
                alternateArtists = allArtistCandidates
            )?.let { return it }
        }

        // 5. Fallback judul saja (sangat penting saat artist di Audius/Archive adalah nama pengunggah)
        val cleanCoreForQ = coreTitle
            .replace(Regex("""\s[-–—|/]+\s"""), " ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
        if (cleanCoreForQ.isNotBlank() && !cleanCoreForQ.equals(combinedQ, ignoreCase = true)) {
            searchLrcLibArray(
                url = "https://lrclib.net/api/search?q=${enc(cleanCoreForQ)}",
                expectedTitle = coreTitle,
                expectedArtist = normalized.artist,
                durationSec = durationSec,
                alternateTitles = allTitleCandidates,
                alternateArtists = allArtistCandidates
            )?.let { return it }
        }

        // 6. Fallback judul alternatif dalam tanda kurung (mis. "夜に駆ける (Yoru ni Kakeru)")
        normalized.alternateTitle?.takeIf { it.isNotBlank() }?.let { altTitle ->
            if (normalized.artist.isNotBlank()) {
                val altQ = "${normalized.artist} $altTitle".trim()
                searchLrcLibArray(
                    url = "https://lrclib.net/api/search?q=${enc(altQ)}",
                    expectedTitle = altTitle,
                    expectedArtist = normalized.artist,
                    durationSec = durationSec,
                    alternateTitles = allTitleCandidates,
                    alternateArtists = allArtistCandidates
                )?.let { return it }
            }
            searchLrcLibArray(
                url = "https://lrclib.net/api/search?q=${enc(altTitle)}",
                expectedTitle = altTitle,
                expectedArtist = allArtistCandidates.firstOrNull { !it.equals(normalized.artist, ignoreCase = true) }
                    ?: normalized.artist,
                durationSec = durationSec,
                alternateTitles = allTitleCandidates,
                alternateArtists = allArtistCandidates
            )?.let { return it }
        }

        // 7. Fallback urutan terbalik ("Judul - Artis")
        normalized.reversedSplitCandidate?.let { (revTitle, revArtist) ->
            if (revTitle.isNotBlank()) {
                val revQ = listOf(revArtist, revTitle).filter { it.isNotBlank() }.joinToString(" ")
                searchLrcLibArray(
                    url = "https://lrclib.net/api/search?q=${enc(revQ)}",
                    expectedTitle = revTitle,
                    expectedArtist = revArtist,
                    durationSec = durationSec,
                    alternateTitles = allTitleCandidates,
                    alternateArtists = allArtistCandidates
                )?.let { return it }
            }
        }

        return null
    }

    internal fun pickBestLrcLibCandidateFromJson(
        rawJsonArray: String,
        expectedTitle: String,
        expectedArtist: String,
        durationSec: Int,
        alternateTitles: List<String> = emptyList(),
        alternateArtists: List<String> = emptyList()
    ): Pair<String, Boolean>? {
        val arr = runCatching {
            kotlinx.serialization.json.Json.parseToJsonElement(rawJsonArray) as? kotlinx.serialization.json.JsonArray
        }.getOrNull() ?: return null

        val titleForms = buildList {
            add(expectedTitle)
            addAll(alternateTitles)
        }.flatMap { t ->
            val stripped = cleanTitleTerm(t, stripAllBrackets = true)
            val rom = LyricsRomanizer.romanize(stripped.ifBlank { t })
            listOfNotNull(t, stripped.takeIf { it.isNotBlank() }, rom)
        }.map { it.trim() }.filter { it.isNotBlank() }.distinct()

        val artistForms = buildList {
            if (expectedArtist.isNotBlank()) add(expectedArtist)
            addAll(alternateArtists)
        }.flatMap { a ->
            val rom = LyricsRomanizer.romanize(a)
            listOfNotNull(a, rom)
        }.map { it.trim() }.filter { it.isNotBlank() }.distinct()

        var bestPair: Pair<String, Boolean>? = null
        var bestScore = Int.MIN_VALUE

        for (elem in arr) {
            val obj = elem as? kotlinx.serialization.json.JsonObject ?: continue
            val candidateLyrics = extractLrcLibJsonObject(obj) ?: continue
            val candTitle = obj.str("trackName") ?: obj.str("name").orEmpty()
            val candArtist = obj.str("artistName").orEmpty()
            val candDuration = obj.dbl("duration")?.toInt() ?: 0

            val candTitleClean = cleanTitleTerm(candTitle, stripAllBrackets = true)
            val candTitleForms = listOfNotNull(
                candTitle,
                candTitleClean.takeIf { it.isNotBlank() },
                LyricsRomanizer.romanize(candTitleClean.ifBlank { candTitle })
            ).distinct()
            val candArtistForms = listOfNotNull(
                candArtist,
                LyricsRomanizer.romanize(candArtist)
            ).distinct()

            var effectiveTitleMatch = -1
            for (expT in titleForms) {
                for (candT in candTitleForms) {
                    val f = LibrarySearchAndM3u.fuzzyMatchScore(expT, candT)
                    val o = titleTokenOverlapScore(expT, candT)
                    effectiveTitleMatch = maxOf(effectiveTitleMatch, f, o)
                }
            }

            var artistMatch = -1
            if (artistForms.isNotEmpty()) {
                for (expA in artistForms) {
                    for (candA in candArtistForms) {
                        val s = LibrarySearchAndM3u.fuzzyMatchScore(expA, candA)
                        if (s > artistMatch) artistMatch = s
                    }
                }
            }

            if (effectiveTitleMatch < 0 && artistMatch < 70) continue

            val durationBonus = if (durationSec > 5 && candDuration > 0) {
                val diff = abs(candDuration - durationSec)
                when {
                    diff <= 3 -> 22
                    diff <= 10 -> 12
                    diff > 45 -> -20
                    else -> 0
                }
            } else 0

            val syncedBonus = if (candidateLyrics.second) 28 else 0
            val titleWeight = if (effectiveTitleMatch >= 0) effectiveTitleMatch * 2 else 20
            val artistWeight = if (artistMatch >= 0) artistMatch + 18 else 0
            val score = titleWeight + artistWeight + durationBonus + syncedBonus

            if (score > bestScore) {
                bestScore = score
                bestPair = candidateLyrics
            }
        }

        if (bestPair != null && bestScore >= 25) return bestPair

        val expectedNorms = titleForms
            .map { it.lowercase().replace(Regex("""[^\p{L}\p{N}]"""), "") }
            .filter { it.isNotEmpty() }
        for (elem in arr) {
            val obj = elem as? kotlinx.serialization.json.JsonObject ?: continue
            val candidateLyrics = extractLrcLibJsonObject(obj) ?: continue
            val rawCandTitle = obj.str("trackName") ?: obj.str("name").orEmpty()
            val candNorms = listOfNotNull(rawCandTitle, LyricsRomanizer.romanize(rawCandTitle))
                .map { it.lowercase().replace(Regex("""[^\p{L}\p{N}]"""), "") }
                .filter { it.isNotEmpty() }
            if (expectedNorms.any { exp ->
                    candNorms.any { cand -> cand.contains(exp) || exp.contains(cand) }
                }
            ) {
                return candidateLyrics
            }
        }
        return null
    }

    private fun extractLrcLibJsonObject(obj: kotlinx.serialization.json.JsonObject): Pair<String, Boolean>? {
        val synced = obj.str("syncedLyrics")?.takeIf { it.isNotBlank() }
        if (synced != null) return synced to true
        val plain = obj.str("plainLyrics")?.takeIf { it.isNotBlank() }
        if (plain != null) return plain to false
        return null
    }

    private fun kotlinx.serialization.json.JsonObject.str(key: String): String? {
        val prim = this[key] as? kotlinx.serialization.json.JsonPrimitive ?: return null
        return if (prim is kotlinx.serialization.json.JsonNull) null else prim.content
    }

    private fun kotlinx.serialization.json.JsonObject.dbl(key: String): Double? {
        val prim = this[key] as? kotlinx.serialization.json.JsonPrimitive ?: return null
        return if (prim is kotlinx.serialization.json.JsonNull) null else prim.content.toDoubleOrNull()
    }

    private fun searchLrcLibArray(
        url: String,
        expectedTitle: String,
        expectedArtist: String,
        durationSec: Int,
        alternateTitles: List<String> = emptyList(),
        alternateArtists: List<String> = emptyList()
    ): Pair<String, Boolean>? {
        val body = httpGetString(url) ?: return null
        return pickBestLrcLibCandidateFromJson(
            rawJsonArray = body,
            expectedTitle = expectedTitle,
            expectedArtist = expectedArtist,
            durationSec = durationSec,
            alternateTitles = alternateTitles,
            alternateArtists = alternateArtists
        )
    }

    private fun titleTokenOverlapScore(expected: String, candidate: String): Int {
        val stopWords = setOf(
            "the", "a", "an", "of", "in", "on", "at", "ver", "version",
            "live", "remix", "cover", "acoustic", "edit", "feat", "ft"
        )
        val expTokens = expected.lowercase()
            .split(Regex("""[\s\-_•.,()/\\\[\]:;'"!?]+"""))
            .filter { it.length >= 2 && it !in stopWords }
            .toSet()
        val candTokens = candidate.lowercase()
            .split(Regex("""[\s\-_•.,()/\\\[\]:;'"!?]+"""))
            .filter { it.length >= 2 && it !in stopWords }
            .toSet()
        if (expTokens.isEmpty() || candTokens.isEmpty()) return -1
        val overlap = expTokens.count { it in candTokens }
        if (overlap == 0) return -1
        val ratio = overlap.toFloat() / minOf(expTokens.size, candTokens.size).toFloat()
        return if (ratio >= 0.5f) (35 + (ratio * 40).toInt()) else -1
    }

    private fun extractLrcLibObject(obj: JSONObject): Pair<String, Boolean>? {
        val synced = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
        if (synced != null) return synced to true
        val plain = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
        if (plain != null) return plain to false
        return null
    }

    private fun fetchCoverFromItunes(
        context: Context,
        trackId: Long,
        title: String,
        artist: String
    ): String? {
        val term = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" ")
        val url = "https://itunes.apple.com/search?term=${enc(term)}&media=music&entity=song&limit=5"
        val json = httpGetString(url)?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return null
        val results = json.optJSONArray("results") ?: return null
        if (results.length() == 0) return null

        var chosenArtUrl: String? = null
        var bestScore = Int.MIN_VALUE
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val art = item.optString("artworkUrl100").takeIf { it.isNotBlank() } ?: continue
            val itemTitle = item.optString("trackName", "")
            val itemArtist = item.optString("artistName", "")
            val score = LibrarySearchAndM3u.fuzzyMatchScore(title, itemTitle) * 2 +
                if (artist.isNotBlank()) LibrarySearchAndM3u.fuzzyMatchScore(artist, itemArtist) else 0
            if (score > bestScore) {
                bestScore = score
                chosenArtUrl = art
            }
        }
        val art100 = chosenArtUrl ?: results.optJSONObject(0)?.optString("artworkUrl100")
            ?.takeIf { it.isNotBlank() } ?: return null
        val hiResArtUrl = art100.replace("100x100bb", "600x600bb")

        return runCatching {
            val conn = (URL(hiResArtUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                setRequestProperty("User-Agent", "Kyoutify-Android/1.0")
            }
            if (conn.responseCode in 200..299) {
                val dir = File(context.filesDir, "covers").apply { mkdirs() }
                val target = File(dir, "cover_$trackId.jpg")
                conn.inputStream.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                conn.disconnect()
                Uri.fromFile(target).toString()
            } else {
                conn.disconnect()
                null
            }
        }.getOrNull()
    }

    private fun httpGetString(urlString: String): String? {
        return runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10_000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Kyoutify/1.0 (https://kyoutify.app)")
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
