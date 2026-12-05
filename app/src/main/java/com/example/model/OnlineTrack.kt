package com.example.model

/**
 * Representasi lagu penuh dari katalog online terbuka (Musik Terkini, Audius & Internet Archive).
 * Tidak memerlukan API key dan memutar audio secara penuh (bukan pratinjau 30 detik).
 */
data class OnlineTrack(
    val identifier: String,
    val title: String,
    val artist: String,
    val publisher: String? = null,
    val artworkUrl: String? = null,
    val streamUrl: String? = null,
    val fileName: String? = null,
    val durationMs: Long = 0L,
    val bitrateKbps: Int = 0,
    val sourceLabel: String = "Lagu Penuh"
) {
    /** ID negatif sangat jauh agar tidak bertabrakan dengan ID lagu lokal/import. */
    val id: Long
        get() {
            val itemHash = identifier.hashCode().toLong() and 0x7fff_ffffL
            val fileHash = (fileName?.hashCode() ?: 0).toLong() and 0xffffL
            return Long.MIN_VALUE + itemHash * 65_536L + fileHash
        }

    val isPlayable: Boolean get() = !streamUrl.isNullOrBlank()

    val detailUrl: String
        get() = when {
            identifier.startsWith("yt:") -> "https://music.youtube.com/watch?v=${identifier.removePrefix("yt:")}"
            identifier.startsWith("audius:") -> "https://audius.co/tracks/${identifier.removePrefix("audius:")}"
            else -> "https://archive.org/details/$identifier"
        }

    fun toTrack(): Track = Track(
        id = id,
        title = title,
        artist = artist.ifBlank { "Artis Tidak Diketahui" },
        album = "Lagu Online",
        albumId = -1L,
        durationMs = durationMs,
        contentUri = streamUrl.orEmpty(),
        artworkUri = artworkUrl,
        folderName = when {
            identifier.startsWith("yt:") -> "Musik Terkini"
            identifier.startsWith("audius:") -> "Audius"
            else -> "Internet Archive"
        },
        dateAdded = 0L,
        formatLabel = "Online",
        bitrateKbps = bitrateKbps,
        publisher = publisher,
        isOnline = true
    )
}
