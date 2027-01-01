package com.debrit.tv.core.player

enum class PlayerEngineMode {
    MEDIA3_INTERNAL,
    EXTERNAL_KODI,
    EXTERNAL_CUSTOM
}

enum class DolbyVisionMode {
    NATIVE,
    CONVERT_P7_TO_P8_FALLBACK
}

data class PlaybackConfig(
    val engineMode: PlayerEngineMode = PlayerEngineMode.MEDIA3_INTERNAL,
    val externalPackageName: String = "org.xbmc.kodi",
    val enableAutoFrameRate: Boolean = true,
    val enableResolutionMatch: Boolean = false,
    val enableAudioPassthrough: Boolean = true,
    val dolbyVisionMode: DolbyVisionMode = DolbyVisionMode.NATIVE,
    val minBufferMs: Int = 2_500,
    val maxBufferMs: Int = 30_000,
    val bufferForPlaybackMs: Int = 1_200,
    val bufferForPlaybackAfterRebufferMs: Int = 3_000
)

data class PlaybackMediaRequest(
    val title: String,
    val streamUrl: String,
    val startPositionMs: Long = 0L,
    val videoFrameRate: Float? = null,
    val videoWidth: Int? = null,
    val videoHeight: Int? = null,
    val subtitleUrl: String? = null,
    val headers: Map<String, String> = emptyMap()
)

data class AudioPassthroughReport(
    val supportsAc3: Boolean,
    val supportsEac3: Boolean,
    val supportsEac3JocAtmos: Boolean,
    val supportsTrueHd: Boolean,
    val supportsDts: Boolean,
    val supportsDtsHd: Boolean
)
