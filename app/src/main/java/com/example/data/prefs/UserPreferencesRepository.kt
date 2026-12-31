package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DashboardItemId
import com.example.data.model.RotationPreference
import com.example.data.model.SortOption
import com.example.data.model.SubtitleColorOption
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "premium_player_prefs")

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.LUXURY_OBSIDIAN,
    val nightModeEnabled: Boolean = false,
    val nightDimAlpha: Float = 0.28f,
    val nightWarmTintAlpha: Float = 0.14f,
    val defaultPlaybackSpeed: Float = 1.0f,
    val rotationPreference: RotationPreference = RotationPreference.AUTO,
    val subtitleFontSizeSp: Float = 16f,
    val subtitleColor: SubtitleColorOption = SubtitleColorOption.WHITE,
    val subtitleBgOpacity: Float = 0.55f,
    val sortOption: SortOption = SortOption.TITLE,
    val dashboardOrder: List<DashboardItemId> = DashboardItemId.entries,
    val hiddenDashboardItems: Set<DashboardItemId> = emptySet(),
    val resumePlaybackEnabled: Boolean = true,
    val backgroundVideoAudioEnabled: Boolean = true,
    val eqEnabled: Boolean = false,
    val eqPresetIndex: Int = -1,
    val eqBandLevelsCsv: String = "",
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val reverbPreset: Int = 0,
    val defaultSleepMinutes: Int = 30
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NIGHT_ENABLED = booleanPreferencesKey("night_enabled")
        val NIGHT_DIM = floatPreferencesKey("night_dim")
        val NIGHT_WARM = floatPreferencesKey("night_warm")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val ROTATION = stringPreferencesKey("rotation")
        val SUBTITLE_SIZE = floatPreferencesKey("subtitle_size")
        val SUBTITLE_COLOR = stringPreferencesKey("subtitle_color")
        val SUBTITLE_BG = floatPreferencesKey("subtitle_bg")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val DASHBOARD_ORDER = stringPreferencesKey("dashboard_order")
        val DASHBOARD_HIDDEN = stringPreferencesKey("dashboard_hidden")
        val RESUME_ENABLED = booleanPreferencesKey("resume_enabled")
        val BG_VIDEO_AUDIO = booleanPreferencesKey("bg_video_audio")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = intPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val REVERB_PRESET = intPreferencesKey("reverb_preset")
        val SLEEP_DEFAULT = intPreferencesKey("sleep_default")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val defaultOrder = DashboardItemId.entries
        val storedOrder = prefs[Keys.DASHBOARD_ORDER]
            ?.split(",")
            ?.mapNotNull { runCatching { DashboardItemId.valueOf(it) }.getOrNull() }
            ?.distinct()
            .orEmpty()
        val fullOrder = if (storedOrder.isEmpty()) {
            defaultOrder
        } else {
            storedOrder + defaultOrder.filter { it !in storedOrder }
        }

        val hidden = prefs[Keys.DASHBOARD_HIDDEN]
            ?.split(",")
            ?.mapNotNull { runCatching { DashboardItemId.valueOf(it) }.getOrNull() }
            ?.toSet()
            .orEmpty()

        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.LUXURY_OBSIDIAN,
            nightModeEnabled = prefs[Keys.NIGHT_ENABLED] ?: false,
            nightDimAlpha = (prefs[Keys.NIGHT_DIM] ?: 0.28f).coerceIn(0f, 0.65f),
            nightWarmTintAlpha = (prefs[Keys.NIGHT_WARM] ?: 0.14f).coerceIn(0f, 0.4f),
            defaultPlaybackSpeed = (prefs[Keys.DEFAULT_SPEED] ?: 1.0f).coerceIn(0.25f, 2.0f),
            rotationPreference = prefs[Keys.ROTATION]
                ?.let { runCatching { RotationPreference.valueOf(it) }.getOrNull() }
                ?: RotationPreference.AUTO,
            subtitleFontSizeSp = (prefs[Keys.SUBTITLE_SIZE] ?: 16f).coerceIn(12f, 28f),
            subtitleColor = prefs[Keys.SUBTITLE_COLOR]
                ?.let { runCatching { SubtitleColorOption.valueOf(it) }.getOrNull() }
                ?: SubtitleColorOption.WHITE,
            subtitleBgOpacity = (prefs[Keys.SUBTITLE_BG] ?: 0.55f).coerceIn(0f, 0.95f),
            sortOption = prefs[Keys.SORT_OPTION]
                ?.let { runCatching { SortOption.valueOf(it) }.getOrNull() }
                ?: SortOption.TITLE,
            dashboardOrder = fullOrder,
            hiddenDashboardItems = hidden,
            resumePlaybackEnabled = prefs[Keys.RESUME_ENABLED] ?: true,
            backgroundVideoAudioEnabled = prefs[Keys.BG_VIDEO_AUDIO] ?: true,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPresetIndex = prefs[Keys.EQ_PRESET] ?: -1,
            eqBandLevelsCsv = prefs[Keys.EQ_BANDS] ?: "",
            bassBoostStrength = (prefs[Keys.BASS_BOOST] ?: 0).coerceIn(0, 1000),
            virtualizerStrength = (prefs[Keys.VIRTUALIZER] ?: 0).coerceIn(0, 1000),
            reverbPreset = (prefs[Keys.REVERB_PRESET] ?: 0).coerceIn(0, 6),
            defaultSleepMinutes = (prefs[Keys.SLEEP_DEFAULT] ?: 30).coerceIn(5, 180)
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setNightMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NIGHT_ENABLED] = enabled }
    }

    suspend fun setNightDimAlpha(alpha: Float) {
        context.dataStore.edit { it[Keys.NIGHT_DIM] = alpha.coerceIn(0f, 0.65f) }
    }

    suspend fun setNightWarmTintAlpha(alpha: Float) {
        context.dataStore.edit { it[Keys.NIGHT_WARM] = alpha.coerceIn(0f, 0.4f) }
    }

    suspend fun setDefaultPlaybackSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.DEFAULT_SPEED] = speed.coerceIn(0.25f, 2.0f) }
    }

    suspend fun setRotationPreference(pref: RotationPreference) {
        context.dataStore.edit { it[Keys.ROTATION] = pref.name }
    }

    suspend fun setSubtitleStyle(sizeSp: Float, color: SubtitleColorOption, bgOpacity: Float) {
        context.dataStore.edit {
            it[Keys.SUBTITLE_SIZE] = sizeSp.coerceIn(12f, 28f)
            it[Keys.SUBTITLE_COLOR] = color.name
            it[Keys.SUBTITLE_BG] = bgOpacity.coerceIn(0f, 0.95f)
        }
    }

    suspend fun setSortOption(option: SortOption) {
        context.dataStore.edit { it[Keys.SORT_OPTION] = option.name }
    }

    suspend fun setDashboardOrder(order: List<DashboardItemId>) {
        context.dataStore.edit { it[Keys.DASHBOARD_ORDER] = order.joinToString(",") { item -> item.name } }
    }

    suspend fun toggleDashboardItemVisibility(item: DashboardItemId) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DASHBOARD_HIDDEN]
                ?.split(",")
                ?.mapNotNull { runCatching { DashboardItemId.valueOf(it) }.getOrNull() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (current.contains(item)) current.remove(item) else current.add(item)
            prefs[Keys.DASHBOARD_HIDDEN] = current.joinToString(",") { it.name }
        }
    }

    suspend fun resetDashboardCustomization() {
        context.dataStore.edit {
            it.remove(Keys.DASHBOARD_ORDER)
            it.remove(Keys.DASHBOARD_HIDDEN)
        }
    }

    suspend fun setResumePlaybackEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RESUME_ENABLED] = enabled }
    }

    suspend fun setBackgroundVideoAudioEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BG_VIDEO_AUDIO] = enabled }
    }

    suspend fun saveAudioEffects(
        eqEnabled: Boolean,
        presetIndex: Int,
        bandLevels: List<Short>,
        bassBoost: Short,
        virtualizer: Short,
        reverbPreset: Short
    ) {
        context.dataStore.edit {
            it[Keys.EQ_ENABLED] = eqEnabled
            it[Keys.EQ_PRESET] = presetIndex
            it[Keys.EQ_BANDS] = bandLevels.joinToString(",")
            it[Keys.BASS_BOOST] = bassBoost.toInt().coerceIn(0, 1000)
            it[Keys.VIRTUALIZER] = virtualizer.toInt().coerceIn(0, 1000)
            it[Keys.REVERB_PRESET] = reverbPreset.toInt().coerceIn(0, 6)
        }
    }

    suspend fun setDefaultSleepMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.SLEEP_DEFAULT] = minutes.coerceIn(5, 180) }
    }
}
