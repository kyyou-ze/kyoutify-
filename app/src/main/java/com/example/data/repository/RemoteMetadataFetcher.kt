package com.example.data.repository

import android.content.Context
import android.net.Uri
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class RemoteMetadataFetchResult(
    val syncedOrPlainLyrics: String? = null,
    val isSyncedLyrics: Boolean = false,
    val downloadedArtworkUri: String? = null
)

object RemoteMetadataFetcher {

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
        val cleanTitle = cleanQueryTerm(title)
        val cleanArtist = if (artist.contains("Tidak Diketahui", ignoreCase = true)) "" else cleanQueryTerm(artist)
        val cleanAlbum = if (album.contains("Tidak Diketahui", ignoreCase = true)) "" else cleanQueryTerm(album)

        var lyricsResult: Pair<String, Boolean>? = null
        var artworkUri: String? = null

        if (needLyrics && cleanTitle.isNotBlank()) {
            lyricsResult = fetchFromLrcLib(
                title = cleanTitle,
                artist = cleanArtist,
                album = cleanAlbum,
                durationSec = (durationMs / 1000L).toInt()
            )
        }

        if (needCover && cleanTitle.isNotBlank()) {
            artworkUri = fetchCoverFromItunes(
                context = context,
                trackId = trackId,
                title = cleanTitle,
                artist = cleanArtist
            )
        }

        RemoteMetadataFetchResult(
            syncedOrPlainLyrics = lyricsResult?.first,
            isSyncedLyrics = lyricsResult?.second == true,
            downloadedArtworkUri = artworkUri
        )
    }

    private fun fetchFromLrcLib(
        title: String,
        artist: String,
        album: String,
        durationSec: Int
    ): Pair<String, Boolean>? {
        if (artist.isNotBlank() && durationSec > 5) {
            val getUrl = buildString {
                append("https://lrclib.net/api/get?track_name=")
                append(enc(title))
                append("&artist_name=")
                append(enc(artist))
                if (album.isNotBlank()) {
                    append("&album_name=")
                    append(enc(album))
                }
                append("&duration=")
                append(durationSec)
            }
            val direct = httpGetString(getUrl)?.let { body ->
                runCatching { JSONObject(body) }.getOrNull()
            }
            if (direct != null) {
                extractLrcLibObject(direct)?.let { return it }
            }
        }

        val searchQuery = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" ")
        val searchUrl = "https://lrclib.net/api/search?q=${enc(searchQuery)}"
        val arr = httpGetString(searchUrl)?.let { body ->
            runCatching { JSONArray(body) }.getOrNull()
        } ?: return null

        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val synced = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
            if (synced != null) return synced to true
        }
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val plain = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
            if (plain != null) return plain to false
        }
        return null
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
        val url = "https://itunes.apple.com/search?term=${enc(term)}&entity=song&limit=3"
        val json = httpGetString(url)?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return null
        val results = json.optJSONArray("results") ?: return null
        if (results.length() == 0) return null

        val art100 = results.optJSONObject(0)?.optString("artworkUrl100")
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
                connectTimeout = 5000
                readTimeout = 7000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Kyoutify-Android/1.0")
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

    private fun cleanQueryTerm(raw: String): String {
        return raw
            .replace(Regex("""\s*[\[(].*?[\])]"""), "")
            .replace(Regex("""\.(mp3|flac|m4a|wav|ogg|opus)$""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
