package com.debrit.tv.ui.search

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.debrit.tv.core.model.DebrITSection
import com.debrit.tv.core.model.MetaPreview
import com.debrit.tv.data.DebrITRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchViewModel(context: Context) {
    private val repository = DebrITRepository(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var searchJob: Job? = null

    var query by mutableStateOf("")
        private set

    var results by mutableStateOf<List<MetaPreview>>(emptyList())
        private set

    var isSearching by mutableStateOf(false)
        private set

    var statusMessage by mutableStateOf<String?>(null)
        private set

    fun updateQuery(newQuery: String) {
        query = newQuery
        searchJob?.cancel()

        val trimmed = newQuery.trim()
        if (trimmed.length < 2) {
            results = emptyList()
            isSearching = false
            statusMessage = if (trimmed.isEmpty()) {
                "Escribe al menos 2 caracteres para buscar en tus catálogos JSON."
            } else {
                null
            }
            return
        }

        searchJob = scope.launch {
            delay(300L)
            isSearching = true
            statusMessage = null

            val sectionsToScan = listOf(
                DebrITSection.HOME,
                DebrITSection.MOVIES,
                DebrITSection.SERIES,
                DebrITSection.KIDS,
                DebrITSection.MUSIC,
                DebrITSection.DOCS
            )

            val needle = trimmed.lowercase()
            val seenIds = HashSet<String>()
            val matches = mutableListOf<MetaPreview>()

            for (section in sectionsToScan) {
                val shelves = repository.loadShelvesForSection(section)
                for (shelf in shelves) {
                    for (item in shelf.items) {
                        val key = "${item.type}:${item.id}"
                        if (key in seenIds) continue

                        val hayMatch = item.name.lowercase().contains(needle) ||
                            (item.description?.lowercase()?.contains(needle) == true) ||
                            (item.releaseInfo?.lowercase()?.contains(needle) == true)

                        if (hayMatch) {
                            seenIds += key
                            matches += item
                        }
                    }
                }
            }

            results = matches
            isSearching = false
            if (matches.isEmpty()) {
                statusMessage = "Sin resultados para \"$trimmed\" en los catálogos cargados."
            }
        }
    }

    fun clear() {
        searchJob?.cancel()
        query = ""
        results = emptyList()
        isSearching = false
        statusMessage = null
    }
}
