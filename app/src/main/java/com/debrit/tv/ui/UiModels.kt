package com.debrit.tv.ui

import androidx.compose.runtime.Immutable
import com.debrit.tv.core.model.DebrITSection
import com.debrit.tv.core.model.MetaPreview

@Immutable
data class CatalogShelf(
    val id: String,
    val title: String,
    val items: List<MetaPreview>
)

@Immutable
data class SectionUiState(
    val section: DebrITSection,
    val shelves: List<CatalogShelf>,
    val featuredItem: MetaPreview? = null
)

object DemoCatalogProvider {
    fun buildSection(section: DebrITSection): SectionUiState {
        val shelves = when (section) {
            DebrITSection.HOME -> listOf(
                CatalogShelf(
                    id = "continue_watching",
                    title = "Seguir viendo (Trakt)",
                    items = listOf(
                        MetaPreview(
                            id = "tt15239678",
                            type = "movie",
                            name = "Dune: Parte Dos",
                            releaseInfo = "2024",
                            description = "Paul Atreides se une a los Fremen para emprender una guerra de venganza contra los conspiradores que destruyeron a su familia."
                        ),
                        MetaPreview(
                            id = "tt0903747",
                            type = "series",
                            name = "Breaking Bad",
                            releaseInfo = "2008",
                            description = "Un profesor de química de secundaria diagnosticado con cáncer comienza a fabricar metanfetamina para asegurar el futuro de su familia."
                        )
                    )
                ),
                CatalogShelf(
                    id = "home_trending",
                    title = "Tendencias de hoy",
                    items = sampleItems("home", "Destacado", "movie", 8)
                )
            )
            DebrITSection.MOVIES -> listOf(
                CatalogShelf("movies_4k", "4K HDR / Dolby Vision", sampleItems("m4k", "Película", "movie", 10)),
                CatalogShelf("movies_popular", "Populares esta semana", sampleItems("mpop", "Estreno", "movie", 10)),
                CatalogShelf("movies_scifi", "Ciencia ficción", sampleItems("msci", "Sci-Fi", "movie", 8))
            )
            DebrITSection.SERIES -> listOf(
                CatalogShelf("series_airing", "En emisión", sampleItems("sair", "Serie", "series", 10)),
                CatalogShelf("series_top", "Mejor valoradas", sampleItems("stop", "Top Serie", "series", 10))
            )
            DebrITSection.KIDS -> listOf(
                CatalogShelf("kids_movies", "Películas infantiles", sampleItems("km", "Infantil", "movie", 8)),
                CatalogShelf("kids_series", "Dibujos y series", sampleItems("ks", "Serie Kids", "series", 8))
            )
            DebrITSection.MUSIC -> listOf(
                CatalogShelf("music_concerts", "Conciertos en directo", sampleItems("mc", "Concierto", "movie", 8)),
                CatalogShelf("music_docs", "Especiales musicales", sampleItems("md", "Especial", "movie", 6))
            )
            DebrITSection.DOCS -> listOf(
                CatalogShelf("docs_nature", "Naturaleza y ciencia", sampleItems("dn", "Documental", "movie", 8)),
                CatalogShelf("docs_history", "Historia", sampleItems("dh", "Historia", "series", 6))
            )
            DebrITSection.SEARCH,
            DebrITSection.SETTINGS -> emptyList()
        }

        return SectionUiState(
            section = section,
            shelves = shelves,
            featuredItem = shelves.firstOrNull()?.items?.firstOrNull()
        )
    }

    private fun sampleItems(prefix: String, label: String, type: String, count: Int): List<MetaPreview> =
        (1..count).map { idx ->
            MetaPreview(
                id = "${prefix}_$idx",
                type = type,
                name = "$label #$idx",
                releaseInfo = (2018 + (idx % 8)).toString(),
                description = "Sinopsis enriquecida desde TMDb al configurar tu API Key en Ajustes."
            )
        }
}
