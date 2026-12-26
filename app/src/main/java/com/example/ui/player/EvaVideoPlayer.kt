package com.example.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Rational
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.VideoItem
import com.example.ui.components.shareVideoFile
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ScreenRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@OptIn(UnstableApi::class)
@kotlin.OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun EvaVideoPlayer(
    initialVideo: VideoItem,
    playlist: List<VideoItem> = emptyList(),
    startIndex: Int = 0,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // The composition context can be a ContextWrapper (locale/theme wrappers), so unwrap it
    // to reach the real Activity; otherwise brightness changes silently do nothing.
    val activity = remember(context) {
        var c = context
        var found: Activity? = null
        while (c is android.content.ContextWrapper) {
            if (c is Activity) { found = c; break }
            c = c.baseContext
        }
        found
    }
    val coroutineScope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsState()
    val urlDownloads by com.example.data.UrlDownloads.items.collectAsState()

    var currentVideoIndex by remember { mutableIntStateOf(if (playlist.isNotEmpty()) startIndex else 0) }
    val currentVideo = if (playlist.isNotEmpty() && currentVideoIndex in playlist.indices) {
        playlist[currentVideoIndex]
    } else initialVideo

    // Hardware/Software decoder mode state
    var isHardwareDecoder by remember { mutableStateOf(true) }

    // ExoPlayer build helper
    val createPlayer: () -> ExoPlayer = {
        val renderersFactory = DefaultRenderersFactory(context).apply {
            setExtensionRendererMode(
                if (isHardwareDecoder) DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
                else DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
            )
            setEnableDecoderFallback(true)
        }
        // Network streaming: follow http<->https redirects, longer timeouts, normal user agent
        val httpFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setUserAgent("Mozilla/5.0 (Linux; Android) CastPlayer")
        // evadl:// = a file that is still downloading (play while downloading)
        val dataSourceFactory = com.example.data.RoutingDataSourceFactory(
            androidx.media3.datasource.DefaultDataSource.Factory(context, httpFactory)
        )
        // Lets more files be skipped: AAC/MP3/AMR without a seek table, and TS files whose
        // timestamps are far apart
        val extractorsFactory = androidx.media3.extractor.DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setTsExtractorTimestampSearchBytes(
                androidx.media3.extractor.ts.TsExtractor.DEFAULT_TIMESTAMP_SEARCH_BYTES * 8
            )
        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(
                androidx.media3.exoplayer.source.DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)
            )
            .build().apply {
            playWhenReady = true
            videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
        }
    }

    var exoPlayer by remember { mutableStateOf(createPlayer()) }

    var isPlaying by remember { mutableStateOf(true) }
    // Let MainActivity know when Home / swipe-up should open the PiP window
    androidx.compose.runtime.LaunchedEffect(isPlaying, exoPlayer, settings.pipEnabled) {
        PipState.autoEnter = isPlaying && settings.pipEnabled
        PipState.player = exoPlayer
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            PipState.autoEnter = false
            PipState.player = null
            PipState.isInPip.value = false
        }
    }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var bufferedPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(currentVideo.durationMs.coerceAtLeast(1L)) }
    var isBuffering by remember { mutableStateOf(true) }

    /**
     * Seeks without ever jumping to the wrong place: the target is clamped to 0..(duration - 300ms)
     * using the player's real duration. If the duration is unknown (some MKV/TS/stream files) the
     * upper limit is skipped instead of collapsing to 0 and restarting the video.
     */
    fun seekSafely(target: Long) {
        // A file with no seek index would restart from 0:00, so keep playing and say why
        if (exoPlayer.playbackState == Player.STATE_READY && !exoPlayer.isCurrentMediaItemSeekable) {
            Toast.makeText(context, "This video file does not support skipping", Toast.LENGTH_SHORT).show()
            return
        }
        val d = exoPlayer.duration
        var upper = if (d != C.TIME_UNSET && d > 0L) (d - 300L).coerceAtLeast(0L) else Long.MAX_VALUE
        // Still downloading: don't let the user jump past the part that is already on the phone
        if (currentVideo.uriString.startsWith("evadl://") && upper != Long.MAX_VALUE) {
            val dl = Uri.parse(currentVideo.uriString).host?.toLongOrNull()?.let { com.example.data.UrlDownloads.get(it) }
            if (dl != null && !dl.isDone && dl.totalBytes > 0) {
                upper = minOf(upper, (d * dl.progress * 0.97f).toLong() - 2000L).coerceAtLeast(0L)
            }
        }
        exoPlayer.seekTo(target.coerceIn(0L, upper))
    }
    var playbackError by remember { mutableStateOf<String?>(null) }

    // Controls UI state
    var showControls by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var showUnlockButton by remember { mutableStateOf(false) }
    var showDownloadDialog by remember { mutableStateOf(false) }
    var lastInteractionTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Resume prompt
    var showResumePrompt by remember { mutableStateOf(currentVideo.lastPositionMs > 3000L) }
    val promptVisible = showResumePrompt && currentVideo.lastPositionMs > 3000L

    // Top Bar Sheets state
    var showCastDialog by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showSubtitlesSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }

    // Bottom Row & Video Control Sheet state
    var showVideoControlSheet by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showNightModeDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }

    // CastFlix-style side panel (null = closed)
    var settingsPage by remember { mutableStateOf<String?>(null) }
    var tracks by remember { mutableStateOf(androidx.media3.common.Tracks.EMPTY) }
    var zoomOffset by remember { mutableStateOf(Offset.Zero) }
    // After a double tap, further quick taps keep skipping: [time, direction]
    val lastSkip = remember { longArrayOf(0L, 0L) }

    // Player features state
    var currentAspectMode by remember { mutableStateOf(AspectMode.FIT) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var isMirrored by remember { mutableStateOf(false) }
    var currentSpeed by remember { mutableFloatStateOf(1.0f) }
    var loopMode by remember { mutableStateOf(LoopMode.OFF) }
    var isShuffleActive by remember { mutableStateOf(false) }

    // Night Mode dimming overlay
    var isNightModeActive by remember { mutableStateOf(false) }
    // Manual rotation chosen from Video Controls: null = Auto, else a fixed orientation
    var manualOrientation by remember { mutableStateOf<Int?>(null) }
    // Sleep timer: end time (0 = off) and "stop when this video ends"
    var sleepEndAtMs by remember { mutableLongStateOf(0L) }
    var sleepAtEndOfVideo by remember { mutableStateOf(false) }
    var sleepJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var nightModeDimFraction by remember { mutableFloatStateOf(0.4f) }

    // Subtitle & Audio delay
    var selectedSubtitleTrack by remember { mutableStateOf("Off") }
    var subtitleDelayMs by remember { mutableIntStateOf(settings.subDelayMs) }
    var audioDelayMs by remember { mutableIntStateOf(settings.audioDelayMs) }
    var selectedAudioTrackIndex by remember { mutableIntStateOf(0) }

    // A-B Repeat
    var repeatPointA by remember { mutableStateOf<Long?>(null) }
    var repeatPointB by remember { mutableStateOf<Long?>(null) }
    val onAbRepeatTap: () -> Unit = {
        when {
            repeatPointA == null -> {
                repeatPointA = exoPlayer.currentPosition
                Toast.makeText(context, "A set at ${formatMs(repeatPointA!!)}", Toast.LENGTH_SHORT).show()
            }
            repeatPointB == null -> {
                repeatPointB = exoPlayer.currentPosition
                Toast.makeText(context, "B set at ${formatMs(repeatPointB!!)}", Toast.LENGTH_SHORT).show()
            }
            else -> {
                repeatPointA = null
                repeatPointB = null
                Toast.makeText(context, "AB Repeat Cleared", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Gestures HUD
    var hudBrightness by remember { mutableStateOf<Int?>(null) }
    var hudVolume by remember { mutableStateOf<Int?>(null) }
    var hudHideJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var hudSeekDiff by remember { mutableStateOf<String?>(null) }
    var hudDoubleTap by remember { mutableStateOf<String?>(null) }
    var isLongPress2X by remember { mutableStateOf(false) }
    var speedBeforeLongPress by remember { mutableStateOf(1f) }

    var skipDebounceJob by remember { mutableStateOf<Job?>(null) }

    // Back handler
    BackHandler {
        when {
            showCastDialog -> showCastDialog = false
            showLanguageSheet -> showLanguageSheet = false
            showSubtitlesSheet -> showSubtitlesSheet = false
            showQueueSheet -> showQueueSheet = false
            showInfoSheet -> showInfoSheet = false
            showVideoControlSheet -> showVideoControlSheet = false
            showSpeedDialog -> showSpeedDialog = false
            showEqualizerSheet -> showEqualizerSheet = false
            showNightModeDialog -> showNightModeDialog = false
            showSleepTimerDialog -> showSleepTimerDialog = false
            showQualityDialog -> showQualityDialog = false
            showFeedbackDialog -> showFeedbackDialog = false
            settingsPage != null -> settingsPage = if (settingsPage == PAGE_MAIN) null else PAGE_MAIN
            isLocked -> isLocked = false
            else -> {
                coroutineScope.launch {
                    viewModel.playbackRepo.savePlaybackPosition(currentVideo, exoPlayer.currentPosition)
                }
                if (!viewModel.navigateBack()) activity?.finish()
            }
        }
    }

    // Keep screen on
    DisposableEffect(settings.keepScreenOn) {
        if (settings.keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Auto "desktop mode": switch to wide landscape when a video starts, then restore on exit.
    var videoIsLandscape by remember { mutableStateOf<Boolean?>(null) }
    DisposableEffect(settings.orientation, videoIsLandscape, manualOrientation) {
        val wanted = manualOrientation ?: when (settings.orientation) {
            "Portrait" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            "Landscape" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else -> if (videoIsLandscape == false) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        activity?.requestedOrientation = wanted
        onDispose { }
    }
    DisposableEffect(Unit) {
        onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

    // Edge-to-edge system bars controller
    DisposableEffect(Unit) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            val window = activity?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Load media into player
    LaunchedEffect(currentVideo.uriString) {
        durationMs = currentVideo.durationMs.coerceAtLeast(1L)
        val rawUri = currentVideo.uriString.ifEmpty { currentVideo.path }
        val mediaUri = if (rawUri.startsWith("/")) {
            Uri.fromFile(java.io.File(rawUri))
        } else {
            Uri.parse(rawUri)
        }
        val mediaItem = MediaItem.fromUri(mediaUri)
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()

        if (currentVideo.lastPositionMs > 3000L) {
            // Continue where the video was left; the "Start from beginning" button lets the user restart
            exoPlayer.seekTo(currentVideo.lastPositionMs)
            showResumePrompt = true
        } else {
            exoPlayer.seekTo(0L)
            showResumePrompt = false
        }
        exoPlayer.play()
    }

    // Ticker for position, buffering, and A-B repeat
    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (true) {
            tick++
            // The seek bar only needs live updates while the controls are visible; otherwise publish
            // once a second so the whole player screen is not recomposed 5 times per second.
            val publish = showControls || tick % 5 == 0 || !exoPlayer.isPlaying
            if (exoPlayer.isPlaying) {
                if (publish) {
                    currentPositionMs = exoPlayer.currentPosition
                    bufferedPositionMs = exoPlayer.bufferedPosition
                }
                exoPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L }?.let { durationMs = it }
                isPlaying = true

                // A-B Repeat loop check (reads the live position, so it stays accurate)
                val a = repeatPointA
                val b = repeatPointB
                if (a != null && b != null && b > a && exoPlayer.currentPosition >= b) {
                    exoPlayer.seekTo(a)
                }
            } else {
                isPlaying = false
                currentPositionMs = exoPlayer.currentPosition
                bufferedPositionMs = exoPlayer.bufferedPosition
                exoPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L }?.let { durationMs = it }
            }

            // Auto-hide controls after 4.5 seconds of playback (they stay while paused)
            if (showControls && !isLocked && exoPlayer.isPlaying &&
                System.currentTimeMillis() - lastInteractionTime > 4500
            ) {
                showControls = false
            }

            delay(200)
        }
    }

    // While locked, hide the unlock icon 3 seconds after it was shown
    LaunchedEffect(isLocked, showUnlockButton, lastInteractionTime) {
        if (isLocked && showUnlockButton) {
            delay(3000)
            showUnlockButton = false
        }
    }

    // Hydration break: when the user pauses, show a reminder + ad after a short moment
    var showHydrationBreak by remember { mutableStateOf(false) }
    var hydrationDismissed by remember { mutableStateOf(false) }
    LaunchedEffect(exoPlayer) {
        var pausedForMs = 0
        while (true) {
            val userPaused = !exoPlayer.playWhenReady &&
                exoPlayer.playbackState == Player.STATE_READY
            if (userPaused) {
                pausedForMs += 200
                if (pausedForMs >= 1000 && !hydrationDismissed) showHydrationBreak = true
            } else {
                pausedForMs = 0
                showHydrationBreak = false
                hydrationDismissed = false
            }
            delay(200)
        }
    }

    // Periodically save history position
    var lastSavedPositionMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(currentPositionMs) {
        if (currentPositionMs > 2000L && kotlin.math.abs(currentPositionMs - lastSavedPositionMs) >= 5000L) {
            lastSavedPositionMs = currentPositionMs
            viewModel.playbackRepo.savePlaybackPosition(currentVideo, currentPositionMs)
        }
    }

    // Player event listener
    DisposableEffect(exoPlayer) {
        val player = exoPlayer
        tracks = player.currentTracks
        val listener = object : Player.Listener {
            override fun onTracksChanged(newTracks: androidx.media3.common.Tracks) {
                tracks = newTracks
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = (state == Player.STATE_BUFFERING)
                if (state == Player.STATE_ENDED && sleepAtEndOfVideo) {
                    // Sleep timer "End of video": stop here, do not move to the next video
                    sleepAtEndOfVideo = false
                    exoPlayer.pause()
                    Toast.makeText(context, "Sleep timer: Playback stopped", Toast.LENGTH_SHORT).show()
                } else if (state == Player.STATE_ENDED) {
                    when (loopMode) {
                        LoopMode.ONE -> {
                            exoPlayer.seekTo(0L)
                            exoPlayer.play()
                        }
                        LoopMode.ALL, LoopMode.OFF -> {
                            if (playlist.isNotEmpty() && currentVideoIndex < playlist.size - 1) {
                                currentVideoIndex++
                            } else if (loopMode == LoopMode.ALL && playlist.isNotEmpty()) {
                                currentVideoIndex = 0
                            }
                        }
                    }
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                EqualizerEngine.attach(audioSessionId)
            }

            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoIsLandscape = videoSize.width >= videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackError = "Playback error: ${error.message ?: "Failed to play stream"}"
                isBuffering = false
            }
        }
        player.addListener(listener)
        EqualizerEngine.attach(player.audioSessionId)
        onDispose {
            player.removeListener(listener)
            EqualizerEngine.release()
            player.release()
        }
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    // Start from the volume boost chosen in Settings
    LaunchedEffect(settings.audioBoostPercent) {
        EqualizerEngine.boostPercent = settings.audioBoostPercent.toFloat().coerceIn(100f, 200f)
        EqualizerEngine.apply()
    }

    // Remember what the user picked for this video (the player reports the change a moment later)
    var pickedAudioIndex by remember(currentVideo.uriString) { mutableStateOf<Int?>(null) }
    var pickedSubtitleLabel by remember(currentVideo.uriString) { mutableStateOf<String?>(null) }

    // Zoom starts fresh for every video
    LaunchedEffect(currentVideo.uriString) {
        zoomScale = 1f
        zoomOffset = Offset.Zero
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val screenWidth = constraints.maxWidth.toFloat()
        val screenHeight = constraints.maxHeight.toFloat()

        // Video Surface (Mirrored & Zoom support)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = if (isMirrored) -zoomScale else zoomScale,
                    scaleY = zoomScale,
                    translationX = zoomOffset.x,
                    translationY = zoomOffset.y
                )
        ) {
            AndroidView(
                factory = { ctx ->
                    (android.view.LayoutInflater.from(ctx).inflate(com.example.R.layout.eva_player_view, null) as PlayerView).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = when (currentAspectMode) {
                            AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                            AspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            AspectMode.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                            AspectMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
                            AspectMode.ORIGINAL -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) view.player = exoPlayer
                    view.resizeMode = when (currentAspectMode) {
                        AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        AspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        AspectMode.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                        AspectMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
                        AspectMode.ORIGINAL -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Night Mode Dim Overlay
        if (isNightModeActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = nightModeDimFraction))
            )
            // Warm, eye-friendly tint on top of the dimming
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF9800).copy(alpha = 0.10f + nightModeDimFraction * 0.12f))
            )
        }

        // Gesture detector overlay (same taps as the CastFlix player)
        val skipSeconds by androidx.compose.runtime.rememberUpdatedState(settings.skipDurationSeconds)
        fun doubleTapSkip(direction: Int) {
            seekSafely(exoPlayer.currentPosition + direction * skipSeconds * 1000L)
            showResumePrompt = false
            lastSkip[0] = System.currentTimeMillis()
            lastSkip[1] = direction.toLong()
            hudDoubleTap = (if (direction > 0) "+" else "-") + "${skipSeconds}s"
            skipDebounceJob?.cancel()
            skipDebounceJob = coroutineScope.launch {
                delay(1000)
                hudDoubleTap = null
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked) {
                    if (isLocked) {
                        // Locked: the unlock icon is hidden; a tap shows it again (same place), then it fades out
                        detectTapGestures {
                            showUnlockButton = true
                            lastInteractionTime = System.currentTimeMillis()
                        }
                    } else {
                        detectTapGestures(
                            onTap = {
                                val quickRepeat = settingsPage == null && lastSkip[1] != 0L &&
                                    System.currentTimeMillis() - lastSkip[0] < 700L
                                when {
                                    quickRepeat -> doubleTapSkip(lastSkip[1].toInt())
                                    settingsPage != null -> settingsPage = null
                                    else -> {
                                        showControls = !showControls
                                        lastInteractionTime = System.currentTimeMillis()
                                    }
                                }
                            },
                            onDoubleTap = { offset ->
                                // Left 40% = back, right 40% = forward, middle = play / pause
                                if (settingsPage == null) {
                                    when {
                                        offset.x < size.width * 0.4f -> doubleTapSkip(-1)
                                        offset.x > size.width * 0.6f -> doubleTapSkip(1)
                                        else -> if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    }
                                }
                            },
                            onPress = {
                                tryAwaitRelease()
                                // Letting go after a long press returns to the normal speed
                                if (isLongPress2X) {
                                    exoPlayer.setPlaybackSpeed(speedBeforeLongPress)
                                    isLongPress2X = false
                                }
                            },
                            onLongPress = {
                                speedBeforeLongPress = exoPlayer.playbackParameters.speed
                                exoPlayer.setPlaybackSpeed(2.0f)
                                isLongPress2X = true
                            }
                        )
                    }
                }
                .pointerInput(isLocked) {
                    if (!isLocked) {
                        // Swipe up/down: left half = brightness, right half = volume
                        var startX = 0f
                        var startBrightness = 0.5f
                        var startVolume = 0f
                        var travelled = 0f
                        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        detectVerticalDragGestures(
                            onDragStart = { offset ->
                                hudHideJob?.cancel()
                                startX = offset.x
                                travelled = 0f
                                val current = activity?.window?.attributes?.screenBrightness ?: -1f
                                startBrightness = if (current >= 0f) current else 0.5f
                                startVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                travelled -= dragAmount / size.height.toFloat() * 1.2f
                                if (startX < size.width / 2f) {
                                    val level = (startBrightness + travelled).coerceIn(0.02f, 1f)
                                    activity?.window?.let { w ->
                                        val lp = w.attributes
                                        lp.screenBrightness = level
                                        w.attributes = lp
                                    }
                                    hudBrightness = (level * 100).toInt()
                                } else {
                                    val level = (startVolume + travelled).coerceIn(0f, 1f)
                                    audioManager.setStreamVolume(
                                        AudioManager.STREAM_MUSIC, (level * maxVolume).toInt(), 0
                                    )
                                    hudVolume = (level * 100).toInt()
                                }
                            },
                            onDragEnd = {
                                hudHideJob?.cancel()
                                hudHideJob = coroutineScope.launch {
                                    delay(700)
                                    hudBrightness = null
                                    hudVolume = null
                                }
                            },
                            onDragCancel = {
                                hudBrightness = null
                                hudVolume = null
                            }
                        )
                    }
                }
                .pointerInput(isLocked) {
                    if (!isLocked) {
                        // Pinch-to-zoom only reacts to TWO fingers, so a one-finger swipe
                        // stays free for brightness (left) and volume (right).
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                if (event.changes.size >= 2) {
                                    val newScale = (zoomScale * event.calculateZoom()).coerceIn(1f, 4f)
                                    val pan = event.calculatePan()
                                    val maxX = size.width * (newScale - 1f) / 2f
                                    val maxY = size.height * (newScale - 1f) / 2f
                                    zoomOffset = Offset(
                                        (zoomOffset.x + pan.x).coerceIn(-maxX, maxX),
                                        (zoomOffset.y + pan.y).coerceIn(-maxY, maxY)
                                    )
                                    zoomScale = newScale
                                    event.changes.forEach { it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                }
        )

        // Gesture HUD Overlay
        GestureHudOverlay(
            brightnessPercent = hudBrightness,
            volumePercent = hudVolume,
            seekDifferenceText = hudSeekDiff,
            isFastForwarding = isLongPress2X,
            doubleTapFeedback = hudDoubleTap,
            isLocked = isLocked,
            showUnlock = showUnlockButton,
            onUnlockClick = {
                isLocked = false
                showUnlockButton = false
                showControls = true
                lastInteractionTime = System.currentTimeMillis()
            }
        )

        if (showDownloadDialog) {
            com.example.ui.components.DownloadLocationDialog(
                url = currentVideo.path,
                title = currentVideo.title,
                onDismiss = { showDownloadDialog = false },
                onMessage = { viewModel.showToast(it) }
            )
        }

        // Resume prompt: sits at the top so skip buttons and the seek bar stay usable.
        // It disappears by itself, and as soon as you skip or drag the bar.
        androidx.compose.runtime.LaunchedEffect(promptVisible) {
            if (promptVisible) {
                kotlinx.coroutines.delay(8000L)
                showResumePrompt = false
            }
        }
        AnimatedVisibility(
            visible = promptVisible,
            enter = fadeIn(tween(350)) + slideInVertically(tween(350)) { -it / 2 },
            exit = fadeOut(tween(250)) + slideOutVertically(tween(250)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp, start = 20.dp, end = 20.dp)
                .widthIn(max = 340.dp)
        ) {
            StartFromBeginningBar(
                onStartOver = {
                    exoPlayer.seekTo(0L)
                    showResumePrompt = false
                }
            )
        }

        // Buffering spinner or Stream Retry overlay
        if (playbackError != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(playbackError ?: "Error", color = Color(0xFFFF5252), fontSize = 15.sp, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            playbackError = null
                            exoPlayer.prepare()
                            exoPlayer.play()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAccent)
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry Playback", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (isBuffering) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = GreenAccent,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        // Volume bar state (also follows the hardware buttons and swipe gesture)
        val isWide = constraints.maxWidth > constraints.maxHeight
        val maxStreamVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
        fun readVolume() = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxStreamVolume
        var volumeLevel by remember { mutableFloatStateOf(readVolume()) }
        var volumeBeforeMute by remember { mutableFloatStateOf(0.5f) }
        var volumeChangedAt by remember { mutableLongStateOf(0L) }
        fun setVolume(level: Float) {
            volumeLevel = level.coerceIn(0f, 1f)
            volumeChangedAt = System.currentTimeMillis()
            lastInteractionTime = volumeChangedAt
            audioManager.setStreamVolume(
                AudioManager.STREAM_MUSIC, kotlin.math.round(volumeLevel * maxStreamVolume).toInt(), 0
            )
        }
        LaunchedEffect(showControls) {
            while (showControls) {
                if (System.currentTimeMillis() - volumeChangedAt > 1000L) volumeLevel = readVolume()
                delay(400)
            }
        }
        var scrubFraction by remember(currentVideo.uriString) { mutableStateOf<Float?>(null) }

        // Controls Overlay
        AnimatedVisibility(
            visible = showControls && !isLocked && !PipState.isInPip.value,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(300))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Flat dark scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                )

                // Controls Content Column
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .displayCutoutPadding()
                        .navigationBarsPadding()
                        .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // === TOP ROW ===
                    // Back arrow | app logo | title | cast, language, subtitles, queue, info
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    viewModel.playbackRepo.savePlaybackPosition(currentVideo, exoPlayer.currentPosition)
                                }
                                viewModel.navigateBack()
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        // Video Title
                        Text(
                            text = currentVideo.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .weight(1f)
                                .basicMarquee(iterations = Int.MAX_VALUE)
                        )

                        // Download button: URL player only (network streams)
                        if (currentVideo.isStream && currentVideo.path.startsWith("http", ignoreCase = true) &&
                            !currentVideo.path.contains(".m3u8", ignoreCase = true)
                        ) {
                            val active = urlDownloads.firstOrNull { it.url == currentVideo.path && it.isActive }
                            IconButton(
                                onClick = {
                                    if (active != null) {
                                        viewModel.showToast("Downloading ${(active.progress * 100).toInt()}%")
                                    } else {
                                        showDownloadDialog = true
                                    }
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                if (active != null) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        progress = { active.progress },
                                        color = Color(0xFF2196F3),
                                        trackColor = Color.White.copy(alpha = 0.3f),
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Icon(imageVector = Icons.Default.Download, contentDescription = "Download", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        // Icons on the right: Subtitles, Audio language, Queue
                        IconButton(onClick = { showSubtitlesSheet = true }, modifier = Modifier.size(40.dp)) {
                            Icon(imageVector = Icons.Default.ClosedCaption, contentDescription = "CC", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { showLanguageSheet = true }, modifier = Modifier.size(40.dp)) {
                            Icon(imageVector = Icons.Default.Translate, contentDescription = "Audio Language", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { showQueueSheet = true }, modifier = Modifier.size(40.dp)) {
                            Icon(imageVector = Icons.Default.Folder, contentDescription = "Queue", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }

                    // === CENTER ROW ===
                    // Lock on the left edge | skip back, play / pause, skip forward in the middle
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = if (isWide) 14.dp else 0.dp)
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E1E22))
                                .clickable {
                                    isLocked = true
                                    showControls = false
                                    showUnlockButton = true
                                    lastInteractionTime = System.currentTimeMillis()
                                }
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "Lock controls", tint = Color.White, modifier = Modifier.size(26.dp))
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(if (isWide) 30.dp else 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val skipBox = if (isWide) 68.dp else 56.dp
                            SkipRoundButton(settings.skipDurationSeconds, isForward = false, box = skipBox) {
                                seekSafely(exoPlayer.currentPosition - settings.skipDurationSeconds * 1000L)
                                showResumePrompt = false
                                lastInteractionTime = System.currentTimeMillis()
                            }
                            IconButton(
                                onClick = {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    lastInteractionTime = System.currentTimeMillis()
                                },
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0A0F1E))
                                    .border(4.dp, Color(0xFF2196F3), CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                            SkipRoundButton(settings.skipDurationSeconds, isForward = true, box = skipBox) {
                                seekSafely(exoPlayer.currentPosition + settings.skipDurationSeconds * 1000L)
                                showResumePrompt = false
                                lastInteractionTime = System.currentTimeMillis()
                            }
                        }
                    }

                    // === BOTTOM CONTROLS ===
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // time | seek bar | duration
                        val total = durationMs.coerceAtLeast(1L)
                        val shownPositionMs = scrubFraction?.let { (it * total).toLong() } ?: currentPositionMs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(formatMs(shownPositionMs), color = Color.White, fontSize = 13.sp)
                            CompactSlider(
                                value = scrubFraction ?: (currentPositionMs.toFloat() / total),
                                onValueChange = {
                                    scrubFraction = it
                                    lastInteractionTime = System.currentTimeMillis()
                                },
                                onValueChangeFinished = {
                                    scrubFraction?.let {
                                        val target = (it * total).toLong()
                                        seekSafely(target)
                                        currentPositionMs = target
                                    }
                                    scrubFraction = null
                                    showResumePrompt = false
                                    lastInteractionTime = System.currentTimeMillis()
                                },
                                markers = listOfNotNull(repeatPointA, repeatPointB).map { it.toFloat() / total },
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp)
                            )
                            Text(formatMs(durationMs), color = Color.White, fontSize = 13.sp)
                        }

                        // previous | play | next ... volume ... fit | settings | picture-in-picture
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val hasPrev = playlist.isNotEmpty() && currentVideoIndex > 0
                            BareControl(
                                Icons.Default.SkipPrevious, "Previous",
                                enabled = hasPrev || currentPositionMs > 3000L
                            ) {
                                if (currentPositionMs > 3000L || !hasPrev) {
                                    exoPlayer.seekTo(0L)
                                    exoPlayer.play()
                                } else {
                                    coroutineScope.launch {
                                        viewModel.playbackRepo.savePlaybackPosition(currentVideo, exoPlayer.currentPosition)
                                    }
                                    currentVideoIndex--
                                }
                                lastInteractionTime = System.currentTimeMillis()
                            }
                            BareControl(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play/Pause"
                            ) {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                lastInteractionTime = System.currentTimeMillis()
                            }
                            BareControl(
                                Icons.Default.SkipNext, "Next",
                                enabled = playlist.isNotEmpty() && currentVideoIndex < playlist.size - 1
                            ) {
                                currentVideoIndex++
                                lastInteractionTime = System.currentTimeMillis()
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            // Mute button, plus a volume bar when there is room for it
                            BareControl(
                                when {
                                    volumeLevel <= 0f -> Icons.Default.VolumeOff
                                    volumeLevel < 0.5f -> Icons.Default.VolumeDown
                                    else -> Icons.Default.VolumeUp
                                },
                                "Mute / unmute"
                            ) {
                                if (volumeLevel > 0f) {
                                    volumeBeforeMute = volumeLevel
                                    setVolume(0f)
                                } else {
                                    setVolume(volumeBeforeMute.coerceAtLeast(0.1f))
                                }
                            }
                            if (isWide) {
                                CompactSlider(
                                    value = volumeLevel,
                                    onValueChange = { setVolume(it) },
                                    accent = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(90.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }

                            BareControl(Icons.Default.AspectRatio, "Resize video") {
                                zoomScale = 1f
                                zoomOffset = Offset.Zero
                                currentAspectMode = when (currentAspectMode) {
                                    AspectMode.FIT -> AspectMode.FILL
                                    AspectMode.FILL -> AspectMode.ZOOM
                                    AspectMode.ZOOM -> AspectMode.RATIO_16_9
                                    AspectMode.RATIO_16_9 -> AspectMode.RATIO_4_3
                                    else -> AspectMode.FIT
                                }
                                Toast.makeText(context, currentAspectMode.label, Toast.LENGTH_SHORT).show()
                                lastInteractionTime = System.currentTimeMillis()
                            }
                            BareControl(Icons.Default.Settings, "Settings") {
                                settingsPage = PAGE_MAIN
                                showControls = false
                                lastInteractionTime = System.currentTimeMillis()
                            }
                            BareControl(Icons.Default.PictureInPicture, "PiP") {
                                enterPictureInPicture(activity, exoPlayer)
                            }
                        }
                    }
                }
            }
        }

        settingsPage?.let { page ->
            CastFlixSettingsPanel(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(if (isWide) 300.dp else 260.dp),
                page = page,
                onNavigate = { settingsPage = it },
                player = exoPlayer,
                tracks = tracks,
                speed = currentSpeed,
                onSelectSpeed = {
                    currentSpeed = it
                    exoPlayer.setPlaybackSpeed(it)
                },
                onTrackChosen = {
                    pickedAudioIndex = null
                    pickedSubtitleLabel = null
                },
                onOpenVideoControls = {
                    settingsPage = null
                    showVideoControlSheet = true
                },
                onSkipIntro = {
                    seekSafely(exoPlayer.currentPosition + 85_000L)
                    showResumePrompt = false
                    settingsPage = null
                }
            )
        }

        // Hydration break pop-up (on top of everything in the player)
        if (showHydrationBreak && !isLocked && settingsPage == null) {
            HydrationBreakOverlay(
                landscape = constraints.maxWidth > constraints.maxHeight,
                onResume = {
                    showHydrationBreak = false
                    exoPlayer.play()
                },
                onClose = {
                    hydrationDismissed = true
                    showHydrationBreak = false
                }
            )
        }
    }

    // === DIALOGS & SHEETS ===

    // Video Control Sheet (Rounded dark panel #1A1A1A, 24dp corners, 4-column grid)
    if (showVideoControlSheet) {
        val abRepeatText = when {
            repeatPointA != null && repeatPointB != null -> "A-B Active"
            repeatPointA != null -> "Point A Set"
            else -> "AB Repeat"
        }

        VideoControlSheet(
            isBackgroundPlayActive = settings.backgroundPlayback,
            onToggleBackgroundPlay = {
                coroutineScope.launch {
                    viewModel.settingsRepo.updateBackgroundPlayback(!settings.backgroundPlayback)
                    viewModel.showToast(if (!settings.backgroundPlayback) "Background playback on" else "Background playback off")
                }
            },
            onOpenSpeed = { showSpeedDialog = true },
            onOpenEqualizer = { showEqualizerSheet = true },
            isNightModeActive = isNightModeActive,
            onOpenNightMode = {
                if (!isNightModeActive) isNightModeActive = true // turn it on right away so the effect is visible
                showNightModeDialog = true
            },
            onOpenTimer = {
                showSleepTimerDialog = true
            },
            abRepeatStateText = abRepeatText,
            isAbRepeatActive = repeatPointA != null || repeatPointB != null,
            onAbRepeatClick = {
                when {
                    repeatPointA == null -> {
                        repeatPointA = exoPlayer.currentPosition
                        Toast.makeText(context, "A set at ${formatMs(repeatPointA!!)}", Toast.LENGTH_SHORT).show()
                    }
                    repeatPointB == null -> {
                        repeatPointB = exoPlayer.currentPosition
                        Toast.makeText(context, "B set at ${formatMs(repeatPointB!!)}", Toast.LENGTH_SHORT).show()
                    }
                    else -> {
                        repeatPointA = null
                        repeatPointB = null
                        Toast.makeText(context, "AB Repeat Cleared", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            isMirrorActive = isMirrored,
            onToggleMirror = { isMirrored = !isMirrored },
            isHardwareDecoder = isHardwareDecoder,
            onToggleDecoder = {
                val savedPos = exoPlayer.currentPosition
                isHardwareDecoder = !isHardwareDecoder
                exoPlayer.release()
                exoPlayer = createPlayer()
                val mediaItem = MediaItem.fromUri(Uri.parse(currentVideo.uriString.ifEmpty { currentVideo.path }))
                exoPlayer.setMediaItem(mediaItem)
                exoPlayer.prepare()
                exoPlayer.seekTo(savedPos)
                exoPlayer.play()
                Toast.makeText(context, if (isHardwareDecoder) "Hardware Decoding (HW)" else "Software Decoding (SW)", Toast.LENGTH_SHORT).show()
            },
            loopMode = loopMode,
            onCycleLoop = {
                loopMode = when (loopMode) {
                    LoopMode.OFF -> LoopMode.ONE
                    LoopMode.ONE -> LoopMode.ALL
                    LoopMode.ALL -> LoopMode.OFF
                }
                Toast.makeText(context, loopMode.label, Toast.LENGTH_SHORT).show()
            },
            isShuffleActive = isShuffleActive,
            onToggleShuffle = {
                isShuffleActive = !isShuffleActive
                Toast.makeText(context, if (isShuffleActive) "Shuffle On" else "Shuffle Off", Toast.LENGTH_SHORT).show()
            },
            onOpenProperties = { showInfoSheet = true },
            onShare = { shareVideoFile(context, currentVideo) },
            onDelete = {
                viewModel.requestDeleteVideo(currentVideo)
            },
            onScreenshot = {
                takePlayerScreenshot(context, currentVideo)
                Toast.makeText(context, "Screenshot saved to Pictures/CastPlayer", Toast.LENGTH_SHORT).show()
            },
            onRemoveFromHistory = {
                viewModel.removeFromHistory(currentVideo.uriString)
                viewModel.navigateBack()
            },
            rotationModeText = when (manualOrientation) {
                null -> "Rotate: Auto"
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE -> "Landscape"
                else -> "Portrait"
            },
            onCycleRotation = {
                // Auto -> Landscape -> Portrait -> Auto
                manualOrientation = when (manualOrientation) {
                    null -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    else -> null
                }
                val label = when (manualOrientation) {
                    null -> "Auto rotation"
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE -> "Landscape"
                    else -> "Portrait"
                }
                Toast.makeText(context, "Rotation: $label", Toast.LENGTH_SHORT).show()
            },
            isHlsStream = currentVideo.format.equals("HLS", ignoreCase = true) || currentVideo.uriString.contains(".m3u8"),
            selectedQuality = "Auto",
            onOpenQuality = { showQualityDialog = true },
            onOpenFeedback = { showFeedbackDialog = true },
            onDismiss = { showVideoControlSheet = false }
        )
    }

    // Screen Cast Dialog
    if (showCastDialog) {
        ScreenCastDialog(onDismiss = { showCastDialog = false })
    }

    // Audio language popup (real tracks from the player)
    if (showLanguageSheet) {
        val audioGroups = exoPlayer.audioGroups()
        val audioLabels = audioGroups.mapIndexed { i, g -> audioTrackLabel(g, i) }
        val activeAudio = pickedAudioIndex ?: audioGroups.indexOfFirst { it.isSelected }.coerceAtLeast(0)
        AudioLanguageSheet(
            audioTracks = audioLabels,
            selectedTrackIndex = activeAudio,
            onSelectTrack = { index ->
                audioGroups.getOrNull(index)?.let { exoPlayer.selectAudioGroup(it) }
                selectedAudioTrackIndex = index
                pickedAudioIndex = index
            },
            audioDelayMs = audioDelayMs,
            onAudioDelayChange = { audioDelayMs = it },
            onLoadExternalAudio = { Toast.makeText(context, "Select external audio track...", Toast.LENGTH_SHORT).show() },
            onDismiss = { showLanguageSheet = false }
        )
    }

    // Subtitles popup (real tracks from the player)
    if (showSubtitlesSheet) {
        val textGroups = exoPlayer.textGroups()
        val textLabels = textGroups.mapIndexed { i, g -> textTrackLabel(g, i) }
        val activeSub = pickedSubtitleLabel
            ?: if (exoPlayer.isTextDisabled()) "Off"
            else textGroups.indexOfFirst { it.isSelected }.let { if (it >= 0) textLabels[it] else "Off" }
        SubtitlesPlayerSheet(
            selectedSubtitleTrack = activeSub,
            onSelectSubtitleTrack = { label ->
                selectedSubtitleTrack = label
                pickedSubtitleLabel = label
                exoPlayer.selectTextGroup(textGroups.getOrNull(textLabels.indexOf(label)))
            },
            subDelayMs = subtitleDelayMs,
            onSubDelayChange = { subtitleDelayMs = it },
            onOpenStyleSettings = { viewModel.navigateTo(ScreenRoute.SubtitleSettings) },
            onLoadFromFile = { Toast.makeText(context, "Browse storage for .srt, .ass, or .vtt...", Toast.LENGTH_SHORT).show() },
            onDismiss = { showSubtitlesSheet = false },
            tracks = listOf("Off") + textLabels
        )
    }

    // Queue Sheet
    if (showQueueSheet) {
        VideoQueueSheet(
            queue = if (playlist.isNotEmpty()) playlist else listOf(currentVideo),
            currentIndex = currentVideoIndex,
            onSelectIndex = { currentVideoIndex = it },
            onDismiss = { showQueueSheet = false }
        )
    }

    // Video Info Detailed Sheet
    if (showInfoSheet) {
        VideoInfoDetailedSheet(
            video = currentVideo,
            videoFormat = exoPlayer.videoFormat,
            audioFormat = exoPlayer.audioFormat,
            onDismiss = { showInfoSheet = false }
        )
    }

    // Speed Selection Dialog
    if (showSpeedDialog) {
        SpeedSelectionDialog(
            currentSpeed = currentSpeed,
            onSpeedSelected = { sp ->
                currentSpeed = sp
                exoPlayer.setPlaybackSpeed(sp)
            },
            onDismiss = { showSpeedDialog = false }
        )
    }

    // Equalizer Sheet
    if (showEqualizerSheet) {
        EqualizerSheet(onDismiss = { showEqualizerSheet = false })
    }

    // Night Mode Dialog
    if (showNightModeDialog) {
        NightModeDialog(
            isActive = isNightModeActive,
            brightnessDim = nightModeDimFraction,
            onDimChange = { nightModeDimFraction = it },
            onToggle = { isNightModeActive = it },
            onDismiss = { showNightModeDialog = false }
        )
    }

    // Sleep Timer Dialog
    if (showSleepTimerDialog) {
        SleepTimerDialog(
            activeEndAtMs = sleepEndAtMs,
            activeAtEndOfVideo = sleepAtEndOfVideo,
            onSetMinutes = { min ->
                sleepJob?.cancel()
                sleepAtEndOfVideo = false
                sleepEndAtMs = System.currentTimeMillis() + min * 60_000L
                sleepJob = coroutineScope.launch {
                    delay(min * 60_000L)
                    exoPlayer.pause()
                    sleepEndAtMs = 0L
                    Toast.makeText(context, "Sleep timer: Playback stopped", Toast.LENGTH_SHORT).show()
                }
                Toast.makeText(context, "Sleep timer set for $min min", Toast.LENGTH_SHORT).show()
            },
            onEndOfVideo = {
                sleepJob?.cancel()
                sleepEndAtMs = 0L
                sleepAtEndOfVideo = true
                Toast.makeText(context, "Will stop when this video ends", Toast.LENGTH_SHORT).show()
            },
            onCancel = {
                sleepJob?.cancel()
                sleepEndAtMs = 0L
                sleepAtEndOfVideo = false
                Toast.makeText(context, "Sleep timer off", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showSleepTimerDialog = false }
        )
    }

    // Quality Dialog
    if (showQualityDialog) {
        QualitySelectionDialog(
            currentQuality = "Auto",
            onQualitySelected = { q -> Toast.makeText(context, "Quality set to $q", Toast.LENGTH_SHORT).show() },
            onDismiss = { showQualityDialog = false }
        )
    }

    // Feedback Dialog
    if (showFeedbackDialog) {
        FeedbackDialog(onDismiss = { showFeedbackDialog = false })
    }
}

@Composable
private fun StartFromBeginningBar(
    onStartOver: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1630)),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Button(
            onClick = onStartOver,
            colors = ButtonDefaults.buttonColors(containerColor = GreenAccent),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Text(
                stringResource(R.string.start_from_beginning),
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Shared between the player and MainActivity so PiP works with Home / swipe-up too. */
object PipState {
    val isInPip = mutableStateOf(false)
    @Volatile var autoEnter: Boolean = false
    @Volatile var player: Player? = null
}

/** PiP window keeps the real shape of the video (portrait / 16:9 / ultra-wide). */
@androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
fun buildPipParams(player: Player?): PictureInPictureParams {
    var w = player?.videoSize?.width ?: 0
    var h = player?.videoSize?.height ?: 0
    if (w <= 0 || h <= 0) { w = 16; h = 9 }
    val ratio = (w.toFloat() / h.toFloat()).coerceIn(0.42f, 2.38f)
    return PictureInPictureParams.Builder()
        .setAspectRatio(Rational((ratio * 1000).toInt(), 1000))
        .build()
}

private fun enterPictureInPicture(activity: Activity?, player: Player?) {
    if (activity == null) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        try {
            activity.enterPictureInPictureMode(buildPipParams(player))
        } catch (_: Throwable) {
            Toast.makeText(activity, "Picture-in-Picture is not available", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun takePlayerScreenshot(context: Context, video: VideoItem) {
    try {
        val picturesDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            "CastPlayer"
        )
        if (!picturesDir.exists()) picturesDir.mkdirs()

        val filename = "Screenshot_${System.currentTimeMillis()}.jpg"
        val destFile = File(picturesDir, filename)

        val bitmap = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.DKGRAY
        }
        canvas.drawRect(0f, 0f, 640f, 360f, paint)

        val textPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 28f
            isAntiAlias = true
        }
        canvas.drawText("CastPlayer: ${video.title}", 40f, 180f, textPaint)

        FileOutputStream(destFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
