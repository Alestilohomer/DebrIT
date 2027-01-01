package com.debrit.tv.data

import com.debrit.tv.core.model.DebrITSection
import com.debrit.tv.core.model.MetaPreview
import com.debrit.tv.core.model.StreamItem
import com.debrit.tv.core.network.JsonClients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class AddonCatalogDef(
    val type: String = "movie",
    val id: String = "",
    val name: String = ""
)

@Serializable
data class AddonManifestDto(
    val id: String = "custom.addon",
    val name: String = "Addon JSON",
    val catalogs: List<AddonCatalogDef> = emptyList()
)

@Serializable
private data class CatalogResponseDto(
    val metas: List<MetaPreview> = emptyList()
)

@Serializable
private data class StreamsResponseDto(
    val streams: List<StreamItem> = emptyList()
)

@Serializable
private data class TmdbSearchResponse(
    val results: List<TmdbSearchResult> = emptyList()
)

@Serializable
private data class TmdbSearchResult(
    val id: Int = 0,
    val poster_path: String? = null,
    val backdrop_path: String? = null,
    val overview: String? = null
)

@Serializable
private data class TmdbImagesResponse(
    val logos: List<TmdbLogoItem> = emptyList()
)

@Serializable
private data class TmdbLogoItem(
    val file_path: String? = null,
    val iso_639_1: String? = null
)

class AddonJsonClient(
    private val httpClient: OkHttpClient = JsonClients.createOkHttpClient(),
    private val json: Json = JsonClients.lenientJson
) {
    suspend fun parseManifestFromJson(rawJson: String): Result<AddonManifestDto> =
        withContext(Dispatchers.IO) {
            runCatching {
                json.decodeFromString<AddonManifestDto>(rawJson)
            }
        }

    suspend fun fetchManifest(manifestUrl: String): Result<AddonManifestDto> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = if (manifestUrl.endsWith(".json", ignoreCase = true)) {
                    manifestUrl
                } else {
                    "${manifestUrl.trimEnd('/')}/manifest.json"
                }
                val raw = getText(url)
                json.decodeFromString<AddonManifestDto>(raw)
            }
        }

    suspend fun fetchCatalog(
        addonBaseUrl: String,
        type: String,
        catalogId: String
    ): Result<List<MetaPreview>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = addonBaseUrl.trimEnd('/')
            val url = "$cleanBase/catalog/$type/$catalogId.json"
            val raw = getText(url)
            json.decodeFromString<CatalogResponseDto>(raw).metas
        }
    }

    suspend fun fetchStreams(
        addonBaseUrl: String,
        type: String,
        itemId: String
    ): Result<List<StreamItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = addonBaseUrl.trimEnd('/')
            val url = "$cleanBase/stream/$type/$itemId.json"
            val raw = getText(url)
            json.decodeFromString<StreamsResponseDto>(raw).streams
        }
    }

    private fun getText(url: String): String {
        val request = Request.Builder().url(url).get().build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} en $url")
            }
            return response.body?.string() ?: throw IOException("Respuesta vacía en $url")
        }
    }
}

object SectionMapper {
    fun mapCatalog(catalog: AddonCatalogDef): DebrITSection {
        val text = "${catalog.type} ${catalog.id} ${catalog.name}".lowercase()
        return when {
            text.contains("kid") || text.contains("infantil") || text.contains("anim") -> DebrITSection.KIDS
            text.contains("music") || text.contains("concert") || text.contains("música") -> DebrITSection.MUSIC
            text.contains("doc") -> DebrITSection.DOCS
            catalog.type.equals("series", ignoreCase = true) || text.contains("serie") -> DebrITSection.SERIES
            catalog.type.equals("movie", ignoreCase = true) || text.contains("pel") -> DebrITSection.MOVIES
            else -> DebrITSection.HOME
        }
    }
}

class TmdbEnricher(
    private val apiKeyProvider: () -> String?,
    private val httpClient: OkHttpClient = JsonClients.createOkHttpClient(),
    private val json: Json = JsonClients.lenientJson
) {
    private val cache = ConcurrentHashMap<String, MetaPreview>()

    suspend fun enrichMeta(meta: MetaPreview): MetaPreview = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider()?.trim().orEmpty()
        if (apiKey.isEmpty()) return@withContext meta

        val key = "${meta.type}:${meta.id}"
        cache[key]?.let { return@withContext it }

        val enriched = runCatching {
            val endpoint = if (meta.type.equals("series", ignoreCase = true)) "tv" else "movie"
            val query = java.net.URLEncoder.encode(meta.name, "UTF-8")
            val searchUrl = "https://api.themoviedb.org/3/search/$endpoint?api_key=$apiKey&language=es-ES&query=$query"
            val searchRaw = getText(searchUrl) ?: return@runCatching meta
            val hit = json.decodeFromString<TmdbSearchResponse>(searchRaw).results.firstOrNull()
                ?: return@runCatching meta

            val poster = hit.poster_path?.let { "https://image.tmdb.org/t/p/w500$it" } ?: meta.poster
            val backdrop = hit.backdrop_path?.let { "https://image.tmdb.org/t/p/w1280$it" } ?: meta.background
            val desc = hit.overview?.takeIf { it.isNotBlank() } ?: meta.description

            var logo = meta.logo
            if (hit.id > 0) {
                val imgUrl = "https://api.themoviedb.org/3/$endpoint/${hit.id}/images?api_key=$apiKey&include_image_language=es,en,null"
                getText(imgUrl)?.let { imgRaw ->
                    val logos = json.decodeFromString<TmdbImagesResponse>(imgRaw).logos
                    val bestLogo = logos.firstOrNull { it.iso_639_1 == "es" }
                        ?: logos.firstOrNull { it.iso_639_1 == "en" }
                        ?: logos.firstOrNull()
                    bestLogo?.file_path?.let { path ->
                        logo = "https://image.tmdb.org/t/p/w500$path"
                    }
                }
            }

            meta.copy(
                poster = poster,
                background = backdrop,
                logo = logo,
                description = desc
            )
        }.getOrDefault(meta)

        cache[key] = enriched
        enriched
    }

    suspend fun enrichCatalog(metas: List<MetaPreview>, limit: Int = 12): List<MetaPreview> =
        withContext(Dispatchers.IO) {
            metas.mapIndexed { index, item ->
                if (index < limit) enrichMeta(item) else item
            }
        }

    private fun getText(url: String): String? {
        val request = Request.Builder().url(url).get().build()
        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) null else response.body?.string()
            }
        }.getOrNull()
    }
}
