package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LocalMediaItem
import com.example.data.model.RepeatModeOption
import com.example.playback.PlaybackUiState
import com.example.ui.components.FormatUtils
import com.example.ui.components.GlowingPlayButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.MediaArtwork
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.LuxuryTheme

@Composable
fun FullMusicPlayerScreen(
    playbackState: PlaybackUiState,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleMute: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSetPointA: () -> Unit,
    onSetPointB: () -> Unit,
    onClearAbRepeat: () -> Unit,
    onSleepTimerStart: (Int) -> Unit,
    onSleepTimerCancel: () -> Unit,
    onToggleFavorite: (LocalMediaItem) -> Unit,
    onAddToPlaylist: (LocalMediaItem) -> Unit,
    onOpenEqualizer: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit
) {
    val lux = LuxuryTheme.colors
    val item = playbackState.currentItem
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    val pulse = rememberInfiniteTransition(label = "art_halo")
    val haloScale by pulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF28124D), Color(0xFF0E0919), Color(0xFF07050C))
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("player_close_button")) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = ChampagneWhite,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = lux.gold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = item?.album ?: "Premium Deck",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampagneWhite.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { showQueueDialog = true }) {
                    Icon(
                        Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Queue",
                        tint = ChampagneWhite
                    )
                }
            }

            // Glowing Artwork Halo
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .aspectRatio(1f)
                    .drawBehind {
                        if (playbackState.isPlaying) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(lux.purpleGlow.copy(alpha = 0.48f), Color.Transparent),
                                    radius = size.maxDimension * 0.65f * haloScale
                                )
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                MediaArtwork(
                    artworkUri = item?.parsedArtworkUri,
                    isVideo = item?.isVideo ?: false,
                    cornerRadius = 28.dp,
                    modifier = Modifier
                        .fillMaxSize(0.9f)
                        .border(2.dp, lux.gold.copy(alpha = 0.65f), RoundedCornerShape(28.dp))
                )
            }

            // Title + Favorite + Playlist
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item?.title ?: "Select a Track",
                        style = MaterialTheme.typography.headlineSmall,
                        color = ChampagneWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item?.artist ?: "Premium Music Player",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChampagneWhite.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item != null) {
                    IconButton(onClick = { onToggleFavorite(item) }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) lux.gold else ChampagneWhite
                        )
                    }
                    IconButton(onClick = { onAddToPlaylist(item) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = "Add to playlist",
                            tint = ChampagneWhite
                        )
                    }
                }
            }

            // Seek Bar + Timestamps
            val safeDuration = playbackState.durationMs.coerceAtLeast(1L)
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = playbackState.positionMs.coerceIn(0L, safeDuration).toFloat(),
                    onValueChange = { onSeekTo(it.toLong()) },
                    valueRange = 0f..safeDuration.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = lux.gold,
                        activeTrackColor = lux.purpleGlow,
                        inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        FormatUtils.formatDuration(playbackState.positionMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampagneWhite.copy(alpha = 0.78f)
                    )
                    if (playbackState.abRepeatActive && playbackState.pointAMs != null && playbackState.pointBMs != null) {
                        Text(
                            "A ${FormatUtils.formatDuration(playbackState.pointAMs)} – B ${FormatUtils.formatDuration(playbackState.pointBMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = lux.gold
                        )
                    }
                    Text(
                        FormatUtils.formatDuration(playbackState.durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampagneWhite.copy(alpha = 0.78f)
                    )
                }
            }

            // Primary Transport Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.testTag("player_shuffle")) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playbackState.shuffleEnabled) lux.gold else ChampagneWhite.copy(alpha = 0.6f)
                    )
                }
                IconButton(onClick = onSkipPrevious, modifier = Modifier.testTag("player_previous")) {
                    Icon(
                        Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = ChampagneWhite,
                        modifier = Modifier.size(34.dp)
                    )
                }
                GlowingPlayButton(
                    isPlaying = playbackState.isPlaying,
                    onClick = onTogglePlay,
                    size = 76.dp,
                    useGoldFill = true,
                    testTag = "player_play_pause"
                )
                IconButton(onClick = onSkipNext, modifier = Modifier.testTag("player_next")) {
                    Icon(
                        Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = ChampagneWhite,
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.testTag("player_repeat")) {
                    val repeatIcon = if (playbackState.repeatMode == RepeatModeOption.ONE) {
                        Icons.Rounded.RepeatOne
                    } else Icons.Rounded.Repeat
                    Icon(
                        repeatIcon,
                        contentDescription = "Repeat mode",
                        tint = if (playbackState.repeatMode != RepeatModeOption.OFF) lux.gold
                        else ChampagneWhite.copy(alpha = 0.6f)
                    )
                }
            }

            // Pro Utility Chip Strip
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = playbackState.isMuted,
                        onClick = onToggleMute,
                        label = { Text(if (playbackState.isMuted) "Muted" else "Mute") },
                        leadingIcon = {
                            Icon(
                                if (playbackState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                                else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
                item {
                    FilterChip(
                        selected = kotlin.math.abs(playbackState.playbackSpeed - 1.0f) > 0.01f,
                        onClick = { showSpeedDialog = true },
                        label = { Text(FormatUtils.formatSpeed(playbackState.playbackSpeed)) },
                        leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = onOpenEqualizer,
                        label = { Text("EQ & FX") },
                        leadingIcon = { Icon(Icons.Rounded.Equalizer, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
                item {
                    FilterChip(
                        selected = playbackState.sleepTimerRemainingSec != null,
                        onClick = { showSleepDialog = true },
                        label = {
                            Text(
                                playbackState.sleepTimerRemainingSec?.let {
                                    FormatUtils.formatDuration(it * 1000L)
                                } ?: "Sleep"
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
                item {
                    val label = when {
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
                        label = { Text(label) },
                        leadingIcon = { Icon(Icons.Rounded.Loop, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = lux.gold.copy(alpha = 0.25f),
                            selectedLabelColor = lux.gold
                        )
                    )
                }
            }
            if (playbackState.errorMessage != null) {
                Text(
                    playbackState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = lux.danger,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Sleep Timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 15, 30, 45, 60, 90).chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { mins ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        onSleepTimerStart(mins)
                                        showSleepDialog = false
                                    },
                                    label = { Text("${mins} min") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    if (playbackState.sleepTimerRemainingSec != null) {
                        Button(
                            onClick = {
                                onSleepTimerCancel()
                                showSleepDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cancel Active Timer")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) { Text("Close") }
            }
        )
    }

    if (showQueueDialog) {
        AlertDialog(
            onDismissRequest = { showQueueDialog = false },
            title = { Text("Up Next (${playbackState.queue.size})") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(playbackState.queue) { idx, qItem ->
                        LuxuryCard(
                            highlighted = idx == playbackState.currentIndex,
                            onClick = {
                                onPlayQueueIndex(idx)
                                showQueueDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (idx == playbackState.currentIndex) lux.gold
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(24.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        qItem.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        qItem.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQueueDialog = false }) { Text("Close") }
            }
        )
    }
}
