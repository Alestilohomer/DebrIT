package com.debrit.tv.ui.details

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.debrit.tv.core.model.MetaPreview
import com.debrit.tv.data.DebrITRepository
import com.debrit.tv.data.ResolvedStreamCandidate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DetailsViewModel(context: Context) {
    private val repository = DebrITRepository(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var resolveJob: Job? = null

    var streams by mutableStateOf<List<ResolvedStreamCandidate>>(emptyList())
        private set

    var isResolving by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun resolveStreams(item: MetaPreview) {
        resolveJob?.cancel()
        resolveJob = scope.launch {
            isResolving = true
            errorMessage = null
            streams = emptyList()

            val result = repository.fetchAndResolveStreams(item)
            result.fold(
                onSuccess = { candidates ->
                    streams = candidates
                    if (candidates.isEmpty()) {
                        errorMessage = "No se encontraron enlaces disponibles."
                    }
                },
                onFailure = { err ->
                    errorMessage = err.message ?: "Error al resolver streams."
                }
            )
            isResolving = false
        }
    }

    fun clear() {
        resolveJob?.cancel()
        streams = emptyList()
        errorMessage = null
        isResolving = false
    }
}
