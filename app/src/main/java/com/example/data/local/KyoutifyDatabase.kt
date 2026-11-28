package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        FavoriteTrackEntity::class,
        TrackLyricsEntity::class,
        ImportedTrackEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KyoutifyDatabase : RoomDatabase() {
    abstract fun kyoutifyDao(): KyoutifyDao

    companion object {
        @Volatile
        private var INSTANCE: KyoutifyDatabase? = null

        fun getInstance(context: Context): KyoutifyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KyoutifyDatabase::class.java,
                    "kyoutify_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
