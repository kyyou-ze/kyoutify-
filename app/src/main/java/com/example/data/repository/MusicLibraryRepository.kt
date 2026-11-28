package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.local.FavoriteTrackEntity
import com.example.data.local.ImportedTrackEntity
import com.example.data.local.KyoutifyDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.TrackLyricsEntity
import com.example.data.local.TrackMetadataOverrideEntity
import com.example.data.local.TrackPlayStatsEntity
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
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupPlaylist(
    val name: String,
    val description: String,
    val trackContentUris: List<String>
)

@Serializable
data class BackupLyric(
    val trackContentUri: String,
    val rawLrc: String
)

@Serializable
data class BackupMetadataOverride(
    val trackContentUri: String,
    val title: String,
    val artist: String,
    val album: String
)

@Serializable
data class KyoutifyBackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val playlists: List<BackupPlaylist> = emptyList(),
    val favoriteContentUris: List<String> = emptyList(),
    val lyrics: List<BackupLyric> = emptyList(),
    val metadataOverrides: List<BackupMetadataOverride> = emptyList()
)

data class ListeningStatsSummary(
    val totalPlays: Int = 0,
    val totalMinutes: Long = 0L,
    val topArtist: String? = null,
    val mostPlayedTracks: List<Track> = emptyList(),
    val recentlyPlayedTracks: List<Track> = emptyList()
)

