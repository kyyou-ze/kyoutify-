package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        FavoriteTrackEntity::class,
        TrackLyricsEntity::class,
        ImportedTrackEntity::class,
        TrackMetadataOverrideEntity::class,
        TrackPlayStatsEntity::class,
        DeviceAudioProfileEntity::class,
        TrackBookmarkEntity::class,
        TrackMoodTagEntity::class,
        TrackAudioInfoEntity::class,
        MonthlyPlayStatsEntity::class,
        PlaybackQueueEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class KyoutifyDatabase : RoomDatabase() {
    abstract fun kyoutifyDao(): KyoutifyDao

    companion object {
        @Volatile
        private var INSTANCE: KyoutifyDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS track_metadata_overrides (
                        trackId INTEGER NOT NULL PRIMARY KEY,
                        customTitle TEXT NOT NULL,
                        customArtist TEXT NOT NULL,
                        customAlbum TEXT NOT NULL,
                        customArtworkUri TEXT,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS track_play_stats (
                        trackId INTEGER NOT NULL PRIMARY KEY,
                        playCount INTEGER NOT NULL,
                        totalListenMs INTEGER NOT NULL,
                        lastPlayedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS device_audio_profiles (
                        outputType TEXT NOT NULL PRIMARY KEY,
                        eqEnabled INTEGER NOT NULL,
                        presetName TEXT NOT NULL,
                        bandLevelsCsv TEXT NOT NULL,
                        stereoBalance REAL NOT NULL,
                        isMono INTEGER NOT NULL,
                        preampDb REAL NOT NULL,
                        bassBoostStrength INTEGER NOT NULL,
                        virtualizerStrength INTEGER NOT NULL,
                        autoLevelEnabled INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE track_lyrics ADD COLUMN syncOffsetMs INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS track_bookmarks (
                        trackId INTEGER NOT NULL PRIMARY KEY,
                        positionMs INTEGER NOT NULL,
                        durationMs INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS track_mood_tags (
                        trackId INTEGER NOT NULL,
                        moodTag TEXT NOT NULL,
                        addedAt INTEGER NOT NULL,
                        PRIMARY KEY(trackId, moodTag)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_track_mood_tags_trackId ON track_mood_tags(trackId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_track_mood_tags_moodTag ON track_mood_tags(moodTag)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS track_audio_info (
                        trackId INTEGER NOT NULL PRIMARY KEY,
                        formatLabel TEXT NOT NULL,
                        sampleRateHz INTEGER NOT NULL,
                        bitrateKbps INTEGER NOT NULL,
                        bitDepth INTEGER NOT NULL,
                        isHiRes INTEGER NOT NULL,
                        genre TEXT,
                        replayGainDb REAL,
                        inspectedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS monthly_play_stats (
                        yearMonth TEXT NOT NULL,
                        trackId INTEGER NOT NULL,
                        playCount INTEGER NOT NULL,
                        totalListenMs INTEGER NOT NULL,
                        PRIMARY KEY(yearMonth, trackId)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_play_stats_yearMonth ON monthly_play_stats(yearMonth)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS playback_queue (
                        singletonId INTEGER NOT NULL PRIMARY KEY,
                        contentUrisCsv TEXT NOT NULL,
                        currentIndex INTEGER NOT NULL,
                        positionMs INTEGER NOT NULL,
                        shuffleEnabled INTEGER NOT NULL,
                        repeatMode INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): KyoutifyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KyoutifyDatabase::class.java,
                    "kyoutify_db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
