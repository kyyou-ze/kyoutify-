package com.example.data.repository

import com.example.model.OnlineTrack
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class OnlineBrowseResult(
    val items: List<OnlineTrack>,
    val total: Int,
    val page: Int
)

enum class OnlineSort(val value: String) {
    RELEVANT(""),
    POPULAR("downloads desc"),
    TERBARU("publicdate desc")
}

/**
 * Katalog lagu streaming dari Internet Archive.
 *
 * Tidak memerlukan API key, tidak ada kuota harian, dan aplikasi tidak membatasi
 * jumlah halaman yang bisa dimuat. Semua lagu berasal dari koleksi publik/CC.
 */
object OnlineMusicRepository {

    const val PAGE_SIZE = 24

    private val indonesianGenreAliases = mapOf(
        "klasik" to "classical",
        "orkestra" to "orchestra",
        "akustik" to "acoustic",
        "musik tidur" to "sleep ambient",
        "relaksasi" to "ambient",
        "fokus" to "instrumental",
        "semangat" to "upbeat"
    )

    suspend fun browse(
        searchTerm: String,
        page: Int,
        sort: OnlineSort = OnlineSort.POPULAR
    ): OnlineBrowseResult = withContext(Dispatchers.IO) {
        val safePage = page.coerceAtLeast(1)
        val rawTerm = searchTerm.trim()
        val mappedTerm = indonesianGenreAliases[rawTerm.lowercase()] ?: rawTerm
        val sanitized = mappedTerm
            .replace(Regex("""["\\()\[\]{}:*~?!]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val query = if (sanitized.isEmpty()) {
            "mediatype:audio AND (collection:audio_music OR collection:netlabels OR collection:etree)"
        } else {
            val words = sanitized
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() && it.uppercase() !in setOf("AND", "OR", "NOT") }
            val termExpr = if (words.size <= 1) {
                val w = words.firstOrNull().orEmpty()
                "title:(\"$w\")^6 OR title:($w*)^4 OR creator:(\"$w\")^4 OR creator:($w*)^3 OR subject:($w)^2"
            } else {
                val phrase = words.joinToString(" ")
                val allInTitleOrCreator = words.joinToString(" AND ") { w ->
                    "(title:($w) OR creator:($w) OR subject:($w))"
                }
                val allInTitle = words.joinToString(" AND ") { "title:($it)" }
                val allInCreator = words.joinToString(" AND ") { "creator:($it)" }
                "title:(\"$phrase\")^7 OR ($allInTitle)^5 OR ($allInCreator)^4 OR ($allInTitleOrCreator)^2"
            }
            "mediatype:audio AND NOT mediatype:collection AND NOT collection:(librivoxaudio OR audio_bookspoetry OR oldtimeradio OR podcasts) AND ($termExpr)"
        }
        val url = buildString {
            append("https://archive.org/advancedsearch.php?q=").append(enc(query))
            append("&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=year")
            if (sort.value.isNotBlank()) {
                append("&sort[]=").append(enc(sort.value))
            }
            append("&rows=").append(PAGE_SIZE)
            append("&page=").append(safePage)
            append("&output=json")
        }
        val root = httpGetString(url)?.let { runCatching { JSONObject(it) }.getOrNull() }
            ?: return@withContext OnlineBrowseResult(emptyList(), 0, safePage)
        val response = root.optJSONObject("response")
            ?: return@withContext OnlineBrowseResult(emptyList(), 0, safePage)
        val docs = response.optJSONArray("docs") ?: JSONArray()
        val rawItems = (0 until docs.length()).mapNotNull { index ->
            val doc = docs.optJSONObject(index) ?: return@mapNotNull null
            val identifier = doc.optString("identifier").takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            OnlineTrack(
                identifier = identifier,
                title = doc.optString("title").takeIf { it.isNotBlank() }
                    ?: identifier.replace('_', ' '),
                artist = jsonText(doc.opt("creator")).ifBlank { "Internet Archive" },
                artworkUrl = "https://archive.org/services/img/$identifier"
            )
        }.distinctBy { it.identifier }

        val items = if (sanitized.isNotEmpty() && sort == OnlineSort.RELEVANT) {
            rawItems.sortedByDescending { item ->
                val titleMatch = LibrarySearchAndM3u.fuzzyMatchScore(sanitized, item.title)
                val artistMatch = LibrarySearchAndM3u.fuzzyMatchScore(sanitized, item.artist)
                val combinedMatch = LibrarySearchAndM3u.fuzzyMatchScore(sanitized, "${item.title} ${item.artist}")
                maxOf(
                    if (titleMatch >= 0) titleMatch + 30 else -1,
                    if (artistMatch >= 0) artistMatch + 20 else -1,
                    combinedMatch
                )
            }
        } else {
            rawItems
        }

        OnlineBrowseResult(
            items = items,
            total = response.optInt("numFound", items.size),
            page = safePage
        )
    }

    /** Ambil semua berkas audio yang bisa diputar dari satu item katalog. */
    suspend fun resolvePlayableFiles(track: OnlineTrack): List<OnlineTrack> =
        withContext(Dispatchers.IO) {
            val metadata = fetchMetadata(track.identifier) ?: return@withContext emptyList()
            val info = metadata.optJSONObject("metadata")
            val artist = jsonText(info?.opt("creator"))
                .ifBlank { jsonText(info?.opt("artist")) }
                .ifBlank { "Internet Archive" }
            val files = metadata.optJSONArray("files") ?: return@withContext emptyList()

            val playable = (0 until files.length()).mapNotNull { index ->
                val file = files.optJSONObject(index) ?: return@mapNotNull null
                val name = file.optString("name").takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val extension = name.substringAfterLast('.', "").lowercase()
                val preference = when (extension) {
                    "mp3" -> 0
                    "m4a", "aac" -> 1
                    "ogg", "oga", "opus" -> 2
                    "wav" -> 3
                    "flac" -> 4
                    else -> return@mapNotNull null
                }
                val durationSec = file.optString("length").toDoubleOrNull() ?: 0.0
                val encodedId = pathSegment(track.identifier)
                val encodedName = pathSegment(name)
                val downloadUrl = "https://archive.org/download/$encodedId/$encodedName"
                val displayName = file.optString("title").takeIf { it.isNotBlank() }
                    ?: name.substringBeforeLast('.').replace('_', ' ')
                OnlineTrack(
                    identifier = track.identifier,
                    title = displayName.ifBlank { track.title },
                    artist = artist,
                    artworkUrl = track.artworkUrl ?: "https://archive.org/services/img/${track.identifier}",
                    streamUrl = downloadUrl,
                    fileName = name,
                    durationMs = (durationSec * 1000L).toLong(),
                    bitrateKbps = file.optString("bitrate").toIntOrNull() ?: 0
                ) to preference
            }
                .sortedBy { it.second }
                .map { it.first }

            if (playable.isEmpty()) {
                emptyList()
            } else {
                // Utamakan berkas yang sama dengan pilihan pengguna, jika masih tersedia.
                if (track.fileName != null) {
                    val preferred = playable.filter { it.fileName == track.fileName }
                    preferred + playable.filterNot { it.fileName == track.fileName }
                } else {
                    playable
                }
            }
        }

    suspend fun resolveSingle(track: OnlineTrack): OnlineTrack? =
        resolvePlayableFiles(track).firstOrNull()

    private fun fetchMetadata(identifier: String): JSONObject? {
        val url = "https://archive.org/metadata/${enc(identifier)}"
        return httpGetString(url)?.let { runCatching { JSONObject(it) }.getOrNull() }
    }

    private fun jsonText(value: Any?): String = when (value) {
        is String -> value.trim()
        is JSONArray -> (0 until value.length()).mapNotNull { index ->
            value.optString(index).takeIf { it.isNotBlank() }
        }.joinToString(", ")
        else -> ""
    }

    private fun httpGetString(urlString: String): String? = runCatching {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 20_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Kyoutify-Android/1.0")
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun pathSegment(value: String): String =
        enc(value).replace("+", "%20").replace("%2F", "/")
}
