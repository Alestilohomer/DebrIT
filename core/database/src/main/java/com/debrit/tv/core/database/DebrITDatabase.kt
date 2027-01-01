package com.debrit.tv.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AddonSourceEntity::class,
        CatalogSectionMappingEntity::class,
        TmdbCacheEntity::class,
        PlaybackProgressEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DebrITDatabase : RoomDatabase() {
    abstract fun addonSourceDao(): AddonSourceDao
    abstract fun catalogMappingDao(): CatalogMappingDao
    abstract fun tmdbCacheDao(): TmdbCacheDao
    abstract fun playbackProgressDao(): PlaybackProgressDao

    companion object {
        @Volatile
        private var INSTANCE: DebrITDatabase? = null

        fun getInstance(context: Context): DebrITDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DebrITDatabase::class.java,
                    "debrit_tv.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
