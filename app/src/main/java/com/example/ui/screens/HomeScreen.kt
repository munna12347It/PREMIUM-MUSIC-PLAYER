package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.RecentPlayEntity
import com.example.data.model.DashboardItemId
import com.example.data.model.LocalMediaItem
import com.example.playback.PlaybackUiState
import com.example.ui.components.GlowingPlayButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryIconBadge
import com.example.ui.components.LuxurySectionHeader
import com.example.ui.components.MediaArtwork
import com.example.ui.components.PermissionBannerCard
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.LuxuryTheme
import com.example.viewmodel.LibraryUiState

@Composable
fun HomeScreen(
    libraryState: LibraryUiState,
    playbackState: PlaybackUiState,
    visibleDashboardItems: List<DashboardItemId>,
    recentPlays: List<RecentPlayEntity>,
    favoritesCount: Int,
    playlistsCount: Int,
    hasMediaPermission: Boolean,
    onRequestPermission: () -> Unit,
    onPickFile: () -> Unit,
    onRefresh: () -> Unit,
    onDashboardItemClick: (DashboardItemId) -> Unit,
    onPlayToggle: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onRecentClick: (RecentPlayEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val lux = LuxuryTheme.colors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(lux.screenGradient),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Luxury Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_brand_crown),
                        contentDescription = "App Logo",
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .border(1.5.dp, lux.gold.copy(alpha = 0.7f), RoundedCornerShape(13.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "PREMIUM",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                brush = lux.goldGradient
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = "Music & HD Video Studio",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onDashboardItemClick(DashboardItemId.SEARCH) },
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Search Media",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("home_refresh_button")
                    ) {
                        if (libraryState.isScanning) {
                            CircularProgressIndicator(
                                color = lux.gold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Refresh Library",
                                tint = lux.gold
                            )
                        }
                    }
                }
            }
        }

        // Permission Onboarding Banner
        item {
            AnimatedVisibility(visible = !hasMediaPermission) {
                PermissionBannerCard(
                    title = "Unlock Your Media Library",
                    message = "Allow media access to scan MP3, AAC, WAV, FLAC, OGG, M4A, MP4, MKV, and WebM files on your device—or pick any file directly.",
                    onGrantClick = onRequestPermission,
                    onPickFileClick = onPickFile
                )
            }
        }

        // Pinned Now Playing / Hero Resume Card
        item {
            NowPlayingHeroCard(
                currentItem = playbackState.currentItem,
                isPlaying = playbackState.isPlaying,
                songCount = libraryState.allAudio.size,
                videoCount = libraryState.allVideos.size,
                onPlayToggle = {
                    if (playbackState.currentItem != null) onPlayToggle()
                    else onDashboardItemClick(DashboardItemId.ALL_SONGS)
                },
                onOpenPlayer = {
                    if (playbackState.currentItem != null) onOpenNowPlaying()
                    else onDashboardItemClick(DashboardItemId.ALL_SONGS)
                },
                onPickFile = onPickFile
            )
        }

        // Recently Played Rail
        if (recentPlays.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LuxurySectionHeader(
                        title = "Recently Played",
                        actionLabel = "See All",
                        onAction = { onDashboardItemClick(DashboardItemId.RECENTLY_PLAYED) }
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentPlays.take(10), key = { it.mediaUri }) { recent ->
                            LuxuryCard(
                                onClick = { onRecentClick(recent) },
                                modifier = Modifier.width(136.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    MediaArtwork(
                                        artworkUri = recent.artworkUri?.let { android.net.Uri.parse(it) },
                                        isVideo = recent.isVideo,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(104.dp),
                                        cornerRadius = 12.dp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = recent.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = recent.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Customizable Dashboard Section Header
        item {
            LuxurySectionHeader(
                title = "Dashboard",
                subtitle = "${visibleDashboardItems.size} quick studios • Customise in Settings",
                actionLabel = "Customise",
                onAction = { onDashboardItemClick(DashboardItemId.SETTINGS) }
            )
        }

        // 2-Column Glowing Luxury Tiles
        val rows = visibleDashboardItems.chunked(2)
        items(rows.size) { rowIndex ->
            val pair = rows[rowIndex]
            AnimatedVisibility(
                visible = true,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 })
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { itemId ->
                        val countLabel = when (itemId) {
                            DashboardItemId.ALL_SONGS -> "${libraryState.allAudio.size} tracks"
                            DashboardItemId.ALL_VIDEOS -> "${libraryState.allVideos.size} videos"
                            DashboardItemId.ALBUMS -> "${libraryState.albums.size} albums"
                            DashboardItemId.ARTISTS -> "${libraryState.artists.size} artists"
                            DashboardItemId.GENRES -> "${libraryState.genres.size} genres"
                            DashboardItemId.FOLDERS -> "${libraryState.audioFolders.size + libraryState.videoFolders.size} folders"
                            DashboardItemId.PLAYLISTS -> "$playlistsCount mixes"
                            DashboardItemId.FAVORITES -> "$favoritesCount loved"
                            DashboardItemId.RECENTLY_PLAYED -> "${recentPlays.size} recent"
                            else -> itemId.subtitle
                        }
                        DashboardTileCard(
                            itemId = itemId,
                            countLabel = countLabel,
                            onClick = { onDashboardItemClick(itemId) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingHeroCard(
    currentItem: LocalMediaItem?,
    isPlaying: Boolean,
    songCount: Int,
    videoCount: Int,
    onPlayToggle: () -> Unit,
    onOpenPlayer: () -> Unit,
    onPickFile: () -> Unit
) {
    val lux = LuxuryTheme.colors
    LuxuryCard(
        highlighted = true,
        shape = RoundedCornerShape(24.dp),
        onClick = onOpenPlayer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(lux.heroStart, lux.heroEnd, Color(0xFF190C2F))
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MediaArtwork(
                    artworkUri = currentItem?.parsedArtworkUri,
                    isVideo = currentItem?.isVideo ?: false,
                    modifier = Modifier.size(74.dp),
                    cornerRadius = 18.dp,
                    isPlayingIndicator = isPlaying
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isPlaying) lux.gold else lux.orchid)
                        )
                        Text(
                            text = if (currentItem != null) {
                                if (isPlaying) "NOW PLAYING" else "PAUSED"
                            } else "YOUR STUDIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = lux.gold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentItem?.title ?: "Royal Audio & Cinema",
                        style = MaterialTheme.typography.titleLarge,
                        color = ChampagneWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentItem?.artist ?: "$songCount songs • $videoCount videos ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampagneWhite.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (currentItem == null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap to browse or open a file",
                            style = MaterialTheme.typography.labelSmall,
                            color = lux.orchid,
                            modifier = Modifier.clickable(onClick = onPickFile)
                        )
                    }
                }
                GlowingPlayButton(
                    isPlaying = isPlaying,
                    onClick = onPlayToggle,
                    size = 56.dp,
                    useGoldFill = true,
                    testTag = "home_hero_play_button"
                )
            }
        }
    }
}

@Composable
private fun DashboardTileCard(
    itemId: DashboardItemId,
    countLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lux = LuxuryTheme.colors
    val icon: ImageVector = when (itemId) {
        DashboardItemId.MUSIC_PLAYER -> Icons.Rounded.MusicNote
        DashboardItemId.VIDEO_PLAYER -> Icons.Rounded.Videocam
        DashboardItemId.ALL_SONGS -> Icons.Rounded.LibraryMusic
        DashboardItemId.ALL_VIDEOS -> Icons.Rounded.VideoLibrary
        DashboardItemId.ALBUMS -> Icons.Rounded.Album
        DashboardItemId.ARTISTS -> Icons.Rounded.Person
        DashboardItemId.GENRES -> Icons.Rounded.Category
        DashboardItemId.FOLDERS -> Icons.Rounded.Folder
        DashboardItemId.PLAYLISTS -> Icons.Rounded.QueueMusic
        DashboardItemId.FAVORITES -> Icons.Rounded.Favorite
        DashboardItemId.RECENTLY_PLAYED -> Icons.Rounded.History
        DashboardItemId.SEARCH -> Icons.Rounded.Search
        DashboardItemId.SETTINGS -> Icons.Rounded.Settings
    }
    val useGold = itemId == DashboardItemId.MUSIC_PLAYER ||
        itemId == DashboardItemId.FAVORITES ||
        itemId == DashboardItemId.ALL_SONGS

    LuxuryCard(
        onClick = onClick,
        highlighted = itemId == DashboardItemId.MUSIC_PLAYER || itemId == DashboardItemId.VIDEO_PLAYER,
        modifier = modifier
            .height(114.dp)
            .testTag("dashboard_tile_${itemId.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                LuxuryIconBadge(
                    icon = icon,
                    size = 42.dp,
                    iconSize = 22.dp,
                    useGold = useGold
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (useGold) lux.gold.copy(alpha = 0.65f) else lux.purpleGlow.copy(alpha = 0.65f))
                )
            }
            Column {
                Text(
                    text = itemId.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
