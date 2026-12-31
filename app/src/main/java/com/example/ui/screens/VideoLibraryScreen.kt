package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LocalMediaItem
import com.example.data.model.SortOption
import com.example.ui.components.EmptyLibraryView
import com.example.ui.components.FormatUtils
import com.example.ui.components.LuxuryCard
import com.example.ui.components.MediaArtwork
import com.example.ui.components.PermissionBannerCard
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.LuxuryTheme
import com.example.viewmodel.LibraryUiState

@Composable
fun VideoLibraryScreen(
    libraryState: LibraryUiState,
    favoriteUris: Set<String>,
    resumePositions: Map<String, Pair<Long, Long>>,
    hasVideoPermission: Boolean,
    onRequestPermission: () -> Unit,
    onPickFile: () -> Unit,
    onRefresh: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onPlayVideo: (List<LocalMediaItem>, Int) -> Unit,
    onToggleFavorite: (LocalMediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val lux = LuxuryTheme.colors
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }

    val folders = remember(libraryState.sortedVideos) {
        libraryState.sortedVideos.map { it.folderName }.distinct().sorted()
    }
    val query = libraryState.searchQuery.trim().lowercase()
    val filteredVideos = remember(libraryState.sortedVideos, selectedFolder, query) {
        libraryState.sortedVideos.filter { video ->
            val folderOk = selectedFolder == null || video.folderName == selectedFolder
            val queryOk = query.isEmpty() ||
                video.title.lowercase().contains(query) ||
                video.folderName.lowercase().contains(query)
            folderOk && queryOk
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(lux.screenGradient)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Video Cinema",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${libraryState.allVideos.size} videos • MP4, MKV, WebM • HD Player",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onPickFile, modifier = Modifier.testTag("video_pick_file")) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Open Video File", tint = lux.gold)
                }
                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort Videos",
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
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("video_refresh_button")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Videos", tint = lux.gold)
                }
            }
        }

        OutlinedTextField(
            value = libraryState.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search videos or folders...") },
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
                .testTag("video_search_input")
        )

        if (folders.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedFolder == null,
                        onClick = { selectedFolder = null },
                        label = { Text("All Folders") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(folders) { folder ->
                    FilterChip(
                        selected = selectedFolder == folder,
                        onClick = { selectedFolder = folder },
                        label = { Text(folder) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!hasVideoPermission && libraryState.allVideos.isEmpty()) {
                item {
                    PermissionBannerCard(
                        title = "Scan Video Library",
                        message = "Grant video access to browse MP4, MKV, and WebM files on your device—or open any video file directly.",
                        onGrantClick = onRequestPermission,
                        onPickFileClick = onPickFile
                    )
                }
            }

            if (filteredVideos.isEmpty()) {
                item {
                    EmptyLibraryView(
                        icon = Icons.Rounded.Videocam,
                        title = "No Videos Found",
                        subtitle = "Add MP4, MKV, or WebM videos to your device, tap Refresh, or pick a file directly.",
                        onRefresh = onRefresh,
                        onPickFile = onPickFile
                    )
                }
            } else {
                itemsIndexed(filteredVideos, key = { _, it -> it.uri }) { idx, video ->
                    val resumePair = resumePositions[video.uri]
                    val progress = if (resumePair != null && resumePair.second > 0L) {
                        (resumePair.first.toFloat() / resumePair.second.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    VideoCard(
                        video = video,
                        progress = progress,
                        isFavorite = video.uri in favoriteUris,
                        onClick = { onPlayVideo(filteredVideos, idx) },
                        onFavoriteClick = { onToggleFavorite(video) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoCard(
    video: LocalMediaItem,
    progress: Float,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit
) {
    val lux = LuxuryTheme.colors
    LuxuryCard(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                MediaArtwork(
                    artworkUri = video.parsedArtworkUri,
                    isVideo = true,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 0.dp
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                            )
                        )
                )
                // Resolution badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.dp, lux.gold.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = video.resolutionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = lux.gold,
                        fontWeight = FontWeight.Bold
                    )
                }
                // Center play orb
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(lux.purpleGradient)
                        .border(1.5.dp, lux.gold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = "Play video",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                // Duration badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = FormatUtils.formatDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneWhite
                    )
                }
                if (progress > 0.02f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = lux.gold,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(4.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${video.folderName} • ${FormatUtils.formatFileSize(video.sizeBytes)} • ${video.extension.uppercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onFavoriteClick) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                        tint = if (isFavorite) lux.gold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
