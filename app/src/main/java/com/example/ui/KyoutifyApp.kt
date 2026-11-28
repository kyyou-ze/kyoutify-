package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.model.Track
import com.example.ui.components.AddToPlaylistBottomSheet
import com.example.ui.components.KyoutifySplashOverlay
import com.example.ui.components.LyricsEditorDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.NowPlayingScreen
import com.example.ui.components.PlaylistEditorDialog
import com.example.ui.components.ThemeAndBackupSheet
import com.example.ui.components.TrackTagEditorDialog
import com.example.ui.navigation.KyoutifyRoute
import com.example.ui.screens.AudioMixerScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.theme.BgDeep
import com.example.ui.theme.SurfaceBase
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun KyoutifyApp(
    viewModel: KyoutifyViewModel,
    openNowPlayingSignal: Int
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val filteredTracks by viewModel.filteredTracks.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val groupMode by viewModel.groupMode.collectAsStateWithLifecycle()
    val selectedGroupKey by viewModel.selectedGroupKey.collectAsStateWithLifecycle()
    val libraryGroups by viewModel.libraryGroups.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val trackIdsWithLyrics by viewModel.trackIdsWithLyrics.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val listeningStats by viewModel.listeningStats.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val mixerState by viewModel.mixerState.collectAsStateWithLifecycle()
    val visualizerBars by viewModel.visualizerBars.collectAsStateWithLifecycle()
    val currentLyrics by viewModel.currentLyrics.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasAudioPermission = results[audioPermission] == true ||
            ContextCompat.checkSelfPermission(context, audioPermission) ==
            PackageManager.PERMISSION_GRANTED
        if (hasAudioPermission) {
            viewModel.scanDeviceMusic()
        }
    }

    val requestPermissionsFlow = {
        val perms = buildList {
            add(audioPermission)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionLauncher.launch(perms)
    }

    val audioFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importAudioUris(uris)
            scope.launch {
                snackbarHostState.showSnackbar("${uris.size} file audio ditambahkan ke koleksi")
            }
        }
    }

    var trackForLrcImport by remember { mutableStateOf<Track?>(null) }
    val lrcFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = trackForLrcImport
        if (uri != null && target != null) {
            viewModel.importLrcFile(target.id, uri)
            scope.launch {
                snackbarHostState.showSnackbar("Lirik .lrc berhasil dimuat")
            }
        }
        trackForLrcImport = null
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri) { ok ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (ok) "Cadangan Kyoutify berhasil diekspor"
                        else "Gagal mengekspor cadangan"
                    )
                }
            }
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackup(uri) { restored ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (restored >= 0) "$restored item cadangan berhasil dipulihkan"
                        else "File cadangan tidak valid"
                    )
                }
            }
        }
    }

    var showSplash by remember { mutableStateOf(true) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var trackForPlaylistSheet by remember { mutableStateOf<Track?>(null) }
    var pendingTrackForNewPlaylist by remember { mutableStateOf<Track?>(null) }
    var showQuickCreatePlaylistDialog by remember { mutableStateOf(false) }
    var trackForLyricsEditor by remember { mutableStateOf<Track?>(null) }
    var trackForTagEditor by remember { mutableStateOf<Track?>(null) }
    var showThemeBackupSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (hasAudioPermission) {
            viewModel.scanDeviceMusic()
        } else {
            requestPermissionsFlow()
        }
        delay(1350L)
        showSplash = false
    }

    LaunchedEffect(openNowPlayingSignal) {
        if (openNowPlayingSignal > 0 && playbackState.currentTrack != null) {
            showNowPlaying = true
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateToTopTab: (KyoutifyRoute) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isLibraryTab = currentDestination?.hasRoute<KyoutifyRoute.Library>() == true
    val isPlaylistsTab = currentDestination?.hasRoute<KyoutifyRoute.Playlists>() == true ||
        currentDestination?.hasRoute<KyoutifyRoute.PlaylistDetail>() == true
    val isMixerTab = currentDestination?.hasRoute<KyoutifyRoute.Mixer>() == true

    val miniPlayerVisible = playbackState.currentTrack != null
    val bottomOverlayPadding = if (miniPlayerVisible) 88.dp else 8.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                        BgDeep,
                        BgDeep
                    )
                )
            )
    ) {
        val useNavigationRail = maxWidth >= 680.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    containerColor = SurfaceBase,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    NavigationRailItem(
                        selected = isLibraryTab,
                        onClick = { navigateToTopTab(KyoutifyRoute.Library) },
                        icon = {
                            Icon(
                                if (isLibraryTab) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic,
                                contentDescription = "Koleksi"
                            )
                        },
                        label = { Text("Koleksi") },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_library")
                    )
                    NavigationRailItem(
                        selected = isPlaylistsTab,
                        onClick = { navigateToTopTab(KyoutifyRoute.Playlists) },
                        icon = {
                            Icon(
                                if (isPlaylistsTab) Icons.AutoMirrored.Rounded.QueueMusic else Icons.AutoMirrored.Outlined.QueueMusic,
                                contentDescription = "Playlist"
                            )
                        },
                        label = { Text("Playlist") },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_playlists")
                    )
                    NavigationRailItem(
                        selected = isMixerTab,
                        onClick = { navigateToTopTab(KyoutifyRoute.Mixer) },
                        icon = {
                            Icon(
                                if (isMixerTab) Icons.Rounded.Tune else Icons.Outlined.Tune,
                                contentDescription = "Mixer & EQ"
                            )
                        },
                        label = { Text("Mixer & EQ") },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_mixer")
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets.statusBars,
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = SurfaceBase,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NavigationBarItem(
                                selected = isLibraryTab,
                                onClick = { navigateToTopTab(KyoutifyRoute.Library) },
                                icon = {
                                    Icon(
                                        if (isLibraryTab) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic,
                                        contentDescription = "Koleksi"
                                    )
                                },
                                label = { Text("Koleksi") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_library")
                            )
                            NavigationBarItem(
                                selected = isPlaylistsTab,
                                onClick = { navigateToTopTab(KyoutifyRoute.Playlists) },
                                icon = {
                                    Icon(
                                        if (isPlaylistsTab) Icons.AutoMirrored.Rounded.QueueMusic else Icons.AutoMirrored.Outlined.QueueMusic,
                                        contentDescription = "Playlist"
                                    )
                                },
                                label = { Text("Playlist") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_playlists")
                            )
                            NavigationBarItem(
                                selected = isMixerTab,
                                onClick = { navigateToTopTab(KyoutifyRoute.Mixer) },
                                icon = {
                                    Icon(
                                        if (isMixerTab) Icons.Rounded.Tune else Icons.Outlined.Tune,
                                        contentDescription = "Mixer & EQ"
                                    )
                                },
                                label = { Text("Mixer & EQ") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_mixer")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = KyoutifyRoute.Library,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable<KyoutifyRoute.Library> {
                            LibraryScreen(
                                tracks = filteredTracks,
                                totalTrackCount = allTracks.size,
                                currentTrackId = playbackState.currentTrack?.id,
                                isPlaying = playbackState.isPlaying,
                                isScanning = isScanning,
                                hasAudioPermission = hasAudioPermission,
                                searchQuery = searchQuery,
                                selectedFilter = selectedFilter,
                                groupMode = groupMode,
                                selectedGroupKey = selectedGroupKey,
                                libraryGroups = libraryGroups,
                                favoriteIds = favoriteIds,
                                trackIdsWithLyrics = trackIdsWithLyrics,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSelectFilter = viewModel::selectFilter,
                                onSelectGroupMode = viewModel::selectGroupMode,
                                onSelectGroupKey = viewModel::selectGroupKey,
                                onRequestAudioPermission = requestPermissionsFlow,
                                onImportAudioFiles = {
                                    audioFilePickerLauncher.launch(arrayOf("audio/*"))
                                },
                                onRefreshScan = viewModel::scanDeviceMusic,
                                onOpenSettings = { showThemeBackupSheet = true },
                                onShufflePlay = { viewModel.shuffleAndPlay(filteredTracks) },
                                onTrackClick = { track ->
                                    viewModel.playTrack(track, filteredTracks)
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = { track ->
                                    viewModel.playNext(track)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("\"${track.title}\" akan diputar berikutnya")
                                    }
                                },
                                onAddToPlaylist = { track -> trackForPlaylistSheet = track },
                                onEditLyrics = { track -> trackForLyricsEditor = track },
                                onEditMetadata = { track -> trackForTagEditor = track },
                                bottomContentPadding = bottomOverlayPadding
                            )
                        }

                        composable<KyoutifyRoute.Playlists> {
                            val favoriteTracks = remember(allTracks, favoriteIds) {
                                allTracks.filter { it.id in favoriteIds }
                            }
                            PlaylistsScreen(
                                playlists = playlists,
                                allTracks = allTracks,
                                favoriteTracks = favoriteTracks,
                                listeningStats = listeningStats,
                                onOpenPlaylist = { playlistId ->
                                    navController.navigate(KyoutifyRoute.PlaylistDetail(playlistId))
                                },
                                onPlayFavorites = {
                                    favoriteTracks.firstOrNull()?.let { first ->
                                        viewModel.playTrack(first, favoriteTracks)
                                    }
                                },
                                onPlayTrackList = { trackList ->
                                    trackList.firstOrNull()?.let { first ->
                                        viewModel.playTrack(first, trackList)
                                    }
                                },
                                onCreatePlaylist = viewModel::createPlaylist,
                                onUpdatePlaylist = viewModel::updatePlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                bottomContentPadding = bottomOverlayPadding
                            )
                        }

                        composable<KyoutifyRoute.PlaylistDetail> { backStackEntry ->
                            val route = backStackEntry.toRoute<KyoutifyRoute.PlaylistDetail>()
                            val detail by viewModel.observePlaylistDetail(route.playlistId)
                                .collectAsStateWithLifecycle(initialValue = null)
                            PlaylistDetailScreen(
                                detail = detail,
                                allLibraryTracks = allTracks,
                                currentTrackId = playbackState.currentTrack?.id,
                                isPlaying = playbackState.isPlaying,
                                favoriteIds = favoriteIds,
                                trackIdsWithLyrics = trackIdsWithLyrics,
                                onBack = { navController.popBackStack() },
                                onPlayTrack = viewModel::playTrack,
                                onShufflePlaylist = viewModel::shuffleAndPlay,
                                onAddTrackToPlaylist = { trackId ->
                                    viewModel.addTrackToPlaylist(route.playlistId, trackId)
                                },
                                onRemoveTrackFromPlaylist = { trackId ->
                                    viewModel.removeTrackFromPlaylist(route.playlistId, trackId)
                                },
                                onMoveTrack = { from, to ->
                                    detail?.let { d ->
                                        viewModel.moveTrackInPlaylist(route.playlistId, d.tracks, from, to)
                                    }
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = viewModel::playNext,
                                onAddToOtherPlaylist = { track -> trackForPlaylistSheet = track },
                                onEditLyrics = { track -> trackForLyricsEditor = track },
                                onEditMetadata = { track -> trackForTagEditor = track },
                                bottomContentPadding = bottomOverlayPadding
                            )
                        }

                        composable<KyoutifyRoute.Mixer> {
                            AudioMixerScreen(
                                mixerState = mixerState,
                                onToggleEq = viewModel::setEqEnabled,
                                onSelectPreset = viewModel::selectEqPreset,
                                onBandLevelChange = viewModel::setEqBandLevel,
                                onStereoBalanceChange = viewModel::setStereoBalance,
                                onMonoChange = viewModel::setMono,
                                onPreampChange = viewModel::setPreampDb,
                                onBassBoostChange = viewModel::setBassBoost,
                                onVirtualizerChange = viewModel::setVirtualizer,
                                onPlaybackSpeedChange = viewModel::setPlaybackSpeed,
                                onPlaybackPitchChange = viewModel::setPlaybackPitch,
                                onAutoLevelChange = viewModel::setAutoLevelEnabled,
                                onCrossfadeChange = viewModel::setCrossfadeSeconds,
                                onAutoDeviceProfileChange = viewModel::setAutoDeviceProfileEnabled,
                                onAmbientRainChange = viewModel::setAmbientRainVolume,
                                onAmbientCafeChange = viewModel::setAmbientCafeVolume,
                                onAmbientFireChange = viewModel::setAmbientFireVolume,
                                onAmbientVinylChange = viewModel::setAmbientVinylVolume,
                                onOpenThemeBackup = { showThemeBackupSheet = true },
                                onResetAll = viewModel::resetMixer,
                                bottomContentPadding = bottomOverlayPadding
                            )
                        }
                    }

                    // Persistent MiniPlayer hovering gently above Bottom Bar
                    val currentTrack = playbackState.currentTrack
                    if (currentTrack != null) {
                        val progress = if (playbackState.durationMs > 0L) {
                            playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()
                        } else {
                            0f
                        }
                        MiniPlayerBar(
                            track = currentTrack,
                            isPlaying = playbackState.isPlaying,
                            progressFraction = progress,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onSkipNext = viewModel::skipNext,
                            onOpenNowPlaying = { showNowPlaying = true },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .then(
                                    if (useNavigationRail) {
                                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }
                }
            }
        }

        // Fullscreen Now Playing Overlay
        AnimatedVisibility(
            visible = showNowPlaying && playbackState.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            val activeTrack = playbackState.currentTrack
            if (activeTrack != null) {
                NowPlayingScreen(
                    playbackState = playbackState,
                    lyrics = currentLyrics,
                    visualizerBars = visualizerBars,
                    isFavorite = activeTrack.id in favoriteIds,
                    onCollapse = { showNowPlaying = false },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSeekTo = viewModel::seekTo,
                    onSkipNext = viewModel::skipNext,
                    onSkipPrevious = viewModel::skipPrevious,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onToggleFavorite = { viewModel.toggleFavorite(activeTrack.id) },
                    onAddToPlaylist = { trackForPlaylistSheet = it },
                    onOpenMixer = { navigateToTopTab(KyoutifyRoute.Mixer) },
                    onEditLyrics = { trackForLyricsEditor = it },
                    onImportLrcFile = {
                        trackForLrcImport = activeTrack
                        lrcFilePickerLauncher.launch(arrayOf("*/*"))
                    },
                    onJumpToQueueIndex = viewModel::jumpToQueueIndex,
                    onSetSleepTimer = viewModel::setSleepTimer
                )
            }
        }

        // Dedicated Kyoutify Soft Loading Screen
        KyoutifySplashOverlay(
            visible = showSplash,
            statusText = if (isScanning) "Memindai koleksi lagu…" else "Menyiapkan ruang dengar…"
        )
    }

    // Bottom sheets & Dialogs
    trackForPlaylistSheet?.let { track ->
        AddToPlaylistBottomSheet(
            track = track,
            playlists = playlists,
            onDismiss = { trackForPlaylistSheet = null },
            onSelectPlaylist = { playlistId ->
                viewModel.addTrackToPlaylist(playlistId, track.id)
                scope.launch {
                    snackbarHostState.showSnackbar("\"${track.title}\" ditambahkan ke playlist")
                }
            },
            onCreateNewPlaylist = {
                pendingTrackForNewPlaylist = track
                showQuickCreatePlaylistDialog = true
            }
        )
    }

    if (showQuickCreatePlaylistDialog) {
        PlaylistEditorDialog(
            title = "Buat Playlist Baru",
            confirmLabel = "Buat & Tambah",
            onDismiss = {
                showQuickCreatePlaylistDialog = false
                pendingTrackForNewPlaylist = null
            },
            onConfirm = { name, desc ->
                val pending = pendingTrackForNewPlaylist
                if (pending != null) {
                    viewModel.createPlaylistAndAddTrack(name, desc, pending.id)
                } else {
                    viewModel.createPlaylist(name, desc)
                }
                showQuickCreatePlaylistDialog = false
                pendingTrackForNewPlaylist = null
                scope.launch {
                    snackbarHostState.showSnackbar("Playlist \"$name\" dibuat")
                }
            }
        )
    }

    trackForLyricsEditor?.let { track ->
        val initialText = if (playbackState.currentTrack?.id == track.id) {
            currentLyrics.rawText
        } else {
            ""
        }
        LyricsEditorDialog(
            track = track,
            initialRawLrc = initialText,
            currentPlaybackPositionMs = playbackState.positionMs,
            onImportLrcFile = {
                trackForLrcImport = track
                lrcFilePickerLauncher.launch(arrayOf("*/*"))
                trackForLyricsEditor = null
            },
            onDismiss = { trackForLyricsEditor = null },
            onSave = { rawLrc ->
                viewModel.saveCustomLyrics(track.id, rawLrc)
                trackForLyricsEditor = null
                scope.launch {
                    snackbarHostState.showSnackbar("Lirik tersinkron disimpan")
                }
            }
        )
    }

    trackForTagEditor?.let { track ->
        TrackTagEditorDialog(
            track = track,
            onDismiss = { trackForTagEditor = null },
            onSave = { title, artist, album, pickedCoverUri ->
                viewModel.saveTrackMetadataOverride(track, title, artist, album, pickedCoverUri)
                trackForTagEditor = null
                scope.launch {
                    snackbarHostState.showSnackbar("Info & sampul lagu diperbarui")
                }
            }
        )
    }

    if (showThemeBackupSheet) {
        ThemeAndBackupSheet(
            currentTheme = mixerState.accentTheme,
            onSelectTheme = viewModel::setAccentTheme,
            onExportBackup = {
                backupExportLauncher.launch("kyoutify_backup.json")
            },
            onImportBackup = {
                backupImportLauncher.launch(arrayOf("application/json", "*/*"))
            },
            onDismiss = { showThemeBackupSheet = false }
        )
    }
}
