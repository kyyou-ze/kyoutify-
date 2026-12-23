package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.PlaylistDetail
import com.example.model.Track
import com.example.model.formatDuration
import com.example.ui.components.KyoutifyAlbumArt
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.TrackListRow
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    detail: PlaylistDetail?,
    allLibraryTracks: List<Track>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    favoriteIds: Set<Long>,
    trackIdsWithLyrics: Set<Long>,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onShufflePlaylist: (List<Track>) -> Unit,
    onAddTrackToPlaylist: (Long) -> Unit,
    onRemoveTrackFromPlaylist: (Long) -> Unit,
    onMoveTrack: (fromIndex: Int, toIndex: Int) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToOtherPlaylist: (Track) -> Unit,
    onEditLyrics: (Track) -> Unit,
    onEditMetadata: (Track) -> Unit,
    onEditMoodTags: (Track) -> Unit = {},
    onAutoFetchMetadata: (Track) -> Unit = {},
    onStartRadio: (Track) -> Unit = {},
    onExportM3u8: (PlaylistDetail) -> Unit = {},
    onDownloadOffline: (PlaylistDetail) -> Unit = {},
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    var showAddTracksSheet by remember { mutableStateOf(false) }
    var reorderMode by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassIconButton(
                onClick = onBack,
                size = 48.dp,
                modifier = Modifier.testTag("playlist_detail_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = TextPrimary
                )
            }
            Text(
                text = detail?.name ?: "Playlist",
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (detail != null && detail.tracks.isNotEmpty()) {
                LiquidGlassPill(
                    selected = reorderMode,
                    onClick = { reorderMode = !reorderMode },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (reorderMode) MaterialTheme.colorScheme.primary else TextPrimary
                        )
                        Text(
                            text = if (reorderMode) "Selesai" else "Urutkan",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (detail == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Playlist tidak ditemukan", style = MaterialTheme.typography.bodyLarge)
            }
            return
        }

        Spacer(modifier = Modifier.height(10.dp))

        LiquidGlassCard(
            shape = RoundedCornerShape(24.dp),
            elevated = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val totalDurationMs = remember(detail.tracks) {
                            detail.tracks.sumOf { it.durationMs }
                        }
                        Text(
                            text = "${detail.tracks.size} lagu • ${formatDuration(totalDurationMs)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (detail.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = detail.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (detail.tracks.any { it.isOnline }) {
                            LiquidGlassPill(
                                selected = false,
                                onClick = { onDownloadOffline(detail) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("download_playlist_offline_button")
                            ) {
                                Text(
                                    text = "Unduh Offline",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                        if (detail.tracks.isNotEmpty()) {
                            LiquidGlassPill(
                                selected = false,
                                onClick = { onExportM3u8(detail) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("export_m3u8_button")
                            ) {
                                Text(
                                    text = "Ekspor .m3u8",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassButton(
                        onClick = {
                            detail.tracks.firstOrNull()?.let { onPlayTrack(it, detail.tracks) }
                        },
                        enabled = detail.tracks.isNotEmpty(),
                        prominent = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("playlist_play_all")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Putar", maxLines = 1)
                    }
                    LiquidGlassButton(
                        onClick = { onShufflePlaylist(detail.tracks) },
                        enabled = detail.tracks.isNotEmpty(),
                        prominent = false,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("playlist_shuffle")
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Acak", maxLines = 1)
                    }
                    LiquidGlassButton(
                        onClick = { showAddTracksSheet = true },
                        prominent = false,
                        modifier = Modifier.testTag("playlist_add_songs")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Lagu", maxLines = 1)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (detail.tracks.isEmpty()) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Playlist masih kosong",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Ketuk \"+ Lagu\" untuk menambahkan koleksi lagu favoritmu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = bottomContentPadding + 20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(detail.tracks, key = { _, t -> t.id }) { index, track ->
                    if (reorderMode) {
                        LiquidGlassCard(
                            shape = RoundedCornerShape(20.dp),
                            onClick = { onPlayTrack(track, detail.tracks) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KyoutifyAlbumArt(
                                    artworkUri = track.artworkUri,
                                    contentDescription = "Sampul ${track.title}",
                                    size = 46.dp,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = track.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (index > 0) {
                                        LiquidGlassIconButton(
                                            onClick = { onMoveTrack(index, index - 1) },
                                            size = 48.dp
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = "Naikkan urutan",
                                                modifier = Modifier.size(18.dp),
                                                tint = TextPrimary
                                            )
                                        }
                                    }
                                    if (index < detail.tracks.lastIndex) {
                                        LiquidGlassIconButton(
                                            onClick = { onMoveTrack(index, index + 1) },
                                            size = 48.dp
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDownward,
                                                contentDescription = "Turunkan urutan",
                                                modifier = Modifier.size(18.dp),
                                                tint = TextPrimary
                                            )
                                        }
                                    }
                                    LiquidGlassIconButton(
                                        onClick = { onRemoveTrackFromPlaylist(track.id) },
                                        size = 48.dp,
                                        tintColor = MaterialTheme.colorScheme.error
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Hapus dari playlist",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        TrackListRow(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying,
                            isFavorite = track.id in favoriteIds,
                            hasLyrics = track.id in trackIdsWithLyrics,
                            onClick = { onPlayTrack(track, detail.tracks) },
                            onToggleFavorite = { onToggleFavorite(track.id) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToPlaylist = { onAddToOtherPlaylist(track) },
                            onEditLyrics = { onEditLyrics(track) },
                            onEditMetadata = { onEditMetadata(track) },
                            onEditMoodTags = { onEditMoodTags(track) },
                            onAutoFetchMetadata = { onAutoFetchMetadata(track) },
                            onStartRadio = { onStartRadio(track) }
                        )
                    }
                }
            }
        }
    }

    if (showAddTracksSheet && detail != null) {
        val existingIds = remember(detail.tracks) { detail.tracks.map { it.id }.toSet() }
        val candidates = remember(allLibraryTracks, existingIds) {
            allLibraryTracks.filterNot { it.id in existingIds }
        }
        ModalBottomSheet(
            onDismissRequest = { showAddTracksSheet = false },
            containerColor = SurfaceElevated.copy(alpha = 0.96f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Pilih Lagu untuk Ditambahkan",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (candidates.isEmpty()) {
                    Text(
                        text = "Semua lagu di koleksi sudah ada dalam playlist ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(candidates, key = { _, t -> t.id }) { _, track ->
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                onClick = { onAddTrackToPlaylist(track.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    KyoutifyAlbumArt(
                                        artworkUri = track.artworkUri,
                                        contentDescription = null,
                                        size = 42.dp,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${track.artist} • ${formatDuration(track.durationMs)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Tambahkan",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
