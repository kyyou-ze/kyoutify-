package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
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
import com.example.ui.components.LiquidGlassBox
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTextField
import com.example.ui.theme.TextPrimary

/** Halaman katalog lagu online Internet Archive dengan pencarian lancar, loading feedback, dan target sentuh >=48dp. */
@Composable
fun OnlineMusicScreen(
    tracks: List<OnlineTrack>,
    total: Int,
    query: String,
    sort: OnlineSort,
    isLoading: Boolean,
    resolvingOnlineId: String?,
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
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val fallback = painterResource(id = R.drawable.img_default_album_art)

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
                        text = "Katalog terbuka Internet Archive — bebas streaming tanpa API key atau kuota harian.",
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
                    placeholder = { Text("Cari judul lagu, artis, atau genre…") },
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
                            focusManager.clearFocus()
                            onSearch()
                        }
                    ),
                    modifier = Modifier.weight(1f)
                )

                LiquidGlassIconButton(
                    onClick = {
                        focusManager.clearFocus()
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
                items(listOf("Lo-Fi", "Jazz", "Ambient", "Klasik", "Folk", "Piano")) { suggestion ->
                    val selected = query.equals(suggestion, ignoreCase = true)
                    LiquidGlassPill(
                        selected = selected,
                        onClick = {
                            focusManager.clearFocus()
                            onQueryChange(suggestion)
                            onSearchTerm(suggestion)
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (total > 0) "$total lagu ditemukan • ${tracks.size} ditampilkan"
                    else if (isLoading) "Memuat katalog…" else "Belum ada hasil",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (isLoading && tracks.isNotEmpty()) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp))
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
            val isActiveTrack = currentTrackTitle != null &&
                currentTrackTitle.equals(track.title, ignoreCase = true)

            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                tintColor = if (isResolving || isActiveTrack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                elevated = isResolving || isActiveTrack,
                onClick = if (resolvingOnlineId == null) {
                    { onPlay(track) }
                } else null
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(track.artworkUrl).crossfade(true).build(),
                        contentDescription = "Sampul ${track.title}",
                        placeholder = fallback,
                        error = fallback,
                        fallback = fallback,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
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
                        if (track.durationMs > 0L) {
                            Text(
                                text = formatDuration(track.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LiquidGlassPill(
                            selected = false,
                            enabled = resolvingOnlineId == null,
                            onClick = { onPlayCollection(track) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Putar semua dari item",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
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
