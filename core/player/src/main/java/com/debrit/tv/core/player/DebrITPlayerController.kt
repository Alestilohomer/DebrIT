package com.debrit.tv.core.player

import android.app.Activity
import android.net.Uri
import android.view.Surface
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.datasource.DefaultHttpDataSource

@UnstableApi
class DebrITPlayerController(
    private val activity: Activity,
    private val config: PlaybackConfig = PlaybackConfig()
) {
    private val displayModeController = DisplayModeController(activity)
    private var exoPlayer: ExoPlayer? = null

    fun getOrCreatePlayer(): ExoPlayer {
        exoPlayer?.let { return it }

        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setDefaultRequestProperties(config.headersIfAny())

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                config.minBufferMs,
                config.maxBufferMs,
                config.bufferForPlaybackMs,
                config.bufferForPlaybackAfterRebufferMs
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val renderersFactory = DefaultRenderersFactory(activity)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setEnableDecoderFallback(true)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(activity, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also { exoPlayer = it }
    }

    fun play(request: PlaybackMediaRequest, activeSurface: Surface? = null): Boolean {
        val targetPackage = when (config.engineMode) {
            PlayerEngineMode.EXTERNAL_KODI -> "org.xbmc.kodi"
            PlayerEngineMode.EXTERNAL_CUSTOM -> config.externalPackageName
            PlayerEngineMode.MEDIA3_INTERNAL -> null
        }

        if (targetPackage != null) {
            ExternalPlayerLauncher.launch(activity, request, targetPackage)
            return false
        }

        displayModeController.applyDisplayMode(
            frameRate = request.videoFrameRate,
            targetWidth = request.videoWidth,
            targetHeight = request.videoHeight,
            matchResolution = config.enableResolutionMatch,
            matchFrameRate = config.enableAutoFrameRate
        )
        displayModeController.applySurfaceFrameRate(activeSurface, request.videoFrameRate)

        val player = getOrCreatePlayer()
        val mediaItemBuilder = MediaItem.Builder()
            .setUri(Uri.parse(request.streamUrl))

        if (!request.subtitleUrl.isNullOrBlank()) {
            val subtitle = MediaItem.SubtitleConfiguration.Builder(Uri.parse(request.subtitleUrl))
                .setMimeType(MimeTypes.APPLICATION_SUBRIP)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            mediaItemBuilder.setSubtitleConfigurations(listOf(subtitle))
        }

        player.setMediaItem(mediaItemBuilder.build(), request.startPositionMs)
        player.prepare()
        player.playWhenReady = true
        return true
    }

    fun release() {
        exoPlayer?.release()
        exoPlayer = null
        displayModeController.restoreOriginalMode()
    }

    private fun PlaybackConfig.headersIfAny(): Map<String, String> = emptyMap()
}
