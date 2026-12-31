package com.example.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.FavoriteEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistEntryEntity
import com.example.data.db.RecentPlayEntity
import com.example.data.model.LocalMediaItem
import com.example.data.model.MediaGroup
import com.example.data.model.MediaType
import com.example.data.model.SortOption
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryUiState(
    val songs: List<LocalMediaItem> = emptyList(),
    val videos: List<LocalMediaItem> = emptyList(),
    val pickedItems: List<LocalMediaItem> = emptyList(),
    val isScanning: Boolean = false,
    val hasScanned: Boolean = false,
    val searchQuery: String = "",
    val sortOption: SortOption = SortOption.TITLE
) {
    val allAudio: List<LocalMediaItem>
        get() = (pickedItems.filter { !it.isVideo } + songs).distinctBy { it.uri }

    val allVideos: List<LocalMediaItem>
        get() = (pickedItems.filter { it.isVideo } + videos).distinctBy { it.uri }

    val sortedAudio: List<LocalMediaItem> get() = allAudio.sortedWithOption(sortOption)
    val sortedVideos: List<LocalMediaItem> get() = allVideos.sortedWithOption(sortOption)

    val albums: List<MediaGroup>
        get() = sortedAudio.groupBy { it.album }
            .map { (name, list) ->
                MediaGroup(
                    key = name,
                    name = name,
                    subtitle = "${list.size} track${if (list.size == 1) "" else "s"} • ${list.firstOrNull()?.artist.orEmpty()}",
                    items = list,
                    artworkUri = list.firstOrNull { it.artworkUri != null }?.artworkUri
                )
            }
            .sortedBy { it.name.lowercase() }

    val artists: List<MediaGroup>
        get() = sortedAudio.groupBy { it.artist }
            .map { (name, list) ->
                MediaGroup(
                    key = name,
                    name = name,
                    subtitle = "${list.size} track${if (list.size == 1) "" else "s"}",
                    items = list,
                    artworkUri = list.firstOrNull { it.artworkUri != null }?.artworkUri
                )
            }
            .sortedBy { it.name.lowercase() }

    val genres: List<MediaGroup>
        get() = sortedAudio.groupBy { it.genre }
            .map { (name, list) ->
                MediaGroup(
                    key = name,
                    name = name,
                    subtitle = "${list.size} track${if (list.size == 1) "" else "s"}",
                    items = list,
                    artworkUri = list.firstOrNull { it.artworkUri != null }?.artworkUri
                )
            }
            .sortedBy { it.name.lowercase() }

    val audioFolders: List<MediaGroup>
        get() = sortedAudio.groupBy { it.folderPath }
            .map { (path, list) ->
                MediaGroup(
                    key = path,
                    name = list.firstOrNull()?.folderName ?: path,
                    subtitle = "${list.size} file${if (list.size == 1) "" else "s"} • $path",
                    items = list,
                    artworkUri = list.firstOrNull { it.artworkUri != null }?.artworkUri
                )
            }
            .sortedBy { it.name.lowercase() }

    val videoFolders: List<MediaGroup>
        get() = sortedVideos.groupBy { it.folderPath }
            .map { (path, list) ->
                MediaGroup(
                    key = path,
                    name = list.firstOrNull()?.folderName ?: path,
                    subtitle = "${list.size} video${if (list.size == 1) "" else "s"} • $path",
                    items = list,
                    artworkUri = list.firstOrNull { it.artworkUri != null }?.artworkUri
                )
            }
            .sortedBy { it.name.lowercase() }
}

private fun List<LocalMediaItem>.sortedWithOption(option: SortOption): List<LocalMediaItem> = when (option) {
    SortOption.TITLE -> sortedBy { it.title.lowercase() }
    SortOption.ARTIST -> sortedBy { it.artist.lowercase() }
    SortOption.DATE_ADDED -> sortedByDescending { it.dateAddedSec }
    SortOption.DURATION -> sortedByDescending { it.durationMs }
    SortOption.SIZE -> sortedByDescending { it.sizeBytes }
}

