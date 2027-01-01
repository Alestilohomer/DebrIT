package com.debrit.tv.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TraktDeviceCodeRequest(
    @SerialName("client_id") val clientId: String
)

@Serializable
data class TraktDeviceCodeResponse(
    @SerialName("device_code") val deviceCode: String,
    @SerialName("user_code") val userCode: String,
    @SerialName("verification_url") val verificationUrl: String,
    @SerialName("expires_in") val expiresIn: Int = 600,
    val interval: Int = 5
)

@Serializable
data class TraktDeviceTokenRequest(
    val code: String,
    @SerialName("client_id") val clientId: String,
    @SerialName("client_secret") val clientSecret: String
)

@Serializable
data class TraktRefreshTokenRequest(
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("client_id") val clientId: String,
    @SerialName("client_secret") val clientSecret: String,
    @SerialName("redirect_uri") val redirectUri: String = "urn:ietf:wg:oauth:2.0:oob",
    @SerialName("grant_type") val grantType: String = "refresh_token"
)

@Serializable
data class TraktTokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String = "bearer",
    @SerialName("expires_in") val expiresIn: Long = 0L,
    @SerialName("refresh_token") val refreshToken: String = "",
    val scope: String = "",
    @SerialName("created_at") val createdAt: Long = 0L
)

@Serializable
data class TraktIds(
    val imdb: String? = null,
    val tmdb: Int? = null,
    val trakt: Int? = null
)

@Serializable
data class TraktMoviePayload(
    val title: String? = null,
    val year: Int? = null,
    val ids: TraktIds
)

@Serializable
data class TraktShowPayload(
    val title: String? = null,
    val year: Int? = null,
    val ids: TraktIds
)

@Serializable
data class TraktEpisodePayload(
    val season: Int,
    val number: Int
)

@Serializable
data class TraktScrobbleRequest(
    val movie: TraktMoviePayload? = null,
    val show: TraktShowPayload? = null,
    val episode: TraktEpisodePayload? = null,
    val progress: Float,
    @SerialName("app_version") val appVersion: String = "0.1.0"
)

@Serializable
data class TraktScrobbleResponse(
    val id: Long = 0L,
    val action: String = "",
    val progress: Float = 0f
)

@Serializable
data class TraktHistorySyncRequest(
    val movies: List<TraktMoviePayload> = emptyList(),
    val episodes: List<TraktEpisodeSyncItem> = emptyList()
)

@Serializable
data class TraktEpisodeSyncItem(
    val season: Int,
    val number: Int,
    @SerialName("watched_at") val watchedAt: String? = null
)

@Serializable
data class TraktPlaybackItem(
    val id: Long = 0L,
    val progress: Float = 0f,
    val pausedAt: String? = null,
    val type: String = "",
    val movie: TraktMoviePayload? = null,
    val show: TraktShowPayload? = null,
    val episode: TraktEpisodePayload? = null
)

sealed interface TraktPollResult {
    data class Authorized(val tokens: TraktTokenResponse) : TraktPollResult
    data object Pending : TraktPollResult
    data object SlowDown : TraktPollResult
    data object Expired : TraktPollResult
    data class Error(val message: String) : TraktPollResult
}
