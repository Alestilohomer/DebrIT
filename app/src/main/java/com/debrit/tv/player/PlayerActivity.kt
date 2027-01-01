package com.debrit.tv.player

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.debrit.tv.core.network.TraktClient
import com.debrit.tv.core.network.TraktCredentials
import com.debrit.tv.core.network.TraktIds
import com.debrit.tv.core.network.TraktMoviePayload
import com.debrit.tv.core.network.TraktScrobbleRequest
import com.debrit.tv.core.player.DebrITPlayerController
import com.debrit.tv.core.player.ExternalPlayerLauncher
import com.debrit.tv.core.player.PlaybackMediaRequest
import com.debrit.tv.core.player.PlayerEngineMode
import com.debrit.tv.data.DebrITSettingsStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@UnstableApi
class PlayerActivity : ComponentActivity() {

    private lateinit var settingsStore: DebrITSettingsStore
    private lateinit var playerController: DebrITPlayerController
    private var traktClient: TraktClient? = null

    private var mediaTitle: String = ""
    private var mediaType: String = "movie"
    private var mediaId: String = ""
    private var streamUrl: String = ""
    private var releaseYear: Int? = null
    private var startPositionMs: Long = 0L

    private var latestPositionMs: Long = 0L
    private var latestDurationMs: Long = 0L
    private var sentStartScrobble: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        mediaTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        mediaType = intent.getStringExtra(EXTRA_TYPE) ?: "movie"
        mediaId = intent.getStringExtra(EXTRA_ID).orEmpty()
        streamUrl = intent.getStringExtra(EXTRA_STREAM_URL).orEmpty()
        releaseYear = intent.getIntExtra(EXTRA_YEAR, -1).takeIf { it > 0 }
        startPositionMs = intent.getLongExtra(EXTRA_START_MS, 0L)
        latestPositionMs = startPositionMs

        settingsStore = DebrITSettingsStore(applicationContext)
        val settings = settingsStore.load()

        if (settings.traktClientId.isNotBlank() && settings.traktClientSecret.isNotBlank() && settings.traktAccessToken.isNotBlank()) {
            traktClient = TraktClient(
                credentials = TraktCredentials(
                    clientId = settings.traktClientId,
                    clientSecret = settings.traktClientSecret,
                    accessTokenProvider = { settingsStore.load().traktAccessToken },
                    refreshTokenProvider = { settingsStore.load().traktRefreshToken },
                    onTokensUpdated = { tokens ->
                        val current = settingsStore.load()
                        settingsStore.save(
                            current.copy(
                                traktAccessToken = tokens.accessToken,
                                traktRefreshToken = tokens.refreshToken
                            )
                        )
                    }
                )
            )
        }

        val playbackConfig = settings.toPlaybackConfig()
        playerController = DebrITPlayerController(
            activity = this,
            config = playbackConfig
        )

        val request = PlaybackMediaRequest(
            title = mediaTitle,
            streamUrl = streamUrl,
            startPositionMs = startPositionMs
        )

        if (playbackConfig.engineMode != PlayerEngineMode.MEDIA3_INTERNAL) {
            val pkg = if (playbackConfig.engineMode == PlayerEngineMode.EXTERNAL_KODI) {
                "org.xbmc.kodi"
            } else {
                playbackConfig.externalPackageName
            }
            ExternalPlayerLauncher.launch(applicationContext, request, pkg)
            finish()
            return
        }

