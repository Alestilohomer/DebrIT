package com.debrit.tv.data

import android.content.Context
import com.debrit.tv.core.model.DebrITSection
import com.debrit.tv.core.model.MetaPreview
import com.debrit.tv.core.model.StreamItem
import com.debrit.tv.core.network.AllDebridClient
import com.debrit.tv.core.network.CatalogEnricher
import com.debrit.tv.core.network.SectionMapper
import com.debrit.tv.core.network.StremioAddonClient
import com.debrit.tv.core.network.TmdbClient
import com.debrit.tv.ui.CatalogShelf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ResolvedStreamCandidate(
    val label: String,
    val directUrl: String,
    val filename: String,
    val sizeBytes: Long
)

class DebrITRepository(
    context: Context,
    private val settingsStore: DebrITSettingsStore = DebrITSettingsStore(context.applicationContext),
    private val addonClient: StremioAddonClient = StremioAddonClient()
) {
    private val tmdbClient = TmdbClient(
        apiKeyProvider = { settingsStore.load().tmdbApiKey },
        preferredLanguage = "es-ES"
    )

    private val enricher = CatalogEnricher(
        tmdbClient = tmdbClient,
        maxConcurrency = 4,
        cacheSize = 250
    )

    private val allDebridClient = AllDebridClient(
        apiKeyProvider = { settingsStore.load().allDebridApiKey },
        agentName = "DebrIT"
    )

    suspend fun loadShelvesForSection(section: DebrITSection): List<CatalogShelf> =
        withContext(Dispatchers.IO) {
            val settings = settingsStore.load()
            val input = settings.addonInput.trim()
            if (input.isEmpty()) return@withContext emptyList()

            val manifestResult = if (input.startsWith("{")) {
                addonClient.parseManifestFromJson(input)
            } else {
                addonClient.fetchManifest(input)
            }
            val manifest = manifestResult.getOrNull() ?: return@withContext emptyList()

            val baseUrl = input.removeSuffix("/").removeSuffix("/manifest.json")
            val matchingCatalogs = manifest.catalogs.filter { catalog ->
                SectionMapper.mapCatalog(catalog) == section
            }

            if (matchingCatalogs.isEmpty()) return@withContext emptyList()

            val shelves = mutableListOf<CatalogShelf>()
            for (catalogDef in matchingCatalogs) {
                val catalogRes = addonClient.fetchCatalog(
                    addonBaseUrl = baseUrl,
                    type = catalogDef.type,
                    catalogId = catalogDef.id
                ).getOrNull() ?: continue

                val enriched = if (settings.tmdbApiKey.isNotBlank()) {
                    enricher.enrichCatalog(catalogRes)
                } else {
                    catalogRes
                }

                if (enriched.metas.isNotEmpty()) {
                    shelves += CatalogShelf(
                        id = "${manifest.id}_${catalogDef.type}_${catalogDef.id}",
                        title = catalogDef.name,
                        items = enriched.metas
                    )
                }
            }
            shelves
        }

    suspend fun fetchAndResolveStreams(item: MetaPreview): Result<List<ResolvedStreamCandidate>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val settings = settingsStore.load()
                val input = settings.addonInput.trim()
                if (input.isEmpty()) {
                    throw IllegalStateException("No hay ningún addon JSON configurado en Ajustes.")
                }

                val baseUrl = input.removeSuffix("/").removeSuffix("/manifest.json")
                val streamResponse = addonClient.fetchStreams(
                    addonBaseUrl = baseUrl,
                    type = item.type,
                    itemId = item.id
                ).getOrThrow()

                val candidates = mutableListOf<ResolvedStreamCandidate>()
                for (stream in streamResponse.streams.take(8)) {
                    val resolved = resolveSingleStream(stream, settings.allDebridApiKey.isNotBlank())
                    if (resolved != null) {
                        candidates += resolved
                    }
                }

                if (candidates.isEmpty()) {
                    throw IllegalStateException("No se pudo resolver ningún enlace reproducible.")
                }
                candidates
            }
        }

    private suspend fun resolveSingleStream(
        stream: StreamItem,
        hasAllDebridKey: Boolean
    ): ResolvedStreamCandidate? {
        val label = stream.name ?: stream.title ?: "Stream"

        if (!stream.url.isNullOrBlank()) {
            val url = stream.url.orEmpty()
            if (hasAllDebridKey && !url.contains("alldebrid", ignoreCase = true) &&
                (url.startsWith("http") && url.contains("magnet", ignoreCase = true))
            ) {
                val unlocked = allDebridClient.unlockLink(url).getOrNull()
                if (unlocked != null) {
                    return ResolvedStreamCandidate(
                        label = label,
                        directUrl = unlocked.directUrl,
                        filename = unlocked.filename.ifBlank { label },
                        sizeBytes = unlocked.sizeBytes
                    )
                }
            }
            return ResolvedStreamCandidate(
                label = label,
                directUrl = url,
                filename = label,
                sizeBytes = 0L
            )
        }

        val infoHash = stream.infoHash?.trim().orEmpty()
        if (infoHash.isNotEmpty() && hasAllDebridKey) {
            val resolved = allDebridClient.resolveMagnetOrHash(infoHash).getOrNull()
            if (resolved != null) {
                return ResolvedStreamCandidate(
                    label = label,
                    directUrl = resolved.directUrl,
                    filename = resolved.filename.ifBlank { label },
                    sizeBytes = resolved.sizeBytes
                )
            }
        }

        return null
    }
}
