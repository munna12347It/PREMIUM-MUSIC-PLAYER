package com.example.data.model

import android.net.Uri
import androidx.compose.runtime.Immutable

enum class MediaType { AUDIO, VIDEO }

@Immutable
data class LocalMediaItem(
    val id: Long,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val folderName: String,
    val folderPath: String,
    val mimeType: String,
    val extension: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val mediaType: MediaType,
    val albumId: Long = -1L,
    val width: Int = 0,
    val height: Int = 0,
    val artworkUri: String? = null
) {
    val contentUri: Uri get() = Uri.parse(uri)
    val parsedArtworkUri: Uri? get() = artworkUri?.let { Uri.parse(it) }
    val isVideo: Boolean get() = mediaType == MediaType.VIDEO
    val resolutionLabel: String
        get() = when {
            width >= 3840 || height >= 2160 -> "4K"
            width >= 2560 || height >= 1440 -> "2K"
            width >= 1920 || height >= 1080 -> "1080p"
            width >= 1280 || height >= 720 -> "720p"
            width >= 854 || height >= 480 -> "480p"
            width > 0 && height > 0 -> "${width}×${height}"
            else -> extension.uppercase()
        }
}

@Immutable
data class MediaGroup(
    val key: String,
    val name: String,
    val subtitle: String,
    val items: List<LocalMediaItem>,
    val artworkUri: String? = null
)

enum class SortOption(val label: String) {
    TITLE("Title (A–Z)"),
    ARTIST("Artist"),
    DATE_ADDED("Recently Added"),
    DURATION("Duration"),
    SIZE("File Size")
}

enum class DashboardItemId(val title: String, val subtitle: String) {
    MUSIC_PLAYER("Music Player", "Now playing deck"),
    VIDEO_PLAYER("Video Player", "HD gesture stage"),
    ALL_SONGS("All Songs", "Audio collection"),
    ALL_VIDEOS("All Videos", "Movies & clips"),
    ALBUMS("Albums", "By release"),
    ARTISTS("Artists", "By performer"),
    GENRES("Genres", "By mood & style"),
    FOLDERS("Folders", "Device directories"),
    PLAYLISTS("Playlists", "Custom mixes"),
    FAVORITES("Favorites", "Loved media"),
    RECENTLY_PLAYED("Recently Played", "Playback history"),
    SEARCH("Search", "Find anything"),
    SETTINGS("Settings", "Theme & audio")
}

enum class RotationPreference(val label: String) {
    AUTO("Auto Rotate"),
    PORTRAIT("Portrait Lock"),
    LANDSCAPE("Landscape Lock"),
    SENSOR("Full Sensor")
}

enum class SubtitleColorOption(val label: String, val colorArgb: Int) {
    WHITE("Champagne White", 0xFFF8F4FF.toInt()),
    GOLD("Luxury Gold", 0xFFF5C542.toInt()),
    ORCHID("Electric Orchid", 0xFFC084FC.toInt()),
    YELLOW("Cinema Yellow", 0xFFFFEB3B.toInt())
}

enum class RepeatModeOption(val label: String) {
    OFF("Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

data class AudioEffectPreset(
    val id: Int,
    val name: String,
    val bandLevelsMillibels: List<Short>
)

@Immutable
data class AudioEffectsUiState(
    val eqSupported: Boolean = false,
    val eqEnabled: Boolean = false,
    val eqBandFreqsHz: List<Int> = emptyList(),
    val eqBandLevelsMb: List<Short> = emptyList(),
    val eqMinLevelMb: Short = -1500,
    val eqMaxLevelMb: Short = 1500,
    val eqPresets: List<AudioEffectPreset> = emptyList(),
    val selectedPresetIndex: Int = -1,
    val bassBoostSupported: Boolean = false,
    val bassBoostStrength: Short = 0, // 0..1000
    val virtualizerSupported: Boolean = false,
    val virtualizerStrength: Short = 0, // 0..1000
    val reverbSupported: Boolean = false,
    val reverbPreset: Short = 0, // 0=None..6=Plate
    val statusNote: String? = null
)
