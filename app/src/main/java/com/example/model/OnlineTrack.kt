package com.example.model

/**
 * Representasi lagu dari katalog online Internet Archive.
 *
 * API archive.org tidak memerlukan API key dan tidak membatasi jumlah permintaan
 * harian, sehingga daftar dapat dimuat lebih lanjut tanpa batas buatan di aplikasi.
 */
data class OnlineTrack(
    val identifier: String,
    val title: String,
    val artist: String,
    val artworkUrl: String? = null,
    val streamUrl: String? = null,
    val fileName: String? = null,
    val durationMs: Long = 0L,
    val bitrateKbps: Int = 0,
    val sourceLabel: String = "Internet Archive"
) {
    /** ID negatif sangat jauh agar tidak bertabrakan dengan ID lagu lokal/import. */
    val id: Long
        get() {
            val itemHash = identifier.hashCode().toLong() and 0x7fff_ffffL
            val fileHash = (fileName?.hashCode() ?: 0).toLong() and 0xffffL
            return Long.MIN_VALUE + itemHash * 65_536L + fileHash
        }

    val isPlayable: Boolean get() = !streamUrl.isNullOrBlank()

    val detailUrl: String get() = "https://archive.org/details/$identifier"

    fun toTrack(): Track = Track(
        id = id,
        title = title,
        artist = artist.ifBlank { "Artis Tidak Diketahui" },
        album = "Lagu Online",
        albumId = -1L,
        durationMs = durationMs,
        contentUri = streamUrl.orEmpty(),
        artworkUri = artworkUrl,
        folderName = "Internet Archive",
        dateAdded = 0L,
        formatLabel = "Online",
        bitrateKbps = bitrateKbps,
        isOnline = true
    )
}
