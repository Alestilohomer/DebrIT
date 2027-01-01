package com.debrit.tv.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

class AllDebridClient(
    private val apiKeyProvider: () -> String?,
    private val agentName: String = "DebrIT",
    private val httpClient: OkHttpClient = JsonClients.createOkHttpClient(),
    private val json: Json = JsonClients.lenientJson
) {
    private val baseUrl = "https://api.alldebrid.com/v4"

    suspend fun unlockLink(link: String, maxDelayedPolls: Int = 8): Result<ResolvedDebridStream> =
        withContext(Dispatchers.IO) {
            runCatching {
                val apiKey = requireApiKey()
                val formBody = FormBody.Builder()
                    .add("link", link)
                    .build()

                val url = "$baseUrl/link/unlock".toHttpUrl().newBuilder()
                    .addQueryParameter("agent", agentName)
                    .addQueryParameter("apikey", apiKey)
                    .build()

                val envelope = postJson<AllDebridUnlockData>(url.toString(), formBody)
                val data = envelope.data ?: throw IOException("Respuesta AllDebrid sin datos")

                if (data.delayed != 0 && data.id.isNotBlank()) {
                    val unlockedUrl = pollDelayedLink(apiKey, data.id, maxDelayedPolls)
                    ResolvedDebridStream(
                        directUrl = unlockedUrl,
                        filename = data.filename,
                        sizeBytes = data.filesize,
                        isReady = true
                    )
                } else {
                    if (data.link.isBlank()) throw IOException("AllDebrid no devolvió enlace directo")
                    ResolvedDebridStream(
                        directUrl = data.link,
                        filename = data.filename,
                        sizeBytes = data.filesize,
                        isReady = true
                    )
                }
            }
        }

    suspend fun resolveMagnetOrHash(
        magnetOrHash: String,
        pollAttempts: Int = 4,
        pollDelayMs: Long = 1_500L
    ): Result<ResolvedDebridStream> = withContext(Dispatchers.IO) {
        runCatching {
            val apiKey = requireApiKey()
            val magnetUri = if (magnetOrHash.startsWith("magnet:", ignoreCase = true)) {
                magnetOrHash
            } else {
                "magnet:?xt=urn:btih:${magnetOrHash.trim()}"
            }

            val uploadUrl = "$baseUrl/magnet/upload".toHttpUrl().newBuilder()
                .addQueryParameter("agent", agentName)
                .addQueryParameter("apikey", apiKey)
                .build()

            val uploadBody = FormBody.Builder()
                .add("magnets[]", magnetUri)
                .build()

            val uploaded = postJson<AllDebridMagnetUploadData>(uploadUrl.toString(), uploadBody)
                .data?.magnets?.firstOrNull()
                ?: throw IOException("No se pudo registrar el magnet en AllDebrid")

            var bestLink: AllDebridMagnetLink? = null
            var filename = uploaded.name
            var size = uploaded.size

            repeat(pollAttempts) { attempt ->
                val status = fetchMagnetStatus(apiKey, uploaded.id)
                if (status != null) {
                    filename = status.filename.ifBlank { filename }
                    size = if (status.size > 0L) status.size else size
                    bestLink = status.links.maxByOrNull { it.size }
                    if (bestLink != null) return@repeat
                }
                if (attempt < pollAttempts - 1) delay(pollDelayMs)
            }

            val candidate = bestLink ?: throw IOException("El magnet aún no está listo en AllDebrid")
            val unlocked = unlockLink(candidate.link).getOrThrow()
            unlocked.copy(
                filename = candidate.filename.ifBlank { filename },
                sizeBytes = if (candidate.size > 0L) candidate.size else size
            )
        }
    }

    private fun fetchMagnetStatus(apiKey: String, magnetId: Long): AllDebridMagnetStatus? {
        val url = "$baseUrl/magnet/status".toHttpUrl().newBuilder()
            .addQueryParameter("agent", agentName)
            .addQueryParameter("apikey", apiKey)
            .addQueryParameter("id", magnetId.toString())
            .build()

        val request = Request.Builder().url(url).get().build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            val envelope = json.decodeFromString<AllDebridEnvelope<AllDebridMagnetStatusData>>(body)
            return envelope.data?.magnets?.firstOrNull()
        }
    }

    private suspend fun pollDelayedLink(
        apiKey: String,
        delayedId: String,
        maxPolls: Int
    ): String {
        repeat(maxPolls) {
            delay(2_000L)
            val formBody = FormBody.Builder()
                .add("id", delayedId)
                .build()
            val url = "$baseUrl/link/delayed".toHttpUrl().newBuilder()
                .addQueryParameter("agent", agentName)
                .addQueryParameter("apikey", apiKey)
                .build()
            val envelope = postJson<AllDebridDelayedData>(url.toString(), formBody)
            val data = envelope.data
            if (data != null && data.status == 2 && data.link.isNotBlank()) {
                return data.link
            }
        }
        throw IOException("Tiempo de espera agotado desbloqueando enlace diferido")
    }

    private inline fun <reified T> postJson(url: String, body: FormBody): AllDebridEnvelope<T> {
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string() ?: throw IOException("AllDebrid respuesta vacía")
            if (!response.isSuccessful) {
                throw IOException("AllDebrid HTTP ${response.code}")
            }
            val envelope = json.decodeFromString<AllDebridEnvelope<T>>(raw)
            if (!envelope.status.equals("success", ignoreCase = true)) {
                val err = envelope.error
                throw IOException("AllDebrid error ${err?.code}: ${err?.message}")
            }
            return envelope
        }
    }

    private fun requireApiKey(): String =
        apiKeyProvider()?.trim()?.takeIf { it.isNotEmpty() }
            ?: throw IOException("API Key de AllDebrid no configurada")
}
