package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.OnlineTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Mengunduh lagu dari hasil pencarian online ke Music/Kyoutify lalu mengembalikan
 * Uri MediaStore yang siap didaftarkan ke pustaka lokal.
 */
object OnlineTrackDownloader {

    data class Result(
        val uri: Uri?,
        val durationMs: Long,
        val error: String? = null
    )

    suspend fun download(
        context: Context,
        track: OnlineTrack,
        onProgress: (Float) -> Unit = {}
    ): Result = withContext(Dispatchers.IO) {
        runCatching {
            val playable = (if (!track.streamUrl.isNullOrBlank()) {
                track
            } else {
                OnlineMusicRepository.resolveSingle(track)?.takeIf { !it.streamUrl.isNullOrBlank() }
            }) ?: return@runCatching Result(
                null,
                track.durationMs,
                "Stream audio tidak tersedia"
            )
            val streamUrl = playable.streamUrl.orEmpty()

            val extension = extensionFor(playable, streamUrl)
            val mimeType = mimeFor(extension)
            val displayName = displayNameFor(track, extension)

            val temp = File(context.cacheDir, "kyoutify_dl_${System.currentTimeMillis()}.$extension")
            val connection = (URL(streamUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 25_000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Kyoutify-Android/1.0")
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    return@runCatching Result(null, track.durationMs, "Gagal mengunduh (HTTP $code)")
                }
                val totalBytes = connection.contentLength
                var written = 0L
                connection.inputStream.use { input ->
                    FileOutputStream(temp).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            written += read
                            if (totalBytes > 0) {
                                onProgress((written.toFloat() / totalBytes).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                if (written <= 0L) {
                    return@runCatching Result(null, track.durationMs, "File unduhan kosong")
                }
            } finally {
                connection.disconnect()
            }

            val durationMs = readDuration(temp).takeIf { it > 0L } ?: playable.durationMs
            val uri = saveToMusicFolder(context, temp, displayName, mimeType)
                ?: return@runCatching Result(null, durationMs, "Gagal menyimpan ke Music/Kyoutify")
            temp.delete()
            Result(uri = uri, durationMs = durationMs)
        }.getOrElse { error ->
            Result(null, track.durationMs, error.message ?: "Gagal mengunduh lagu")
        }
    }

    private fun saveToMusicFolder(
        context: Context,
        source: File,
        displayName: String,
        mimeType: String
    ): Uri? = runCatching {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(
                    MediaStore.Audio.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_MUSIC}/Kyoutify"
                )
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching null
            val output = resolver.openOutputStream(uri) ?: return@runCatching null
            output.use { source.inputStream().use { input -> input.copyTo(it) } }
            values.clear()
            values.put(MediaStore.Audio.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                "Kyoutify"
            ).apply { mkdirs() }
            val target = File(dir, displayName)
            source.copyTo(target, overwrite = true)
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DATA, target.absolutePath)
                put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
            }
            resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: Uri.fromFile(target)
        }
    }.getOrNull()

    private fun readDuration(file: File): Long = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            retriever.release()
        }
    }.getOrDefault(0L)

    private fun extensionFor(track: OnlineTrack, streamUrl: String): String {
        val fromName = track.fileName?.substringAfterLast('.', "")?.lowercase()
        val fromUrl = streamUrl.substringBefore('?').substringAfterLast('.', "").lowercase()
        return when (fromName?.takeIf { it.length in 2..5 } ?: fromUrl.takeIf { it.length in 2..5 }) {
            "m4a", "mp4", "aac" -> "m4a"
            "ogg", "oga", "opus" -> "ogg"
            "webm" -> "webm"
            "flac" -> "flac"
            "wav" -> "wav"
            else -> "mp3"
        }
    }

    private fun mimeFor(extension: String): String = when (extension) {
        "m4a" -> "audio/mp4"
        "ogg", "oga", "opus" -> "audio/ogg"
        "webm" -> "audio/webm"
        "flac" -> "audio/flac"
        "wav" -> "audio/wav"
        else -> "audio/mpeg"
    }

    private fun displayNameFor(track: OnlineTrack, extension: String): String {
        val artist = track.artist.trim().ifBlank { "Artis Tidak Diketahui" }
        val raw = "$artist - ${track.title.trim()}"
        val safe = raw.replace(Regex("""[\\/:*?"<>|\n\r]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(90)
        return "${safe.ifBlank { "Lagu Kyoutify" }}.$extension"
    }
}
