package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface KyoutifyDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    suspend fun getPlaylistsSnapshot(): List<PlaylistEntity>

    @Query("SELECT * FROM playlist_tracks ORDER BY position ASC, addedAt ASC")
    fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackCrossRef>>

    @Query("SELECT * FROM playlist_tracks ORDER BY position ASC, addedAt ASC")
    suspend fun getAllPlaylistTracksSnapshot(): List<PlaylistTrackCrossRef>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC, addedAt ASC")
    fun observePlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackCrossRef>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getMaxTrackPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, description = :description WHERE id = :playlistId")
    suspend fun updatePlaylist(playlistId: Long, name: String, description: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrackToPlaylist(ref: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)

    @Query("UPDATE playlist_tracks SET position = :position WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun updateTrackPosition(playlistId: Long, trackId: Long, position: Int)

    @Transaction
    suspend fun reorderPlaylistTracks(playlistId: Long, orderedTrackIds: List<Long>) {
        orderedTrackIds.forEachIndexed { index, trackId ->
            updateTrackPosition(playlistId, trackId, index)
        }
    }

    @Query("SELECT trackId FROM favorite_tracks ORDER BY addedAt DESC")
    fun observeFavoriteTrackIds(): Flow<List<Long>>

    @Query("SELECT trackId FROM favorite_tracks ORDER BY addedAt DESC")
    suspend fun getFavoriteIdsSnapshot(): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteTrackEntity)

    @Query("DELETE FROM favorite_tracks WHERE trackId = :trackId")
    suspend fun removeFavorite(trackId: Long)

    @Query("SELECT * FROM track_lyrics")
    fun observeAllLyrics(): Flow<List<TrackLyricsEntity>>

    @Query("SELECT * FROM track_lyrics")
    suspend fun getAllLyricsSnapshot(): List<TrackLyricsEntity>

    @Query("SELECT * FROM track_lyrics WHERE trackId = :trackId LIMIT 1")
    suspend fun getLyricsSync(trackId: Long): TrackLyricsEntity?

    @Query("SELECT * FROM track_lyrics WHERE trackId = :trackId LIMIT 1")
    fun observeLyricsForTrack(trackId: Long): Flow<TrackLyricsEntity?>

    @Query("SELECT trackId FROM track_lyrics WHERE rawLrc != ''")
    fun observeTrackIdsWithLyrics(): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLyrics(entity: TrackLyricsEntity)

    @Query("UPDATE track_lyrics SET syncOffsetMs = :offsetMs WHERE trackId = :trackId")
    suspend fun updateLyricsOffset(trackId: Long, offsetMs: Long)

    @Query("DELETE FROM track_lyrics WHERE trackId = :trackId")
    suspend fun deleteLyrics(trackId: Long)

    @Query("SELECT * FROM imported_tracks ORDER BY addedAt DESC")
    fun observeImportedTracks(): Flow<List<ImportedTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImportedTrack(track: ImportedTrackEntity)

    @Query("DELETE FROM imported_tracks WHERE id = :trackId")
    suspend fun deleteImportedTrack(trackId: Long)

    // Metadata overrides (Tag Editor)
    @Query("SELECT * FROM track_metadata_overrides")
    fun observeAllMetadataOverrides(): Flow<List<TrackMetadataOverrideEntity>>

    @Query("SELECT * FROM track_metadata_overrides")
    suspend fun getAllMetadataOverridesSnapshot(): List<TrackMetadataOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMetadataOverride(entity: TrackMetadataOverrideEntity)

    @Query("DELETE FROM track_metadata_overrides WHERE trackId = :trackId")
    suspend fun deleteMetadataOverride(trackId: Long)

    // Listening stats
    @Query("SELECT * FROM track_play_stats")
    fun observePlayStats(): Flow<List<TrackPlayStatsEntity>>

    @Query("SELECT * FROM track_play_stats WHERE trackId = :trackId LIMIT 1")
    suspend fun getPlayStatsForTrack(trackId: Long): TrackPlayStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayStats(stats: TrackPlayStatsEntity)

    // Monthly listening stats
    @Query("SELECT * FROM monthly_play_stats")
    fun observeMonthlyPlayStats(): Flow<List<MonthlyPlayStatsEntity>>

    @Query("SELECT * FROM monthly_play_stats WHERE yearMonth = :yearMonth AND trackId = :trackId LIMIT 1")
    suspend fun getMonthlyStatsForTrack(yearMonth: String, trackId: Long): MonthlyPlayStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonthlyStats(stats: MonthlyPlayStatsEntity)

    // Device audio profiles
    @Query("SELECT * FROM device_audio_profiles WHERE outputType = :outputType LIMIT 1")
    suspend fun getDeviceProfile(outputType: String): DeviceAudioProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDeviceProfile(profile: DeviceAudioProfileEntity)

    // Long audio bookmarks
    @Query("SELECT * FROM track_bookmarks")
    fun observeAllBookmarks(): Flow<List<TrackBookmarkEntity>>

    @Query("SELECT * FROM track_bookmarks WHERE trackId = :trackId LIMIT 1")
    suspend fun getBookmarkForTrack(trackId: Long): TrackBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: TrackBookmarkEntity)

    @Query("DELETE FROM track_bookmarks WHERE trackId = :trackId")
    suspend fun deleteBookmark(trackId: Long)

    // Mood tags
    @Query("SELECT * FROM track_mood_tags ORDER BY addedAt ASC")
    fun observeAllMoodTags(): Flow<List<TrackMoodTagEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMoodTag(tag: TrackMoodTagEntity)

    @Query("DELETE FROM track_mood_tags WHERE trackId = :trackId AND moodTag = :moodTag")
    suspend fun removeMoodTag(trackId: Long, moodTag: String)

    // Audio technical specs & ReplayGain cache
    @Query("SELECT * FROM track_audio_info")
    fun observeAllAudioInfo(): Flow<List<TrackAudioInfoEntity>>

    @Query("SELECT * FROM track_audio_info WHERE trackId = :trackId LIMIT 1")
    suspend fun getAudioInfoForTrack(trackId: Long): TrackAudioInfoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAudioInfo(info: TrackAudioInfoEntity)

    // Snapshot penuh untuk backup & restore
    @Query("SELECT * FROM track_mood_tags")
    suspend fun getAllMoodTagsSnapshot(): List<TrackMoodTagEntity>

    @Query("SELECT * FROM track_bookmarks")
    suspend fun getAllBookmarksSnapshot(): List<TrackBookmarkEntity>

    @Query("SELECT * FROM track_play_stats")
    suspend fun getAllPlayStatsSnapshot(): List<TrackPlayStatsEntity>

    @Query("SELECT * FROM monthly_play_stats")
    suspend fun getAllMonthlyPlayStatsSnapshot(): List<MonthlyPlayStatsEntity>

    @Query("SELECT * FROM track_audio_info")
    suspend fun getAllAudioInfoSnapshot(): List<TrackAudioInfoEntity>

    @Query("SELECT * FROM device_audio_profiles")
    suspend fun getAllDeviceProfilesSnapshot(): List<DeviceAudioProfileEntity>

    // Antrean pemutaran persisten
    @Query("SELECT * FROM playback_queue WHERE singletonId = 1 LIMIT 1")
    suspend fun getPlaybackQueue(): PlaybackQueueEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePlaybackQueue(entity: PlaybackQueueEntity)

    @Query("DELETE FROM playback_queue")
    suspend fun clearPlaybackQueue()
}
