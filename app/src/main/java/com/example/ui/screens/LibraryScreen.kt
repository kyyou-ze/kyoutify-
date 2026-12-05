package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Track
import com.example.ui.LibraryFilter
import com.example.ui.LibraryGroupItem
import com.example.ui.LibraryGroupMode
import com.example.ui.components.KyoutifyAlbumArt
import com.example.ui.components.KyoutifyIcons
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTextField
import com.example.ui.components.TrackListRow
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary

@Composable
fun LibraryScreen(
    tracks: List<Track>,
    totalTrackCount: Int,
    currentTrackId: Long?,
    isPlaying: Boolean,
    isScanning: Boolean,
    hasAudioPermission: Boolean,
    searchQuery: String,
    selectedFilter: LibraryFilter,
    allMoodTags: List<String> = emptyList(),
    selectedMoodFilter: String? = null,
    groupMode: LibraryGroupMode,
    selectedGroupKey: String?,
    libraryGroups: List<LibraryGroupItem>,
    favoriteIds: Set<Long>,
    trackIdsWithLyrics: Set<Long>,
    lyricMatchedTrackIds: Set<Long> = emptySet(),
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (LibraryFilter) -> Unit,
    onSelectMoodFilter: (String?) -> Unit = {},
    onSelectGroupMode: (LibraryGroupMode) -> Unit,
    onSelectGroupKey: (String?) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onImportAudioFiles: () -> Unit,
    onRefreshScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCarMode: () -> Unit = {},
    onOpenPomodoro: () -> Unit = {},
    onOpenFolderBlacklist: () -> Unit = {},
    onOpenLibraryHealth: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onShufflePlay: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onEditLyrics: (Track) -> Unit,
    onEditMetadata: (Track) -> Unit,
    onEditMoodTags: (Track) -> Unit = {},
    onAutoFetchMetadata: (Track) -> Unit = {},
    onStartRadio: (Track) -> Unit = {},
    onBack: (() -> Unit)? = null,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissKeyboard = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }
    var toolsMenuExpanded by remember { mutableStateOf(false) }

    BackHandler(enabled = groupMode != LibraryGroupMode.SONGS && selectedGroupKey != null) {
        onSelectGroupKey(null)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Top editorial header with back button (since Koleksi lives under Beranda) + actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onBack != null) {
                LiquidGlassIconButton(
                    onClick = onBack,
                    size = 48.dp,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("library_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali ke Beranda",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Koleksi",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (totalTrackCount > 0) {
                        "$totalTrackCount lagu tersimpan di perangkat"
                    } else {
                        "Ruang dengar musik lokal"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassIconButton(
                    onClick = onRefreshScan,
                    size = 48.dp,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("refresh_library_button")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Pindai ulang lagu",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Box {
                    LiquidGlassIconButton(
                        onClick = { toolsMenuExpanded = true },
                        size = 48.dp,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("library_tools_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Alat & pengaturan pustaka",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = toolsMenuExpanded,
                        onDismissRequest = { toolsMenuExpanded = false },
                        containerColor = SurfaceElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text("Tambah File Audio") },
                            leadingIcon = { Icon(Icons.Rounded.AudioFile, contentDescription = null) },
                            onClick = {
                                toolsMenuExpanded = false
                                onImportAudioFiles()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Mode Fokus Pomodoro") },
                            leadingIcon = { Icon(KyoutifyIcons.TimerFocus, contentDescription = null) },
                            onClick = {
                                toolsMenuExpanded = false
                                onOpenPomodoro()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Mode Berkendara") },
                            leadingIcon = { Icon(KyoutifyIcons.DirectionsCar, contentDescription = null) },
                            onClick = {
                                toolsMenuExpanded = false
                                onOpenCarMode()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Tema & Cadangan") },
                            leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                            onClick = {
                                toolsMenuExpanded = false
                                onOpenSettings()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Pengecualian Folder") },
                            leadingIcon = { Icon(KyoutifyIcons.FolderOff, contentDescription = null) },
                            onClick = {
                                toolsMenuExpanded = false
                                onOpenFolderBlacklist()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Cek Duplikat & File Rusak") },
                            leadingIcon = { Icon(KyoutifyIcons.HealthScan, contentDescription = null) },
                            onClick = {
                                toolsMenuExpanded = false
                                onOpenLibraryHealth()
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Fast Fuzzy + Lyric Search Bar (Liquid Glass)
        LiquidGlassTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Cari judul, artis, pencipta, lirik, atau folder…") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Bersihkan pencarian"
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { dismissKeyboard() }),
            modifier = Modifier.testTag("library_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Row 1: Grouping Mode Pills + Shuffle Acak Pill
        val showingTracksView = groupMode == LibraryGroupMode.SONGS || selectedGroupKey != null
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            items(LibraryGroupMode.entries) { mode ->
                val selected = groupMode == mode
                LiquidGlassPill(
                    selected = selected,
                    onClick = { onSelectGroupMode(mode) },
                    accentColor = MaterialTheme.colorScheme.secondary,
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
                    modifier = Modifier.testTag("group_mode_${mode.name.lowercase()}")
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) TextPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            if (showingTracksView && tracks.isNotEmpty()) {
                item {
                    LiquidGlassPill(
                        selected = true,
                        onClick = {
                            dismissKeyboard()
                            onShufflePlay()
                        },
                        accentColor = MaterialTheme.colorScheme.primary,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
                        modifier = Modifier.testTag("shuffle_all_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Acak",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Row 2: Secondary Filter Pills & Mood Tags when viewing tracks
        if (showingTracksView) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                items(LibraryFilter.entries) { filter ->
                    val selected = selectedFilter == filter
                    LiquidGlassPill(
                        selected = selected,
                        onClick = { onSelectFilter(filter) },
                        accentColor = MaterialTheme.colorScheme.primary,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) TextPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                if (allMoodTags.isNotEmpty()) {
                    item {
                        Icon(
                            imageVector = KyoutifyIcons.TagMood,
                            contentDescription = "Filter suasana hati",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    items(allMoodTags) { mood ->
                        val selected = selectedMoodFilter == mood
                        LiquidGlassPill(
                            selected = selected,
                            onClick = { onSelectMoodFilter(mood) },
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("mood_chip_$mood")
                        ) {
                            Text(
                                text = mood,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) TextPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Group Drill-down Header (Liquid Glass)
        if (groupMode != LibraryGroupMode.SONGS && selectedGroupKey != null) {
            Spacer(modifier = Modifier.height(8.dp))
            LiquidGlassCard(
                shape = RoundedCornerShape(18.dp),
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassIconButton(
                        onClick = { onSelectGroupKey(null) },
                        size = 48.dp,
                        modifier = Modifier.testTag("group_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali ke daftar ${groupMode.label}",
                            tint = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedGroupKey,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = TextPrimary
                        )
                        Text(
                            text = "${groupMode.label} • ${tracks.size} lagu",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Content Area
        if (!hasAudioPermission && totalTrackCount == 0) {
            EmptyOrPermissionCard(
                title = "Izinkan Akses Musik Lokal",
                subtitle = "Kyoutify membaca koleksi lagu MP3, FLAC, dan M4A langsung dari penyimpanan perangkatmu secara offline.",
                primaryLabel = "Izinkan Akses Penyimpanan",
                onPrimaryClick = onRequestAudioPermission,
                secondaryLabel = "Pilih File Audio Manual",
                onSecondaryClick = onImportAudioFiles,
                primaryTag = "grant_permission_button"
            )
        } else if (groupMode != LibraryGroupMode.SONGS && selectedGroupKey == null) {
            if (libraryGroups.isEmpty()) {
                val isFiltering = searchQuery.isNotBlank()
                EmptyOrPermissionCard(
                    title = if (isFiltering) "${groupMode.label} tidak ditemukan" else "Belum ada lagu terdeteksi",
                    subtitle = if (isFiltering) {
                        "Coba kata kunci lain untuk mencari ${groupMode.label.lowercase()}."
                    } else {
                        "Tambahkan file musik dari folder penyimpananmu atau pindai ulang perangkat."
                    },
                    primaryLabel = if (isFiltering) "Reset Pencarian" else "Pilih File Audio",
                    onPrimaryClick = {
                        if (isFiltering) onSearchQueryChange("") else onImportAudioFiles()
                    },
                    secondaryLabel = if (isFiltering) null else "Pindai Ulang",
                    onSecondaryClick = if (isFiltering) null else onRefreshScan,
                    primaryTag = "empty_group_primary_button"
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = bottomContentPadding + 16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("library_group_list")
                ) {
                    items(libraryGroups, key = { "${groupMode.name}_${it.name}" }) { group ->
                        LibraryGroupRow(
                            group = group,
                            mode = groupMode,
                            onClick = {
                                dismissKeyboard()
                                onSelectGroupKey(group.name)
                            }
                        )
                    }
                }
            }
        } else if (tracks.isEmpty()) {
            val isFiltering = searchQuery.isNotBlank() || selectedFilter != LibraryFilter.ALL
            EmptyOrPermissionCard(
                title = if (isFiltering) "Lagu tidak ditemukan" else "Belum ada lagu terdeteksi",
                subtitle = if (isFiltering) {
                    "Coba kata kunci lain atau ubah filter koleksi."
                } else {
                    "Tambahkan file musik dari folder penyimpananmu atau pindai ulang perangkat."
                },
                primaryLabel = if (isFiltering) "Reset Pencarian" else "Pilih File Audio",
                onPrimaryClick = {
                    if (isFiltering) {
                        onSearchQueryChange("")
                        onSelectFilter(LibraryFilter.ALL)
                    } else {
                        onImportAudioFiles()
                    }
                },
                secondaryLabel = if (isFiltering) null else "Pindai Ulang",
                onSecondaryClick = if (isFiltering) null else onRefreshScan,
                primaryTag = "empty_primary_button"
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = bottomContentPadding + 16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("library_track_list")
            ) {
                items(tracks, key = { it.id }) { track ->
                    TrackListRow(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying,
                        isFavorite = track.id in favoriteIds,
                        hasLyrics = track.id in trackIdsWithLyrics,
                        matchedViaLyric = track.id in lyricMatchedTrackIds,
                        onClick = {
                            dismissKeyboard()
                            onTrackClick(track)
                        },
                        onToggleFavorite = { onToggleFavorite(track.id) },
                        onPlayNext = {
                            dismissKeyboard()
                            onPlayNext(track)
                        },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onEditLyrics = { onEditLyrics(track) },
                        onEditMetadata = { onEditMetadata(track) },
                        onEditMoodTags = { onEditMoodTags(track) },
                        onAutoFetchMetadata = { onAutoFetchMetadata(track) },
                        onStartRadio = {
                            dismissKeyboard()
                            onStartRadio(track)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryGroupRow(
    group: LibraryGroupItem,
    mode: LibraryGroupMode,
    onClick: () -> Unit
) {
    val fallbackIcon = when (mode) {
        LibraryGroupMode.ARTISTS -> Icons.Rounded.Person
        LibraryGroupMode.ALBUMS -> Icons.Rounded.Album
        LibraryGroupMode.FOLDERS -> Icons.Rounded.Folder
        LibraryGroupMode.SONGS -> Icons.Rounded.Album
    }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("group_row_${group.name}"),
        shape = RoundedCornerShape(18.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (group.coverArtworkUri != null && mode != LibraryGroupMode.FOLDERS) {
                KyoutifyAlbumArt(
                    artworkUri = group.coverArtworkUri,
                    contentDescription = "Sampul ${group.name}",
                    size = 50.dp,
                    shape = RoundedCornerShape(12.dp)
                )
            } else {
                Surface(
                    modifier = Modifier.size(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${group.trackCount} lagu",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Buka ${group.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyOrPermissionCard(
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String?,
    onSecondaryClick: (() -> Unit)?,
    primaryTag: String
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            elevated = true
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_library),
                    contentDescription = "Ilustrasi ruang musik Kyoutify",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                LiquidGlassButton(
                    onClick = onPrimaryClick,
                    prominent = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(primaryTag)
                ) {
                    Text(primaryLabel)
                }
                if (secondaryLabel != null && onSecondaryClick != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LiquidGlassButton(
                        onClick = onSecondaryClick,
                        prominent = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(secondaryLabel)
                    }
                }
            }
        }
    }
}
