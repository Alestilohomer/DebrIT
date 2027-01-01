package com.debrit.tv.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "addon_sources")
data class AddonSourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val manifestUrl: String,
    val rawManifestJson: String? = null,
    val isEnabled: Boolean = true,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "catalog_section_mappings")
data class CatalogSectionMappingEntity(
    /** Formato: "{addonId}:{type}:{catalogId}" */
    @PrimaryKey val mappingKey: String,
    val addonId: String,
    val type: String,
    val catalogId: String,
    val catalogName: String,
    /** Nombre exacto de DebrITSection (MOVIES, SERIES, KIDS, MUSIC, DOCS, HOME) */
    val sectionName: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "tmdb_cache")
data class TmdbCacheEntity(
    /** Formato: "{type}:{stremioId}" */
    @PrimaryKey val cacheKey: String,
    val tmdbId: Int,
    val mediaType: String,
    val title: String? = null,
    val overview: String? = null,
    val releaseYear: String? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val clearLogoUrl: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playback_progress")
data class PlaybackProgressEntity(
    /** Formato: "{type}:{stremioId}" (para series incluye temporada:episodio) */
    @PrimaryKey val itemKey: String,
    val stremioId: String,
    val type: String,
    val title: String,
    val positionMs: Long,
    val durationMs: Long,
    val isWatched: Boolean = false,
    val syncedWithTrakt: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)
