package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.DashboardItemId
import com.example.data.model.LocalMediaItem
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.EqualizerSheet
import com.example.ui.screens.FullMusicPlayerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LuxurySplashScreen
import com.example.ui.screens.MusicLibraryScreen
import com.example.ui.screens.MusicTab
import com.example.ui.screens.PlaylistScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideoLibraryScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.LuxuryTheme
import com.example.ui.theme.PremiumMusicTheme
import com.example.ui.theme.WarmNightOverlay
import com.example.viewmodel.LibraryViewModel
import com.example.viewmodel.PlayerViewModel
import com.example.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

enum class AppNavDestination(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    MUSIC("Music", Icons.Rounded.MusicNote),
    VIDEO("Video", Icons.Rounded.Videocam),
    PLAYLIST("Playlist", Icons.Rounded.QueueMusic),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {

    private var pendingExternalUri = mutableStateOf<android.net.Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        val container = (application as PremiumMusicApp).container

        setContent {
            val settingsVm: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(container.preferences)
            )
            val libraryVm: LibraryViewModel = viewModel(
                factory = LibraryViewModel.Factory(container.repository)
            )
            val playerVm: PlayerViewModel = viewModel(
                factory = PlayerViewModel.Factory(
                    container.playbackManager,
                    container.audioEffectsManager,
                    container.preferences
                )
            )

            val prefs by settingsVm.prefs.collectAsStateWithLifecycle()

            PremiumMusicTheme(themeMode = prefs.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PremiumMusicPlayerRoot(
                        libraryVm = libraryVm,
                        playerVm = playerVm,
                        settingsVm = settingsVm,
                        externalUri = pendingExternalUri.value,
                        onExternalUriHandled = { pendingExternalUri.value = null }
                    )

                    // Global Night Mode dim & warm comfort overlay (non-blocking)
                    if (prefs.nightModeEnabled) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = prefs.nightDimAlpha))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(WarmNightOverlay.copy(alpha = prefs.nightWarmTintAlpha))
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { pendingExternalUri.value = it }
        }
    }
}

