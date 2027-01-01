package com.debrit.tv.data

import android.content.Context
import com.debrit.tv.core.database.AddonSourceEntity
import com.debrit.tv.core.database.DebrITDatabase
import com.debrit.tv.core.model.DebrITSection
import com.debrit.tv.core.model.MetaPreview
import com.debrit.tv.core.model.StreamItem
import com.debrit.tv.core.network.AllDebridClient
import com.debrit.tv.core.network.CatalogEnricher
import com.debrit.tv.core.network.SectionMapper
import com.debrit.tv.core.network.StremioAddonClient
import com.debrit.tv.core.network.TmdbClient
import com.debrit.tv.core.network.TraktClient
import com.debrit.tv.core.network.TraktCredentials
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
    private val addonClient: StremioAddonClient = StremioAddonClient(),
    private val database: DebrITDatabase = DebrITDatabase.getInstance(context.applicationContext)
) {
    private val addonDao = database.addonSourceDao()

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

    suspend fun getEnabledAddons(): List<AddonSourceEntity> = withContext(Dispatchers.IO) {
        val dbAddons = addonDao.getEnabled()
        if (dbAddons.isNotEmpty()) return@withContext dbAddons

        // Compatibilidad con el campo único heredado de settingsStore
        val legacyInput = settingsStore.load().addonInput.trim()
        if (legacyInput.isEmpty()) return@withContext emptyList()

        val manifest = if (legacyInput.startsWith("{")) {
            addonClient.parseManifestFromJson(legacyInput).getOrNull()
        } else {
            addonClient.fetchManifest(legacyInput).getOrNull()
        } ?: return@withContext emptyList()

        val entity = AddonSourceEntity(
            id = manifest.id,
            name = manifest.name,
            manifestUrl = if (legacyInput.startsWith("{")) "" else legacyInput,
            rawManifestJson = if (legacyInput.startsWith("{")) legacyInput else null,
            isEnabled = true
        )
        addonDao.upsert(entity)
        listOf(entity)
    }

    suspend fun loadShelvesForSection(section: DebrITSection): List<CatalogShelf> =
        withContext(Dispatchers.IO) {
            val settings = settingsStore.load()
            val shelves = mutableListOf<CatalogShelf>()

            // En Inicio añadimos primero el carrusel real de "Seguir viendo" de Trakt si está vinculado
            if (section == DebrITSection.HOME) {
                loadTraktContinueWatchingShelf(settings)?.let { traktShelf ->
                    shelves += traktShelf
                }
            }

            val addons = getEnabledAddons()
            for (addon in addons) {
                val manifestResult = if (!addon.rawManifestJson.isNullOrBlank()) {
                    addonClient.parseManifestFromJson(addon.rawManifestJson)
                } else {
                    addonClient.fetchManifest(addon.manifestUrl)
                }
                val manifest = manifestResult.getOrNull() ?: continue

                val baseUrl = addon.manifestUrl
                    .trim()
                    .removeSuffix("/")
                    .removeSuffix("/manifest.json")
                if (baseUrl.isEmpty()) continue

                val matchingCatalogs = manifest.catalogs.filter { catalog ->
                    SectionMapper.mapCatalog(catalog) == section
                }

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
                            id = "${addon.id}_${catalogDef.type}_${catalogDef.id}",
                            title = "${catalogDef.name} (${addon.name})",
                            items = enriched.metas
                        )
                    }
                }
            }

            shelves
        }

    private suspend fun loadTraktContinueWatchingShelf(
        settings: DebrITSettingsState
    ): CatalogShelf? {
        if (settings.traktClientId.isBlank() ||
            settings.traktClientSecret.isBlank() ||
            settings.traktAccessToken.isBlank()
        ) {
            return null
        }

        val traktClient = TraktClient(
            credentials = TraktCredentials(
                clientId = settings.traktClientId.trim(),
                clientSecret = settings.traktClientSecret.trim(),
                accessTokenProvider = { settingsStore.load().traktAccessToken },
                refreshTokenProvider = { settingsStore.load().traktRefreshToken },
                onTokensUpdated = { tokens ->
                    val current = settingsStore.load()
                    settingsStore.save(
                        current.copy(
                            traktAccessToken = tokens.accessToken,
                            traktRefreshToken = tokens.refreshToken
                        )
                    )
                }
            )
        )

        val playbackItems = traktClient.getPlaybackProgress(limit = 20).getOrNull() ?: return null
        if (playbackItems.isEmpty()) return null

        val metas = playbackItems.mapNotNull { pb ->
            when {
                pb.movie != null -> {
                    val movie = pb.movie!!
                    val id = movie.ids.imdb
                        ?: movie.ids.tmdb?.let { "tmdb:$it" }
                        ?: return@mapNotNull null
                    val rawMeta = MetaPreview(
                        id = id,
                        type = "movie",
                        name = movie.title ?: "Película",
                        releaseInfo = movie.year?.toString(),
                        description = "Progreso en Trakt: ${pb.progress.toInt()}%"
                    )
                    if (settings.tmdbApiKey.isNotBlank()) enricher.enrichMeta(rawMeta) else rawMeta
                }
                pb.show != null -> {
                    val show = pb.show!!
                    val id = show.ids.imdb
                        ?: show.ids.tmdb?.let { "tmdb:$it" }
                        ?: return@mapNotNull null
                    val epLabel = pb.episode?.let { "T${it.season}E${it.number} • " }.orEmpty()
                    val rawMeta = MetaPreview(
                        id = id,
                        type = "series",
                        name = show.title ?: "Serie",
                        releaseInfo = show.year?.toString(),
                        description = "${epLabel}Progreso en Trakt: ${pb.progress.toInt()}%"
                    )
                    if (settings.tmdbApiKey.isNotBlank()) enricher.enrichMeta(rawMeta) else rawMeta
                }
                else -> null
            }
        }

        if (metas.isEmpty()) return null

        return CatalogShelf(
            id = "trakt_continue_watching",
            title = "Seguir viendo (Trakt)",
            items = metas
        )
    }

    suspend fun fetchAndResolveStreams(item: MetaPreview): Result<List<ResolvedStreamCandidate>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val settings = settingsStore.load()
                val addons = getEnabledAddons().filter { it.manifestUrl.isNotBlank() }
                if (addons.isEmpty()) {
                    throw IllegalStateException("No hay ningún addon JSON activo en Ajustes.")
                }

                val candidates = mutableListOf<ResolvedStreamCandidate>()
                for (addon in addons) {
                    val baseUrl = addon.manifestUrl
                        .trim()
                        .removeSuffix("/")
                        .removeSuffix("/manifest.json")

                    val streamResponse = addonClient.fetchStreams(
                        addonBaseUrl = baseUrl,
                        type = item.type,
                        itemId = item.id
                    ).getOrNull() ?: continue

                    for (stream in streamResponse.streams.take(6)) {
                        val resolved = resolveSingleStream(
                            stream = stream,
                            addonName = addon.name,
                            hasAllDebridKey = settings.allDebridApiKey.isNotBlank()
                        )
                        if (resolved != null) {
                            candidates += resolved
                        }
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
        addonName: String,
        hasAllDebridKey: Boolean
    ): ResolvedStreamCandidate? {
        val rawLabel = stream.name ?: stream.title ?: "Stream"
        val label = "[$addonName] $rawLabel"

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
                        filename = unlocked.filename.ifBlank { rawLabel },
                        sizeBytes = unlocked.sizeBytes
                    )
                }
            }
            return ResolvedStreamCandidate(
                label = label,
                directUrl = url,
                filename = rawLabel,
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
                    filename = resolved.filename.ifBlank { rawLabel },
                    sizeBytes = resolved.sizeBytes
                )
            }
        }

        return null
    }
}