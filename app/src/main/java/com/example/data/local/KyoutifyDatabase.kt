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
        DeviceAudioProfileEntity::class
    ],
    version = 2,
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

        fun getInstance(context: Context): KyoutifyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KyoutifyDatabase::class.java,
                    "kyoutify_db"
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
