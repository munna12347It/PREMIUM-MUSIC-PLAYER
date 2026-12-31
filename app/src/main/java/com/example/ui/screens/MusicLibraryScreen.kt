package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.FavoriteEntity
import com.example.data.db.RecentPlayEntity
import com.example.data.model.LocalMediaItem
import com.example.data.model.MediaGroup
import com.example.data.model.SortOption
import com.example.ui.components.EmptyLibraryView
import com.example.ui.components.FormatUtils
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryIconBadge
import com.example.ui.components.MediaArtwork
import com.example.ui.components.PermissionBannerCard
import com.example.ui.theme.LuxuryTheme
import com.example.viewmodel.LibraryUiState

enum class MusicTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres"),
    FOLDERS("Folders"),
    FAVORITES("Favorites"),
    RECENT("Recent")
}

@Composable
fun MusicLibraryScreen(
    libraryState: LibraryUiState,
    initialTab: MusicTab = MusicTab.SONGS,
    favorites: List<FavoriteEntity>,
    favoriteUris: Set<String>,
    recentPlays: List<RecentPlayEntity>,
    currentMediaUri: String?,
    isPlaying: Boolean,
    hasAudioPermission: Boolean,
    onRequestPermission: () -> Unit,
    onPickFile: () -> Unit,
    onRefresh: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onPlayTrack: (List<LocalMediaItem>, Int) -> Unit,
    onShufflePlay: (List<LocalMediaItem>) -> Unit,
    onToggleFavorite: (LocalMediaItem) -> Unit,
    onAddToPlaylistClick: (LocalMediaItem) -> Unit,
    favoriteToItem: (FavoriteEntity) -> LocalMediaItem,
    recentToItem: (RecentPlayEntity) -> LocalMediaItem,
    modifier: Modifier = Modifier
) {
    val lux = LuxuryTheme.colors
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var selectedGroup by remember { mutableStateOf<MediaGroup?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedGroup != null) {
        selectedGroup = null
    }

    val query = libraryState.searchQuery.trim().lowercase()
    val filteredSongs = remember(libraryState.sortedAudio, query) {
        if (query.isEmpty()) libraryState.sortedAudio
        else libraryState.sortedAudio.filter {
            it.title.lowercase().contains(query) ||
                it.artist.lowercase().contains(query) ||
                it.album.lowercase().contains(query) ||
                it.folderName.lowercase().contains(query)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(lux.screenGradient)
    ) {
        // Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (selectedGroup != null) {
                    IconButton(onClick = { selectedGroup = null }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                Column {
                    Text(
                        text = selectedGroup?.name ?: "Music Library",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selectedGroup?.subtitle
                            ?: "${libraryState.allAudio.size} tracks • MP3, AAC, WAV, FLAC, OGG, M4A",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row {
                IconButton(onClick = onPickFile, modifier = Modifier.testTag("music_pick_file")) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Open File", tint = lux.gold)
                }
                Box {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.testTag("music_sort_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        option.label,
                                        color = if (option == libraryState.sortOption) lux.gold
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    onSortChange(option)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("music_refresh_button")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = lux.gold)
                }
            }
        }

        // Search Field
        OutlinedTextField(
            value = libraryState.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search songs, artists, albums, folders...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = lux.gold) },
            trailingIcon = {
                if (libraryState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = lux.gold,
                unfocusedBorderColor = lux.purpleBorder,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("music_search_input")
        )

        if (selectedGroup == null) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(MusicTab.entries) { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedTab == tab,
                            borderColor = lux.purpleBorder,
                            selectedBorderColor = lux.gold
                        )
                    )
                }
            }
        }

        // Main Content
        val groupItems = selectedGroup?.items
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!hasAudioPermission && libraryState.allAudio.isEmpty()) {
                item {
                    PermissionBannerCard(
                        title = "Scan Audio Library",
                        message = "Grant audio permission to automatically list your local songs, albums, artists, genres, and folders.",
                        onGrantClick = onRequestPermission,
                        onPickFileClick = onPickFile
                    )
                }
            }

            if (groupItems != null) {
                item { PlayShuffleRow(groupItems, onPlayTrack, onShufflePlay) }
                itemsIndexed(groupItems, key = { _, it -> it.uri }) { idx, item ->
                    SongRowCard(
                        item = item,
                        isActive = item.uri == currentMediaUri,
                        isPlaying = isPlaying && item.uri == currentMediaUri,
                        isFavorite = item.uri in favoriteUris,
                        onClick = { onPlayTrack(groupItems, idx) },
                        onFavoriteClick = { onToggleFavorite(item) },
                        onAddToPlaylistClick = { onAddToPlaylistClick(item) }
                    )
                }
            } else {
                when (selectedTab) {
                    MusicTab.SONGS -> {
                        if (filteredSongs.isEmpty()) {
                            item {
                                EmptyLibraryView(
                                    icon = Icons.Rounded.MusicNote,
                                    title = "No Music Found",
                                    subtitle = "Add MP3, AAC, WAV, FLAC, OGG, or M4A files, tap Refresh, or open a file directly.",
                                    onRefresh = onRefresh,
                                    onPickFile = onPickFile
                                )
                            }
                        } else {
                            item { PlayShuffleRow(filteredSongs, onPlayTrack, onShufflePlay) }
                            itemsIndexed(filteredSongs, key = { _, it -> it.uri }) { idx, item ->
                                SongRowCard(
                                    item = item,
                                    isActive = item.uri == currentMediaUri,
                                    isPlaying = isPlaying && item.uri == currentMediaUri,
                                    isFavorite = item.uri in favoriteUris,
                                    onClick = { onPlayTrack(filteredSongs, idx) },
                                    onFavoriteClick = { onToggleFavorite(item) },
                                    onAddToPlaylistClick = { onAddToPlaylistClick(item) }
                                )
                            }
                        }
                    }

                    MusicTab.ALBUMS -> GroupListSection(libraryState.albums, Icons.Rounded.Album, "No Albums Yet", onRefresh) { selectedGroup = it }
                    MusicTab.ARTISTS -> GroupListSection(libraryState.artists, Icons.Rounded.Person, "No Artists Yet", onRefresh) { selectedGroup = it }
                    MusicTab.GENRES -> GroupListSection(libraryState.genres, Icons.Rounded.Category, "No Genres Yet", onRefresh) { selectedGroup = it }
                    MusicTab.FOLDERS -> GroupListSection(libraryState.audioFolders, Icons.Rounded.Folder, "No Audio Folders", onRefresh) { selectedGroup = it }

                    MusicTab.FAVORITES -> {
                        val favAudio = favorites.filter { !it.isVideo }.map(favoriteToItem)
                        if (favAudio.isEmpty()) {
                            item {
                                EmptyLibraryView(
                                    icon = Icons.Rounded.Favorite,
                                    title = "No Favorite Songs",
                                    subtitle = "Tap the heart icon on any track to save it here.",
                                    onRefresh = onRefresh
                                )
                            }
                        } else {
                            item { PlayShuffleRow(favAudio, onPlayTrack, onShufflePlay) }
                            itemsIndexed(favAudio, key = { _, it -> it.uri }) { idx, item ->
                                SongRowCard(
                                    item = item,
                                    isActive = item.uri == currentMediaUri,
                                    isPlaying = isPlaying && item.uri == currentMediaUri,
                                    isFavorite = true,
                                    onClick = { onPlayTrack(favAudio, idx) },
                                    onFavoriteClick = { onToggleFavorite(item) },
                                    onAddToPlaylistClick = { onAddToPlaylistClick(item) }
                                )
                            }
                        }
                    }

                    MusicTab.RECENT -> {
                        val recentAudio = recentPlays.filter { !it.isVideo }.map(recentToItem)
                        if (recentAudio.isEmpty()) {
                            item {
                                EmptyLibraryView(
                                    icon = Icons.Rounded.MusicNote,
                                    title = "No Recent Plays",
                                    subtitle = "Tracks you listen to will appear here automatically.",
                                    onRefresh = onRefresh
                                )
                            }
                        } else {
                            itemsIndexed(recentAudio, key = { _, it -> it.uri }) { idx, item ->
                                SongRowCard(
                                    item = item,
                                    isActive = item.uri == currentMediaUri,
                                    isPlaying = isPlaying && item.uri == currentMediaUri,
                                    isFavorite = item.uri in favoriteUris,
                                    onClick = { onPlayTrack(recentAudio, idx) },
                                    onFavoriteClick = { onToggleFavorite(item) },
                                    onAddToPlaylistClick = { onAddToPlaylistClick(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.GroupListSection(
    groups: List<MediaGroup>,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    emptyTitle: String,
    onRefresh: () -> Unit,
    onGroupClick: (MediaGroup) -> Unit
) {
    if (groups.isEmpty()) {
        item {
            EmptyLibraryView(
                icon = icon,
                title = emptyTitle,
                subtitle = "Grant media access and tap Refresh to organize your collection.",
                onRefresh = onRefresh
            )
        }
    } else {
        items(groups, key = { it.key }) { group ->
            LuxuryCard(
                onClick = { onGroupClick(group) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (group.artworkUri != null) {
                        MediaArtwork(
                            artworkUri = android.net.Uri.parse(group.artworkUri),
                            isVideo = false,
                            modifier = Modifier.size(50.dp),
                            cornerRadius = 12.dp
                        )
                    } else {
                        LuxuryIconBadge(icon = icon, size = 50.dp, iconSize = 24.dp, useGold = false)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = group.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = "Open ${group.name}",
                        tint = LuxuryTheme.colors.gold
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayShuffleRow(
    items: List<LocalMediaItem>,
    onPlayTrack: (List<LocalMediaItem>, Int) -> Unit,
    onShufflePlay: (List<LocalMediaItem>) -> Unit
) {
    val lux = LuxuryTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = { onPlayTrack(items, 0) },
            colors = ButtonDefaults.buttonColors(
                containerColor = lux.gold,
                contentColor = Color(0xFF1A1002)
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("play_all_button")
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Play All (${items.size})")
        }
        OutlinedButton(
            onClick = { onShufflePlay(items) },
            border = androidx.compose.foundation.BorderStroke(1.dp, lux.purpleGlow.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("shuffle_all_button")
        ) {
            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp), tint = lux.orchid)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Shuffle")
        }
    }
}

@Composable
fun SongRowCard(
    item: LocalMediaItem,
    isActive: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lux = LuxuryTheme.colors
    LuxuryCard(
        highlighted = isActive,
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaArtwork(
                artworkUri = item.parsedArtworkUri,
                isVideo = item.isVideo,
                modifier = Modifier.size(52.dp),
                cornerRadius = 12.dp,
                isPlayingIndicator = isPlaying
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isActive) lux.gold else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.artist} • ${FormatUtils.formatDuration(item.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.extension.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = lux.orchid
                )
            }
            IconButton(onClick = onFavoriteClick) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    tint = if (isFavorite) lux.gold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onAddToPlaylistClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = "Add to playlist",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
