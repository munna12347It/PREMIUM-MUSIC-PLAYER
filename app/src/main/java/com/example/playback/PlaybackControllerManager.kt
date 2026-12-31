package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.concurrent.futures.await
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.LocalMediaItem
import com.example.data.model.MediaType
import com.example.data.model.RepeatModeOption
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val queue: List<LocalMediaItem> = emptyList(),
    val currentItem: LocalMediaItem? = null,
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val playbackSpeed: Float = 1.0f,
    val isMuted: Boolean = false,
    val pointAMs: Long? = null,
    val pointBMs: Long? = null,
    val abRepeatActive: Boolean = false,
    val sleepTimerRemainingSec: Int? = null,
    val errorMessage: String? = null,
    val isConnected: Boolean = false,
    val isVideoMirror: Boolean = false,
    val isVideoFlipped: Boolean = false,
    val keepVideoAudioInBackground: Boolean = true,
    val activeSubtitleUri: String? = null
)

class PlaybackControllerManager(
    private val context: Context,
    private val repository: MediaRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var preMuteVolume: Float = 1.0f

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying, errorMessage = null) }
            if (isPlaying) startProgressTicker() else saveCurrentVideoResume()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val dur = controller?.duration?.takeIf { it != C.TIME_UNSET && it > 0L } ?: _state.value.durationMs
            _state.update { it.copy(isBuffering = buffering, durationMs = dur) }
            if (playbackState == Player.STATE_ENDED) {
                saveCurrentVideoResume(completed = true)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val idx = controller?.currentMediaItemIndex ?: -1
            val current = _state.value.queue.getOrNull(idx)
            _state.update {
                it.copy(
                    currentIndex = idx,
                    currentItem = current,
                    positionMs = 0L,
                    durationMs = current?.durationMs ?: 0L,
                    pointAMs = null,
                    pointBMs = null,
                    abRepeatActive = false,
                    errorMessage = null
                )
            }
            if (current != null) {
                scope.launch { repository.recordRecentPlay(current) }
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode.toOption()) }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = error.localizedMessage ?: "Playback failed for this file."
                )
            }
        }
    }

    suspend fun ensureConnected(): MediaController? {
        controller?.let { return it }
        return runCatching {
            val token = SessionToken(context, ComponentName(context, PremiumPlaybackService::class.java))
            val built = MediaController.Builder(context, token).buildAsync().await()
            built.addListener(playerListener)
            controller = built
            _state.update {
                it.copy(
                    isConnected = true,
                    isPlaying = built.isPlaying,
                    shuffleEnabled = built.shuffleModeEnabled,
                    repeatMode = built.repeatMode.toOption(),
                    playbackSpeed = built.playbackParameters.speed
                )
            }
            if (built.isPlaying) startProgressTicker()
            built
        }.getOrNull()
    }

    fun playQueue(
        items: List<LocalMediaItem>,
        startIndex: Int = 0,
        resumeIfAvailable: Boolean = true,
        defaultSpeed: Float? = null
    ) {
        if (items.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, items.lastIndex)
        scope.launch {
            val ctrl = ensureConnected() ?: return@launch
            val mediaItems = items.map { it.toMedia3Item() }
            val startItem = items[safeIndex]
            val startPos = if (resumeIfAvailable && startItem.isVideo) {
                repository.getResumePosition(startItem.uri)
            } else 0L

            _state.update {
                it.copy(
                    queue = items,
                    currentIndex = safeIndex,
                    currentItem = startItem,
                    positionMs = startPos,
                    durationMs = startItem.durationMs,
                    pointAMs = null,
                    pointBMs = null,
                    abRepeatActive = false,
                    activeSubtitleUri = null,
                    errorMessage = null
                )
            }

            ctrl.setMediaItems(mediaItems, safeIndex, startPos)
            defaultSpeed?.let { ctrl.setPlaybackSpeed(it.coerceIn(0.25f, 2.0f)) }
            ctrl.prepare()
            ctrl.play()
            repository.recordRecentPlay(startItem)
            startProgressTicker()
        }
    }

    fun playSingle(item: LocalMediaItem, resumeIfAvailable: Boolean = true) {
        playQueue(listOf(item), 0, resumeIfAvailable)
    }

    fun attachExternalSubtitle(subtitleUri: Uri) {
        val current = _state.value.currentItem ?: return
        val ctrl = controller ?: return
        val savedPos = ctrl.currentPosition
        val wasPlaying = ctrl.isPlaying

        val ext = subtitleUri.toString().substringAfterLast('.', "").lowercase()
        val mime = when (ext) {
            "vtt" -> MimeTypes.TEXT_VTT
            "ass", "ssa" -> MimeTypes.TEXT_SSA
            else -> MimeTypes.APPLICATION_SUBRIP
        }

        val subtitleConfig = MediaItem.SubtitleConfiguration.Builder(subtitleUri)
            .setMimeType(mime)
            .setLanguage("en")
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()

        val updatedItem = current.toMedia3Item(subtitleConfig = subtitleConfig)
        val idx = ctrl.currentMediaItemIndex
        ctrl.replaceMediaItem(idx, updatedItem)
        ctrl.seekTo(idx, savedPos)
        ctrl.prepare()
        if (wasPlaying) ctrl.play()
        _state.update { it.copy(activeSubtitleUri = subtitleUri.toString()) }
    }

    fun togglePlayPause() {
        scope.launch {
            val ctrl = ensureConnected() ?: return@launch
            if (ctrl.isPlaying) {
                ctrl.pause()
            } else {
                if (ctrl.playbackState == Player.STATE_ENDED) ctrl.seekTo(0L)
                ctrl.play()
            }
        }
    }

    fun pause() {
        controller?.pause()
    }

    fun seekTo(positionMs: Long) {
        val ctrl = controller ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        ctrl.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun seekBy(deltaMs: Long) {
        val ctrl = controller ?: return
        seekTo(ctrl.currentPosition + deltaMs)
    }

    fun skipNext() {
        controller?.let { if (it.hasNextMediaItem()) it.seekToNextMediaItem() }
    }

    fun skipPrevious() {
        controller?.let {
            if (it.currentPosition > 3500L) it.seekTo(0L)
            else if (it.hasPreviousMediaItem()) it.seekToPreviousMediaItem()
            else it.seekTo(0L)
        }
    }

    fun toggleShuffle() {
        controller?.let {
            val next = !it.shuffleModeEnabled
            it.shuffleModeEnabled = next
            _state.update { s -> s.copy(shuffleEnabled = next) }
        }
    }

    fun cycleRepeatMode() {
        controller?.let {
            val next = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            it.repeatMode = next
            _state.update { s -> s.copy(repeatMode = next.toOption()) }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 2.0f)
        controller?.setPlaybackSpeed(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun toggleMute() {
        val ctrl = controller ?: return
        val currentlyMuted = _state.value.isMuted
        if (currentlyMuted) {
            ctrl.volume = preMuteVolume.coerceIn(0.1f, 1.0f)
            _state.update { it.copy(isMuted = false) }
        } else {
            preMuteVolume = if (ctrl.volume > 0f) ctrl.volume else 1.0f
            ctrl.volume = 0f
            _state.update { it.copy(isMuted = true) }
        }
    }

    fun setPointA() {
        val pos = controller?.currentPosition ?: _state.value.positionMs
        _state.update {
            val b = it.pointBMs
            it.copy(
                pointAMs = pos,
                pointBMs = if (b != null && b > pos) b else null,
                abRepeatActive = false
            )
        }
    }

    fun setPointB() {
        val pos = controller?.currentPosition ?: _state.value.positionMs
        val a = _state.value.pointAMs ?: return
        if (pos > a + 500L) {
            _state.update { it.copy(pointBMs = pos, abRepeatActive = true) }
        }
    }

    fun clearAbRepeat() {
        _state.update { it.copy(pointAMs = null, pointBMs = null, abRepeatActive = false) }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        val totalSec = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = totalSec) }
        sleepTimerJob = scope.launch {
            var remaining = totalSec
            while (isActive && remaining > 0) {
                delay(1000L)
                remaining -= 1
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
                // Gentle fade during final 5 seconds
                if (remaining in 1..5 && !_state.value.isMuted) {
                    controller?.volume = (remaining / 5f).coerceIn(0.05f, 1f)
                }
            }
            if (remaining <= 0) {
                controller?.pause()
                if (!_state.value.isMuted) controller?.volume = preMuteVolume.coerceIn(0.1f, 1f)
                _state.update { it.copy(sleepTimerRemainingSec = null) }
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        if (!_state.value.isMuted) controller?.volume = preMuteVolume.coerceIn(0.1f, 1f)
        _state.update { it.copy(sleepTimerRemainingSec = null) }
    }

    fun toggleVideoMirror() {
        _state.update { it.copy(isVideoMirror = !it.isVideoMirror) }
    }

    fun toggleVideoFlip() {
        _state.update { it.copy(isVideoFlipped = !it.isVideoFlipped) }
    }

    fun setKeepVideoAudioInBackground(enabled: Boolean) {
        _state.update { it.copy(keepVideoAudioInBackground = enabled) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun saveCurrentVideoResume(completed: Boolean = false) {
        val current = _state.value.currentItem ?: return
        if (!current.isVideo) return
        val ctrl = controller ?: return
        val pos = if (completed) current.durationMs else ctrl.currentPosition
        val dur = ctrl.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: current.durationMs
        scope.launch { repository.saveResumePosition(current.uri, pos, dur) }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val ctrl = controller
                if (ctrl != null) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }

                    val s = _state.value
                    if (s.abRepeatActive && s.pointAMs != null && s.pointBMs != null && pos >= s.pointBMs) {
                        ctrl.seekTo(s.pointAMs)
                    }
                }
                delay(250L)
            }
        }
    }

    private fun LocalMediaItem.toMedia3Item(
        subtitleConfig: MediaItem.SubtitleConfiguration? = null
    ): MediaItem {
        val extras = Bundle().apply {
            putBoolean("is_video", mediaType == MediaType.VIDEO)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setGenre(genre)
            .setArtworkUri(parsedArtworkUri)
            .setExtras(extras)
            .build()

        val builder = MediaItem.Builder()
            .setMediaId(uri)
            .setUri(contentUri)
            .setMediaMetadata(metadata)
        if (subtitleConfig != null) {
            builder.setSubtitleConfigurations(listOf(subtitleConfig))
        }
        return builder.build()
    }

    private fun Int.toOption(): RepeatModeOption = when (this) {
        Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
        Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
        else -> RepeatModeOption.OFF
    }
}
