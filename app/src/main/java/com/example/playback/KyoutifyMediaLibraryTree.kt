package com.example.playback

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.example.R
import com.example.data.repository.MusicLibraryRepository
import com.example.model.Track
import com.google.common.collect.ImmutableList
import kotlinx.coroutines.flow.first

/** Pohon katalog lokal untuk Android Auto / Android Automotive lewat MediaLibraryService. */
object KyoutifyMediaLibraryTree {
    const val ROOT_ID = "kyoutify_root"
    const val CAT_SONGS = "kyoutify_songs"
    const val CAT_FAVORITES = "kyoutify_favorites"
    const val CAT_RECENT = "kyoutify_recent"
    const val CAT_PLAYLISTS = "kyoutify_playlists"
    private const val PLAYLIST_PREFIX = "kyoutify_playlist:"

    fun rootItem(): MediaItem = browsable(
        id = ROOT_ID,
        title = "Kyoutify",
        subtitle = "Musikmu, suasanamu"
    )

    fun rootCategories(): ImmutableList<MediaItem> = ImmutableList.of(
        browsable(CAT_SONGS, "Semua Lagu", "Koleksi musik di perangkat"),
        browsable(CAT_FAVORITES, "Disukai", "Lagu favoritmu"),
        browsable(CAT_RECENT, "Terakhir Diputar", "Riwayat dengarkan terbaru"),
        browsable(CAT_PLAYLISTS, "Playlist", "Playlist yang kamu buat")
    )

    suspend fun children(
        parentId: String,
        page: Int,
        pageSize: Int,
        context: Context,
        repository: MusicLibraryRepository
    ): ImmutableList<MediaItem> {
        when (parentId) {
            ROOT_ID -> return rootCategories()
            CAT_SONGS -> {
                val tracks = repository.allTracks.first().sortedBy { it.title.lowercase() }
                return paginateTracks(tracks, page, pageSize, context, repository)
            }
            CAT_FAVORITES -> {
                val favs = repository.favoriteTrackIds.first()
                val tracks = repository.allTracks.first().filter { it.id in favs }
                return paginateTracks(tracks, page, pageSize, context, repository)
            }
            CAT_RECENT -> {
                val tracks = repository.listeningStatsSummary.first().recentlyPlayedTracks
                return paginateTracks(tracks, page, pageSize, context, repository)
            }
            CAT_PLAYLISTS -> {
                val items = repository.playlists.first().map { pl ->
                    browsable("$PLAYLIST_PREFIX${pl.id}", pl.name, "${pl.trackCount} lagu")
                }
                return slicePage(items, page, pageSize)
            }
        }
        if (parentId.startsWith(PLAYLIST_PREFIX)) {
            val playlistId = parentId.removePrefix(PLAYLIST_PREFIX).toLongOrNull() ?: return ImmutableList.of()
            val detail = repository.observePlaylistDetail(playlistId).first()
            return paginateTracks(detail?.tracks.orEmpty(), page, pageSize, context, repository)
        }
        return ImmutableList.of()
    }

    suspend fun findItem(
        mediaId: String,
        context: Context,
        repository: MusicLibraryRepository
    ): MediaItem? {
        if (mediaId == ROOT_ID) return rootItem()
        rootCategories().firstOrNull { it.mediaId == mediaId }?.let { return it }
        if (mediaId.startsWith(PLAYLIST_PREFIX)) {
            val pl = repository.playlists.first().firstOrNull { "$PLAYLIST_PREFIX${it.id}" == mediaId }
                ?: return null
            return browsable(mediaId, pl.name, "${pl.trackCount} lagu")
        }
        val trackId = mediaId.toLongOrNull() ?: return null
        val track = repository.allTracks.first().firstOrNull { it.id == trackId } ?: return null
        return track.toBrowseMediaItem(context)
    }

    suspend fun search(
        query: String,
        page: Int,
        pageSize: Int,
        context: Context,
        repository: MusicLibraryRepository
    ): ImmutableList<MediaItem> {
        val term = query.trim().lowercase()
        if (term.isBlank()) return ImmutableList.of()
        val tracks = repository.allTracks.first().filter { track ->
            track.title.contains(term, ignoreCase = true) ||
                track.artist.contains(term, ignoreCase = true) ||
                track.album.contains(term, ignoreCase = true)
        }.sortedBy { it.title.lowercase() }
        return paginateTracks(tracks, page, pageSize, context, repository)
    }

    private suspend fun paginateTracks(
        tracks: List<Track>,
        page: Int,
        pageSize: Int,
        context: Context,
        repository: MusicLibraryRepository
    ): ImmutableList<MediaItem> {
        val items = tracks.map { it.toBrowseMediaItem(context) }
        return slicePage(items, page, pageSize)
    }

    private fun <T> slicePage(items: List<T>, page: Int, pageSize: Int): ImmutableList<T> {
        val size = pageSize.coerceIn(1, 100)
        val start = page.coerceAtLeast(0) * size
        if (start >= items.size) return ImmutableList.of()
        return ImmutableList.copyOf(items.subList(start, minOf(start + size, items.size)))
    }

    private fun browsable(id: String, title: String, subtitle: String? = null): MediaItem {
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setFolderType(MediaMetadata.FOLDER_TYPE_NONE)
                    .build()
            )
            .build()
    }

    private fun Track.toBrowseMediaItem(context: Context): MediaItem {
        val defaultArtUri = Uri.parse("android.resource://${context.packageName}/${R.drawable.img_default_album_art}")
        val artUri = artworkUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) } ?: defaultArtUri
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(Uri.parse(contentUri))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setArtworkUri(artUri)
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .setExtras(Bundle().apply {
                        putBoolean(KyoutifyPlaybackService.EXTRA_IS_ONLINE, isOnline)
                    })
                    .build()
            )
            .build()
    }
}
