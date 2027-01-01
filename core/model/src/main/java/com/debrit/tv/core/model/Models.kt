package com.debrit.tv.core.model

import kotlinx.serialization.Serializable

/**
 * Páginas separadas de navegación de DebrIT (cada una con su propio scroll vertical de carruseles).
 */
enum class DebrITSection(val route: String, val title: String) {
    HOME("home", "Inicio"),
    MOVIES("movies", "Películas"),
    SERIES("series", "Series"),
    KIDS("kids", "Infantil"),
    MUSIC("music", "Música / Conciertos"),
    DOCS("docs", "Documentales"),
    SEARCH("search", "Buscar"),
    SETTINGS("settings", "Ajustes")
}

@Serializable
data class StremioManifest(
    val id: String,
    val name: String,
    val version: String = "1.0.0",
    val description: String = "",
    val catalogs: List<StremioCatalogDef> = emptyList()
)

@Serializable
data class StremioCatalogDef(
    val type: String,
    val id: String,
    val name: String
)

@Serializable
data class CatalogResponse(
    val metas: List<MetaPreview> = emptyList()
)

@Serializable
data class MetaPreview(
    val id: String,
    val type: String,
    val name: String,
    val poster: String? = null,
    val background: String? = null,
    val logo: String? = null,
    val description: String? = null,
    val releaseInfo: String? = null
)

@Serializable
data class StreamResponse(
    val streams: List<StreamItem> = emptyList()
)

@Serializable
data class StreamItem(
    val name: String? = null,
    val title: String? = null,
    val url: String? = null,
    val infoHash: String? = null
)
