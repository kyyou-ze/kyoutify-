package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId"), Index("trackId")]
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val trackId: Long,
    val position: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_tracks")
data class FavoriteTrackEntity(
    @PrimaryKey val trackId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "track_lyrics")
data class TrackLyricsEntity(
    @PrimaryKey val trackId: Long,
    val rawLrc: String,
    val syncOffsetMs: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "imported_tracks")
data class ImportedTrackEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val contentUri: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "track_metadata_overrides")
data class TrackMetadataOverrideEntity(
    @PrimaryKey val trackId: Long,
    val customTitle: String,
    val customArtist: String,
    val customAlbum: String,
    val customArtworkUri: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "track_play_stats")
data class TrackPlayStatsEntity(
    @PrimaryKey val trackId: Long,
    val playCount: Int = 0,
    val totalListenMs: Long = 0L,
    val lastPlayedAt: Long = 0L
)

@Entity(tableName = "device_audio_profiles")
data class DeviceAudioProfileEntity(
    @PrimaryKey val outputType: String,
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

@Entity(tableName = "track_bookmarks")
data class TrackBookmarkEntity(
    @PrimaryKey val trackId: Long,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "track_mood_tags",
    primaryKeys = ["trackId", "moodTag"],
    indices = [Index("trackId"), Index("moodTag")]
)
data class TrackMoodTagEntity(
    val trackId: Long,
    val moodTag: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "track_audio_info")
data class TrackAudioInfoEntity(
    @PrimaryKey val trackId: Long,
    val formatLabel: String,
    val sampleRateHz: Int,
    val bitrateKbps: Int,
    val bitDepth: Int,
    val isHiRes: Boolean,
    val genre: String?,
    val replayGainDb: Float?,
    val inspectedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "monthly_play_stats",
    primaryKeys = ["yearMonth", "trackId"],
    indices = [Index("yearMonth")]
)
data class MonthlyPlayStatsEntity(
    val yearMonth: String,
    val trackId: Long,
    val playCount: Int = 0,
    val totalListenMs: Long = 0L
)

/** Snapshot tunggal antrean pemutaran agar queue & posisi bisa dipulihkan setelah restart. */
@Entity(tableName = "playback_queue")
data class PlaybackQueueEntity(
    @PrimaryKey val singletonId: Int = 1,
    val contentUrisCsv: String,
    val currentIndex: Int,
    val positionMs: Long,
    val shuffleEnabled: Boolean,
    val repeatMode: Int,
    val updatedAt: Long = System.currentTimeMillis()
)
