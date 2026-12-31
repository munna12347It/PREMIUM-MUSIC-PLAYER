package com.example.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AudioEffectsUiState
import com.example.data.model.LocalMediaItem
import com.example.data.prefs.UserPreferencesRepository
import com.example.playback.AudioEffectsManager
import com.example.playback.PlaybackControllerManager
import com.example.playback.PlaybackUiState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class PlayerViewModel(
    private val playbackManager: PlaybackControllerManager,
    val audioEffectsManager: AudioEffectsManager,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val playbackState: StateFlow<PlaybackUiState> = playbackManager.state
    val effectsState: StateFlow<AudioEffectsUiState> = audioEffectsManager.uiState

    init {
        viewModelScope.launch {
            playbackManager.ensureConnected()
        }
    }

    fun playQueue(
        items: List<LocalMediaItem>,
        startIndex: Int = 0,
        resumeIfAvailable: Boolean = true,
        defaultSpeed: Float? = null
    ) {
        playbackManager.playQueue(items, startIndex, resumeIfAvailable, defaultSpeed)
    }

    fun playSingle(item: LocalMediaItem, resumeIfAvailable: Boolean = true) {
        playbackManager.playSingle(item, resumeIfAvailable)
    }

    fun togglePlayPause() = playbackManager.togglePlayPause()
    fun pause() = playbackManager.pause()
    fun seekTo(positionMs: Long) = playbackManager.seekTo(positionMs)
    fun seekBy(deltaMs: Long) = playbackManager.seekBy(deltaMs)
    fun skipNext() = playbackManager.skipNext()
    fun skipPrevious() = playbackManager.skipPrevious()
    fun toggleShuffle() = playbackManager.toggleShuffle()
    fun cycleRepeatMode() = playbackManager.cycleRepeatMode()
    fun setPlaybackSpeed(speed: Float) = playbackManager.setPlaybackSpeed(speed)
    fun toggleMute() = playbackManager.toggleMute()
    fun setPointA() = playbackManager.setPointA()
    fun setPointB() = playbackManager.setPointB()
    fun clearAbRepeat() = playbackManager.clearAbRepeat()
    fun startSleepTimer(minutes: Int) = playbackManager.startSleepTimer(minutes)
    fun cancelSleepTimer() = playbackManager.cancelSleepTimer()
    fun toggleVideoMirror() = playbackManager.toggleVideoMirror()
    fun toggleVideoFlip() = playbackManager.toggleVideoFlip()
    fun setKeepVideoAudioInBackground(enabled: Boolean) = playbackManager.setKeepVideoAudioInBackground(enabled)
    fun attachExternalSubtitle(uri: Uri) = playbackManager.attachExternalSubtitle(uri)
    fun saveCurrentVideoResume() = playbackManager.saveCurrentVideoResume()
    fun clearError() = playbackManager.clearError()

    fun setEqEnabled(enabled: Boolean) {
        audioEffectsManager.setEqEnabled(enabled)
        persistAudioEffects()
    }

    fun setBandLevel(bandIndex: Int, levelMb: Short) {
        audioEffectsManager.setBandLevel(bandIndex, levelMb)
        persistAudioEffects()
    }

    fun applyEqPreset(presetIndex: Int) {
        audioEffectsManager.applyPreset(presetIndex)
        persistAudioEffects()
    }

    fun setBassBoost(strength: Short) {
        audioEffectsManager.setBassBoost(strength)
        persistAudioEffects()
    }

    fun setVirtualizer(strength: Short) {
        audioEffectsManager.setVirtualizer(strength)
        persistAudioEffects()
    }

    fun setReverbPreset(preset: Short) {
        audioEffectsManager.setReverbPreset(preset)
        persistAudioEffects()
    }

    private fun persistAudioEffects() {
        val e = effectsState.value
        viewModelScope.launch {
            preferencesRepository.saveAudioEffects(
                eqEnabled = e.eqEnabled,
                presetIndex = e.selectedPresetIndex,
                bandLevels = e.eqBandLevelsMb,
                bassBoost = e.bassBoostStrength,
                virtualizer = e.virtualizerStrength,
                reverbPreset = e.reverbPreset
            )
        }
    }

    class Factory(
        private val playbackManager: PlaybackControllerManager,
        private val audioEffectsManager: AudioEffectsManager,
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlayerViewModel(playbackManager, audioEffectsManager, preferencesRepository) as T
        }
    }
}
