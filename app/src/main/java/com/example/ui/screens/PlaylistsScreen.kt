package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Whatshot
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.repository.ListeningStatsSummary
import com.example.data.repository.MonthlyRecapSummary
import com.example.data.repository.SmartMixEngine
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.example.model.formatDuration
import com.example.ui.components.KyoutifyAlbumArt
import com.example.ui.components.KyoutifyIcons
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.PlaylistEditorDialog
import com.example.ui.theme.SurfaceElevated

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistSummary>,
    allTracks: List<Track>,
    favoriteTracks: List<Track>,
    listeningStats: ListeningStatsSummary,
    monthlyRecap: MonthlyRecapSummary = MonthlyRecapSummary(),
    onOpenPlaylist: (Long) -> Unit,
    onPlayFavorites: () -> Unit,
    onPlayTrackList: (List<Track>) -> Unit,
    onCreatePlaylist: (name: String, description: String) -> Unit,
    onUpdatePlaylist: (id: Long, name: String, description: String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onImportM3u8: () -> Unit = {},
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }

    val recentlyAddedTracks = remember(allTracks) {
        allTracks.sortedByDescending { it.dateAdded }.take(25)
    }
    val onRepeatTracks = remember(allTracks) {
        SmartMixEngine.buildOnRepeat(allTracks)
    }
    val timeCapsuleTracks = remember(allTracks) {
        SmartMixEngine.buildTimeCapsule(allTracks)
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 10.dp,
                bottom = bottomContentPadding + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column {
                        Text(
                            text = "Playlist",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Kumpulan lagu pilihan & kilas balik lokal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassButton(
                            onClick = { showCreateDialog = true },
                            prominent = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_playlist_fab")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buat Playlist", maxLines = 1)
                        }
                        LiquidGlassButton(
                            onClick = onImportM3u8,
                            prominent = false,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_m3u8_button")
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Impor .m3u8", maxLines = 1)
                        }
                    }
                }
            }

            // Local Monthly Recap Card
            if (monthlyRecap.monthDisplayLabel.isNotBlank()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("monthly_recap_card"),
                        shape = RoundedCornerShape(24.dp),
                        tintColor = MaterialTheme.colorScheme.primary,
                        elevated = true
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Kilas Balik ${monthlyRecap.monthDisplayLabel}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${monthlyRecap.totalPlays} putar • ${monthlyRecap.totalMinutes} menit • Artis: ${monthlyRecap.topArtist ?: "—"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (monthlyRecap.topTracks.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onPlayTrackList(monthlyRecap.topTracks) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Putar lagu teratas bulan ini",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            if (monthlyRecap.paletteArtworkUris.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    monthlyRecap.paletteArtworkUris.take(5).forEach { uri ->
                                        KyoutifyAlbumArt(
                                            artworkUri = uri,
                                            contentDescription = null,
                                            size = 40.dp,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Listening Statistics Card
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("listening_stats_card"),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Insights,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Statistik Mendengar",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatPill(
                                label = "Total Putar",
                                value = "${listeningStats.totalPlays}x",
                                modifier = Modifier.weight(1f)
                            )
                            StatPill(
                                label = "Durasi",
                                value = "${listeningStats.totalMinutes} mnt",
                                modifier = Modifier.weight(1f)
                            )
                            StatPill(
                                label = "Artis Teratas",
                                value = listeningStats.topArtist ?: "—",
                                modifier = Modifier.weight(1.3f)
                            )
                        }
                    }
                }
            }

            // Pinned Liked Songs Card
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("favorites_playlist_card"),
                    shape = RoundedCornerShape(22.dp),
                    tintColor = MaterialTheme.colorScheme.secondary,
                    elevated = true,
                    onClick = if (favoriteTracks.isNotEmpty()) onPlayFavorites else null
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lagu Disukai",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${favoriteTracks.size} lagu favorit",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (favoriteTracks.isNotEmpty()) {
                            LiquidGlassIconButton(
                                onClick = onPlayFavorites,
                                size = 48.dp,
                                shape = RoundedCornerShape(16.dp),
                                tintColor = MaterialTheme.colorScheme.secondary,
                                active = true
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Putar lagu disukai",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Smart Auto-Playlists Row
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Koleksi Pintar Otomatis",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        SmartPlaylistChipCard(
                            title = "On Repeat",
                            subtitle = "${onRepeatTracks.size} lagu andalan",
                            icon = Icons.Rounded.Whatshot,
                            enabled = onRepeatTracks.isNotEmpty(),
                            onClick = { onPlayTrackList(onRepeatTracks) },
                            testTag = "smart_on_repeat_card"
                        )
                    }
                    item {
                        SmartPlaylistChipCard(
                            title = "Kapsul Waktu",
                            subtitle = "${timeCapsuleTracks.size} lagu lama",
                            icon = KyoutifyIcons.RadioWave,
                            enabled = timeCapsuleTracks.isNotEmpty(),
                            onClick = { onPlayTrackList(timeCapsuleTracks) },
                            testTag = "smart_time_capsule_card"
                        )
                    }
                    item {
                        SmartPlaylistChipCard(
                            title = "Baru Diputar",
                            subtitle = "${listeningStats.recentlyPlayedTracks.size} lagu",
                            icon = Icons.Rounded.History,
                            enabled = listeningStats.recentlyPlayedTracks.isNotEmpty(),
                            onClick = { onPlayTrackList(listeningStats.recentlyPlayedTracks) },
                            testTag = "smart_recently_played_card"
                        )
                    }
                    item {
                        SmartPlaylistChipCard(
                            title = "Baru Ditambahkan",
                            subtitle = "${recentlyAddedTracks.size} lagu",
                            icon = Icons.Rounded.NewReleases,
                            enabled = recentlyAddedTracks.isNotEmpty(),
                            onClick = { onPlayTrackList(recentlyAddedTracks) },
                            testTag = "smart_recently_added_card"
                        )
                    }
                }
            }

            if (playlists.isEmpty()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LibraryMusic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Belum ada playlist kustom",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Ketuk tombol Buat Playlist di atas untuk menyusun daftar lagu favoritmu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistSummaryCard(
                        playlist = playlist,
                        onOpen = { onOpenPlaylist(playlist.id) },
                        onEdit = { editingPlaylist = playlist },
                        onDelete = { onDeletePlaylist(playlist.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        PlaylistEditorDialog(
            title = "Buat Playlist Baru",
            confirmLabel = "Buat",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreateDialog = false
            }
        )
    }

    editingPlaylist?.let { playlist ->
        PlaylistEditorDialog(
            title = "Ubah Playlist",
            initialName = playlist.name,
            initialDescription = playlist.description,
            confirmLabel = "Simpan",
            onDismiss = { editingPlaylist = null },
            onConfirm = { name, desc ->
                onUpdatePlaylist(playlist.id, name, desc)
                editingPlaylist = null
            }
        )
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SmartPlaylistChipCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    LiquidGlassCard(
        modifier = Modifier
            .width(156.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        tintColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        onClick = if (enabled) onClick else null
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(7.dp).size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlaylistSummaryCard(
    playlist: PlaylistSummary,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("playlist_card_${playlist.id}"),
        shape = RoundedCornerShape(20.dp),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KyoutifyAlbumArt(
                artworkUri = playlist.coverArtworkUri,
                contentDescription = "Sampul ${playlist.name}",
                size = 60.dp,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (playlist.description.isNotBlank()) {
                    Text(
                        text = playlist.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${playlist.trackCount} lagu • ${formatDuration(playlist.totalDurationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Opsi playlist ${playlist.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = SurfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text("Ubah nama & catatan") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Hapus playlist") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}
