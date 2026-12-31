package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import com.example.data.model.AudioEffectPreset
import com.example.data.model.AudioEffectsUiState
import com.example.data.prefs.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class AudioEffectsManager {

    private var currentSessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null

    private val _uiState = MutableStateFlow(AudioEffectsUiState())
    val uiState: StateFlow<AudioEffectsUiState> = _uiState.asStateFlow()

    val reverbPresetNames: List<String> = listOf(
        "None",
        "Small Room",
        "Medium Room",
        "Large Room",
        "Medium Hall",
        "Large Hall",
        "Plate"
    )

    @Synchronized
    fun attachToSession(audioSessionId: Int, savedPrefs: UserPreferences? = null) {
        if (audioSessionId <= 0 || audioSessionId == currentSessionId) return
        releaseEffects()
        currentSessionId = audioSessionId

        val notes = mutableListOf<String>()

        var eqSupported = false
        var eqBandFreqs = emptyList<Int>()
        var eqBandLevels = emptyList<Short>()
        var eqMinMb: Short = -1500
        var eqMaxMb: Short = 1500
        var eqPresets = emptyList<AudioEffectPreset>()

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            eqSupported = eq.numberOfBands > 0
            val range = eq.bandLevelRange
            if (range != null && range.size == 2) {
                eqMinMb = range[0]
                eqMaxMb = range[1]
            }
            eqBandFreqs = (0 until eq.numberOfBands).map { band ->
                eq.getCenterFreq(band.toShort()) / 1000 // mHz -> Hz
            }
            eqPresets = (0 until eq.numberOfPresets).map { idx ->
                AudioEffectPreset(
                    id = idx,
                    name = eq.getPresetName(idx.toShort()),
                    bandLevelsMillibels = emptyList()
                )
            }
            val savedLevels = savedPrefs?.eqBandLevelsCsv
                ?.split(",")
                ?.mapNotNull { it.toShortOrNull() }
                .orEmpty()
            if (savedLevels.size == eq.numberOfBands.toInt()) {
                savedLevels.forEachIndexed { idx, level ->
                    eq.setBandLevel(idx.toShort(), level.coerceIn(eqMinMb, eqMaxMb))
                }
            }
            eq.enabled = savedPrefs?.eqEnabled ?: false
            eqBandLevels = (0 until eq.numberOfBands).map { band ->
                eq.getBandLevel(band.toShort())
            }
        }.onFailure {
            notes.add("Equalizer is not exposed by this device's audio hardware.")
        }

        var bassSupported = false
        var bassStrength: Short = 0
        runCatching {
            val bb = BassBoost(0, audioSessionId)
            bassBoost = bb
            bassSupported = bb.strengthSupported
            if (bassSupported) {
                val target = (savedPrefs?.bassBoostStrength ?: 0).coerceIn(0, 1000).toShort()
                bb.setStrength(target)
                bb.enabled = target > 0
                bassStrength = target
            } else {
                bb.release()
                bassBoost = null
                notes.add("Bass Boost is not supported on this hardware output.")
            }
        }.onFailure {
            notes.add("Bass Boost is unavailable on this device.")
        }

        var virtSupported = false
        var virtStrength: Short = 0
        runCatching {
            val virt = Virtualizer(0, audioSessionId)
            virtualizer = virt
            virtSupported = virt.strengthSupported
            if (virtSupported) {
                val target = (savedPrefs?.virtualizerStrength ?: 0).coerceIn(0, 1000).toShort()
                virt.setStrength(target)
                virt.enabled = target > 0
                virtStrength = target
            } else {
                virt.release()
                virtualizer = null
                notes.add("Virtualizer is not supported on this hardware output.")
            }
        }.onFailure {
            notes.add("Virtualizer is unavailable on this device.")
        }

        var reverbSupported = false
        var reverbPresetVal: Short = 0
        runCatching {
            val rev = PresetReverb(0, audioSessionId)
            presetReverb = rev
            reverbSupported = true
            val target = (savedPrefs?.reverbPreset ?: 0).coerceIn(0, 6).toShort()
            rev.preset = target
            rev.enabled = target > 0
            reverbPresetVal = target
        }.onFailure {
            notes.add("Preset Reverb is unavailable on this device.")
        }

        _uiState.value = AudioEffectsUiState(
            eqSupported = eqSupported,
            eqEnabled = savedPrefs?.eqEnabled ?: false && eqSupported,
            eqBandFreqsHz = eqBandFreqs,
            eqBandLevelsMb = eqBandLevels,
            eqMinLevelMb = eqMinMb,
            eqMaxLevelMb = eqMaxMb,
            eqPresets = eqPresets,
            selectedPresetIndex = savedPrefs?.eqPresetIndex ?: -1,
            bassBoostSupported = bassSupported,
            bassBoostStrength = bassStrength,
            virtualizerSupported = virtSupported,
            virtualizerStrength = virtStrength,
            reverbSupported = reverbSupported,
            reverbPreset = reverbPresetVal,
            statusNote = if (notes.isNotEmpty()) notes.joinToString(" ") else null
        )
    }

    fun setEqEnabled(enabled: Boolean) {
        val eq = equalizer ?: return
        runCatching {
            eq.enabled = enabled
            _uiState.update { it.copy(eqEnabled = enabled) }
        }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Short) {
        val eq = equalizer ?: return
        val state = _uiState.value
        val clamped = levelMb.coerceIn(state.eqMinLevelMb, state.eqMaxLevelMb)
        runCatching {
            eq.setBandLevel(bandIndex.toShort(), clamped)
            val updated = state.eqBandLevelsMb.toMutableList()
            if (bandIndex in updated.indices) updated[bandIndex] = clamped
            _uiState.update { it.copy(eqBandLevelsMb = updated, selectedPresetIndex = -1) }
        }
    }

    fun applyPreset(presetIndex: Int) {
        val eq = equalizer ?: return
        runCatching {
            eq.usePreset(presetIndex.toShort())
            val levels = (0 until eq.numberOfBands).map { eq.getBandLevel(it.toShort()) }
            _uiState.update {
                it.copy(
                    eqBandLevelsMb = levels,
                    selectedPresetIndex = presetIndex,
                    eqEnabled = true
                )
            }
            eq.enabled = true
        }
    }

    fun setBassBoost(strength: Short) {
        val bb = bassBoost ?: return
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            bb.setStrength(clamped)
            bb.enabled = clamped > 0
            _uiState.update { it.copy(bassBoostStrength = clamped) }
        }
    }

    fun setVirtualizer(strength: Short) {
        val virt = virtualizer ?: return
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            virt.setStrength(clamped)
            virt.enabled = clamped > 0
            _uiState.update { it.copy(virtualizerStrength = clamped) }
        }
    }

    fun setReverbPreset(preset: Short) {
        val rev = presetReverb ?: return
        val clamped = preset.coerceIn(0, 6)
        runCatching {
            rev.preset = clamped
            rev.enabled = clamped > 0
            _uiState.update { it.copy(reverbPreset = clamped) }
        }
    }

    @Synchronized
    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { presetReverb?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        presetReverb = null
        currentSessionId = 0
    }
}
