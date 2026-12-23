package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.repository.OnlineSort
import com.example.model.OnlineTrack
import com.example.model.formatDuration
import com.example.ui.components.KyoutifyAlbumArt
import com.example.ui.components.LiquidGlassBox
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTextField
import com.example.ui.theme.TextPrimary

/** Halaman katalog lagu online dengan pencarian real-time, sampul tahan error, dan antrean putar berurutan. */
@Composable
fun OnlineMusicScreen(
    tracks: List<OnlineTrack>,
    total: Int,
    query: String,
    sort: OnlineSort,
    isLoading: Boolean,
    resolvingOnlineId: String?,
    downloadingOnlineId: String? = null,
    onDownload: (OnlineTrack) -> Unit = {},
    currentTrackTitle: String?,
    isPlaying: Boolean,
    error: String?,
    hasMore: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSearchTerm: (String) -> Unit,
    onSelectSort: (OnlineSort) -> Unit,
    onLoadMore: () -> Unit,
    onPlay: (OnlineTrack) -> Unit,
    onPlayCollection: (OnlineTrack) -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissKeyboard = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 8.dp,
            bottom = bottomContentPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Jelajahi Lagu",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Cari lagu terkini, artis, penerbit/label, maupun pencipta lagu secara penuh tanpa batas 30 detik.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Cari judul, artis, penerbit/label, atau pencipta…") },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    onQueryChange("")
                                    onSearchTerm("")
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            dismissKeyboard()
                            onSearch()
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("online_search_field")
                )

                LiquidGlassIconButton(
                    onClick = {
                        dismissKeyboard()
                        onSearch()
                    },
                    size = 52.dp,
                    shape = RoundedCornerShape(18.dp),
                    active = true,
                    modifier = Modifier.testTag("online_search_submit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Cari lagu online",
                        tint = TextPrimary
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OnlineSort.entries.forEach { option ->
                    val selected = option == sort
                    val label = when (option) {
                        OnlineSort.RELEVANT -> "Relevan"
                        OnlineSort.POPULAR -> "Populer"
                        OnlineSort.TERBARU -> "Terbaru"
                    }
                    LiquidGlassPill(
                        selected = selected,
                        onClick = { onSelectSort(option) }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.primary else TextPrimary
                        )
                    }
                }
            }
        }

        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    listOf("Hits Terkini", "Bernadya", "Tulus", "Laleilmanino", "YOASOBI", "Musica Studios", "Lo-Fi", "Piano")
                ) { suggestion ->
                    val targetQuery = if (suggestion == "Hits Terkini") "lagu indonesia viral terbaru" else suggestion
                    val selected = query.equals(targetQuery, ignoreCase = true) ||
                        query.equals(suggestion, ignoreCase = true)
                    LiquidGlassPill(
                        selected = selected,
                        onClick = {
                            dismissKeyboard()
                            onSearchTerm(targetQuery)
                        }
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = when {
                        isLoading && query.isNotBlank() -> "Mencari \"$query\"…"
                        isLoading -> "Memuat katalog…"
                        tracks.isNotEmpty() && total > tracks.size -> "$total lagu ditemukan • ${tracks.size} ditampilkan"
                        tracks.isNotEmpty() -> "${tracks.size} lagu ditemukan"
                        query.isNotBlank() -> "Tidak ada hasil cocok untuk \"$query\""
                        else -> "Belum ada hasil"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else if (tracks.size > 1) {
                    LiquidGlassPill(
                        selected = true,
                        enabled = resolvingOnlineId == null,
                        onClick = {
                            dismissKeyboard()
                            onPlayCollection(tracks.first())
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("online_play_all_results_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Putar Semua",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (error != null && tracks.isEmpty()) {
            item {
                LiquidGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        LiquidGlassButton(onClick = onSearch) {
                            Text("Coba lagi")
                        }
                    }
                }
            }
        }

        items(tracks, key = { it.identifier + it.title }) { track ->
            val isResolving = resolvingOnlineId == track.identifier
            val isDownloading = downloadingOnlineId == track.identifier
            val isActiveTrack = currentTrackTitle != null &&
                currentTrackTitle.equals(track.title, ignoreCase = true)

            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                tintColor = if (isResolving || isActiveTrack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                elevated = isResolving || isActiveTrack,
                onClick = if (resolvingOnlineId == null) {
                    {
                        dismissKeyboard()
                        onPlay(track)
                    }
                } else null
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OnlineCoverThumbnail(
                        artworkUrl = track.artworkUrl,
                        contentDescription = "Sampul ${track.title}",
                        size = 64.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isActiveTrack) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                isResolving -> "Menyiapkan stream audio…"
                                isActiveTrack && isPlaying -> "Sedang diputar • ${track.artist}"
                                else -> track.artist
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isResolving || isActiveTrack) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val metaLine = buildList {
                            val pub = track.publisher?.trim()
                            if (!pub.isNullOrBlank() && !pub.equals(track.artist, ignoreCase = true)) {
                                add("Penerbit: $pub")
                            }
                            if (track.durationMs > 0L) add(formatDuration(track.durationMs))
                            if (track.sourceLabel.isNotBlank()) add(track.sourceLabel)
                        }.joinToString(" • ")
                        if (metaLine.isNotBlank()) {
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LiquidGlassPill(
                            selected = false,
                            enabled = resolvingOnlineId == null,
                            onClick = {
                                dismissKeyboard()
                                onPlayCollection(track)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Putar Berurutan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = { if (!isDownloading) onDownload(track) },
                        enabled = !isDownloading && resolvingOnlineId == null,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("download_online_${track.identifier}")
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_download),
                                contentDescription = "Unduh ${track.title}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    LiquidGlassBox(
                        shape = CircleShape,
                        tintColor = MaterialTheme.colorScheme.primary,
                        elevated = true,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isResolving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Putar ${track.title}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            when {
                isLoading && tracks.isEmpty() -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Memuat lagu…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                hasMore -> {
                    LiquidGlassButton(
                        onClick = onLoadMore,
                        enabled = !isLoading,
                        prominent = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isLoading) "Memuat…" else "Muat lebih banyak", color = TextPrimary)
                    }
                }
                tracks.isNotEmpty() -> {
                    Text(
                        text = "Semua hasil sudah ditampilkan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
internal fun OnlineCoverThumbnail(
    artworkUrl: String?,
    contentDescription: String,
    size: Dp,
    cornerRadius: Dp = 12.dp
) {
    val context = LocalContext.current
    val fallback = painterResource(id = R.drawable.img_default_album_art)
    var imageBroken by remember(artworkUrl) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
    ) {
        KyoutifyAlbumArt(
            artworkUri = null,
            contentDescription = null,
            size = size,
            shape = RoundedCornerShape(cornerRadius)
        )
        if (!artworkUrl.isNullOrBlank() && !imageBroken) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                placeholder = fallback,
                error = fallback,
                fallback = fallback,
                onError = { imageBroken = true },
                onSuccess = { state ->
                    val intrinsic = state.painter.intrinsicSize
                    if (intrinsic.width in 0f..4f || intrinsic.height in 0f..4f) {
                        imageBroken = true
                    }
                },
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(cornerRadius))
            )
        }
    }
}
