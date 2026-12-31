package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.FavoriteEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistEntryEntity
import com.example.data.db.RecentPlayEntity
import com.example.data.model.LocalMediaItem
import com.example.ui.components.EmptyLibraryView
import com.example.ui.components.FormatUtils
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryIconBadge
import com.example.ui.components.LuxurySectionHeader
import com.example.ui.components.MediaArtwork
import com.example.ui.theme.LuxuryTheme

@Composable
fun PlaylistScreen(
    playlists: List<PlaylistEntity>,
    allEntries: List<PlaylistEntryEntity>,
    favorites: List<FavoriteEntity>,
    recentPlays: List<RecentPlayEntity>,
    onCreatePlaylist: (String, String) -> Unit,
    onRenamePlaylist: (PlaylistEntity, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onRemoveEntry: (Long, String) -> Unit,
    onClearRecent: () -> Unit,
    onPlayMediaQueue: (List<LocalMediaItem>, Int) -> Unit,
    entryToItem: (PlaylistEntryEntity) -> LocalMediaItem,
    favoriteToItem: (FavoriteEntity) -> LocalMediaItem,
    recentToItem: (RecentPlayEntity) -> LocalMediaItem,
    modifier: Modifier = Modifier
) {
    val lux = LuxuryTheme.colors
    var selectedPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var viewingSmartList by remember { mutableStateOf<String?>(null) } // "FAV" or "RECENT"
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PlaylistEntity?>(null) }

    BackHandler(enabled = selectedPlaylist != null || viewingSmartList != null) {
        selectedPlaylist = null
        viewingSmartList = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(lux.screenGradient)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (selectedPlaylist != null || viewingSmartList != null) {
                    IconButton(onClick = {
                        selectedPlaylist = null
                        viewingSmartList = null
                    }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                Column {
                    Text(
                        text = when {
                            selectedPlaylist != null -> selectedPlaylist!!.name
                            viewingSmartList == "FAV" -> "Favorites"
                            viewingSmartList == "RECENT" -> "Recently Played"
                            else -> "Playlists"
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${playlists.size} custom mixes • ${favorites.size} favorites",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (selectedPlaylist == null && viewingSmartList == null) {
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = lux.gold,
                        contentColor = Color(0xFF1A1002)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("create_playlist_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            } else if (viewingSmartList == "RECENT" && recentPlays.isNotEmpty()) {
                TextButton(onClick = onClearRecent) {
                    Text("Clear", color = lux.danger)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                selectedPlaylist != null -> {
                    val pl = selectedPlaylist!!
                    val entries = allEntries.filter { it.playlistId == pl.id }
                    val items = entries.map(entryToItem)
                    if (items.isEmpty()) {
                        item {
                            EmptyLibraryView(
                                icon = Icons.Rounded.QueueMusic,
                                title = "Playlist is Empty",
                                subtitle = "Open the Music tab and tap the + Playlist button on any song to add it here.",
                                onRefresh = { selectedPlaylist = null }
                            )
                        }
                    } else {
                        item {
                            Button(
                                onClick = { onPlayMediaQueue(items, 0) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = lux.gold,
                                    contentColor = Color(0xFF1A1002)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play All (${items.size})")
                            }
                        }
                        itemsIndexed(entries, key = { _, e -> "${e.playlistId}_${e.mediaUri}" }) { idx, entry ->
                            val item = items[idx]
                            PlaylistTrackRow(
                                item = item,
                                onClick = { onPlayMediaQueue(items, idx) },
                                onRemove = { onRemoveEntry(pl.id, entry.mediaUri) }
                            )
                        }
                    }
                }

                viewingSmartList == "FAV" -> {
                    val items = favorites.map(favoriteToItem)
                    if (items.isEmpty()) {
                        item {
                            EmptyLibraryView(
                                icon = Icons.Rounded.Favorite,
                                title = "No Favorites Yet",
                                subtitle = "Tap the heart icon on any song or video to collect it here.",
                                onRefresh = { viewingSmartList = null }
                            )
                        }
                    } else {
                        itemsIndexed(items, key = { _, it -> it.uri }) { idx, item ->
                            PlaylistTrackRow(
                                item = item,
                                onClick = { onPlayMediaQueue(items, idx) },
                                onRemove = null
                            )
                        }
                    }
                }

                viewingSmartList == "RECENT" -> {
                    val items = recentPlays.map(recentToItem)
                    if (items.isEmpty()) {
                        item {
                            EmptyLibraryView(
                                icon = Icons.Rounded.History,
                                title = "No Playback History",
                                subtitle = "Songs and videos you play will show up here.",
                                onRefresh = { viewingSmartList = null }
                            )
                        }
                    } else {
                        itemsIndexed(items, key = { _, it -> it.uri }) { idx, item ->
                            PlaylistTrackRow(
                                item = item,
                                onClick = { onPlayMediaQueue(items, idx) },
                                onRemove = null
                            )
                        }
                    }
                }

                else -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LuxuryCard(
                                highlighted = true,
                                onClick = { viewingSmartList = "FAV" },
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    LuxuryIconBadge(Icons.Rounded.Favorite, size = 44.dp, useGold = true)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Favorites", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${favorites.size} saved",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            LuxuryCard(
                                highlighted = true,
                                onClick = { viewingSmartList = "RECENT" },
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    LuxuryIconBadge(Icons.Rounded.History, size = 44.dp, useGold = false)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Recent", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${recentPlays.size} played",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        LuxurySectionHeader(title = "Your Mixes")
                    }

                    if (playlists.isEmpty()) {
                        item {
                            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    LuxuryIconBadge(Icons.Rounded.QueueMusic, size = 58.dp, useGold = false)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("No custom playlists yet", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Create a playlist to group your favorite tracks and clips.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    OutlinedButton(onClick = { showCreateDialog = true }) {
                                        Text("Create Playlist")
                                    }
                                }
                            }
                        }
                    } else {
                        items(playlists, key = { it.id }) { pl ->
                            val count = allEntries.count { it.playlistId == pl.id }
                            LuxuryCard(
                                onClick = { selectedPlaylist = pl },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LuxuryIconBadge(Icons.Rounded.QueueMusic, size = 48.dp, useGold = false)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$count track${if (count == 1) "" else "s"}" +
                                                if (pl.description.isNotBlank()) " • ${pl.description}" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { renameTarget = pl }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = lux.gold)
                                    }
                                    IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = lux.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        PlaylistEditorDialog(
            title = "New Playlist",
            initialName = "",
            showDescription = true,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreateDialog = false
            }
        )
    }

    renameTarget?.let { target ->
        PlaylistEditorDialog(
            title = "Rename Playlist",
            initialName = target.name,
            showDescription = false,
            onDismiss = { renameTarget = null },
            onConfirm = { name, _ ->
                onRenamePlaylist(target, name)
                renameTarget = null
            }
        )
    }
}

@Composable
private fun PlaylistTrackRow(
    item: LocalMediaItem,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?
) {
    LuxuryCard(onClick = onClick, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaArtwork(
                artworkUri = item.parsedArtworkUri,
                isVideo = item.isVideo,
                modifier = Modifier.size(48.dp),
                cornerRadius = 12.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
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
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Remove from playlist",
                        tint = LuxuryTheme.colors.danger
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistEditorDialog(
    title: String,
    initialName: String,
    showDescription: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showDescription) {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name, desc) },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