class LibraryViewModel(private val repository: MediaRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState

    val playlists: StateFlow<List<PlaylistEntity>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPlaylistEntries: StateFlow<List<PlaylistEntryEntity>> = repository.allPlaylistEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<FavoriteEntity>> = repository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteUris: StateFlow<Set<String>> = combine(favorites) { array ->
        array[0].map { it.mediaUri }.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val recentPlays: StateFlow<List<RecentPlayEntity>> = repository.recentPlays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val resumePositionMap: StateFlow<Map<String, Pair<Long, Long>>> =
        combine(repository.resumePositions) { array ->
            array[0].associate { it.mediaUri to (it.positionMs to it.durationMs) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun refreshLibrary(hasAudioPermission: Boolean, hasVideoPermission: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val audio = if (hasAudioPermission) repository.scanAudio() else emptyList()
            val video = if (hasVideoPermission) repository.scanVideos() else emptyList()
            _uiState.update {
                it.copy(
                    songs = audio,
                    videos = video,
                    isScanning = false,
                    hasScanned = true
                )
            }
        }
    }

    fun addPickedFile(uri: Uri, onResolved: (LocalMediaItem) -> Unit) {
        viewModelScope.launch {
            val item = repository.resolvePickedFile(uri)
            _uiState.update {
                it.copy(pickedItems = (listOf(item) + it.pickedItems).distinctBy { m -> m.uri })
            }
            onResolved(item)
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateSortOption(option: SortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun createPlaylist(name: String, description: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createPlaylist(name, description) }
    }

    fun createPlaylistAndAdd(name: String, item: LocalMediaItem) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repository.createPlaylist(name)
            repository.addToPlaylist(newId, item, 0)
        }
    }

    fun renamePlaylist(playlist: PlaylistEntity, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { repository.renamePlaylist(playlist, newName) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    fun addToPlaylist(playlistId: Long, item: LocalMediaItem) {
        viewModelScope.launch {
            val nextPos = allPlaylistEntries.value.count { it.playlistId == playlistId }
            repository.addToPlaylist(playlistId, item, nextPos)
        }
    }

    fun removeFromPlaylist(playlistId: Long, mediaUri: String) {
        viewModelScope.launch { repository.removeFromPlaylist(playlistId, mediaUri) }
    }

    fun toggleFavorite(item: LocalMediaItem) {
        val isFav = item.uri in favoriteUris.value
        viewModelScope.launch { repository.toggleFavorite(item, isFav) }
    }

    fun clearRecentPlays() {
        viewModelScope.launch { repository.clearRecentPlays() }
    }

    fun findByUri(uri: String): LocalMediaItem? {
        val s = _uiState.value
        return s.allAudio.firstOrNull { it.uri == uri } ?: s.allVideos.firstOrNull { it.uri == uri }
    }

    fun favoriteToMediaItem(fav: FavoriteEntity): LocalMediaItem {
        return findByUri(fav.mediaUri) ?: LocalMediaItem(
            id = fav.mediaUri.hashCode().toLong(),
            uri = fav.mediaUri,
            title = fav.title,
            artist = fav.artist,
            album = "Favorites",
            genre = if (fav.isVideo) "Video" else "Audio",
            folderName = "Favorites",
            folderPath = "/Favorites",
            mimeType = if (fav.isVideo) "video/*" else "audio/*",
            extension = if (fav.isVideo) "mp4" else "mp3",
            durationMs = fav.durationMs,
            sizeBytes = 0L,
            dateAddedSec = fav.savedAt / 1000L,
            mediaType = if (fav.isVideo) MediaType.VIDEO else MediaType.AUDIO,
            artworkUri = fav.artworkUri
        )
    }

    fun recentToMediaItem(recent: RecentPlayEntity): LocalMediaItem {
        return findByUri(recent.mediaUri) ?: LocalMediaItem(
            id = recent.mediaUri.hashCode().toLong(),
            uri = recent.mediaUri,
            title = recent.title,
            artist = recent.artist,
            album = "Recently Played",
            genre = if (recent.isVideo) "Video" else "Audio",
            folderName = "Recent",
            folderPath = "/Recent",
            mimeType = if (recent.isVideo) "video/*" else "audio/*",
            extension = if (recent.isVideo) "mp4" else "mp3",
            durationMs = recent.durationMs,
            sizeBytes = 0L,
            dateAddedSec = recent.lastPlayedAt / 1000L,
            mediaType = if (recent.isVideo) MediaType.VIDEO else MediaType.AUDIO,
            artworkUri = recent.artworkUri
        )
    }

    fun entryToMediaItem(entry: PlaylistEntryEntity): LocalMediaItem {
        return findByUri(entry.mediaUri) ?: LocalMediaItem(
            id = entry.mediaUri.hashCode().toLong(),
            uri = entry.mediaUri,
            title = entry.title,
            artist = entry.artist,
            album = "Playlist",
            genre = if (entry.isVideo) "Video" else "Audio",
            folderName = "Playlist",
            folderPath = "/Playlist",
            mimeType = if (entry.isVideo) "video/*" else "audio/*",
            extension = if (entry.isVideo) "mp4" else "mp3",
            durationMs = entry.durationMs,
            sizeBytes = 0L,
            dateAddedSec = entry.addedAt / 1000L,
            mediaType = if (entry.isVideo) MediaType.VIDEO else MediaType.AUDIO,
            artworkUri = entry.artworkUri
        )
    }

    class Factory(private val repository: MediaRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LibraryViewModel(repository) as T
        }
    }
}