class MusicLibraryRepository(
    private val context: Context,
    private val dao: KyoutifyDao
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val _deviceTracks = MutableStateFlow<List<Track>>(emptyList())
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    val allTracks: Flow<List<Track>> = combine(
        _deviceTracks,
        dao.observeImportedTracks(),
        dao.observeAllMetadataOverrides(),
        dao.observePlayStats()
    ) { mediaStoreTracks, imported, overrides, stats ->
        val overrideMap = overrides.associateBy { it.trackId }
        val statsMap = stats.associateBy { it.trackId }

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
                folderName = "File Impor",
                dateAdded = entity.addedAt,
                isImported = true
            )
        }

        (importedMapped + mediaStoreTracks)
            .distinctBy { it.contentUri }
            .map { track ->
                val ov = overrideMap[track.id]
                val st = statsMap[track.id]
                track.copy(
                    title = ov?.customTitle?.takeIf { it.isNotBlank() } ?: track.title,
                    artist = ov?.customArtist?.takeIf { it.isNotBlank() } ?: track.artist,
                    album = ov?.customAlbum?.takeIf { it.isNotBlank() } ?: track.album,
                    artworkUri = ov?.customArtworkUri?.takeIf { it.isNotBlank() } ?: track.artworkUri,
                    playCount = st?.playCount ?: 0,
                    lastPlayedAt = st?.lastPlayedAt ?: 0L
                )
            }
    }

    val favoriteTrackIds: Flow<Set<Long>> = dao.observeFavoriteTrackIds()
        .combine(MutableStateFlow(Unit)) { ids, _ -> ids.toSet() }

    val trackIdsWithLyrics: Flow<Set<Long>> = dao.observeTrackIdsWithLyrics()
        .combine(MutableStateFlow(Unit)) { ids, _ -> ids.toSet() }

    val listeningStatsSummary: Flow<ListeningStatsSummary> = combine(
        allTracks,
        dao.observePlayStats()
    ) { tracks, stats ->
        val trackMap = tracks.associateBy { it.id }
        val totalPlays = stats.sumOf { it.playCount }
        val totalMinutes = stats.sumOf { it.totalListenMs } / 60_000L
        val mostPlayed = stats
            .filter { it.playCount > 0 }
            .sortedByDescending { it.playCount }
            .mapNotNull { trackMap[it.trackId] }
            .take(20)
        val recentlyPlayed = stats
            .filter { it.lastPlayedAt > 0L }
            .sortedByDescending { it.lastPlayedAt }
            .mapNotNull { trackMap[it.trackId] }
            .take(20)
        val topArtist = mostPlayed
            .groupBy { it.artist }
            .maxByOrNull { (_, list) -> list.sumOf { it.playCount } }
            ?.key

        ListeningStatsSummary(
            totalPlays = totalPlays,
            totalMinutes = totalMinutes,
            topArtist = topArtist,
            mostPlayedTracks = mostPlayed,
            recentlyPlayedTracks = recentlyPlayed
        )
    }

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
            val projectionList = mutableListOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATE_ADDED,
                MediaStore.Audio.Media.DATA
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                projectionList.add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 5000"
            val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projectionList.toTypedArray(),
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
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1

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
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null

                    val folderName = extractFolderName(relPath, filePath)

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
                            folderName = folderName,
                            dateAdded = dateAdded,
                            isImported = false
                        )
                    )
                }
            }
            _deviceTracks.value = scanned
        } catch (_: SecurityException) {
            // Permission not granted yet
        } catch (_: Exception) {
            // Graceful fallback
        } finally {
            _isScanning.value = false
        }
    }

    private fun extractFolderName(relPath: String?, filePath: String?): String {
        val fromRel = relPath
            ?.trimEnd('/')
            ?.substringAfterLast('/')
            ?.takeIf { it.isNotBlank() }
        if (fromRel != null) return fromRel

        val fromFile = filePath
            ?.let { File(it).parentFile?.name }
            ?.takeIf { it.isNotBlank() }
        return fromFile ?: "Penyimpanan"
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

    suspend fun saveTrackMetadataOverride(
        trackId: Long,
        title: String,
        artist: String,
        album: String,
        pickedImageUri: Uri?,
        existingCustomArtworkUri: String?
    ) = withContext(Dispatchers.IO) {
        val persistedArtUri = if (pickedImageUri != null) {
            copyCoverToAppStorage(trackId, pickedImageUri)
        } else {
            existingCustomArtworkUri
        }
        dao.saveMetadataOverride(
            TrackMetadataOverrideEntity(
                trackId = trackId,
                customTitle = title.trim(),
                customArtist = artist.trim(),
                customAlbum = album.trim(),
                customArtworkUri = persistedArtUri
            )
        )
    }

    private fun copyCoverToAppStorage(trackId: Long, sourceUri: Uri): String? {
        return runCatching {
            val dir = File(context.filesDir, "covers").apply { mkdirs() }
            val target = File(dir, "cover_$trackId.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(target).toString()
        }.getOrNull()
    }

    suspend fun recordTrackPlayed(trackId: Long) = withContext(Dispatchers.IO) {
        val existing = dao.getPlayStatsForTrack(trackId)
        dao.upsertPlayStats(
            TrackPlayStatsEntity(
                trackId = trackId,
                playCount = (existing?.playCount ?: 0) + 1,
                totalListenMs = existing?.totalListenMs ?: 0L,
                lastPlayedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun addListeningDuration(trackId: Long, deltaMs: Long) = withContext(Dispatchers.IO) {
        if (deltaMs <= 0L) return@withContext
        val existing = dao.getPlayStatsForTrack(trackId)
        dao.upsertPlayStats(
            TrackPlayStatsEntity(
                trackId = trackId,
                playCount = existing?.playCount ?: 1,
                totalListenMs = (existing?.totalListenMs ?: 0L) + deltaMs,
                lastPlayedAt = existing?.lastPlayedAt ?: System.currentTimeMillis()
            )
        )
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
        dao.getLyricsSync(track.id)?.let { saved ->
            if (saved.rawLrc.isNotBlank()) {
                return@withContext LrcParser.parse(saved.rawLrc, LyricsSource.USER_SAVED)
            }
        }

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

    suspend fun exportBackupToUri(uri: Uri, currentTracks: List<Track>): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val uriById = currentTracks.associate { it.id to it.contentUri }
            val playlistsSnapshot = dao.getPlaylistsSnapshot()
            val crossRefs = dao.getAllPlaylistTracksSnapshot().groupBy { it.playlistId }
            val favs = dao.getFavoriteIdsSnapshot().mapNotNull { uriById[it] }
            val lyrics = dao.getAllLyricsSnapshot().mapNotNull { l ->
                uriById[l.trackId]?.let { contentUri -> BackupLyric(contentUri, l.rawLrc) }
            }
            val overrides = dao.getAllMetadataOverridesSnapshot().mapNotNull { ov ->
                uriById[ov.trackId]?.let { contentUri ->
                    BackupMetadataOverride(contentUri, ov.customTitle, ov.customArtist, ov.customAlbum)
                }
            }

            val payload = KyoutifyBackupPayload(
                playlists = playlistsSnapshot.map { pl ->
                    BackupPlaylist(
                        name = pl.name,
                        description = pl.description,
                        trackContentUris = crossRefs[pl.id].orEmpty().mapNotNull { uriById[it.trackId] }
                    )
                },
                favoriteContentUris = favs,
                lyrics = lyrics,
                metadataOverrides = overrides
            )
            val jsonString = json.encodeToString(payload)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                writer.write(jsonString)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun importBackupFromUri(uri: Uri, currentTracks: List<Track>): Int = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                it.readText()
            } ?: return@withContext 0
            val payload = json.decodeFromString<KyoutifyBackupPayload>(text)
            val idByUri = currentTracks.associate { it.contentUri to it.id }

            var restoredItems = 0
            payload.playlists.forEach { bpl ->
                val newId = dao.insertPlaylist(PlaylistEntity(name = bpl.name, description = bpl.description))
                bpl.trackContentUris.forEachIndexed { idx, contentUri ->
                    idByUri[contentUri]?.let { trackId ->
                        dao.addTrackToPlaylist(PlaylistTrackCrossRef(newId, trackId, idx))
                    }
                }
                restoredItems++
            }
            payload.favoriteContentUris.forEach { contentUri ->
                idByUri[contentUri]?.let { trackId ->
                    dao.addFavorite(FavoriteTrackEntity(trackId))
                    restoredItems++
                }
            }
            payload.lyrics.forEach { bl ->
                idByUri[bl.trackContentUri]?.let { trackId ->
                    dao.saveLyrics(TrackLyricsEntity(trackId, bl.rawLrc))
                    restoredItems++
                }
            }
            payload.metadataOverrides.forEach { ov ->
                idByUri[ov.trackContentUri]?.let { trackId ->
                    dao.saveMetadataOverride(
                        TrackMetadataOverrideEntity(
                            trackId = trackId,
                            customTitle = ov.title,
                            customArtist = ov.artist,
                            customAlbum = ov.album
                        )
                    )
                    restoredItems++
                }
            }
            restoredItems
        }.getOrDefault(0)
    }
}