        setContent {
            PlayerScreenContent(
                title = mediaTitle,
                request = request,
                controller = playerController,
                onProgressTick = { pos, dur ->
                    latestPositionMs = pos
                    latestDurationMs = dur
                },
                onPlaybackStateChanged = { isPlaying, pos, dur ->
                    latestPositionMs = pos
                    latestDurationMs = dur
                    val progressPct = computeProgressPercent(pos, dur)
                    if (isPlaying && !sentStartScrobble && dur > 0L) {
                        sentStartScrobble = true
                        sendScrobble("start", progressPct)
                    } else if (!isPlaying && sentStartScrobble && dur > 0L) {
                        sendScrobble("pause", progressPct)
                    }
                },
                onLaunchExternalKodi = {
                    sendScrobble("pause", computeProgressPercent(latestPositionMs, latestDurationMs))
                    ExternalPlayerLauncher.launch(
                        context = applicationContext,
                        request = request.copy(startPositionMs = latestPositionMs),
                        preferredPackage = "org.xbmc.kodi"
                    )
                    Toast.makeText(this, "Lanzando en Kodi...", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    override fun onStop() {
        super.onStop()
        if (latestDurationMs > 0L) {
            sendScrobble("stop", computeProgressPercent(latestPositionMs, latestDurationMs))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::playerController.isInitialized) {
            playerController.release()
        }
    }

    private fun computeProgressPercent(positionMs: Long, durationMs: Long): Float {
        if (durationMs <= 0L) return 0f
        return ((positionMs.toFloat() / durationMs.toFloat()) * 100f).coerceIn(0f, 100f)
    }

    private fun sendScrobble(action: String, progressPercent: Float) {
        val client = traktClient ?: return
        val ids = when {
            mediaId.startsWith("tt") -> TraktIds(imdb = mediaId)
            mediaId.startsWith("tmdb:") -> TraktIds(tmdb = mediaId.removePrefix("tmdb:").toIntOrNull())
            else -> TraktIds(imdb = mediaId.takeIf { it.isNotBlank() })
        }

        val payload = if (mediaType == "series") {
            TraktScrobbleRequest(
                show = com.debrit.tv.core.network.TraktShowPayload(
                    title = mediaTitle,
                    year = releaseYear,
                    ids = ids
                ),
                progress = progressPercent
            )
        } else {
            TraktScrobbleRequest(
                movie = TraktMoviePayload(
                    title = mediaTitle,
                    year = releaseYear,
                    ids = ids
                ),
                progress = progressPercent
            )
        }

        lifecycleScope.launch {
            client.scrobble(action = action, requestPayload = payload)
        }
    }

    companion object {
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_TYPE = "extra_type"
        private const val EXTRA_ID = "extra_id"
        private const val EXTRA_STREAM_URL = "extra_stream_url"
        private const val EXTRA_YEAR = "extra_year"
        private const val EXTRA_START_MS = "extra_start_ms"

        fun createIntent(
            context: Context,
            title: String,
            type: String,
            id: String,
            streamUrl: String,
            year: Int? = null,
            startPositionMs: Long = 0L
        ): Intent = Intent(context, PlayerActivity::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_STREAM_URL, streamUrl)
            putExtra(EXTRA_YEAR, year ?: -1)
            putExtra(EXTRA_START_MS, startPositionMs)
        }
    }
}

@UnstableApi
@Composable
private fun PlayerScreenContent(
    title: String,
    request: PlaybackMediaRequest,
    controller: DebrITPlayerController,
    onProgressTick: (Long, Long) -> Unit,
    onPlaybackStateChanged: (Boolean, Long, Long) -> Unit,
    onLaunchExternalKodi: () -> Unit
) {
    val exoPlayer = remember { controller.getOrCreatePlayer() }

    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(request.startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var showOverlay by remember { mutableStateOf(true) }
    var activeDialog by remember { mutableStateOf<TrackDialogType?>(null) }
    var currentTracks by remember { mutableStateOf(exoPlayer.currentTracks) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                onPlaybackStateChanged(playing, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    LaunchedEffect(request.streamUrl) {
        controller.play(request)
    }

    LaunchedEffect(isPlaying, showOverlay) {
        if (isPlaying && showOverlay) {
            delay(5_000L)
            if (activeDialog == null) showOverlay = false
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            onProgressTick(positionMs, durationMs)
            delay(500L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    useController = false
                    player = exoPlayer
                    setOnKeyListener { _, keyCode, event ->
                        if (event.action == KeyEvent.ACTION_DOWN) {
                            when (keyCode) {
                                KeyEvent.KEYCODE_DPAD_CENTER,
                                KeyEvent.KEYCODE_ENTER,
                                KeyEvent.KEYCODE_MENU -> {
                                    showOverlay = !showOverlay
                                    true
                                }
                                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    showOverlay = true
                                    true
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (showOverlay) {
            KodiStyleOverlay(
                title = title,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                onTogglePlayPause = {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                },
                onSeekBack = {
                    exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                },
                onSeekForward = {
                    val max = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                    exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(max))
                },
                onOpenAudioTracks = { activeDialog = TrackDialogType.AUDIO },
                onOpenSubtitles = { activeDialog = TrackDialogType.SUBTITLES },
                onOpenInKodi = onLaunchExternalKodi
            )
        }

        activeDialog?.let { dialogType ->
            TrackSelectionDialog(
                type = dialogType,
                tracks = currentTracks,
                onDismiss = { activeDialog = null },
                onDisableTrackType = {
                    val trackType = if (dialogType == TrackDialogType.AUDIO) C.TRACK_TYPE_AUDIO else C.TRACK_TYPE_TEXT
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(trackType, true)
                        .build()
                    activeDialog = null
                },
                onSelectTrack = { group, trackIndex ->
                    val trackType = if (dialogType == TrackDialogType.AUDIO) C.TRACK_TYPE_AUDIO else C.TRACK_TYPE_TEXT
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(trackType, false)
                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, listOf(trackIndex)))
                        .build()
                    activeDialog = null
                }
            )
        }
    }
}
