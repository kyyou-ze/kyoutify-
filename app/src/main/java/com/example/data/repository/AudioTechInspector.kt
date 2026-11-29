package com.example.data.repository

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import com.example.data.local.TrackAudioInfoEntity
import com.example.model.Track
import java.nio.charset.StandardCharsets

object AudioTechInspector {

    fun inspectTrack(context: Context, track: Track): TrackAudioInfoEntity? {
        val uri = runCatching { Uri.parse(track.contentUri) }.getOrNull() ?: return null

        var genre: String? = null
        var bitrateKbps = 0
        var sampleRateHz = 0
        var bitDepth = 0
        var mimeType: String? = null

        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?.trim()
                ?.takeIf { it.isNotBlank() && it != "<unknown>" }
            bitrateKbps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toIntOrNull()
                ?.let { it / 1000 }
                ?: 0
            mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                sampleRateHz = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                    ?.toIntOrNull() ?: 0
                bitDepth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)
                    ?.toIntOrNull() ?: 0
            }
        }
        runCatching { retriever.release() }

        val extractor = MediaExtractor()
        runCatching {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    mimeType = mime
                    if (sampleRateHz == 0 && format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRateHz = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (bitrateKbps == 0 && format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                        bitrateKbps = format.getInteger(MediaFormat.KEY_BIT_RATE) / 1000
                    }
                    if (bitDepth == 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                        format.containsKey(MediaFormat.KEY_PCM_ENCODING)
                    ) {
                        bitDepth = when (format.getInteger(MediaFormat.KEY_PCM_ENCODING)) {
                            android.media.AudioFormat.ENCODING_PCM_24BIT_PACKED -> 24
                            android.media.AudioFormat.ENCODING_PCM_32BIT,
                            android.media.AudioFormat.ENCODING_PCM_FLOAT -> 32
                            android.media.AudioFormat.ENCODING_PCM_8BIT -> 8
                            else -> 16
                        }
                    }
                    break
                }
            }
        }
        runCatching { extractor.release() }

        val formatLabel = resolveFormatLabel(mimeType, track.filePath ?: track.contentUri)
        val isLossless = formatLabel in setOf("FLAC", "WAV", "ALAC", "AIFF", "DSD")
        val isHiRes = (isLossless && (sampleRateHz >= 48_000 || bitDepth >= 24)) ||
            sampleRateHz > 48_000 ||
            bitDepth >= 24

        val replayGainDb = extractReplayGainDbFromHeader(context, uri)

        return TrackAudioInfoEntity(
            trackId = track.id,
            formatLabel = formatLabel,
            sampleRateHz = sampleRateHz,
            bitrateKbps = bitrateKbps,
            bitDepth = if (bitDepth == 0 && isLossless) 16 else bitDepth,
            isHiRes = isHiRes,
            genre = genre,
            replayGainDb = replayGainDb
        )
    }

    private fun resolveFormatLabel(mimeType: String?, pathOrUri: String): String {
        val m = mimeType?.lowercase().orEmpty()
        val ext = pathOrUri.substringAfterLast('.', "").lowercase()
        return when {
            m.contains("flac") || ext == "flac" -> "FLAC"
            m.contains("alac") || ext == "alac" -> "ALAC"
            m.contains("wav") || m.contains("raw") || ext == "wav" -> "WAV"
            m.contains("opus") || ext == "opus" -> "OPUS"
            m.contains("vorbis") || ext == "ogg" -> "OGG"
            m.contains("mp4a") || m.contains("aac") || ext in setOf("m4a", "aac") -> "AAC"
            m.contains("mpeg") || ext == "mp3" -> "MP3"
            else -> ext.uppercase().takeIf { it.length in 2..5 } ?: "AUDIO"
        }
    }

    /**
     * Scans the leading 96 KB metadata header for standard REPLAYGAIN_TRACK_GAIN
     * or R128_TRACK_GAIN tags embedded in ID3v2 / Vorbis / MP4 atoms.
     */
    private fun extractReplayGainDbFromHeader(context: Context, uri: Uri): Float? {
        return runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(96 * 1024)
                val read = stream.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            } ?: return null

            if (bytes.isEmpty()) return null
            val ascii = String(bytes, StandardCharsets.ISO_8859_1)

            val rgMatch = Regex(
                """REPLAYGAIN_TRACK_GAIN[\u0000:=\s]+([+-]?\d+(?:\.\d+)?)\s*(?:dB)?""",
                RegexOption.IGNORE_CASE
            ).find(ascii)
            if (rgMatch != null) {
                return rgMatch.groupValues[1].toFloatOrNull()?.coerceIn(-18f, 12f)
            }

            val r128Match = Regex(
                """R128_TRACK_GAIN[\u0000:=\s]+([+-]?\d+)""",
                RegexOption.IGNORE_CASE
            ).find(ascii)
            if (r128Match != null) {
                // Q7.8 fixed point dB + 5 dB LUFS offset (-23 -> -18 LUFS reference)
                val q78 = r128Match.groupValues[1].toFloatOrNull() ?: return null
                return ((q78 / 256f) + 5f).coerceIn(-18f, 12f)
            }
            null
        }.getOrNull()
    }
}
