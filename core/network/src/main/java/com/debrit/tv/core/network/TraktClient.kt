package com.debrit.tv.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

data class TraktCredentials(
    val clientId: String,
    val clientSecret: String,
    val accessTokenProvider: () -> String?,
    val refreshTokenProvider: () -> String?,
    val onTokensUpdated: suspend (TraktTokenResponse) -> Unit
)

class TraktClient(
    private val credentials: TraktCredentials,
    private val httpClient: OkHttpClient = JsonClients.createOkHttpClient(),
    private val json: Json = JsonClients.lenientJson
) {
    private val authBaseUrl = "https://auth.trakt.tv"
    private val apiBaseUrl = "https://api.trakt.tv"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun requestDeviceCode(): Result<TraktDeviceCodeResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.encodeToString(TraktDeviceCodeRequest(credentials.clientId))
            val body = postJson("$authBaseUrl/oauth/device/code", payload, includeAuth = false)
            json.decodeFromString<TraktDeviceCodeResponse>(body.second)
        }
    }

    suspend fun pollDeviceToken(deviceCode: String): TraktPollResult = withContext(Dispatchers.IO) {
        try {
            val payload = json.encodeToString(
                TraktDeviceTokenRequest(
                    code = deviceCode,
                    clientId = credentials.clientId,
                    clientSecret = credentials.clientSecret
                )
            )
            val (code, raw) = postJson("$authBaseUrl/oauth/device/token", payload, includeAuth = false)
            when (code) {
                200 -> {
                    val tokens = json.decodeFromString<TraktTokenResponse>(raw)
                    credentials.onTokensUpdated(tokens)
                    TraktPollResult.Authorized(tokens)
                }
                400 -> TraktPollResult.Pending
                409 -> TraktPollResult.Error("El código ya fue aprobado")
                410 -> TraktPollResult.Expired
                418 -> TraktPollResult.Error("Código denegado por el usuario")
                429 -> TraktPollResult.SlowDown
                else -> TraktPollResult.Error("Trakt HTTP $code")
            }
        } catch (e: Exception) {
            TraktPollResult.Error(e.message ?: "Error consultando token")
        }
    }

    suspend fun refreshAccessToken(): Result<TraktTokenResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val refreshToken = credentials.refreshTokenProvider()?.trim()
                ?: throw IOException("No hay refresh_token de Trakt")
            val payload = json.encodeToString(
                TraktRefreshTokenRequest(
                    refreshToken = refreshToken,
                    clientId = credentials.clientId,
                    clientSecret = credentials.clientSecret
                )
            )
            val (code, raw) = postJson("$authBaseUrl/oauth/token", payload, includeAuth = false)
            if (code !in 200..299) throw IOException("Error refrescando token Trakt: HTTP $code")
            val tokens = json.decodeFromString<TraktTokenResponse>(raw)
            credentials.onTokensUpdated(tokens)
            tokens
        }
    }

    suspend fun scrobble(
        action: String, // "start", "pause", "stop"
        requestPayload: TraktScrobbleRequest
    ): Result<TraktScrobbleResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.encodeToString(requestPayload)
            val raw = authorizedPost("$apiBaseUrl/scrobble/$action", payload)
            json.decodeFromString<TraktScrobbleResponse>(raw)
        }
    }

    suspend fun syncHistoryAdd(requestPayload: TraktHistorySyncRequest): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = json.encodeToString(requestPayload)
                authorizedPost("$apiBaseUrl/sync/history", payload)
                Unit
            }
        }

    suspend fun getPlaybackProgress(limit: Int = 30): Result<List<TraktPlaybackItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = authorizedGet("$apiBaseUrl/sync/playback?limit=$limit")
                json.decodeFromString<List<TraktPlaybackItem>>(raw)
            }
        }

    private suspend fun authorizedGet(url: String): String {
        val token = credentials.accessTokenProvider()?.trim()
            ?: throw IOException("Usuario de Trakt no autenticado")

        val first = executeGet(url, token)
        if (first.first == 401) {
            val refreshed = refreshAccessToken().getOrThrow()
            val retry = executeGet(url, refreshed.accessToken)
            if (retry.first !in 200..299) throw IOException("Trakt GET HTTP ${retry.first}")
            return retry.second
        }
        if (first.first !in 200..299) throw IOException("Trakt GET HTTP ${first.first}")
        return first.second
    }

    private suspend fun authorizedPost(url: String, jsonPayload: String): String {
        val token = credentials.accessTokenProvider()?.trim()
            ?: throw IOException("Usuario de Trakt no autenticado")

        val first = postJson(url, jsonPayload, includeAuth = true, bearerToken = token)
        if (first.first == 401) {
            val refreshed = refreshAccessToken().getOrThrow()
            val retry = postJson(url, jsonPayload, includeAuth = true, bearerToken = refreshed.accessToken)
            if (retry.first !in 200..299) throw IOException("Trakt POST HTTP ${retry.first}")
            return retry.second
        }
        if (first.first !in 200..299) throw IOException("Trakt POST HTTP ${first.first}")
        return first.second
    }

    private fun executeGet(url: String, bearerToken: String): Pair<Int, String> {
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Content-Type", "application/json")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", credentials.clientId)
            .header("Authorization", "Bearer $bearerToken")
            .build()

        httpClient.newCall(request).execute().use { response ->
            return response.code to (response.body?.string() ?: "")
        }
    }

    private fun postJson(
        url: String,
        jsonPayload: String,
        includeAuth: Boolean,
        bearerToken: String? = null
    ): Pair<Int, String> {
        val builder = Request.Builder()
            .url(url)
            .post(jsonPayload.toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", credentials.clientId)

        if (includeAuth && !bearerToken.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $bearerToken")
        }

        httpClient.newCall(builder.build()).execute().use { response ->
            return response.code to (response.body?.string() ?: "")
        }
    }
}
