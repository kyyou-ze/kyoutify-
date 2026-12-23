package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.local.DeviceAudioProfileEntity
import com.example.data.local.FavoriteTrackEntity
import com.example.data.local.ImportedTrackEntity
import com.example.data.local.KyoutifyDao
import com.example.data.local.MonthlyPlayStatsEntity
import com.example.data.local.PlaybackQueueEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.TrackAudioInfoEntity
import com.example.data.local.TrackBookmarkEntity
import com.example.data.local.TrackLyricsEntity
import com.example.data.local.TrackMetadataOverrideEntity
import com.example.data.local.TrackMoodTagEntity
import com.example.data.local.TrackPlayStatsEntity
import com.example.model.LrcParser
import com.example.model.LyricsData
import com.example.model.LyricsSource
import com.example.model.PlaylistDetail
import com.example.model.PlaylistSummary
import com.example.model.Track
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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
    val rawLrc: String,
    val syncOffsetMs: Long = 0L
)

@Serializable
data class BackupMetadataOverride(
    val trackContentUri: String,
    val title: String,
    val artist: String,
    val album: String,
    val customArtworkUri: String? = null
)

@Serializable
data class BackupMoodTag(
    val trackContentUri: String,
    val moodTag: String,
    val addedAt: Long = 0L
)

@Serializable
data class BackupBookmark(
    val trackContentUri: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = 0L
)

@Serializable
data class BackupPlayStat(
    val trackContentUri: String,
    val playCount: Int,
    val totalListenMs: Long,
    val lastPlayedAt: Long
)

@Serializable
data class BackupMonthlyPlayStat(
    val trackContentUri: String,
    val yearMonth: String,
    val playCount: Int,
    val totalListenMs: Long
)

@Serializable
data class BackupAudioInfo(
    val trackContentUri: String,
    val formatLabel: String,
    val sampleRateHz: Int,
    val bitrateKbps: Int,
    val bitDepth: Int,
    val isHiRes: Boolean,
    val genre: String? = null,
    val replayGainDb: Float? = null,
    val inspectedAt: Long = 0L
)

@Serializable
data class BackupDeviceAudioProfile(
    val outputType: String,
    val eqEnabled: Boolean,
    val presetName: String,
    val bandLevelsCsv: String,
    val stereoBalance: Float,
    val isMono: Boolean,
    val preampDb: Float,
    val bassBoostStrength: Int,
    val virtualizerStrength: Int,
    val autoLevelEnabled: Boolean
)

@Serializable
data class KyoutifyBackupPayload(
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val playlists: List<BackupPlaylist> = emptyList(),
    val favoriteContentUris: List<String> = emptyList(),
    val lyrics: List<BackupLyric> = emptyList(),
    val metadataOverrides: List<BackupMetadataOverride> = emptyList(),
    val moodTags: List<BackupMoodTag> = emptyList(),
    val bookmarks: List<BackupBookmark> = emptyList(),
    val playStats: List<BackupPlayStat> = emptyList(),
    val monthlyPlayStats: List<BackupMonthlyPlayStat> = emptyList(),
    val audioInfos: List<BackupAudioInfo> = emptyList(),
    val deviceAudioProfiles: List<BackupDeviceAudioProfile> = emptyList()
)

data class PlaybackQueueSnapshot(
    val contentUris: List<String>,
    val currentIndex: Int,
    val positionMs: Long,
    val shuffleEnabled: Boolean,
    val repeatMode: Int
)

data class ListeningStatsSummary(
    val totalPlays: Int = 0,
    val totalMinutes: Long = 0L,
    val topArtist: String? = null,
    val mostPlayedTracks: List<Track> = emptyList(),
    val recentlyPlayedTracks: List<Track> = emptyList()
)

data class MonthlyRecapSummary(
    val yearMonth: String = "",
    val monthDisplayLabel: String = "",
    val totalPlays: Int = 0,
    val totalMinutes: Long = 0L,
    val topArtist: String? = null,
    val topTracks: List<Track> = emptyList(),
    val paletteArtworkUris: List<String> = emptyList()
)

