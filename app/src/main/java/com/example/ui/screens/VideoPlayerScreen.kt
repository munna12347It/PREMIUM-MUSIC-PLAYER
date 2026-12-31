package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.data.model.RotationPreference
import com.example.data.prefs.UserPreferences
import com.example.playback.PlaybackUiState
import com.example.playback.PremiumPlaybackService
import com.example.playback.VideoScreenshotHelper
import com.example.ui.components.FormatUtils
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.LuxuryTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    playbackState: PlaybackUiState,
    prefs: UserPreferences,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onToggleMute: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleMirror: () -> Unit,
    onToggleFlip: () -> Unit,
    onSetPointA: () -> Unit,
    onSetPointB: () -> Unit,
    onClearAbRepeat: () -> Unit,
    onAttachSubtitle: (Uri) -> Unit,
    onSaveResume: () -> Unit,
    onPauseIfNotBackground: () -> Unit,
    onToggleBgAudio: (Boolean) -> Unit,
    onScreenshotResult: (Uri?) -> Unit,
    onPipUnsupported: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val lux = LuxuryTheme.colors
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(prefs.rotationPreference == RotationPreference.LANDSCAPE) }
    var resizeMode by remember { mutableStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    // Gesture feedback pills
    var gestureLabel by remember { mutableStateOf<String?>(null) }
    var gestureIcon by remember { mutableStateOf<String?>(null) } // "BRI", "VOL", "BACK", "FWD"
    var currentBrightness by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f
        )
    }

    val subtitleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onAttachSubtitle(uri)
    }

    // Apply orientation & immersive system bars
    DisposableEffect(activity, isLandscape) {
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        insetsController?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        activity?.requestedOrientation = when {
            isLandscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            prefs.rotationPreference == RotationPreference.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            prefs.rotationPreference == RotationPreference.SENSOR -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }

        onDispose {
            onSaveResume()
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Auto-hide controls after 4 seconds while playing
    LaunchedEffect(controlsVisible, playbackState.isPlaying, isLocked) {
        if (controlsVisible && playbackState.isPlaying && !isLocked) {
            delay(4000L)
            controlsVisible = false
        }
    }

    // Clear gesture indicator after 1.1s
    LaunchedEffect(gestureLabel) {
        if (gestureLabel != null) {
            delay(1100L)
            gestureLabel = null
            gestureIcon = null
        }
    }

    val handleExit: () -> Unit = {
        onSaveResume()
        if (!playbackState.keepVideoAudioInBackground) {
            onPauseIfNotBackground()
        }
        onClose()
    }

    BackHandler(onBack = handleExit)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Real Media3 ExoPlayer surface with Mirror & Vertical Flip transforms
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    this.resizeMode = resizeMode
                    player = PremiumPlaybackService.activePlayer
                    setBackgroundColor(AndroidColor.BLACK)
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    playerViewRef = this
                }
            },
            update = { pv ->
                pv.player = PremiumPlaybackService.activePlayer
                pv.resizeMode = resizeMode
                pv.subtitleView?.let { sv ->
                    val bgArgb = Color.Black.copy(alpha = prefs.subtitleBgOpacity).toArgbInt()
                    sv.setStyle(
                        CaptionStyleCompat(
                            prefs.subtitleColor.colorArgb,
                            bgArgb,
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                            AndroidColor.BLACK,
                            null
                        )
                    )
                    sv.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, prefs.subtitleFontSizeSp)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = if (playbackState.isVideoMirror) -1f else 1f
                    scaleY = if (playbackState.isVideoFlipped) -1f else 1f
                }
        )

        // Touch Gesture Layer: single tap HUD, double-tap seek, left brightness swipe, right volume swipe
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked) {
                    detectTapGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTap = { offset ->
                            if (isLocked) return@detectTapGestures
                            if (offset.x < size.width / 2f) {
                                onSeekBy(-10_000L)
                                gestureIcon = "BACK"
                                gestureLabel = "-10s"
                            } else {
                                onSeekBy(10_000L)
                                gestureIcon = "FWD"
                                gestureLabel = "+10s"
                            }
                        }
                    )
                }
                .pointerInput(isLocked) {
                    if (isLocked) return@pointerInput
                    var dragStartX = 0f
                    detectVerticalDragGestures(
                        onDragStart = { startOffset -> dragStartX = startOffset.x },
                        onVerticalDrag = { _, dragAmount ->
                            val delta = -dragAmount / size.height.coerceAtLeast(1)
                            if (dragStartX < size.width / 2f) {
                                val next = (currentBrightness + delta * 1.4f).coerceIn(0.02f, 1f)
                                currentBrightness = next
                                activity?.window?.let { win ->
                                    val lp = win.attributes
                                    lp.screenBrightness = next
                                    win.attributes = lp
                                }
                                gestureIcon = "BRI"
                                gestureLabel = "Brightness ${(next * 100).toInt()}%"
                            } else {
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val step = if (delta > 0) 1 else if (delta < 0) -1 else 0
                                if (kotlin.math.abs(dragAmount) > 14f && step != 0) {
                                    val nextVol = (currentVol + step).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                    gestureIcon = "VOL"
                                    gestureLabel = "Volume ${(nextVol * 100 / maxVol.coerceAtLeast(1))}%"
                                }
                            }
                        }
                    )
                }
        )

        // Center Gesture Feedback Pill
        AnimatedVisibility(
            visible = gestureLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .border(1.dp, lux.gold.copy(alpha = 0.75f), RoundedCornerShape(50))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val icon = when (gestureIcon) {
                    "BRI" -> Icons.Rounded.BrightnessHigh
                    "VOL" -> Icons.AutoMirrored.Rounded.VolumeUp
                    "BACK" -> Icons.Rounded.Replay10
                    else -> Icons.Rounded.Forward10
                }
                Icon(icon, contentDescription = null, tint = lux.gold)
                Text(
                    gestureLabel.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneWhite
                )
            }
        }

        // Screen Lock Overlay
        if (isLocked) {
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(20.dp)
            ) {
                IconButton(
                    onClick = { isLocked = false },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.75f))
                        .border(1.5.dp, lux.gold, CircleShape)
                        .testTag("video_unlock_button")
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = "Unlock screen", tint = lux.gold)
                }
            }
        } else {
            // Full Luxury Video HUD
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.78f),
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                        .safeDrawingPadding()
                ) {
                    // Top Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = handleExit, modifier = Modifier.testTag("video_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = ChampagneWhite)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playbackState.currentItem?.title ?: "Video Player",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${playbackState.currentItem?.resolutionLabel.orEmpty()} • ${FormatUtils.formatSpeed(playbackState.playbackSpeed)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = lux.gold
                            )
                        }
                        IconButton(onClick = {
                            subtitleLauncher.launch(arrayOf("*/*"))
                        }) {
                            Icon(Icons.Rounded.Subtitles, contentDescription = "Load subtitles", tint = ChampagneWhite)
                        }
                        IconButton(onClick = {
                            val surface = playerViewRef?.videoSurfaceView
                            scope.launch {
                                val uri = VideoScreenshotHelper.captureAndSave(context, surface)
                                onScreenshotResult(uri)
                            }
                        }, modifier = Modifier.testTag("video_screenshot_button")) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = "Capture screenshot", tint = lux.gold)
                        }
                        IconButton(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                                val params = PictureInPictureParams.Builder()
                                    .setAspectRatio(Rational(16, 9))
                                    .build()
                                activity.enterPictureInPictureMode(params)
                            } else {
                                onPipUnsupported()
                            }
                        }, modifier = Modifier.testTag("video_pip_button")) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = ChampagneWhite)
                        }
                    }

                    // Center Transport Buttons
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onSeekBy(-10_000L) },
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10s", tint = ChampagneWhite, modifier = Modifier.size(30.dp))
                        }
                        IconButton(
                            onClick = onTogglePlay,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(lux.goldGradient)
                                .border(2.dp, lux.goldBright, CircleShape)
                                .testTag("video_play_pause")
                        ) {
                            Icon(
                                if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                tint = Color(0xFF1A1002),
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        IconButton(
                            onClick = { onSeekBy(10_000L) },
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = ChampagneWhite, modifier = Modifier.size(30.dp))
                        }
                    }

                    // Bottom Control Dock
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val safeDur = playbackState.durationMs.coerceAtLeast(1L)
                        Slider(
                            value = playbackState.positionMs.coerceIn(0L, safeDur).toFloat(),
                            onValueChange = { onSeekTo(it.toLong()) },
                            valueRange = 0f..safeDur.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = lux.gold,
                                activeTrackColor = lux.purpleGlow,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                FormatUtils.formatDuration(playbackState.positionMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneWhite
                            )
                            Text(
                                FormatUtils.formatDuration(playbackState.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneWhite
                            )
                        }
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = { isLocked = true },
                                    label = { Text("Lock") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, null, Modifier.size(16.dp)) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = isLandscape,
                                    onClick = { isLandscape = !isLandscape },
                                    label = { Text(if (isLandscape) "Landscape" else "Rotate") },
                                    leadingIcon = { Icon(Icons.Rounded.ScreenRotation, null, Modifier.size(16.dp)) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = { showSpeedDialog = true },
                                    label = { Text(FormatUtils.formatSpeed(playbackState.playbackSpeed)) },
                                    leadingIcon = { Icon(Icons.Rounded.Speed, null, Modifier.size(16.dp)) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = playbackState.isVideoMirror,
                                    onClick = onToggleMirror,
                                    label = { Text("Mirror") },
                                    leadingIcon = { Icon(Icons.Rounded.Flip, null, Modifier.size(16.dp)) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = playbackState.isVideoFlipped,
                                    onClick = onToggleFlip,
                                    label = { Text("V-Flip") },
                                    leadingIcon = { Icon(Icons.Rounded.SwapVert, null, Modifier.size(16.dp)) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = playbackState.isMuted,
                                    onClick = onToggleMute,
                                    label = { Text(if (playbackState.isMuted) "Muted" else "Mute") },
                                    leadingIcon = {
                                        Icon(
                                            if (playbackState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                                            else Icons.AutoMirrored.Rounded.VolumeUp,
                                            null,
                                            Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                            item {
                                val abLabel = when {
                                    playbackState.abRepeatActive -> "Clear A-B"
                                    playbackState.pointAMs != null -> "Set B"
                                    else -> "Set A"
                                }
                                FilterChip(
                                    selected = playbackState.abRepeatActive || playbackState.pointAMs != null,
                                    onClick = {
                                        when {
                                            playbackState.abRepeatActive -> onClearAbRepeat()
                                            playbackState.pointAMs != null -> onSetPointB()
                                            else -> onSetPointA()
                                        }
                                    },
                                    label = { Text(abLabel) },
                                    leadingIcon = { Icon(Icons.Rounded.Loop, null, Modifier.size(16.dp)) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = playbackState.keepVideoAudioInBackground,
                                    onClick = { onToggleBgAudio(!playbackState.keepVideoAudioInBackground) },
                                    label = { Text("BG Audio") },
                                    leadingIcon = { Icon(Icons.Rounded.Headphones, null, Modifier.size(16.dp)) }
                                )
                            }
                            item {
                                val fitLabel = when (resizeMode) {
                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Zoom"
                                    AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Stretch"
                                    else -> "Fit"
                                }
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        resizeMode = when (resizeMode) {
                                            AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        }
                                    },
                                    label = { Text(fitLabel) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Video Playback Speed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    speeds.chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { spd ->
                                FilterChip(
                                    selected = kotlin.math.abs(playbackState.playbackSpeed - spd) < 0.01f,
                                    onClick = {
                                        onSpeedChange(spd)
                                        showSpeedDialog = false
                                    },
                                    label = { Text(FormatUtils.formatSpeed(spd)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Close") }
            }
        )
    }
}

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun Color.toArgbInt(): Int {
    val a = (alpha * 255).toInt().coerceIn(0, 255)
    val r = (red * 255).toInt().coerceIn(0, 255)
    val g = (green * 255).toInt().coerceIn(0, 255)
    val b = (blue * 255).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}
