package com.debrit.tv.data

import android.content.Context
import android.content.SharedPreferences
import com.debrit.tv.core.player.DolbyVisionMode
import com.debrit.tv.core.player.PlaybackConfig
import com.debrit.tv.core.player.PlayerEngineMode

data class DebrITSettingsState(
    val addonInput: String = "",
    val addonName: String = "",
    val tmdbApiKey: String = "",
    val allDebridApiKey: String = "",
    val traktClientId: String = "",
    val traktClientSecret: String = "",
    val traktAccessToken: String = "",
    val traktRefreshToken: String = "",
    val engineMode: PlayerEngineMode = PlayerEngineMode.MEDIA3_INTERNAL,
    val externalPackageName: String = "org.xbmc.kodi",
    val enableAutoFrameRate: Boolean = true,
    val enableResolutionMatch: Boolean = false,
    val enableAudioPassthrough: Boolean = true,
    val dolbyVisionMode: DolbyVisionMode = DolbyVisionMode.NATIVE
) {
    fun toPlaybackConfig(): PlaybackConfig = PlaybackConfig(
        engineMode = engineMode,
        externalPackageName = externalPackageName.ifBlank { "org.xbmc.kodi" },
        enableAutoFrameRate = enableAutoFrameRate,
        enableResolutionMatch = enableResolutionMatch,
        enableAudioPassthrough = enableAudioPassthrough,
        dolbyVisionMode = dolbyVisionMode
    )
}

class DebrITSettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("debrit_tv_settings", Context.MODE_PRIVATE)

    fun load(): DebrITSettingsState = DebrITSettingsState(
        addonInput = prefs.getString(KEY_ADDON_INPUT, "").orEmpty(),
        addonName = prefs.getString(KEY_ADDON_NAME, "").orEmpty(),
        tmdbApiKey = prefs.getString(KEY_TMDB_KEY, "").orEmpty(),
        allDebridApiKey = prefs.getString(KEY_ALLDEBRID_KEY, "").orEmpty(),
        traktClientId = prefs.getString(KEY_TRAKT_CLIENT_ID, "").orEmpty(),
        traktClientSecret = prefs.getString(KEY_TRAKT_CLIENT_SECRET, "").orEmpty(),
        traktAccessToken = prefs.getString(KEY_TRAKT_ACCESS_TOKEN, "").orEmpty(),
        traktRefreshToken = prefs.getString(KEY_TRAKT_REFRESH_TOKEN, "").orEmpty(),
        engineMode = prefs.getString(KEY_ENGINE_MODE, PlayerEngineMode.MEDIA3_INTERNAL.name)
            ?.let { runCatching { PlayerEngineMode.valueOf(it) }.getOrNull() }
            ?: PlayerEngineMode.MEDIA3_INTERNAL,
        externalPackageName = prefs.getString(KEY_EXTERNAL_PKG, "org.xbmc.kodi") ?: "org.xbmc.kodi",
        enableAutoFrameRate = prefs.getBoolean(KEY_AFR, true),
        enableResolutionMatch = prefs.getBoolean(KEY_RES_MATCH, false),
        enableAudioPassthrough = prefs.getBoolean(KEY_PASSTHROUGH, true),
        dolbyVisionMode = prefs.getString(KEY_DV_MODE, DolbyVisionMode.NATIVE.name)
            ?.let { runCatching { DolbyVisionMode.valueOf(it) }.getOrNull() }
            ?: DolbyVisionMode.NATIVE
    )

    fun save(state: DebrITSettingsState) {
        prefs.edit()
            .putString(KEY_ADDON_INPUT, state.addonInput)
            .putString(KEY_ADDON_NAME, state.addonName)
            .putString(KEY_TMDB_KEY, state.tmdbApiKey)
            .putString(KEY_ALLDEBRID_KEY, state.allDebridApiKey)
            .putString(KEY_TRAKT_CLIENT_ID, state.traktClientId)
            .putString(KEY_TRAKT_CLIENT_SECRET, state.traktClientSecret)
            .putString(KEY_TRAKT_ACCESS_TOKEN, state.traktAccessToken)
            .putString(KEY_TRAKT_REFRESH_TOKEN, state.traktRefreshToken)
            .putString(KEY_ENGINE_MODE, state.engineMode.name)
            .putString(KEY_EXTERNAL_PKG, state.externalPackageName)
            .putBoolean(KEY_AFR, state.enableAutoFrameRate)
            .putBoolean(KEY_RES_MATCH, state.enableResolutionMatch)
            .putBoolean(KEY_PASSTHROUGH, state.enableAudioPassthrough)
            .putString(KEY_DV_MODE, state.dolbyVisionMode.name)
            .apply()
    }

    companion object {
        private const val KEY_ADDON_INPUT = "addon_input"
        private const val KEY_ADDON_NAME = "addon_name"
        private const val KEY_TMDB_KEY = "tmdb_api_key"
        private const val KEY_ALLDEBRID_KEY = "alldebrid_api_key"
        private const val KEY_TRAKT_CLIENT_ID = "trakt_client_id"
        private const val KEY_TRAKT_CLIENT_SECRET = "trakt_client_secret"
        private const val KEY_TRAKT_ACCESS_TOKEN = "trakt_access_token"
        private const val KEY_TRAKT_REFRESH_TOKEN = "trakt_refresh_token"
        private const val KEY_ENGINE_MODE = "engine_mode"
        private const val KEY_EXTERNAL_PKG = "external_package_name"
        private const val KEY_AFR = "enable_afr"
        private const val KEY_RES_MATCH = "enable_resolution_match"
        private const val KEY_PASSTHROUGH = "enable_audio_passthrough"
        private const val KEY_DV_MODE = "dolby_vision_mode"
    }
}
