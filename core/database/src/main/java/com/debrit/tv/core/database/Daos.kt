package com.debrit.tv.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AddonSourceDao {
    @Query("SELECT * FROM addon_sources ORDER BY addedAtMs ASC")
    fun observeAll(): Flow<List<AddonSourceEntity>>

    @Query("SELECT * FROM addon_sources WHERE isEnabled = 1 ORDER BY addedAtMs ASC")
    suspend fun getEnabled(): List<AddonSourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(source: AddonSourceEntity)

    @Query("DELETE FROM addon_sources WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE addon_sources SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)
}

@Dao
interface CatalogMappingDao {
    @Query("SELECT * FROM catalog_section_mappings ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<CatalogSectionMappingEntity>>

    @Query("SELECT * FROM catalog_section_mappings WHERE sectionName = :sectionName ORDER BY sortOrder ASC")
    suspend fun getBySection(sectionName: String): List<CatalogSectionMappingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(mappings: List<CatalogSectionMappingEntity>)

    @Query("UPDATE catalog_section_mappings SET sectionName = :sectionName WHERE mappingKey = :mappingKey")
    suspend fun updateSection(mappingKey: String, sectionName: String)

    @Query("DELETE FROM catalog_section_mappings WHERE addonId = :addonId")
    suspend fun deleteByAddon(addonId: String)
}

@Dao
interface TmdbCacheDao {
    @Query("SELECT * FROM tmdb_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun get(cacheKey: String): TmdbCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: TmdbCacheEntity)

    @Query("DELETE FROM tmdb_cache WHERE updatedAtMs < :olderThanMs")
    suspend fun pruneOlderThan(olderThanMs: Long)

    @Query("DELETE FROM tmdb_cache")
    suspend fun clearAll()
}

@Dao
interface PlaybackProgressDao {
    @Query("SELECT * FROM playback_progress WHERE isWatched = 0 ORDER BY updatedAtMs DESC LIMIT 20")
    fun observeContinueWatching(): Flow<List<PlaybackProgressEntity>>

    @Query("SELECT * FROM playback_progress WHERE itemKey = :itemKey LIMIT 1")
    suspend fun get(itemKey: String): PlaybackProgressEntity?

    @Query("SELECT * FROM playback_progress WHERE syncedWithTrakt = 0")
    suspend fun getPendingTraktSync(): List<PlaybackProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: PlaybackProgressEntity)

    @Query("UPDATE playback_progress SET syncedWithTrakt = 1 WHERE itemKey = :itemKey")
    suspend fun markSynced(itemKey: String)
}
