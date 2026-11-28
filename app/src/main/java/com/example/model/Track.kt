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
    val lastPlayedAt: Long = 0L
)

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}
