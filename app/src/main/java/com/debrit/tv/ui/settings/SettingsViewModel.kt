package com.debrit.tv.ui.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.debrit.tv.core.network.StremioAddonClient
import com.debrit.tv.core.network.TraktClient
import com.debrit.tv.core.network.TraktCredentials
import com.debrit.tv.core.network.TraktDeviceCodeResponse
import com.debrit.tv.core.network.TraktPollResult
import com.debrit.tv.core.player.DolbyVisionMode
import com.debrit.tv.core.player.PlayerEngineMode
import com.debrit.tv.data.DebrITSettingsState
import com.debrit.tv.data.DebrITSettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SettingsViewModel(
    context: Context
) {
    private val store = DebrITSettingsStore(context.applicationContext)
    private val addonClient = StremioAddonClient()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pollingJob: Job? = null

    var state by mutableStateOf(store.load())
        private set

    var statusMessage by mutableStateOf<String?>(null)
        private set

    var traktDeviceCode by mutableStateOf<TraktDeviceCodeResponse?>(null)
        private set

    var isPollingTrakt by mutableStateOf(false)
        private set

    fun updateAddonInput(value: String) {
        state = state.copy(addonInput = value)
    }

    fun updateTmdbApiKey(value: String) {
        state = state.copy(tmdbApiKey = value)
    }

    fun updateAllDebridApiKey(value: String) {
        state = state.copy(allDebridApiKey = value)
    }

    fun updateTraktClientId(value: String) {
        state = state.copy(traktClientId = value)
    }

    fun updateTraktClientSecret(value: String) {
        state = state.copy(traktClientSecret = value)
    }

    fun updateExternalPackage(value: String) {
        state = state.copy(externalPackageName = value)
    }

    fun setEngineMode(mode: PlayerEngineMode) {
        state = state.copy(engineMode = mode)
        store.save(state)
    }

    fun setAutoFrameRate(enabled: Boolean) {
        state = state.copy(enableAutoFrameRate = enabled)
        store.save(state)
    }

    fun setResolutionMatch(enabled: Boolean) {
        state = state.copy(enableResolutionMatch = enabled)
        store.save(state)
    }

    fun setAudioPassthrough(enabled: Boolean) {
        state = state.copy(enableAudioPassthrough = enabled)
        store.save(state)
    }

    fun setDolbyVisionMode(mode: DolbyVisionMode) {
        state = state.copy(dolbyVisionMode = mode)
        store.save(state)
    }

    fun saveAllSettings() {
        store.save(state)
        statusMessage = "Ajustes guardados."
    }

    fun validateAndSaveAddon() {
        val input = state.addonInput.trim()
        if (input.isEmpty()) {
            statusMessage = "Introduce una URL de manifest.json o un JSON válido."
            return
        }

        scope.launch {
            statusMessage = "Validando manifiesto..."
            val result = if (input.startsWith("{")) {
                addonClient.parseManifestFromJson(input)
            } else {
                addonClient.fetchManifest(input)
            }

            result.fold(
                onSuccess = { manifest ->
                    state = state.copy(addonName = "${manifest.name} (${manifest.catalogs.size} catálogos)")
                    store.save(state)
                    statusMessage = "Addon OK: ${manifest.name}"
                },
                onFailure = { error ->
                    statusMessage = "Error en addon: ${error.message}"
                }
            )
        }
    }

    fun startTraktDeviceAuth() {
        if (state.traktClientId.isBlank() || state.traktClientSecret.isBlank()) {
            statusMessage = "Rellena Client ID y Client Secret de Trakt primero."
            return
        }

        pollingJob?.cancel()
        store.save(state)

        val traktClient = buildTraktClient()
        scope.launch {
            statusMessage = "Solicitando código de dispositivo a Trakt..."
            val codeResult = traktClient.requestDeviceCode()
            codeResult.fold(
                onSuccess = { codeResp ->
                    traktDeviceCode = codeResp
                    isPollingTrakt = true
                    statusMessage = "Activa en ${codeResp.verificationUrl} con código ${codeResp.userCode}"

                    pollingJob = launch {
                        val intervalMs = (codeResp.interval.coerceAtLeast(3)) * 1000L
                        val deadline = System.currentTimeMillis() + (codeResp.expiresIn * 1000L)

                        while (System.currentTimeMillis() < deadline) {
                            delay(intervalMs)
                            when (val poll = traktClient.pollDeviceToken(codeResp.deviceCode)) {
                                is TraktPollResult.Authorized -> {
                                    isPollingTrakt = false
                                    traktDeviceCode = null
                                    statusMessage = "Trakt vinculado correctamente."
                                    break
                                }
                                TraktPollResult.Pending -> Unit
                                TraktPollResult.SlowDown -> delay(5_000L)
                                TraktPollResult.Expired -> {
                                    isPollingTrakt = false
                                    statusMessage = "El código de Trakt caducó. Genera uno nuevo."
                                    break
                                }
                                is TraktPollResult.Error -> {
                                    isPollingTrakt = false
                                    statusMessage = "Trakt: ${poll.message}"
                                    break
                                }
                            }
                        }
                    }
                },
                onFailure = { err ->
                    statusMessage = "Error Trakt: ${err.message}"
                }
            )
        }
    }

    fun disconnectTrakt() {
        pollingJob?.cancel()
        isPollingTrakt = false
        traktDeviceCode = null
        state = state.copy(traktAccessToken = "", traktRefreshToken = "")
        store.save(state)
        statusMessage = "Trakt desvinculado."
    }

    private fun buildTraktClient(): TraktClient = TraktClient(
        credentials = TraktCredentials(
            clientId = state.traktClientId.trim(),
            clientSecret = state.traktClientSecret.trim(),
            accessTokenProvider = { state.traktAccessToken },
            refreshTokenProvider = { state.traktRefreshToken },
            onTokensUpdated = { tokens ->
                state = state.copy(
                    traktAccessToken = tokens.accessToken,
                    traktRefreshToken = tokens.refreshToken
                )
                store.save(state)
            }
        )
    )
}