data class AutoFetchOutcome(
    val lyricsFound: Boolean,
    val isSyncedLyrics: Boolean,
    val artworkUpdated: Boolean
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

    private val _sidecarLyricIndex = MutableStateFlow<Map<Long, String>>(emptyMap())

    @Suppress("UNCHECKED_CAST")
    val allTracks: Flow<List<Track>> = combine(
        _deviceTracks,
        dao.observeImportedTracks(),
        dao.observeAllMetadataOverrides(),
        dao.observePlayStats(),
        dao.observeAllAudioInfo(),
        dao.observeAllMoodTags(),
        dao.observeAllBookmarks()
    ) { values ->
        val mediaStoreTracks = values[0] as List<Track>
        val imported = values[1] as List<ImportedTrackEntity>
        val overrides = values[2] as List<TrackMetadataOverrideEntity>
        val stats = values[3] as List<TrackPlayStatsEntity>
        val audioInfos = values[4] as List<TrackAudioInfoEntity>
        val moodTags = values[5] as List<TrackMoodTagEntity>
        val bookmarks = values[6] as List<TrackBookmarkEntity>

        val overrideMap = overrides.associateBy { it.trackId }
        val statsMap = stats.associateBy { it.trackId }
        val infoMap = audioInfos.associateBy { it.trackId }
        val moodMap = moodTags.groupBy({ it.trackId }, { it.moodTag })
        val bookmarkMap = bookmarks.associateBy { it.trackId }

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
                val info = infoMap[track.id]
                val bm = bookmarkMap[track.id]
                val fallbackFormat = info?.formatLabel
                    ?: track.filePath?.substringAfterLast('.', "")
                        ?.uppercase()?.takeIf { it.length in 2..5 }

                track.copy(
                    title = ov?.customTitle?.takeIf { it.isNotBlank() } ?: track.title,
                    artist = ov?.customArtist?.takeIf { it.isNotBlank() } ?: track.artist,
                    album = ov?.customAlbum?.takeIf { it.isNotBlank() } ?: track.album,
                    artworkUri = ov?.customArtworkUri?.takeIf { it.isNotBlank() } ?: track.artworkUri,
                    playCount = st?.playCount ?: 0,
                    lastPlayedAt = st?.lastPlayedAt ?: 0L,
                    genre = info?.genre,
                    formatLabel = fallbackFormat,
                    sampleRateHz = info?.sampleRateHz ?: 0,
                    bitrateKbps = info?.bitrateKbps ?: 0,
                    bitDepth = info?.bitDepth ?: 0,
                    isHiRes = info?.isHiRes ?: (fallbackFormat in setOf("FLAC", "WAV", "ALAC")),
                    replayGainDb = info?.replayGainDb,
                    moodTags = moodMap[track.id].orEmpty(),
                    bookmarkPositionMs = bm?.positionMs ?: 0L
                )
            }
    }

    val favoriteTrackIds: Flow<Set<Long>> = dao.observeFavoriteTrackIds()
        .map { it.toSet() }

    val trackIdsWithLyrics: Flow<Set<Long>> = combine(
        dao.observeTrackIdsWithLyrics(),
        _sidecarLyricIndex
    ) { dbIds, sidecars ->
        dbIds.toSet() + sidecars.keys
    }

    val lyricTextIndex: Flow<Map<Long, String>> = combine(
        dao.observeAllLyrics(),
        _sidecarLyricIndex
    ) { savedLyrics, sidecars ->
        val map = LinkedHashMap<Long, String>(sidecars)
        savedLyrics.forEach { entity ->
            val stripped = LrcParser.stripAllTimestamps(entity.rawLrc).lowercase()
            if (stripped.isNotBlank()) {
                map[entity.trackId] = stripped
            }
        }
        map
    }

    val allMoodTags: Flow<List<String>> = dao.observeAllMoodTags()
        .map { tags -> tags.map { it.moodTag }.distinct().sorted() }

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

    val monthlyRecapSummary: Flow<MonthlyRecapSummary> = combine(
        allTracks,
        dao.observeMonthlyPlayStats()
    ) { tracks, monthlyRows ->
        val ym = currentYearMonthKey()
        val label = formatMonthDisplayLabel(ym)
        val trackMap = tracks.associateBy { it.id }
        val thisMonth = monthlyRows.filter { it.yearMonth == ym }
        val totalPlays = thisMonth.sumOf { it.playCount }
        val totalMinutes = thisMonth.sumOf { it.totalListenMs } / 60_000L
        val ranked = thisMonth
            .sortedWith(compareByDescending<MonthlyPlayStatsEntity> { it.totalListenMs }.thenByDescending { it.playCount })
            .mapNotNull { trackMap[it.trackId] }
        val topArtist = thisMonth
            .mapNotNull { row -> trackMap[row.trackId]?.let { it.artist to row.totalListenMs.coerceAtLeast(1L) } }
            .groupBy({ it.first }, { it.second })
            .maxByOrNull { (_, durations) -> durations.sum() }
            ?.key
        val paletteArts = ranked.mapNotNull { it.artworkUri }.distinct().take(4)

        MonthlyRecapSummary(
            yearMonth = ym,
            monthDisplayLabel = label,
            totalPlays = totalPlays,
            totalMinutes = totalMinutes,
            topArtist = topArtist,
            topTracks = ranked.take(10),
            paletteArtworkUris = paletteArts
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
            val sidecarTexts = mutableMapOf<Long, String>()

            val projectionList = mutableListOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATE_ADDED,
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.COMPOSER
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
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val composerCol = cursor.getColumnIndex(MediaStore.Audio.Media.COMPOSER)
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
                    val fileSize = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    val composer = if (composerCol >= 0) {
                        cursor.getString(composerCol)?.trim()?.takeIf { it.isNotBlank() && it != "<unknown>" }
                    } else null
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

                    if (!filePath.isNullOrBlank()) {
                        val lrcFile = File(filePath.substringBeforeLast('.') + ".lrc")
                        if (lrcFile.exists() && lrcFile.canRead()) {
                            runCatching { lrcFile.readText() }.getOrNull()?.let { raw ->
                                val stripped = LrcParser.stripAllTimestamps(raw).lowercase()
                                if (stripped.isNotBlank()) {
                                    sidecarTexts[id] = stripped
                                }
                            }
                        }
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
                            isImported = false,
                            fileSizeBytes = fileSize,
                            composer = composer
                        )
                    )
                }
            }
            _sidecarLyricIndex.value = sidecarTexts
            _deviceTracks.value = scanned
        } catch (_: SecurityException) {
            // Permission not granted yet
        } catch (_: Exception) {
            // Graceful fallback
        } finally {
            _isScanning.value = false
        }
    }

    suspend fun inspectTrackAudioSpecsIfNeeded(track: Track): TrackAudioInfoEntity? = withContext(Dispatchers.IO) {
        val existing = dao.getAudioInfoForTrack(track.id)
        if (existing != null) return@withContext existing
        val inspected = AudioTechInspector.inspectTrack(context, track)
        if (inspected != null) {
            dao.upsertAudioInfo(inspected)
        }
        inspected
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

    /** Daftarkan lagu hasil unduhan online ke pustaka lokal Kyoutify. */
    suspend fun addDownloadedTrack(
        uri: Uri,
        title: String,
        artist: String,
        album: String = "Lagu Online",
        durationMs: Long = 0L
    ): Long = withContext(Dispatchers.IO) {
        val trackId = -kotlin.math.abs(uri.toString().hashCode().toLong()).coerceAtLeast(1L)
        dao.insertImportedTrack(
            ImportedTrackEntity(
                id = trackId,
                title = title.ifBlank { "Lagu Unduhan" },
                artist = artist.ifBlank { "Artis Tidak Diketahui" },
                album = album,
                durationMs = durationMs,
                contentUri = uri.toString()
            )
        )
        trackId
    }

    suspend fun removeImportedTrack(trackId: Long) = withContext(Dispatchers.IO) {
        dao.deleteImportedTrack(trackId)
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
        val now = System.currentTimeMillis()
        dao.upsertPlayStats(
            TrackPlayStatsEntity(
                trackId = trackId,
                playCount = (existing?.playCount ?: 0) + 1,
                totalListenMs = existing?.totalListenMs ?: 0L,
                lastPlayedAt = now
            )
        )
        val ym = currentYearMonthKey()
        val monthly = dao.getMonthlyStatsForTrack(ym, trackId)
        dao.upsertMonthlyStats(
            MonthlyPlayStatsEntity(
                yearMonth = ym,
                trackId = trackId,
                playCount = (monthly?.playCount ?: 0) + 1,
                totalListenMs = monthly?.totalListenMs ?: 0L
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
        val ym = currentYearMonthKey()
        val monthly = dao.getMonthlyStatsForTrack(ym, trackId)
        dao.upsertMonthlyStats(
            MonthlyPlayStatsEntity(
                yearMonth = ym,
                trackId = trackId,
                playCount = monthly?.playCount ?: 1,
                totalListenMs = (monthly?.totalListenMs ?: 0L) + deltaMs
            )
        )
    }

    // Bookmarks for long audio
    suspend fun getBookmarkPosition(trackId: Long): Long? = withContext(Dispatchers.IO) {
        dao.getBookmarkForTrack(trackId)?.positionMs
    }

    suspend fun saveBookmark(trackId: Long, positionMs: Long, durationMs: Long) = withContext(Dispatchers.IO) {
        if (positionMs < 5_000L || (durationMs > 0L && positionMs >= durationMs - 8_000L)) {
            dao.deleteBookmark(trackId)
        } else {
            dao.upsertBookmark(
                TrackBookmarkEntity(
                    trackId = trackId,
                    positionMs = positionMs,
                    durationMs = durationMs
                )
            )
        }
    }

    suspend fun clearBookmark(trackId: Long) = withContext(Dispatchers.IO) {
        dao.deleteBookmark(trackId)
    }

    // Mood tags
    suspend fun addMoodTag(trackId: Long, moodTag: String) = withContext(Dispatchers.IO) {
        val clean = moodTag.trim()
        if (clean.isNotEmpty()) {
            dao.addMoodTag(TrackMoodTagEntity(trackId = trackId, moodTag = clean))
        }
    }

    suspend fun removeMoodTag(trackId: Long, moodTag: String) = withContext(Dispatchers.IO) {
        dao.removeMoodTag(trackId, moodTag)
    }

    // Favorites
    suspend fun toggleFavorite(trackId: Long, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.removeFavorite(trackId)
        } else {
            dao.addFavorite(FavoriteTrackEntity(trackId = trackId))
        }
    }

    // Playlists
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

    fun observeLyricsForTrack(track: Track): Flow<LyricsData> =
        dao.observeLyricsForTrack(track.id)
            .map { saved ->
                when {
                    saved != null && saved.rawLrc.isNotBlank() -> LrcParser.parse(
                        raw = saved.rawLrc,
                        source = if (track.isOnline) LyricsSource.REMOTE_LRCLIB else LyricsSource.USER_SAVED,
                        userOffsetMs = saved.syncOffsetMs
                    )
                    saved != null && saved.syncOffsetMs != 0L ->
                        loadSidecarLrc(track, saved.syncOffsetMs) ?: LyricsData(source = LyricsSource.NONE)
                    else -> loadSidecarLrc(track, 0L) ?: LyricsData(source = LyricsSource.NONE)
                }
            }
            .flowOn(Dispatchers.IO)

    // Lyrics & Offset & Remote Fetcher
    suspend fun loadLyricsForTrack(track: Track): LyricsData = withContext(Dispatchers.IO) {
        dao.getLyricsSync(track.id)?.let { saved ->
            if (saved.rawLrc.isNotBlank()) {
                return@withContext LrcParser.parse(
                    raw = saved.rawLrc,
                    source = if (track.isOnline) LyricsSource.REMOTE_LRCLIB else LyricsSource.USER_SAVED,
                    userOffsetMs = saved.syncOffsetMs
                )
            } else if (saved.syncOffsetMs != 0L) {
                // Keep reading sidecar with saved offset if user adjusted offset on a sidecar lyric
                loadSidecarLrc(track, saved.syncOffsetMs)?.let { return@withContext it }
            }
        }

        loadSidecarLrc(track, 0L)?.let { return@withContext it }

        LyricsData(source = LyricsSource.NONE)
    }

    private fun loadSidecarLrc(track: Track, userOffsetMs: Long): LyricsData? {
        val path = track.filePath ?: return null
        val lrcFile = File(path.substringBeforeLast('.') + ".lrc")
        if (lrcFile.exists() && lrcFile.canRead()) {
            val content = runCatching { lrcFile.readText() }.getOrNull()
            if (!content.isNullOrBlank()) {
                return LrcParser.parse(content, LyricsSource.LOCAL_SIDECAR, userOffsetMs)
            }
        }
        return null
    }

    suspend fun saveCustomLyrics(trackId: Long, rawLrc: String) = withContext(Dispatchers.IO) {
        if (rawLrc.isBlank()) {
            dao.deleteLyrics(trackId)
        } else {
            val existingOffset = dao.getLyricsSync(trackId)?.syncOffsetMs ?: 0L
            dao.saveLyrics(
                TrackLyricsEntity(
                    trackId = trackId,
                    rawLrc = rawLrc.trim(),
                    syncOffsetMs = existingOffset
                )
            )
        }
    }

    suspend fun adjustLyricsSyncOffset(track: Track, deltaMs: Long, reset: Boolean = false) =
        withContext(Dispatchers.IO) {
            val existing = dao.getLyricsSync(track.id)
            val newOffset = if (reset) 0L else ((existing?.syncOffsetMs ?: 0L) + deltaMs).coerceIn(-15_000L, 15_000L)
            if (existing != null) {
                dao.updateLyricsOffset(track.id, newOffset)
            } else {
                val sidecarRaw = track.filePath?.let { path ->
                    val file = File(path.substringBeforeLast('.') + ".lrc")
                    if (file.exists() && file.canRead()) runCatching { file.readText() }.getOrNull() else null
                }.orEmpty()
                dao.saveLyrics(
                    TrackLyricsEntity(
                        trackId = track.id,
                        rawLrc = sidecarRaw,
                        syncOffsetMs = newOffset
                    )
                )
            }
        }

    suspend fun importLrcFromUri(trackId: Long, uri: Uri): LyricsData = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
            it.readText()
        }.orEmpty()
        if (text.isNotBlank()) {
            val existingOffset = dao.getLyricsSync(trackId)?.syncOffsetMs ?: 0L
            dao.saveLyrics(
                TrackLyricsEntity(
                    trackId = trackId,
                    rawLrc = text.trim(),
                    syncOffsetMs = existingOffset
                )
            )
            LrcParser.parse(text, LyricsSource.USER_SAVED, existingOffset)
        } else {
            LyricsData(source = LyricsSource.NONE)
        }
    }

    suspend fun autoFetchLyricsAndArtwork(
        track: Track,
        forceLyrics: Boolean = false,
        forceArtwork: Boolean = false
    ): AutoFetchOutcome = withContext(Dispatchers.IO) {
        val existingLyrics = loadLyricsForTrack(track)
        val needLyrics = forceLyrics || existingLyrics.lines.isEmpty()
        val needCover = !track.isOnline && (forceArtwork || track.artworkUri.isNullOrBlank())

        val result = RemoteMetadataFetcher.fetchLyricsAndCover(
            context = context,
            trackId = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            durationMs = track.durationMs,
            needLyrics = needLyrics,
            needCover = needCover
        )

        var lyricsSaved = false
        if (!result.syncedOrPlainLyrics.isNullOrBlank()) {
            dao.saveLyrics(
                TrackLyricsEntity(
                    trackId = track.id,
                    rawLrc = result.syncedOrPlainLyrics,
                    syncOffsetMs = existingLyrics.userOffsetMs
                )
            )
            lyricsSaved = true
        }

        var artSaved = false
        if (!result.downloadedArtworkUri.isNullOrBlank() && !track.isOnline) {
            dao.saveMetadataOverride(
                TrackMetadataOverrideEntity(
                    trackId = track.id,
                    customTitle = track.title,
                    customArtist = track.artist,
                    customAlbum = track.album,
                    customArtworkUri = result.downloadedArtworkUri
                )
            )
            artSaved = true
        }

        AutoFetchOutcome(
            lyricsFound = lyricsSaved,
            isSyncedLyrics = result.isSyncedLyrics,
            artworkUpdated = artSaved
        )
    }

    // Library Health: Duplicates & Corrupt/Unreadable Files
    suspend fun scanLibraryHealth(tracks: List<Track>): LibraryHealthReport = withContext(Dispatchers.IO) {
        val duplicates = LibrarySearchAndM3u.findDuplicateGroups(tracks)
        val broken = mutableListOf<Track>()

        tracks.forEach { track ->
            val unreadable = runCatching {
                val uri = Uri.parse(track.contentUri)
                val afd = context.contentResolver.openAssetFileDescriptor(uri, "r")
                val sizeOk = afd?.use { it.length != 0L } ?: false
                if (!sizeOk) true else false
            }.getOrDefault(true)

            if (unreadable || track.durationMs <= 0L) {
                broken.add(track)
            }
        }

        LibraryHealthReport(
            duplicateGroups = duplicates,
            brokenTracks = broken,
            scannedCount = tracks.size
        )
    }

    // M3U / M3U8 Import & Export
    suspend fun exportPlaylistToM3uUri(
        uri: Uri,
        playlistName: String,
        tracks: List<Track>
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val content = LibrarySearchAndM3u.buildM3u8(playlistName, tracks)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                writer.write(content)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun importPlaylistFromM3uUri(
        uri: Uri,
        libraryTracks: List<Track>
    ): Pair<String, Int>? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                it.readText()
            } ?: return@withContext null
            val (parsedTitle, entries) = LibrarySearchAndM3u.parseM3u(raw)
            val fallbackName = resolveDisplayName(uri)?.substringBeforeLast('.') ?: "Playlist Impor"
            val playlistName = parsedTitle ?: fallbackName
            val matched = LibrarySearchAndM3u.matchM3uEntriesToTracks(entries, libraryTracks)
            val newId = dao.insertPlaylist(
                PlaylistEntity(
                    name = playlistName,
                    description = "Diimpor dari file M3U (${matched.size} lagu cocok)"
                )
            )
            matched.forEachIndexed { idx, track ->
                dao.addTrackToPlaylist(PlaylistTrackCrossRef(newId, track.id, idx))
            }
            playlistName to matched.size
        }.getOrNull()
    }

    /** Ekspor statistik dengarkan per lagu & ringkasan bulanan ke CSV (UTF-8, aman untuk Excel/Sheets). */
    suspend fun exportListeningStatsCsv(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val stats = dao.getAllPlayStatsSnapshot().associateBy { it.trackId }
            val monthly = dao.getAllMonthlyPlayStatsSnapshot()
            val tracks = allTracks.first()
            val monthlyByTrack = monthly.groupBy { it.trackId }
            val lines = buildList {
                add("Judul,Artis,Album,Total Diputar,Total Menit,Terakhir Diputar,Bulan Aktif,Total Putar Bulanan")
                tracks.forEach { track ->
                    val s = stats[track.id] ?: return@forEach
                    if (s.playCount <= 0) return@forEach
                    val months = monthlyByTrack[track.id].orEmpty()
                    val monthSummary = months.joinToString("; ") { "${it.yearMonth}:${it.playCount}" }
                    val monthPlays = months.sumOf { it.playCount }
                    add(listOf(
                        csvCell(track.title),
                        csvCell(track.artist),
                        csvCell(track.album),
                        s.playCount.toString(),
                        (s.totalListenMs / 60_000L).toString(),
                        csvCell(if (s.lastPlayedAt > 0L) java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(s.lastPlayedAt)) else ""),
                        csvCell(monthSummary),
                        monthPlays.toString()
                    ).joinToString(","))
                }
            }
            val output = context.contentResolver.openOutputStream(uri) ?: return@runCatching false
            output.bufferedWriter().use { writer ->
                writer.write("\uFEFF")
                lines.forEach { writer.write(it); writer.write("\n") }
            }
            true
        }.getOrDefault(false)
    }

    private fun csvCell(value: String?): String {
        val safe = value.orEmpty()
        return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }

    // JSON Backup & Restore (v2: playlist, favorit, lirik, metadata, mood, bookmark, statistik, info audio & profil EQ)
    suspend fun exportBackupToUri(uri: Uri, currentTracks: List<Track>): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val uriById = currentTracks.associate { it.id to it.contentUri }
            val playlistsSnapshot = dao.getPlaylistsSnapshot()
            val crossRefs = dao.getAllPlaylistTracksSnapshot().groupBy { it.playlistId }
            val favs = dao.getFavoriteIdsSnapshot().mapNotNull { uriById[it] }
            val lyrics = dao.getAllLyricsSnapshot().mapNotNull { l ->
                uriById[l.trackId]?.let { BackupLyric(it, l.rawLrc, l.syncOffsetMs) }
            }
            val overrides = dao.getAllMetadataOverridesSnapshot().mapNotNull { ov ->
                uriById[ov.trackId]?.let {
                    BackupMetadataOverride(it, ov.customTitle, ov.customArtist, ov.customAlbum, ov.customArtworkUri)
                }
            }
            val moodTags = dao.getAllMoodTagsSnapshot().mapNotNull { tag ->
                uriById[tag.trackId]?.let { BackupMoodTag(it, tag.moodTag, tag.addedAt) }
            }
            val bookmarks = dao.getAllBookmarksSnapshot().mapNotNull { bm ->
                uriById[bm.trackId]?.let { BackupBookmark(it, bm.positionMs, bm.durationMs, bm.updatedAt) }
            }
            val playStats = dao.getAllPlayStatsSnapshot().mapNotNull { st ->
                uriById[st.trackId]?.let { BackupPlayStat(it, st.playCount, st.totalListenMs, st.lastPlayedAt) }
            }
            val monthlyStats = dao.getAllMonthlyPlayStatsSnapshot().mapNotNull { st ->
                uriById[st.trackId]?.let { BackupMonthlyPlayStat(it, st.yearMonth, st.playCount, st.totalListenMs) }
            }
            val audioInfos = dao.getAllAudioInfoSnapshot().mapNotNull { info ->
                uriById[info.trackId]?.let {
                    BackupAudioInfo(
                        it, info.formatLabel, info.sampleRateHz, info.bitrateKbps, info.bitDepth,
                        info.isHiRes, info.genre, info.replayGainDb, info.inspectedAt
                    )
                }
            }
            val deviceProfiles = dao.getAllDeviceProfilesSnapshot().map { p ->
                BackupDeviceAudioProfile(
                    p.outputType, p.eqEnabled, p.presetName, p.bandLevelsCsv, p.stereoBalance,
                    p.isMono, p.preampDb, p.bassBoostStrength, p.virtualizerStrength, p.autoLevelEnabled
                )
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
                metadataOverrides = overrides,
                moodTags = moodTags,
                bookmarks = bookmarks,
                playStats = playStats,
                monthlyPlayStats = monthlyStats,
                audioInfos = audioInfos,
                deviceAudioProfiles = deviceProfiles
            )
            val jsonString = json.encodeToString(payload)
            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: return@runCatching false
            outputStream.bufferedWriter().use { writer -> writer.write(jsonString) }
            true
        }.getOrDefault(false)
    }

    /** Mengembalikan jumlah item yang dipulihkan, atau -1 jika file tidak valid / gagal dibaca. */
    suspend fun importBackupFromUri(uri: Uri, currentTracks: List<Track>): Int = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                it.readText()
            } ?: return@withContext -1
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
                    dao.saveLyrics(TrackLyricsEntity(trackId, bl.rawLrc, bl.syncOffsetMs))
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
                            customAlbum = ov.album,
                            customArtworkUri = ov.customArtworkUri
                        )
                    )
                    restoredItems++
                }
            }
            payload.moodTags.forEach { tag ->
                idByUri[tag.trackContentUri]?.let { trackId ->
                    dao.addMoodTag(TrackMoodTagEntity(trackId, tag.moodTag, tag.addedAt))
                    restoredItems++
                }
            }
            payload.bookmarks.forEach { bm ->
                idByUri[bm.trackContentUri]?.let { trackId ->
                    dao.upsertBookmark(TrackBookmarkEntity(trackId, bm.positionMs, bm.durationMs, bm.updatedAt))
                    restoredItems++
                }
            }
            payload.playStats.forEach { st ->
                idByUri[st.trackContentUri]?.let { trackId ->
                    dao.upsertPlayStats(TrackPlayStatsEntity(trackId, st.playCount, st.totalListenMs, st.lastPlayedAt))
                    restoredItems++
                }
            }
            payload.monthlyPlayStats.forEach { st ->
                idByUri[st.trackContentUri]?.let { trackId ->
                    dao.upsertMonthlyStats(MonthlyPlayStatsEntity(st.yearMonth, trackId, st.playCount, st.totalListenMs))
                    restoredItems++
                }
            }
            payload.audioInfos.forEach { info ->
                idByUri[info.trackContentUri]?.let { trackId ->
                    dao.upsertAudioInfo(
                        TrackAudioInfoEntity(
                            trackId, info.formatLabel, info.sampleRateHz, info.bitrateKbps,
                            info.bitDepth, info.isHiRes, info.genre, info.replayGainDb, info.inspectedAt
                        )
                    )
                    restoredItems++
                }
            }
            payload.deviceAudioProfiles.forEach { p ->
                dao.saveDeviceProfile(
                    DeviceAudioProfileEntity(
                        p.outputType, p.eqEnabled, p.presetName, p.bandLevelsCsv, p.stereoBalance,
                        p.isMono, p.preampDb, p.bassBoostStrength, p.virtualizerStrength, p.autoLevelEnabled
                    )
                )
                restoredItems++
            }
            restoredItems
        }.getOrDefault(-1)
    }

    // Antrean pemutaran persisten
    suspend fun savePlaybackQueueSnapshot(snapshot: PlaybackQueueSnapshot) {
        runCatching {
            dao.savePlaybackQueue(
                PlaybackQueueEntity(
                    contentUrisCsv = snapshot.contentUris.joinToString("\u001F"),
                    currentIndex = snapshot.currentIndex,
                    positionMs = snapshot.positionMs,
                    shuffleEnabled = snapshot.shuffleEnabled,
                    repeatMode = snapshot.repeatMode
                )
            )
        }
    }

    suspend fun loadPlaybackQueueSnapshot(): PlaybackQueueSnapshot? = runCatching {
        val entity = dao.getPlaybackQueue() ?: return@runCatching null
        val uris = entity.contentUrisCsv.split("\u001F").filter { it.isNotBlank() }
        if (uris.isEmpty()) null else PlaybackQueueSnapshot(
            contentUris = uris,
            currentIndex = entity.currentIndex,
            positionMs = entity.positionMs,
            shuffleEnabled = entity.shuffleEnabled,
            repeatMode = entity.repeatMode
        )
    }.getOrNull()

    suspend fun resolveTracksByContentUris(uris: List<String>): List<Track> {
        if (uris.isEmpty()) return emptyList()
        val byUri = allTracks.first().associateBy { it.contentUri }
        return uris.mapNotNull { byUri[it] }.distinctBy { it.id }
    }

    suspend fun clearPlaybackQueueSnapshot() {
        runCatching { dao.clearPlaybackQueue() }
    }

    private fun currentYearMonthKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(Date())
    }

    private fun formatMonthDisplayLabel(yearMonth: String): String {
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM", Locale.US)
            val formatter = SimpleDateFormat("MMMM yyyy", Locale("id", "ID"))
            val parsed = parser.parse(yearMonth)
            if (parsed != null) formatter.format(parsed) else yearMonth
        }.getOrDefault(yearMonth)
    }
}
