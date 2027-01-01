package com.debrit.tv.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.debrit.tv.core.model.DebrITSection
import com.debrit.tv.core.model.MetaPreview
import com.debrit.tv.data.DebrITRepository
import com.debrit.tv.data.ResolvedStreamCandidate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HomeViewModel(context: Context) {
    private val repository = DebrITRepository(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var loadJob: Job? = null

    var isLoading by mutableStateOf(false)
        private set

    var shelves by mutableStateOf<List<CatalogShelf>>(emptyList())
        private set

    var featuredItem by mutableStateOf<MetaPreview?>(null)
        private set

    var statusMessage by mutableStateOf<String?>(null)
        private set

    fun loadSection(section: DebrITSection) {
        if (section == DebrITSection.SETTINGS || section == DebrITSection.SEARCH) return

        loadJob?.cancel()
        loadJob = scope.launch {
            isLoading = true
            statusMessage = null

            val liveShelves = repository.loadShelvesForSection(section)
            if (liveShelves.isNotEmpty()) {
                shelves = liveShelves
                featuredItem = liveShelves.firstOrNull()?.items?.firstOrNull()
            } else {
                val fallbackState = DemoCatalogProvider.buildSection(section)
                shelves = fallbackState.shelves
                featuredItem = fallbackState.featuredItem
                statusMessage = "Mostrando vista previa. Añade tus addons JSON o vincula Trakt en Ajustes."
            }
            isLoading = false
        }
    }

    fun resolveAndPlay(
        item: MetaPreview,
        onStreamReady: (MetaPreview, ResolvedStreamCandidate) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            statusMessage = "Resolviendo stream con AllDebrid..."
            val result = repository.fetchAndResolveStreams(item)
            result.fold(
                onSuccess = { candidates ->
                    statusMessage = null
                    onStreamReady(item, candidates.first())
                },
                onFailure = { error ->
                    val msg = error.message ?: "Error al resolver stream"
                    statusMessage = msg
                    onError(msg)
                }
            )
        }
    }
}