@Composable
private fun PremiumMusicPlayerRoot(
    libraryVm: LibraryViewModel,
    playerVm: PlayerViewModel,
    settingsVm: SettingsViewModel,
    externalUri: android.net.Uri?,
    onExternalUriHandled: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val libraryState by libraryVm.uiState.collectAsStateWithLifecycle()
    val playlists by libraryVm.playlists.collectAsStateWithLifecycle()
    val allEntries by libraryVm.allPlaylistEntries.collectAsStateWithLifecycle()
    val favorites by libraryVm.favorites.collectAsStateWithLifecycle()
    val favoriteUris by libraryVm.favoriteUris.collectAsStateWithLifecycle()
    val recentPlays by libraryVm.recentPlays.collectAsStateWithLifecycle()
    val resumePositions by libraryVm.resumePositionMap.collectAsStateWithLifecycle()
    val playbackState by playerVm.playbackState.collectAsStateWithLifecycle()
    val effectsState by playerVm.effectsState.collectAsStateWithLifecycle()
    val prefs by settingsVm.prefs.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    var activeDestination by remember { mutableStateOf(AppNavDestination.HOME) }
    var musicInitialTab by remember { mutableStateOf(MusicTab.SONGS) }
    var showFullAudioPlayer by remember { mutableStateOf(false) }
    var showVideoPlayer by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var playlistTargetItem by remember { mutableStateOf<LocalMediaItem?>(null) }

    fun checkPermissions(): Triple<Boolean, Boolean, Boolean> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val audio = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
            val video = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
            val notif = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            Triple(audio, video, notif)
        } else {
            val storage = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            Triple(storage, storage, true)
        }
    }

    var permStatus by remember { mutableStateOf(checkPermissions()) }
    val (hasAudioPerm, hasVideoPerm, hasNotifPerm) = permStatus

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permStatus = checkPermissions()
        libraryVm.refreshLibrary(permStatus.first, permStatus.second)
    }

    val requestAllPermissions: () -> Unit = {
        val required = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        permissionLauncher.launch(required)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            libraryVm.addPickedFile(uri) { item ->
                playerVm.playSingle(item, resumeIfAvailable = prefs.resumePlaybackEnabled)
                if (item.isVideo) showVideoPlayer = true else showFullAudioPlayer = true
            }
        }
    }

    val openFilePicker: () -> Unit = {
        filePickerLauncher.launch(arrayOf("audio/*", "video/*"))
    }

    // Initial media scan
    LaunchedEffect(Unit) {
        permStatus = checkPermissions()
        if (permStatus.first || permStatus.second) {
            libraryVm.refreshLibrary(permStatus.first, permStatus.second)
        }
    }

    // Sync default background video audio toggle
    LaunchedEffect(prefs.backgroundVideoAudioEnabled) {
        playerVm.setKeepVideoAudioInBackground(prefs.backgroundVideoAudioEnabled)
    }

    // Handle external ACTION_VIEW audio/video intents
    LaunchedEffect(externalUri) {
        if (externalUri != null) {
            libraryVm.addPickedFile(externalUri) { item ->
                playerVm.playSingle(item, resumeIfAvailable = prefs.resumePlaybackEnabled)
                if (item.isVideo) showVideoPlayer = true else showFullAudioPlayer = true
            }
            onExternalUriHandled()
        }
    }

    // Show playback errors in snackbar
    LaunchedEffect(playbackState.errorMessage) {
        playbackState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            playerVm.clearError()
        }
    }

    val visibleDashboardItems = remember(prefs.dashboardOrder, prefs.hiddenDashboardItems) {
        prefs.dashboardOrder.filter { it !in prefs.hiddenDashboardItems }
    }

    val handleDashboardItemClick: (DashboardItemId) -> Unit = { id ->
        when (id) {
            DashboardItemId.MUSIC_PLAYER -> {
                if (playbackState.currentItem != null && !playbackState.currentItem!!.isVideo) {
                    showFullAudioPlayer = true
                } else {
                    musicInitialTab = MusicTab.SONGS
                    activeDestination = AppNavDestination.MUSIC
                }
            }
            DashboardItemId.VIDEO_PLAYER -> {
                if (playbackState.currentItem?.isVideo == true) {
                    showVideoPlayer = true
                } else {
                    activeDestination = AppNavDestination.VIDEO
                }
            }
            DashboardItemId.ALL_SONGS, DashboardItemId.SEARCH -> {
                musicInitialTab = MusicTab.SONGS
                activeDestination = AppNavDestination.MUSIC
            }
            DashboardItemId.ALL_VIDEOS -> activeDestination = AppNavDestination.VIDEO
            DashboardItemId.ALBUMS -> {
                musicInitialTab = MusicTab.ALBUMS
                activeDestination = AppNavDestination.MUSIC
            }
            DashboardItemId.ARTISTS -> {
                musicInitialTab = MusicTab.ARTISTS
                activeDestination = AppNavDestination.MUSIC
            }
            DashboardItemId.GENRES -> {
                musicInitialTab = MusicTab.GENRES
                activeDestination = AppNavDestination.MUSIC
            }
            DashboardItemId.FOLDERS -> {
                musicInitialTab = MusicTab.FOLDERS
                activeDestination = AppNavDestination.MUSIC
            }
            DashboardItemId.PLAYLISTS -> activeDestination = AppNavDestination.PLAYLIST
            DashboardItemId.FAVORITES -> {
                musicInitialTab = MusicTab.FAVORITES
                activeDestination = AppNavDestination.MUSIC
            }
            DashboardItemId.RECENTLY_PLAYED -> {
                musicInitialTab = MusicTab.RECENT
                activeDestination = AppNavDestination.MUSIC
            }
            DashboardItemId.SETTINGS -> activeDestination = AppNavDestination.SETTINGS
        }
    }

    if (showSplash) {
        LuxurySplashScreen(onFinished = { showSplash = false })
        return
    }

    val lux = LuxuryTheme.colors

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && !showVideoPlayer) {
                    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            onTogglePlay = playerVm::togglePlayPause,
                            onNext = playerVm::skipNext,
                            onOpen = {
                                if (playbackState.currentItem?.isVideo == true) showVideoPlayer = true
                                else showFullAudioPlayer = true
                            }
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp
                        ) {
                            AppNavDestination.entries.forEach { dest ->
                                val selected = activeDestination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeDestination = dest },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF1A1002),
                                        selectedTextColor = lux.gold,
                                        indicatorColor = lux.gold,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !showVideoPlayer) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppNavDestination.entries.forEach { dest ->
                            val selected = activeDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeDestination = dest },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color(0xFF1A1002),
                                    selectedTextColor = lux.gold,
                                    indicatorColor = lux.gold,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeDestination) {
                        AppNavDestination.HOME -> HomeScreen(
                            libraryState = libraryState,
                            playbackState = playbackState,
                            visibleDashboardItems = visibleDashboardItems,
                            recentPlays = recentPlays,
                            favoritesCount = favorites.size,
                            playlistsCount = playlists.size,
                            hasMediaPermission = hasAudioPerm || hasVideoPerm,
                            onRequestPermission = requestAllPermissions,
                            onPickFile = openFilePicker,
                            onRefresh = { libraryVm.refreshLibrary(hasAudioPerm, hasVideoPerm) },
                            onDashboardItemClick = handleDashboardItemClick,
                            onPlayToggle = playerVm::togglePlayPause,
                            onOpenNowPlaying = {
                                if (playbackState.currentItem?.isVideo == true) showVideoPlayer = true
                                else showFullAudioPlayer = true
                            },
                            onRecentClick = { recent ->
                                val item = libraryVm.recentToMediaItem(recent)
                                playerVm.playSingle(item, resumeIfAvailable = prefs.resumePlaybackEnabled)
                                if (item.isVideo) showVideoPlayer = true else showFullAudioPlayer = true
                            }
                        )

                        AppNavDestination.MUSIC -> MusicLibraryScreen(
                            libraryState = libraryState,
                            initialTab = musicInitialTab,
                            favorites = favorites,
                            favoriteUris = favoriteUris,
                            recentPlays = recentPlays,
                            currentMediaUri = playbackState.currentItem?.uri,
                            isPlaying = playbackState.isPlaying,
                            hasAudioPermission = hasAudioPerm,
                            onRequestPermission = requestAllPermissions,
                            onPickFile = openFilePicker,
                            onRefresh = { libraryVm.refreshLibrary(hasAudioPerm, hasVideoPerm) },
                            onSearchChange = libraryVm::updateSearchQuery,
                            onSortChange = libraryVm::updateSortOption,
                            onPlayTrack = { queue, idx ->
                                playerVm.playQueue(
                                    queue,
                                    idx,
                                    resumeIfAvailable = false,
                                    defaultSpeed = prefs.defaultPlaybackSpeed
                                )
                                showFullAudioPlayer = true
                            },
                            onShufflePlay = { queue ->
                                if (queue.isNotEmpty()) {
                                    playerVm.playQueue(
                                        queue.shuffled(),
                                        0,
                                        resumeIfAvailable = false,
                                        defaultSpeed = prefs.defaultPlaybackSpeed
                                    )
                                    showFullAudioPlayer = true
                                }
                            },
                            onToggleFavorite = libraryVm::toggleFavorite,
                            onAddToPlaylistClick = { playlistTargetItem = it },
                            favoriteToItem = libraryVm::favoriteToMediaItem,
                            recentToItem = libraryVm::recentToMediaItem
                        )

                        AppNavDestination.VIDEO -> VideoLibraryScreen(
                            libraryState = libraryState,
                            favoriteUris = favoriteUris,
                            resumePositions = resumePositions,
                            hasVideoPermission = hasVideoPerm,
                            onRequestPermission = requestAllPermissions,
                            onPickFile = openFilePicker,
                            onRefresh = { libraryVm.refreshLibrary(hasAudioPerm, hasVideoPerm) },
                            onSearchChange = libraryVm::updateSearchQuery,
                            onSortChange = libraryVm::updateSortOption,
                            onPlayVideo = { queue, idx ->
                                playerVm.playQueue(
                                    queue,
                                    idx,
                                    resumeIfAvailable = prefs.resumePlaybackEnabled,
                                    defaultSpeed = prefs.defaultPlaybackSpeed
                                )
                                showVideoPlayer = true
                            },
                            onToggleFavorite = libraryVm::toggleFavorite
                        )

                        AppNavDestination.PLAYLIST -> PlaylistScreen(
                            playlists = playlists,
                            allEntries = allEntries,
                            favorites = favorites,
                            recentPlays = recentPlays,
                            onCreatePlaylist = libraryVm::createPlaylist,
                            onRenamePlaylist = libraryVm::renamePlaylist,
                            onDeletePlaylist = libraryVm::deletePlaylist,
                            onRemoveEntry = libraryVm::removeFromPlaylist,
                            onClearRecent = libraryVm::clearRecentPlays,
                            onPlayMediaQueue = { queue, idx ->
                                if (queue.isNotEmpty()) {
                                    playerVm.playQueue(
                                        queue,
                                        idx,
                                        resumeIfAvailable = prefs.resumePlaybackEnabled,
                                        defaultSpeed = prefs.defaultPlaybackSpeed
                                    )
                                    if (queue[idx].isVideo) showVideoPlayer = true else showFullAudioPlayer = true
                                }
                            },
                            entryToItem = libraryVm::entryToMediaItem,
                            favoriteToItem = libraryVm::favoriteToMediaItem,
                            recentToItem = libraryVm::recentToMediaItem
                        )

                        AppNavDestination.SETTINGS -> SettingsScreen(
                            prefs = prefs,
                            hasAudioPermission = hasAudioPerm,
                            hasVideoPermission = hasVideoPerm,
                            hasNotificationPermission = hasNotifPerm,
                            sleepTimerRemainingSec = playbackState.sleepTimerRemainingSec,
                            onThemeChange = settingsVm::setThemeMode,
                            onNightModeToggle = settingsVm::setNightMode,
                            onNightDimChange = settingsVm::setNightDimAlpha,
                            onNightWarmChange = settingsVm::setNightWarmTintAlpha,
                            onOpenEqualizer = { showEqualizer = true },
                            onSpeedChange = {
                                settingsVm.setDefaultPlaybackSpeed(it)
                                playerVm.setPlaybackSpeed(it)
                            },
                            onSleepTimerStart = playerVm::startSleepTimer,
                            onSleepTimerCancel = playerVm::cancelSleepTimer,
                            onRotationChange = settingsVm::setRotationPreference,
                            onSubtitleStyleChange = settingsVm::setSubtitleStyle,
                            onResumePlaybackToggle = settingsVm::setResumePlaybackEnabled,
                            onBgVideoAudioToggle = settingsVm::setBackgroundVideoAudioEnabled,
                            onMoveDashboardItem = settingsVm::moveDashboardItem,
                            onToggleDashboardItem = settingsVm::toggleDashboardItemVisibility,
                            onResetDashboard = settingsVm::resetDashboardCustomization,
                            onRequestPermissions = requestAllPermissions
                        )
                    }

                    if (useRail && !showVideoPlayer) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            onTogglePlay = playerVm::togglePlayPause,
                            onNext = playerVm::skipNext,
                            onOpen = {
                                if (playbackState.currentItem?.isVideo == true) showVideoPlayer = true
                                else showFullAudioPlayer = true
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }

    // Full-screen Audio Player overlay
    AnimatedVisibility(
        visible = showFullAudioPlayer,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
    ) {
        FullMusicPlayerScreen(
            playbackState = playbackState,
            isFavorite = playbackState.currentItem?.uri in favoriteUris,
            onDismiss = { showFullAudioPlayer = false },
            onTogglePlay = playerVm::togglePlayPause,
            onSeekTo = playerVm::seekTo,
            onSkipNext = playerVm::skipNext,
            onSkipPrevious = playerVm::skipPrevious,
            onToggleShuffle = playerVm::toggleShuffle,
            onCycleRepeat = playerVm::cycleRepeatMode,
            onToggleMute = playerVm::toggleMute,
            onSpeedChange = playerVm::setPlaybackSpeed,
            onSetPointA = playerVm::setPointA,
            onSetPointB = playerVm::setPointB,
            onClearAbRepeat = playerVm::clearAbRepeat,
            onSleepTimerStart = playerVm::startSleepTimer,
            onSleepTimerCancel = playerVm::cancelSleepTimer,
            onToggleFavorite = libraryVm::toggleFavorite,
            onAddToPlaylist = { playlistTargetItem = it },
            onOpenEqualizer = { showEqualizer = true },
            onPlayQueueIndex = { idx ->
                playerVm.playQueue(playbackState.queue, idx, resumeIfAvailable = false)
            }
        )
    }

    // Full-screen Pro Video Player overlay
    AnimatedVisibility(
        visible = showVideoPlayer,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        VideoPlayerScreen(
            playbackState = playbackState,
            prefs = prefs,
            onClose = { showVideoPlayer = false },
            onTogglePlay = playerVm::togglePlayPause,
            onSeekTo = playerVm::seekTo,
            onSeekBy = playerVm::seekBy,
            onToggleMute = playerVm::toggleMute,
            onSpeedChange = playerVm::setPlaybackSpeed,
            onToggleMirror = playerVm::toggleVideoMirror,
            onToggleFlip = playerVm::toggleVideoFlip,
            onSetPointA = playerVm::setPointA,
            onSetPointB = playerVm::setPointB,
            onClearAbRepeat = playerVm::clearAbRepeat,
            onAttachSubtitle = playerVm::attachExternalSubtitle,
            onSaveResume = playerVm::saveCurrentVideoResume,
            onPauseIfNotBackground = playerVm::pause,
            onToggleBgAudio = playerVm::setKeepVideoAudioInBackground,
            onScreenshotResult = { uri ->
                scope.launch {
                    if (uri != null) {
                        val res = snackbarHostState.showSnackbar(
                            message = "Screenshot saved to Pictures/PremiumMusicPlayer",
                            actionLabel = "Share",
                            duration = SnackbarDuration.Long
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Screenshot"))
                        }
                    } else {
                        snackbarHostState.showSnackbar("Unable to capture video frame right now")
                    }
                }
            },
            onPipUnsupported = {
                scope.launch {
                    snackbarHostState.showSnackbar("Picture-in-Picture requires Android 8.0 or higher")
                }
            }
        )
    }

    if (showEqualizer) {
        EqualizerSheet(
            effectsState = effectsState,
            reverbPresetNames = playerVm.audioEffectsManager.reverbPresetNames,
            onEqEnabledChange = playerVm::setEqEnabled,
            onBandLevelChange = playerVm::setBandLevel,
            onPresetSelected = playerVm::applyEqPreset,
            onBassBoostChange = playerVm::setBassBoost,
            onVirtualizerChange = playerVm::setVirtualizer,
            onReverbPresetChange = playerVm::setReverbPreset,
            onDismiss = { showEqualizer = false }
        )
    }

    playlistTargetItem?.let { item ->
        AddToPlaylistDialog(
            item = item,
            playlists = playlists,
            onAddToPlaylist = { plId, target ->
                libraryVm.addToPlaylist(plId, target)
                scope.launch { snackbarHostState.showSnackbar("Added \"${target.title}\" to playlist") }
            },
            onCreateAndAdd = { name, target ->
                libraryVm.createPlaylistAndAdd(name, target)
                scope.launch { snackbarHostState.showSnackbar("Created \"$name\" and added \"${target.title}\"") }
            },
            onDismiss = { playlistTargetItem = null }
        )
    }
}
