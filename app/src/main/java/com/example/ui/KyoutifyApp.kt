package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.model.OnlineTrack
import com.example.model.PlaylistDetail
import com.example.model.Track
import com.example.ui.components.AddToPlaylistBottomSheet
import com.example.ui.components.CarModeScreen
import com.example.ui.components.FolderBlacklistSheet
import com.example.ui.components.GoogleAccountDialog
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import com.example.ui.components.KyoutifyIcons
import com.example.ui.components.KyoutifyLoadingOverlay
import com.example.ui.components.KyoutifySplashOverlay
import com.example.ui.components.LibraryHealthSheet
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassBox
import com.example.ui.components.LyricsEditorDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.MoodTagPickerDialog
import com.example.ui.components.NowPlayingScreen
import com.example.ui.components.PlaylistEditorDialog
import com.example.ui.components.PomodoroFocusSheet
import com.example.ui.components.ThemeAndBackupSheet
import com.example.ui.components.TrackTagEditorDialog
import com.example.ui.components.InAppUpdateBanner
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.navigation.KyoutifyRoute
import com.example.data.repository.OnlineSort
import com.example.ui.screens.AudioMixerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OnlineMusicScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class StartupStage { Splash, Loading, Ready }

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
    val allMoodTags by viewModel.allMoodTags.collectAsStateWithLifecycle()
    val selectedMoodFilter by viewModel.selectedMoodFilter.collectAsStateWithLifecycle()
    val groupMode by viewModel.groupMode.collectAsStateWithLifecycle()
    val selectedGroupKey by viewModel.selectedGroupKey.collectAsStateWithLifecycle()
    val libraryGroups by viewModel.libraryGroups.collectAsStateWithLifecycle()
    val availableFolders by viewModel.availableFolders.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val trackIdsWithLyrics by viewModel.trackIdsWithLyrics.collectAsStateWithLifecycle()
    val lyricMatchedTrackIds by viewModel.lyricMatchedTrackIds.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val listeningStats by viewModel.listeningStats.collectAsStateWithLifecycle()
    val monthlyRecap by viewModel.monthlyRecap.collectAsStateWithLifecycle()
    val daylistMix by viewModel.daylistMix.collectAsStateWithLifecycle()
    val onThisDayTracks by viewModel.onThisDayTracks.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val mixerState by viewModel.mixerState.collectAsStateWithLifecycle()
    val currentLyrics by viewModel.currentLyrics.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val libraryHealthReport by viewModel.libraryHealthReport.collectAsStateWithLifecycle()
    val isScanningHealth by viewModel.isScanningHealth.collectAsStateWithLifecycle()
    val isFetchingRemote by viewModel.isFetchingRemote.collectAsStateWithLifecycle()
    val onlineTracks by viewModel.onlineTracks.collectAsStateWithLifecycle()
    val onlineTotal by viewModel.onlineTotal.collectAsStateWithLifecycle()
    val onlineHasMore by viewModel.onlineHasMore.collectAsStateWithLifecycle()
    val onlineQuery by viewModel.onlineSearchQuery.collectAsStateWithLifecycle()
    val onlineSort by viewModel.onlineSort.collectAsStateWithLifecycle()
    val isLoadingOnline by viewModel.isLoadingOnline.collectAsStateWithLifecycle()
    val resolvingOnlineId by viewModel.resolvingOnlineId.collectAsStateWithLifecycle()
    val downloadingOnlineId by viewModel.downloadingOnlineId.collectAsStateWithLifecycle()
    val onlineError by viewModel.onlineError.collectAsStateWithLifecycle()
    val googleAccount by viewModel.googleAccount.collectAsStateWithLifecycle()
    val cloudProfileState by viewModel.cloudProfileState.collectAsStateWithLifecycle()
    val isSyncingCloudProfile by viewModel.isSyncingCloudProfile.collectAsStateWithLifecycle()
    val sonicBlendResult by viewModel.sonicBlendResult.collectAsStateWithLifecycle()
    val isLoadingBlend by viewModel.isLoadingBlend.collectAsStateWithLifecycle()
    val publishedBlendCode by viewModel.publishedBlendCode.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val isUpdateBannerDismissed by viewModel.isUpdateBannerDismissed.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val updateStatusMessage by viewModel.updateStatusMessage.collectAsStateWithLifecycle()
    val customUpdateSource by viewModel.customUpdateSource.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val dislikedTrackIds by viewModel.dislikedTrackIds.collectAsStateWithLifecycle()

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
    var audioPermissionPermanentlyDenied by remember { mutableStateOf(false) }
    var showPermissionRationale by remember { mutableStateOf(false) }
    var permissionRequestAttempted by remember { mutableStateOf(false) }

    val openAppSettings: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        Unit
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasAudioPermission = results[audioPermission] == true ||
            ContextCompat.checkSelfPermission(context, audioPermission) ==
            PackageManager.PERMISSION_GRANTED
        if (hasAudioPermission) {
            audioPermissionPermanentlyDenied = false
            viewModel.scanDeviceMusic()
        } else {
            val activity = context.findActivity()
            audioPermissionPermanentlyDenied = activity != null &&
                !activity.shouldShowRequestPermissionRationale(audioPermission)
        }
    }

    val launchPermissionRequest = {
        val perms = buildList {
            add(audioPermission)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionRequestAttempted = true
        permissionLauncher.launch(perms)
    }

    val requestPermissionsFlow = {
        if (audioPermissionPermanentlyDenied) {
            openAppSettings()
        } else {
            val activity = context.findActivity()
            if (activity?.shouldShowRequestPermissionRationale(audioPermission) == true) {
                showPermissionRationale = true
            } else {
                launchPermissionRequest()
            }
        }
    }

    if (showPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showPermissionRationale = false },
            title = { Text("Izin akses musik") },
            text = {
                Text(
                    "Kyoutify membutuhkan izin akses audio untuk memindai dan memutar lagu di perangkatmu. " +
                        "Tanpa izin ini, hanya lagu yang diimpor manual yang bisa diputar."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showPermissionRationale = false
                    launchPermissionRequest()
                }) { Text("Berikan izin") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPermissionRationale = false
                    openAppSettings()
                }) { Text("Pengaturan") }
            }
        )
    }

    var pendingDownloadTrack by remember { mutableStateOf<OnlineTrack?>(null) }
    val downloadPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingDownloadTrack
        pendingDownloadTrack = null
        if (granted && target != null) {
            viewModel.downloadOnlineTrack(target) { ok, message ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (ok) "\"${target.title}\" tersimpan di Music/Kyoutify"
                        else message ?: "Gagal mengunduh lagu"
                    )
                }
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Izin penyimpanan diperlukan untuk mengunduh lagu")
            }
        }
    }

    val requestOnlineDownload: (OnlineTrack) -> Unit = { target ->
        val needsWritePermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        if (needsWritePermission) {
            pendingDownloadTrack = target
            downloadPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            viewModel.downloadOnlineTrack(target) { ok, message ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (ok) "\"${target.title}\" tersimpan di Music/Kyoutify"
                        else message ?: "Gagal mengunduh lagu"
                    )
                }
            }
        }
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

    val statsExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportListeningStatsCsv(uri) { ok ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (ok) "Statistik dengarkan berhasil diekspor ke CSV"
                        else "Gagal mengekspor statistik CSV"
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

    var pendingM3uExport by remember { mutableStateOf<PlaylistDetail?>(null) }
    val m3uExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        val target = pendingM3uExport
        if (uri != null && target != null) {
            viewModel.exportPlaylistM3u8(uri, target.name, target.tracks) { ok ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (ok) "Playlist \"${target.name}\" diekspor ke .m3u8"
                        else "Gagal mengekspor playlist"
                    )
                }
            }
        }
        pendingM3uExport = null
    }

    val m3uImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPlaylistM3u8(uri) { result ->
                scope.launch {
                    if (result != null) {
                        snackbarHostState.showSnackbar("Playlist \"${result.first}\" diimpor (${result.second} lagu cocok)")
                    } else {
                        snackbarHostState.showSnackbar("Tidak ada lagu cocok di file M3U/M3U8")
                    }
                }
            }
        }
    }

    var startupStage by remember { mutableStateOf(StartupStage.Splash) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showCarMode by remember { mutableStateOf(false) }
    var trackForPlaylistSheet by remember { mutableStateOf<Track?>(null) }
    var pendingTrackForNewPlaylist by remember { mutableStateOf<Track?>(null) }
    var showQuickCreatePlaylistDialog by remember { mutableStateOf(false) }
    var trackForLyricsEditor by remember { mutableStateOf<Track?>(null) }
    var trackForTagEditor by remember { mutableStateOf<Track?>(null) }
    var trackForMoodTags by remember { mutableStateOf<Track?>(null) }
    var showThemeBackupSheet by remember { mutableStateOf(false) }
    var showFolderBlacklistSheet by remember { mutableStateOf(false) }
    var showLibraryHealthSheet by remember { mutableStateOf(false) }
    var showPomodoroSheet by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }

    val triggerAutoFetch: (Track, Boolean, Boolean) -> Unit = { targetTrack, forceLyrics, forceArtwork ->
        viewModel.autoFetchLyricsAndArtwork(
            track = targetTrack,
            forceLyrics = forceLyrics,
            forceArtwork = forceArtwork
        ) { outcome ->
            scope.launch {
                val message = when {
                    outcome.lyricsFound && outcome.artworkUpdated -> "Lirik & sampul album otomatis diperbarui"
                    outcome.lyricsFound && outcome.isSyncedLyrics -> "Lirik tersinkron berhasil diunduh"
                    outcome.lyricsFound -> "Lirik teks berhasil diunduh"
                    outcome.artworkUpdated -> "Sampul album berhasil diperbarui"
                    else -> "Lirik/sampul online tidak ditemukan untuk lagu ini"
                }
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val playOnline: (com.example.model.OnlineTrack, Boolean) -> Unit = { target, playQueue ->
        if (playQueue) {
            viewModel.playOnlineCollection(target) { queuedCount ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        when {
                            queuedCount > 1 -> "Memutar $queuedCount lagu berurutan mulai \"${target.title}\""
                            queuedCount == 1 -> "Memutar \"${target.title}\""
                            else -> "Stream audio tidak tersedia, coba lagi sebentar"
                        }
                    )
                }
            }
        } else {
            viewModel.playOnlineTrack(target) { ok ->
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (ok) "Memutar \"${target.title}\""
                        else "Stream audio tidak tersedia, coba lagi sebentar"
                    )
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (isOnline && viewModel.onlineTracks.value.isEmpty() && viewModel.onlineError.value == null) {
            viewModel.loadOnlineMusic()
        }
        if (isOnline) viewModel.checkForAppUpdates(manual = false)
    }

    LaunchedEffect(Unit) {
        if (hasAudioPermission) {
            viewModel.scanDeviceMusic()
        }
    }

    // Splash diputar sekali, lalu loading ditampilkan sampai pemindaian selesai.
    LaunchedEffect(startupStage, isScanning, hasAudioPermission) {
        if (startupStage == StartupStage.Loading) {
            delay(650L)
            if (!hasAudioPermission || !isScanning) {
                startupStage = StartupStage.Ready
                if (!hasAudioPermission && !permissionRequestAttempted) requestPermissionsFlow()
            }
        }
    }
    // Pengaman agar loading tidak menggantung jika pemindaian lebih lama dari perkiraan.
    LaunchedEffect(startupStage) {
        if (startupStage == StartupStage.Loading) {
            delay(8_000L)
            if (startupStage == StartupStage.Loading) {
                startupStage = StartupStage.Ready
                if (!hasAudioPermission && !permissionRequestAttempted) requestPermissionsFlow()
            }
        }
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

    val isHomeTab = currentDestination?.hasRoute<KyoutifyRoute.Home>() == true
    val isExploreTab = currentDestination?.hasRoute<KyoutifyRoute.Explore>() == true
    val isLibraryTab = currentDestination?.hasRoute<KyoutifyRoute.Library>() == true
    val isPlaylistsTab = currentDestination?.hasRoute<KyoutifyRoute.Playlists>() == true ||
        currentDestination?.hasRoute<KyoutifyRoute.PlaylistDetail>() == true
    val isMixerTab = currentDestination?.hasRoute<KyoutifyRoute.Mixer>() == true
    val isProfileTab = currentDestination?.hasRoute<KyoutifyRoute.Profile>() == true

    val miniPlayerVisible = playbackState.currentTrack != null
    val bottomOverlayPadding = if (miniPlayerVisible) 92.dp else 12.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LiquidGlassBackdrop()
        val useNavigationRail = maxWidth >= 680.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                LiquidGlassBox(
                    shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                    elevated = true,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(vertical = 8.dp)
                ) {
                    NavigationRail(
                        containerColor = Color.Transparent,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = isHomeTab || isLibraryTab,
                            onClick = { navigateToTopTab(KyoutifyRoute.Home) },
                            icon = {
                                Icon(
                                    imageVector = KyoutifyIcons.Home,
                                    contentDescription = "Beranda"
                                )
                            },
                            label = { Text("Beranda", maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            ),
                            modifier = Modifier.testTag("nav_home")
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
                            label = { Text("Playlist", maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            ),
                            modifier = Modifier.testTag("nav_playlists")
                        )
                        NavigationRailItem(
                            selected = isExploreTab,
                            onClick = { navigateToTopTab(KyoutifyRoute.Explore) },
                            icon = {
                                Icon(
                                    imageVector = KyoutifyIcons.CloudFetch,
                                    contentDescription = "Online"
                                )
                            },
                            label = { Text("Online", maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            ),
                            modifier = Modifier.testTag("nav_explore")
                        )
                        NavigationRailItem(
                            selected = isMixerTab,
                            onClick = { navigateToTopTab(KyoutifyRoute.Mixer) },
                            icon = {
                                Icon(
                                    if (isMixerTab) Icons.Rounded.Tune else Icons.Outlined.Tune,
                                    contentDescription = "Studio"
                                )
                            },
                            label = { Text("Studio", maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            ),
                            modifier = Modifier.testTag("nav_mixer")
                        )
                        NavigationRailItem(
                            selected = isProfileTab,
                            onClick = { navigateToTopTab(KyoutifyRoute.Profile) },
                            icon = {
                                Icon(
                                    if (isProfileTab) Icons.Rounded.Person else Icons.Outlined.Person,
                                    contentDescription = "Profil"
                                )
                            },
                            label = { Text("Profil", maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            ),
                            modifier = Modifier.testTag("nav_profile")
                        )
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.statusBars,
                bottomBar = {
                    if (!useNavigationRail) {
                        FloatingLiquidGlassDock(
                            isHomeTab = isHomeTab || isLibraryTab,
                            isPlaylistsTab = isPlaylistsTab,
                            isExploreTab = isExploreTab,
                            isMixerTab = isMixerTab,
                            isProfileTab = isProfileTab,
                            onSelectTab = navigateToTopTab
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        AnimatedVisibility(
                            visible = !isOnline && startupStage == StartupStage.Ready,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SurfaceElevated.copy(alpha = 0.9f))
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Mode offline · katalog online tidak tersedia, lagu lokal tetap bisa diputar",
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        val pendingUpdate = availableUpdate
                        AnimatedVisibility(
                            visible = pendingUpdate != null && !isUpdateBannerDismissed && startupStage == StartupStage.Ready,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            if (pendingUpdate != null) {
                                InAppUpdateBanner(
                                    updateInfo = pendingUpdate,
                                    onOpenDetails = { showUpdateDialog = true },
                                    onDismissSession = viewModel::dismissUpdateBannerForSession
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = KyoutifyRoute.Home,
                                modifier = Modifier.fillMaxSize()
                            ) {
                        composable<KyoutifyRoute.Home> {
                            HomeScreen(
                                allTracks = allTracks,
                                playlists = playlists,
                                recentlyPlayed = listeningStats.recentlyPlayedTracks,
                                mostPlayed = listeningStats.mostPlayedTracks,
                                favoriteIds = favoriteIds,
                                onlineTracks = onlineTracks,
                                resolvingOnlineId = resolvingOnlineId,
                                isLoadingOnline = isLoadingOnline,
                                onlineError = onlineError,
                                account = googleAccount,
                                profileAlias = mixerState.profileAlias,
                                currentTrackId = playbackState.currentTrack?.id,
                                isPlaying = playbackState.isPlaying,
                                totalListeningMinutes = listeningStats.totalMinutes,
                                totalListeningPlays = listeningStats.totalPlays,
                                activeEqPreset = mixerState.selectedPreset,
                                daylistMix = daylistMix,
                                onThisDayTracks = onThisDayTracks,
                                activeAudioLabPreset = mixerState.audioLabPreset,
                                onSelectAudioLabPreset = { preset ->
                                    viewModel.selectAudioLabPreset(preset)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Efek Lab Audio: ${preset.displayName}")
                                    }
                                },
                                onPlayTrack = { track -> viewModel.playTrack(track, listOf(track)) },
                                onPlayTrackList = viewModel::shuffleAndPlay,
                                onPlayOnline = { target -> playOnline(target, false) },
                                onOpenPlaylist = { id -> navController.navigate(KyoutifyRoute.PlaylistDetail(id)) },
                                onOpenLibrary = { navController.navigate(KyoutifyRoute.Library) },
                                onOpenPlaylists = { navigateToTopTab(KyoutifyRoute.Playlists) },
                                onOpenMixer = { navigateToTopTab(KyoutifyRoute.Mixer) },
                                onOpenExplore = { navigateToTopTab(KyoutifyRoute.Explore) },
                                onExploreMoodQuery = { moodQuery ->
                                    viewModel.loadOnlineMusic(moodQuery, OnlineSort.RELEVANT)
                                    navigateToTopTab(KyoutifyRoute.Explore)
                                },
                                onReloadOnline = { viewModel.loadOnlineMusic() },
                                onOpenProfile = { navController.navigate(KyoutifyRoute.Profile) },
                                bottomContentPadding = bottomOverlayPadding
                            )
                        }

                        composable<KyoutifyRoute.Explore> {
                            OnlineMusicScreen(
                                tracks = onlineTracks,
                                total = onlineTotal,
                                query = onlineQuery,
                                sort = onlineSort,
                                isLoading = isLoadingOnline,
                                resolvingOnlineId = resolvingOnlineId,
                                downloadingOnlineId = downloadingOnlineId,
                                onDownload = requestOnlineDownload,
                                currentTrackTitle = playbackState.currentTrack?.title,
                                isPlaying = playbackState.isPlaying,
                                error = onlineError,
                                hasMore = onlineHasMore,
                                onQueryChange = viewModel::updateOnlineSearchQuery,
                                onSearch = { viewModel.loadOnlineMusic(onlineQuery) },
                                onSearchTerm = { term -> viewModel.loadOnlineMusic(term) },
                                onSelectSort = { option: OnlineSort ->
                                    viewModel.loadOnlineMusic(onlineQuery, option)
                                },
                                onLoadMore = viewModel::loadMoreOnlineMusic,
                                onPlay = { target -> playOnline(target, false) },
                                onPlayCollection = { target -> playOnline(target, true) },
                                bottomContentPadding = bottomOverlayPadding
                            )
                        }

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
                                allMoodTags = allMoodTags,
                                selectedMoodFilter = selectedMoodFilter,
                                groupMode = groupMode,
                                selectedGroupKey = selectedGroupKey,
                                libraryGroups = libraryGroups,
                                favoriteIds = favoriteIds,
                                trackIdsWithLyrics = trackIdsWithLyrics,
                                lyricMatchedTrackIds = lyricMatchedTrackIds,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSelectFilter = viewModel::selectFilter,
                                onSelectMoodFilter = viewModel::selectMoodFilter,
                                onSelectGroupMode = viewModel::selectGroupMode,
                                onSelectGroupKey = viewModel::selectGroupKey,
                                onRequestAudioPermission = requestPermissionsFlow,
                                onImportAudioFiles = {
                                    audioFilePickerLauncher.launch(arrayOf("audio/*"))
                                },
                                onRefreshScan = viewModel::scanDeviceMusic,
                                onOpenSettings = { showThemeBackupSheet = true },
                                onOpenCarMode = { showCarMode = true },
                                onOpenPomodoro = { showPomodoroSheet = true },
                                onOpenFolderBlacklist = { showFolderBlacklistSheet = true },
                                onOpenLibraryHealth = {
                                    showLibraryHealthSheet = true
                                    viewModel.scanLibraryHealth()
                                },
                                onOpenProfile = { navController.navigate(KyoutifyRoute.Profile) },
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
                                onEditMoodTags = { track -> trackForMoodTags = track },
                                onAutoFetchMetadata = { track -> triggerAutoFetch(track, true, true) },
                                onStartRadio = { track ->
                                    viewModel.startSongRadio(track)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Memutar Radio Lagu \"${track.title}\"")
                                    }
                                },
                                onBack = { navController.popBackStack() },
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
                                monthlyRecap = monthlyRecap,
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
                                onImportM3u8 = {
                                    m3uImportLauncher.launch(arrayOf("*/*"))
                                },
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
                                onEditMoodTags = { track -> trackForMoodTags = track },
                                onAutoFetchMetadata = { track -> triggerAutoFetch(track, true, true) },
                                onStartRadio = { track ->
                                    viewModel.startSongRadio(track)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Memutar Radio Lagu \"${track.title}\"")
                                    }
                                },
                                onExportM3u8 = { playlistDetail ->
                                    pendingM3uExport = playlistDetail
                                    val safeName = playlistDetail.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                                    m3uExportLauncher.launch("${safeName}.m3u8")
                                },
                                onDownloadOffline = { playlistDetail ->
                                    viewModel.downloadPlaylistForOffline(playlistDetail.tracks) { done, total ->
                                        if (total > 0) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    if (done == total) "$done lagu playlist berhasil diunduh untuk offline"
                                                    else "$done dari $total lagu berhasil diunduh"
                                                )
                                            }
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "Tidak ada lagu online yang cocok di katalog untuk diunduh"
                                                )
                                            }
                                        }
                                    }
                                },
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
                                onSelectAudioLabPreset = viewModel::selectAudioLabPreset,
                                onReverbChange = viewModel::setReverbAmount,
                                onSpatial8dChange = viewModel::setSpatial8dAmount,
                                onVinylWarmthChange = viewModel::setVinylWarmthAmount,
                                onAutoLevelChange = viewModel::setAutoLevelEnabled,
                                onReplayGainChange = viewModel::setReplayGainEnabled,
                                onReplayGainPreampChange = viewModel::setReplayGainPreampDb,
                                onGaplessChange = viewModel::setGaplessEnabled,
                                onSkipSilenceChange = viewModel::setSkipSilenceEnabled,
                                onWindDownChange = viewModel::setWindDownOnSleepTimer,
                                onAutoGenreTimeEqChange = viewModel::setAutoGenreTimeEqEnabled,
                                onCrossfadeChange = viewModel::setCrossfadeSeconds,
                                onAutoDeviceProfileChange = viewModel::setAutoDeviceProfileEnabled,
                                onAmbientRainChange = viewModel::setAmbientRainVolume,
                                onAmbientCafeChange = viewModel::setAmbientCafeVolume,
                                onAmbientFireChange = viewModel::setAmbientFireVolume,
                                onAmbientVinylChange = viewModel::setAmbientVinylVolume,
                                onVocalReductionChange = viewModel::setVocalReductionAmount,
                                onOpenThemeBackup = { showThemeBackupSheet = true },
                                onResetAll = viewModel::resetMixer,
                                bottomContentPadding = bottomOverlayPadding
                            )
                        }

                        composable<KyoutifyRoute.Profile> {
                            val myBlendCode = remember(
                                mixerState.profileAlias,
                                mixerState.accentTheme,
                                mixerState.profileSignatureTrackId,
                                allTracks,
                                listeningStats,
                                googleAccount,
                                trackIdsWithLyrics,
                                playlists.size
                            ) { viewModel.currentShareableBlendCode() }

                            ProfileScreen(
                                account = googleAccount,
                                isGoogleConfigured = viewModel.isGoogleSignInConfigured,
                                googleSetupMessage = viewModel.googleSetupMessage,
                                cloudProfileState = cloudProfileState,
                                isSyncingCloud = isSyncingCloudProfile,
                                isSigningIn = isSigningIn,
                                mixerState = mixerState,
                                allTracks = allTracks,
                                trackIdsWithLyrics = trackIdsWithLyrics,
                                playlistCount = playlists.size,
                                listeningStats = listeningStats,
                                myShareableBlendCode = myBlendCode,
                                publishedCloudBlendCode = publishedBlendCode,
                                sonicBlendResult = sonicBlendResult,
                                isLoadingBlend = isLoadingBlend,
                                onBack = { navController.popBackStack() },
                                onGoogleSignIn = {
                                    val activity = context.findActivity()
                                    if (activity == null) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Login Google memerlukan Activity")
                                        }
                                    } else {
                                        isSigningIn = true
                                        viewModel.signInWithGoogle(activity) { message ->
                                            isSigningIn = false
                                            scope.launch { snackbarHostState.showSnackbar(message) }
                                        }
                                    }
                                },
                                onGoogleSignOut = {
                                    viewModel.signOutGoogle()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Berhasil keluar dari akun Google")
                                    }
                                },
                                onSyncCloud = {
                                    viewModel.syncCloudProfile { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                },
                                onApplyCloudProfile = { cloud ->
                                    viewModel.applyCloudProfileToLocal(cloud)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Preferensi Paspor Sonic dimuat dari Firestore")
                                    }
                                },
                                onUpdateIdentity = viewModel::updateProfileIdentity,
                                onSetSignatureTrack = viewModel::setProfileSignatureTrack,
                                onSetDailyGoal = viewModel::setProfileDailyGoalMinutes,
                                onPlayTrack = { track -> viewModel.playTrack(track, allTracks) },
                                onPlayMoodCluster = viewModel::shuffleAndPlay,
                                onPublishCloudBlend = {
                                    viewModel.publishMySonicBlendToCloud { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                },
                                onMatchFriendBlend = { rawCode ->
                                    viewModel.matchFriendBlendCode(rawCode) { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                },
                                onClearBlendResult = viewModel::clearSonicBlendResult,
                                onFeedback = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                bottomContentPadding = bottomOverlayPadding
                            )
                        }
                    }
                        } // end NavHost container Box
                    } // end Column holding in-app update banner + NavHost

                    // Persistent MiniPlayer hovering gently above Floating Liquid Glass Dock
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
                            activeAudioLabPreset = mixerState.audioLabPreset,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onSkipNext = viewModel::skipNext,
                            onSkipPrevious = viewModel::skipPrevious,
                            onOpenNowPlaying = { showNowPlaying = true },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .then(
                                    if (useNavigationRail) {
                                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }

                    // Liquid Glass Snackbar floating cleanly ABOVE MiniPlayerBar so nothing is occluded
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .then(
                                if (useNavigationRail) {
                                    Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(
                                start = 14.dp,
                                end = 14.dp,
                                bottom = if (currentTrack != null) 88.dp else 12.dp
                            )
                    ) { snackbarData ->
                        Snackbar(
                            snackbarData = snackbarData,
                            shape = RoundedCornerShape(18.dp),
                            containerColor = SurfaceElevated.copy(alpha = 0.92f),
                            contentColor = TextPrimary,
                            actionColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Fullscreen Now Playing Overlay
        AnimatedVisibility(
            visible = showNowPlaying && playbackState.currentTrack != null && !showCarMode,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            val activeTrack = playbackState.currentTrack
            if (activeTrack != null) {
                NowPlayingScreen(
                    playbackState = playbackState,
                    lyrics = currentLyrics,
                    visualizerBarsFlow = viewModel.visualizerBars,
                    isFavorite = activeTrack.id in favoriteIds,
                    isFetchingRemote = isFetchingRemote,
                    windDownEnabled = mixerState.windDownOnSleepTimer,
                    playbackSpeed = mixerState.playbackSpeed,
                    vocalReductionAmount = mixerState.vocalReductionAmount,
                    activeAudioLabPreset = mixerState.audioLabPreset,
                    onSelectAudioLabPreset = viewModel::selectAudioLabPreset,
                    onCollapse = { showNowPlaying = false },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSeekTo = viewModel::seekTo,
                    onSeekByDelta = viewModel::seekByDelta,
                    onToggleAbLoop = viewModel::toggleAbLoopPoint,
                    onClearAbLoop = viewModel::clearAbLoop,
                    onToggleKaraoke = viewModel::toggleVocalReduction,
                    onCycleSpeed = {
                        val presets = listOf(0.85f, 1.0f, 1.15f, 1.25f, 1.5f)
                        val cur = mixerState.playbackSpeed
                        val next = presets.firstOrNull { it > cur + 0.04f } ?: presets.first()
                        viewModel.setPlaybackSpeed(next)
                    },
                    onStartRadio = { target -> viewModel.startSongRadio(target) },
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
                    onMoveQueueItem = viewModel::moveQueueItem,
                    onRemoveFromQueue = viewModel::removeFromQueue,
                    onSetSleepTimer = viewModel::setSleepTimer,
                    onSetSleepTimerUntilTrackEnd = viewModel::setSleepTimerUntilTrackEnd,
                    isTrackDisliked = activeTrack.id in dislikedTrackIds,
                    onToggleTrackDisliked = { viewModel.toggleTrackDisliked(activeTrack.id) },
                    onToggleWindDown = viewModel::setWindDownOnSleepTimer,
                    onRestartFromBeginning = viewModel::restartFromBeginning,
                    onToggleManualBookmark = viewModel::toggleManualBookmark,
                    onAdjustLyricsOffset = { deltaMs, reset ->
                        viewModel.adjustLyricsSyncOffset(activeTrack, deltaMs, reset)
                    },
                    onAutoFetchLyrics = { target -> triggerAutoFetch(target, true, false) },
                    onOpenCarMode = { showCarMode = true },
                    onOpenPomodoro = { showPomodoroSheet = true },
                    onFeedback = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }
        }

        // Minimalist Car Mode Overlay
        AnimatedVisibility(
            visible = showCarMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val carTrack = playbackState.currentTrack
            CarModeScreen(
                playbackState = playbackState,
                isFavorite = carTrack?.id?.let { it in favoriteIds } == true,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSkipNext = viewModel::skipNext,
                onSkipPrevious = viewModel::skipPrevious,
                onToggleFavorite = { carTrack?.let { viewModel.toggleFavorite(it.id) } },
                onClose = { showCarMode = false }
            )
        }

        // Splash + loading dari aset Lottie/SVG Kyoutify
        KyoutifySplashOverlay(
            visible = startupStage == StartupStage.Splash,
            onFinished = { startupStage = StartupStage.Loading }
        )
        KyoutifyLoadingOverlay(
            visible = startupStage == StartupStage.Loading,
            statusText = if (isScanning) "Memindai koleksi lagu…" else "Menyiapkan musikmu…"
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
            isFetchingRemote = isFetchingRemote,
            onAutoFetchLyrics = {
                triggerAutoFetch(track, true, false)
                trackForLyricsEditor = null
            },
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
            isFetchingRemote = isFetchingRemote,
            onAutoFetchMetadata = {
                triggerAutoFetch(track, true, true)
                trackForTagEditor = null
            },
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

    trackForMoodTags?.let { track ->
        val liveTrack = allTracks.find { it.id == track.id } ?: track
        MoodTagPickerDialog(
            track = liveTrack,
            availableTags = allMoodTags,
            onAddTag = { tag -> viewModel.addMoodTag(liveTrack.id, tag) },
            onRemoveTag = { tag -> viewModel.removeMoodTag(liveTrack.id, tag) },
            onDismiss = { trackForMoodTags = null }
        )
    }

    if (showThemeBackupSheet) {
        ThemeAndBackupSheet(
            currentTheme = mixerState.accentTheme,
            dynamicArtworkEnabled = mixerState.dynamicArtworkThemeEnabled,
            amoledDarkEnabled = mixerState.amoledDarkEnabled,
            onToggleDynamicArtwork = viewModel::setDynamicArtworkThemeEnabled,
            onToggleAmoledDark = viewModel::setAmoledDarkEnabled,
            onSelectTheme = viewModel::setAccentTheme,
            onExportBackup = {
                backupExportLauncher.launch("kyoutify_backup.json")
            },
            onImportBackup = {
                backupImportLauncher.launch(arrayOf("application/json", "*/*"))
            },
            onExportStatsCsv = {
                statsExportLauncher.launch("kyoutify_statistik.csv")
            },
            onOpenFolderBlacklist = { showFolderBlacklistSheet = true },
            onOpenLibraryHealth = {
                showLibraryHealthSheet = true
                viewModel.scanLibraryHealth()
            },
            isCheckingUpdate = isCheckingUpdate,
            updateStatusMessage = updateStatusMessage,
            customUpdateSource = customUpdateSource,
            hasPendingUpdate = availableUpdate != null,
            onCheckForUpdate = { viewModel.checkForAppUpdates(manual = true) },
            onOpenUpdateDetails = { showUpdateDialog = true },
            onSaveCustomUpdateSource = viewModel::saveCustomUpdateSource,
            onDismiss = { showThemeBackupSheet = false }
        )
    }

    if (showFolderBlacklistSheet) {
        FolderBlacklistSheet(
            availableFolders = availableFolders,
            blacklistedFolders = mixerState.blacklistedFolders,
            onToggleFolder = viewModel::toggleFolderBlacklisted,
            onDismiss = { showFolderBlacklistSheet = false }
        )
    }

    if (showLibraryHealthSheet) {
        LibraryHealthSheet(
            report = libraryHealthReport,
            isScanning = isScanningHealth,
            onRunScan = viewModel::scanLibraryHealth,
            onPlayTrack = { track ->
                viewModel.playTrack(track, listOf(track))
                showLibraryHealthSheet = false
            },
            onExcludeFolder = { folder ->
                viewModel.setFolderBlacklisted(folder, true)
                scope.launch {
                    snackbarHostState.showSnackbar("Folder \"$folder\" disembunyikan")
                }
            },
            onRemoveImportedTrack = viewModel::removeImportedTrack,
            onDismiss = { showLibraryHealthSheet = false }
        )
    }

    if (showPomodoroSheet) {
        PomodoroFocusSheet(
            pomodoro = playbackState.pomodoro,
            onStartPomodoro = viewModel::startPomodoro,
            onTogglePause = viewModel::togglePomodoroPause,
            onStop = viewModel::stopPomodoro,
            onDismiss = { showPomodoroSheet = false }
        )
    }

    if (showAccountDialog) {
        GoogleAccountDialog(
            account = googleAccount,
            isConfigured = viewModel.isGoogleSignInConfigured,
            setupMessage = viewModel.googleSetupMessage,
            isBusy = isSigningIn,
            onSignIn = {
                val activity = context.findActivity()
                if (activity == null) {
                    showAccountDialog = false
                    scope.launch {
                        snackbarHostState.showSnackbar("Login Google memerlukan Activity")
                    }
                } else {
                    isSigningIn = true
                    viewModel.signInWithGoogle(activity) { message ->
                        isSigningIn = false
                        showAccountDialog = false
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    }
                }
            },
            onSignOut = {
                viewModel.signOutGoogle()
                showAccountDialog = false
                scope.launch { snackbarHostState.showSnackbar("Berhasil keluar dari akun Google") }
            },
            onDismiss = { showAccountDialog = false }
        )
    }

    val dialogUpdate = availableUpdate
    if (showUpdateDialog && dialogUpdate != null) {
        UpdateAvailableDialog(
            updateInfo = dialogUpdate,
            onDownloadUpdate = { info ->
                showUpdateDialog = false
                val targetUrl = info.preferredOpenUrl
                try {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                } catch (_: ActivityNotFoundException) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Tidak ada browser untuk membuka tautan pembaruan")
                    }
                }
            },
            onSkipVersion = { tag ->
                showUpdateDialog = false
                viewModel.skipUpdateVersion(tag)
                scope.launch {
                    snackbarHostState.showSnackbar("Versi $tag dilewati")
                }
            },
            onDismiss = { showUpdateDialog = false }
        )
    }
}

@Composable
private fun FloatingLiquidGlassDock(
    isHomeTab: Boolean,
    isPlaylistsTab: Boolean,
    isExploreTab: Boolean,
    isMixerTab: Boolean,
    isProfileTab: Boolean,
    onSelectTab: (KyoutifyRoute) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        LiquidGlassBox(
            shape = RoundedCornerShape(30.dp),
            tintColor = primaryColor,
            elevated = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DockTabItem(
                    selected = isHomeTab,
                    label = "Beranda",
                    icon = KyoutifyIcons.Home,
                    onClick = { onSelectTab(KyoutifyRoute.Home) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_home")
                )
                DockTabItem(
                    selected = isPlaylistsTab,
                    label = "Playlist",
                    icon = if (isPlaylistsTab) Icons.AutoMirrored.Rounded.QueueMusic else Icons.AutoMirrored.Outlined.QueueMusic,
                    onClick = { onSelectTab(KyoutifyRoute.Playlists) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_playlists")
                )
                DockTabItem(
                    selected = isExploreTab,
                    label = "Online",
                    icon = KyoutifyIcons.CloudFetch,
                    onClick = { onSelectTab(KyoutifyRoute.Explore) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_explore")
                )
                DockTabItem(
                    selected = isMixerTab,
                    label = "Studio",
                    icon = if (isMixerTab) Icons.Rounded.Tune else Icons.Outlined.Tune,
                    onClick = { onSelectTab(KyoutifyRoute.Mixer) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_mixer")
                )
                DockTabItem(
                    selected = isProfileTab,
                    label = "Profil",
                    icon = if (isProfileTab) Icons.Rounded.Person else Icons.Outlined.Person,
                    onClick = { onSelectTab(KyoutifyRoute.Profile) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_profile")
                )
            }
        }
    }
}

@Composable
private fun DockTabItem(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val itemBg = if (selected) {
        Modifier
            .background(
                Brush.verticalGradient(
                    listOf(
                        primaryColor.copy(alpha = 0.30f),
                        primaryColor.copy(alpha = 0.14f)
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(22.dp))
            .then(itemBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) primaryColor else TextMuted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) TextPrimary else TextMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
