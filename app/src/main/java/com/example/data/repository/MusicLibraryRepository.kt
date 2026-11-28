package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.local.FavoriteTrackEntity
import com.example.data.local.ImportedTrackEntity
import com.example.data.local.KyoutifyDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.TrackLyricsEntity
import com.example.model.LrcParser
import com.example.model.LyricsData
import com.example.model.LyricsSource
import com.example.model.PlaylistDetail
import com.example.model.PlaylistSummary
import com.example.model.Track
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

class MusicLibraryRepository(
    private val context: Context,
    private val dao: KyoutifyDao
) {
    private val _deviceTracks = MutableStateFlow<List<Track>>(emptyList())
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    val allTracks: Flow<List<Track>> = combine(
        _deviceTracks,
        dao.observeImportedTracks()
    ) { mediaStoreTracks, imported ->
        val importedMapped = imported.map { entity ->
            Track(
                id = entity.id,
                title = entity.title,
                artist = entity.artist,
                album = entity.album,
                albumId = -1L,
                durationMs = entity.durationMs,
                contentUri = entity.contentUri,
                artworkUri = null,
                filePath = null,
                dateAdded = entity.addedAt,
                isImported = true
            )
        }
        (importedMapped + mediaStoreTracks).distinctBy { it.contentUri }
    }

    val favoriteTrackIds: Flow<Set<Long>> = dao.observeFavoriteTrackIds()
        .combine(MutableStateFlow(Unit)) { ids, _ -> ids.toSet() }

    val trackIdsWithLyrics: Flow<Set<Long>> = dao.observeTrackIdsWithLyrics()
        .combine(MutableStateFlow(Unit)) { ids, _ -> ids.toSet() }

    val playlists: Flow<List<PlaylistSummary>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistTracks(),
        allTracks
    ) { playlistEntities, crossRefs, tracks ->
        val trackMap = tracks.associateBy { it.id }
        val refsByPlaylist = crossRefs.groupBy { it.playlistId }
        playlistEntities.map { pl ->
            val refs = refsByPlaylist[pl.id].orEmpty()
            val resolvedTracks = refs.mapNotNull { trackMap[it.trackId] }
            PlaylistSummary(
                id = pl.id,
                name = pl.name,
                description = pl.description,
                trackCount = resolvedTracks.size,
                totalDurationMs = resolvedTracks.sumOf { it.durationMs },
                coverArtworkUri = resolvedTracks.firstOrNull { it.artworkUri != null }?.artworkUri,
                createdAt = pl.createdAt
            )
        }
    }

    fun observePlaylistDetail(playlistId: Long): Flow<PlaylistDetail?> {
        return combine(
            dao.observePlaylists(),
            dao.observePlaylistTracks(playlistId),
            allTracks
        ) { playlists, refs, tracks ->
            val playlist = playlists.firstOrNull { it.id == playlistId } ?: return@combine null
            val trackMap = tracks.associateBy { it.id }
            PlaylistDetail(
                id = playlist.id,
                name = playlist.name,
                description = playlist.description,
                tracks = refs.mapNotNull { trackMap[it.trackId] }
            )
        }
    }

    suspend fun scanDeviceMusic() = withContext(Dispatchers.IO) {
        _isScanning.value = true
        try {
            val scanned = mutableListOf<Track>()
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATE_ADDED,
                MediaStore.Audio.Media.DATA
            )
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 5000"
            val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Tanpa Judul"
                    val rawArtist = cursor.getString(artistCol)
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") {
                        "Artis Tidak Diketahui"
                    } else {
                        rawArtist
                    }
                    val rawAlbum = cursor.getString(albumCol)
                    val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") {
                        "Album Tidak Diketahui"
                    } else {
                        rawAlbum
                    }
                    val albumId = cursor.getLong(albumIdCol)
                    val durationMs = cursor.getLong(durationCol)
                    val dateAdded = cursor.getLong(dateAddedCol)
                    val filePath = if (dataCol >= 0) cursor.getString(dataCol) else null

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    ).toString()
                    val artworkUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBaseUri, albumId).toString()
                    } else {
                        null
                    }

                    scanned.add(
                        Track(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            durationMs = durationMs,
                            contentUri = contentUri,
                            artworkUri = artworkUri,
                            filePath = filePath,
                            dateAdded = dateAdded,
                            isImported = false
                        )
                    )
                }
            }
            _deviceTracks.value = scanned
        } catch (_: SecurityException) {
            // Permission not yet granted; keep empty until user grants or imports via SAF
        } catch (_: Exception) {
            // Graceful fallback
        } finally {
            _isScanning.value = false
        }
    }

    suspend fun importAudioUris(uris: List<Uri>) = withContext(Dispatchers.IO) {
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val retriever = MediaMetadataRetriever()
            var title: String? = null
            var artist: String? = null
            var album: String? = null
            var durationMs = 0L

            runCatching {
                retriever.setDataSource(context, uri)
                title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
            }
            runCatching { retriever.release() }

            if (title.isNullOrBlank()) {
                title = resolveDisplayName(uri)?.substringBeforeLast('.') ?: "Lagu Impor"
            }

            val syntheticId = -kotlin.math.abs(uri.toString().hashCode().toLong()).coerceAtLeast(1L)
            dao.insertImportedTrack(
                ImportedTrackEntity(
                    id = syntheticId,
                    title = title ?: "Lagu Impor",
                    artist = artist?.takeIf { it.isNotBlank() } ?: "Artis Tidak Diketahui",
                    album = album?.takeIf { it.isNotBlank() } ?: "File Lokal",
                    durationMs = durationMs,
                    contentUri = uri.toString()
                )
            )
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
        }.getOrNull()
    }

    suspend fun toggleFavorite(trackId: Long, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.removeFavorite(trackId)
        } else {
            dao.addFavorite(FavoriteTrackEntity(trackId = trackId))
        }
    }

    suspend fun createPlaylist(name: String, description: String): Long {
        return dao.insertPlaylist(
            PlaylistEntity(
                name = name.trim(),
                description = description.trim()
            )
        )
    }

    suspend fun updatePlaylist(playlistId: Long, name: String, description: String) {
        dao.updatePlaylist(playlistId, name.trim(), description.trim())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        val nextPos = dao.getMaxTrackPosition(playlistId) + 1
        dao.addTrackToPlaylist(
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = trackId,
                position = nextPos
            )
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun reorderPlaylistTracks(playlistId: Long, orderedTrackIds: List<Long>) {
        dao.reorderPlaylistTracks(playlistId, orderedTrackIds)
    }

    suspend fun loadLyricsForTrack(track: Track): LyricsData = withContext(Dispatchers.IO) {
        // 1. Check user-saved / cached LRC in Room
        dao.getLyricsSync(track.id)?.let { saved ->
            if (saved.rawLrc.isNotBlank()) {
                return@withContext LrcParser.parse(saved.rawLrc, LyricsSource.USER_SAVED)
            }
        }

        // 2. Check sidecar .lrc file next to audio file if path is readable
        track.filePath?.let { path ->
            val lrcPath = path.substringBeforeLast('.') + ".lrc"
            val lrcFile = File(lrcPath)
            if (lrcFile.exists() && lrcFile.canRead()) {
                val content = runCatching { lrcFile.readText() }.getOrNull()
                if (!content.isNullOrBlank()) {
                    return@withContext LrcParser.parse(content, LyricsSource.LOCAL_SIDECAR)
                }
            }
        }

        LyricsData(source = LyricsSource.NONE)
    }

    suspend fun saveCustomLyrics(trackId: Long, rawLrc: String) {
        if (rawLrc.isBlank()) {
            dao.deleteLyrics(trackId)
        } else {
            dao.saveLyrics(TrackLyricsEntity(trackId = trackId, rawLrc = rawLrc.trim()))
        }
    }

    suspend fun importLrcFromUri(trackId: Long, uri: Uri): LyricsData = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
            it.readText()
        }.orEmpty()
        if (text.isNotBlank()) {
            dao.saveLyrics(TrackLyricsEntity(trackId = trackId, rawLrc = text.trim()))
            LrcParser.parse(text, LyricsSource.USER_SAVED)
        } else {
            LyricsData(source = LyricsSource.NONE)
        }
    }
}
