package com.example.model

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: String,
    val artworkUri: String?,
    val filePath: String? = null,
    val folderName: String = "Penyimpanan",
    val dateAdded: Long = 0L,
    val isImported: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val genre: String? = null,
    val formatLabel: String? = null,
    val sampleRateHz: Int = 0,
    val bitrateKbps: Int = 0,
    val bitDepth: Int = 0,
    val isHiRes: Boolean = false,
    val replayGainDb: Float? = null,
    val fileSizeBytes: Long = 0L,
    val moodTags: List<String> = emptyList(),
    val bookmarkPositionMs: Long = 0L,
    /** Penerbit / label rekaman atau kanal rilis lagu. */
    val publisher: String? = null,
    /** Pencipta / komposer lagu. */
    val composer: String? = null,
    /** Lagu yang dialirkan dari katalog online (bukan file perangkat). */
    val isOnline: Boolean = false
) {
    val isLongFormAudio: Boolean
        get() = durationMs >= 10 * 60_000L

    val compactAudioBadge: String?
        get() = when {
            formatLabel == null -> null
            isHiRes && sampleRateHz > 0 && bitDepth > 0 ->
                "Hi-Res $formatLabel • ${bitDepth}-bit/${sampleRateHz / 1000}kHz"
            isHiRes && sampleRateHz > 0 ->
                "Hi-Res $formatLabel • ${sampleRateHz / 1000}kHz"
            bitrateKbps > 0 -> "$formatLabel • ${bitrateKbps} kbps"
            sampleRateHz > 0 -> "$formatLabel • ${sampleRateHz / 1000}kHz"
            else -> formatLabel
        }
}

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
