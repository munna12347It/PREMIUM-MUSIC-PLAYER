package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.DashboardItemId
import com.example.data.model.RotationPreference
import com.example.data.model.SortOption
import com.example.data.model.SubtitleColorOption
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: UserPreferencesRepository
) : ViewModel() {

    val prefs: StateFlow<UserPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setNightMode(enabled: Boolean) {
        viewModelScope.launch { repository.setNightMode(enabled) }
    }

    fun setNightDimAlpha(alpha: Float) {
        viewModelScope.launch { repository.setNightDimAlpha(alpha) }
    }

    fun setNightWarmTintAlpha(alpha: Float) {
        viewModelScope.launch { repository.setNightWarmTintAlpha(alpha) }
    }

    fun setDefaultPlaybackSpeed(speed: Float) {
        viewModelScope.launch { repository.setDefaultPlaybackSpeed(speed) }
    }

    fun setRotationPreference(pref: RotationPreference) {
        viewModelScope.launch { repository.setRotationPreference(pref) }
    }

    fun setSubtitleStyle(sizeSp: Float, color: SubtitleColorOption, bgOpacity: Float) {
        viewModelScope.launch { repository.setSubtitleStyle(sizeSp, color, bgOpacity) }
    }

    fun setSortOption(option: SortOption) {
        viewModelScope.launch { repository.setSortOption(option) }
    }

    fun moveDashboardItem(item: DashboardItemId, moveUp: Boolean) {
        val current = prefs.value.dashboardOrder.toMutableList()
        val idx = current.indexOf(item)
        if (idx == -1) return
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in current.indices) return
        current[idx] = current[targetIdx]
        current[targetIdx] = item
        viewModelScope.launch { repository.setDashboardOrder(current) }
    }

    fun toggleDashboardItemVisibility(item: DashboardItemId) {
        viewModelScope.launch { repository.toggleDashboardItemVisibility(item) }
    }

    fun resetDashboardCustomization() {
        viewModelScope.launch { repository.resetDashboardCustomization() }
    }

    fun setResumePlaybackEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setResumePlaybackEnabled(enabled) }
    }

    fun setBackgroundVideoAudioEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setBackgroundVideoAudioEnabled(enabled) }
    }

    fun setDefaultSleepMinutes(minutes: Int) {
        viewModelScope.launch { repository.setDefaultSleepMinutes(minutes) }
    }

    class Factory(private val repository: UserPreferencesRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository) as T
        }
    }
}
