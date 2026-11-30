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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.auth.GoogleAccount
import com.example.model.OnlineTrack
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.example.ui.components.KyoutifyAlbumArt
import com.example.ui.components.KyoutifyIcons
import com.example.ui.theme.SoftOutlineVariant
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import java.util.Calendar

private enum class SpotlightMode(val label: String) {
    RECENT("Dengar lagi"),
    POPULAR("Terpopuler"),
    FAVORITES("Disukai")
}

/**
 * Beranda bergaya katalog musik: sapaan personal, deretan kartu horizontal,
 * akses cepat, dan rekomendasi lagu online.
 */
@Composable
fun HomeScreen(
    allTracks: List<Track>,
    playlists: List<PlaylistSummary>,
    recentlyPlayed: List<Track>,
    mostPlayed: List<Track>,
    favoriteIds: Set<Long>,
    onlineTracks: List<OnlineTrack>,
    isLoadingOnline: Boolean,
    onlineError: String?,
    account: GoogleAccount?,
    currentTrackId: Long?,
    isPlaying: Boolean,
    onPlayTrack: (Track) -> Unit,
    onPlayTrackList: (List<Track>) -> Unit,
    onPlayOnline: (OnlineTrack) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenExplore: () -> Unit,
    onReloadOnline: () -> Unit,
    onAccountClick: () -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    var selectedSpotlight by remember { mutableStateOf(SpotlightMode.RECENT) }

    val spotlightTracks = remember(allTracks, recentlyPlayed, mostPlayed, favoriteIds, selectedSpotlight) {
        when (selectedSpotlight) {
            SpotlightMode.RECENT -> recentlyPlayed.ifEmpty {
                allTracks.sortedByDescending { it.lastPlayedAt }.take(12)
            }
            SpotlightMode.POPULAR -> mostPlayed.ifEmpty {
                allTracks.sortedByDescending { it.playCount }.take(12)
            }
            SpotlightMode.FAVORITES -> allTracks.filter { it.id in favoriteIds }
        }.take(14)
    }
    val newTracks = remember(allTracks) { allTracks.sortedByDescending { it.dateAdded }.take(5) }
    val greeting = remember { greetingOfDay() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 8.dp,
            bottom = bottomContentPadding + 88.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f),
                border = BorderStroke(0.5.dp, SoftOutlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    androidx.compose.ui.graphics.Color.Transparent
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = account?.displayName?.substringBefore(' ')?.let { "$greeting, $it" }
                                    ?: greeting,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Cerita baik dimulai dari satu lagu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        AccountAvatar(
                            account = account,
                            onClick = onAccountClick
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpotlightMode.entries.forEach { mode ->
                    val selected = mode == selectedSpotlight
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary else SurfaceCard,
                        border = BorderStroke(0.5.dp, SoftOutlineVariant),
                        modifier = Modifier.clickable { selectedSpotlight = mode }
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (spotlightTracks.isNotEmpty()) {
            item {
                SectionTitle(
                    title = selectedSpotlight.label,
                    subtitle = "Lagu dari koleksi Kyoutify kamu",
                    actionLabel = "Koleksi",
                    onAction = onOpenLibrary
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(spotlightTracks, key = { it.id }) { track ->
                        SpotlightTrackCard(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying,
                            onClick = { onPlayTrack(track) }
                        )
                    }
                }
            }
        }

        item {
            SectionTitle(
                title = "Dibuat untukmu",
                subtitle = "Campuran dari playlist dan mood harian",
                actionLabel = "Playlist",
                onAction = onOpenPlaylists
            )
        }
        item {
            val mixes = listOf(
                "Fokus" to "Hujan • Fokus • Larut Malam",
                "Santai" to "Santai • Nostalgia",
                "Semangat" to "Semangat • Pagi"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(playlists.take(6)) { playlist ->
                    MixCard(
                        title = playlist.name,
                        subtitle = "${playlist.trackCount} lagu",
                        artworkUri = playlist.coverArtworkUri,
                        tintIndex = playlist.id,
                        onClick = { onOpenPlaylist(playlist.id) }
                    )
                }
                mixes.forEachIndexed { index, mix ->
                    val tracks = allTracks.filter { track ->
                        mix.second.split(" • ").any { tag -> tag in track.moodTags }
                    }
                    if (tracks.isNotEmpty()) {
                        item {
                            MixCard(
                                title = mix.first,
                                subtitle = "${tracks.size} lagu untuk mood ini",
                                artworkUri = tracks.firstOrNull { it.artworkUri != null }?.artworkUri,
                                tintIndex = index + 20L,
                                onClick = { onPlayTrackList(tracks) }
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionTitle(
                title = "Lagu dari Internet",
                subtitle = "Internet Archive • tanpa API key & tanpa kuota harian",
                actionLabel = "Jelajahi",
                onAction = onOpenExplore
            )
        }
        item {
            when {
                isLoadingOnline && onlineTracks.isEmpty() -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Memuat katalog lagu online…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                onlineError != null && onlineTracks.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = onlineError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        OutlinedButton(onClick = onReloadOnline) {
                            Text("Coba lagi")
                        }
                    }
                }
                onlineTracks.isEmpty() -> {
                    Text(
                        text = "Belum ada lagu online. Buka Jelajahi untuk memuat katalog.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(onlineTracks.take(10), key = { it.identifier + it.title }) { track ->
                            OnlineCard(track = track, onClick = { onPlayOnline(track) })
                        }
                    }
                }
            }
        }

        item {
            SectionTitle(title = "Akses cepat", subtitle = "Semua sudut Kyoutify dalam satu ketukan")
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAccessRow(
                    first = QuickTile("Koleksi", "Lagu di perangkat", Icons.Rounded.History, onOpenLibrary),
                    second = QuickTile("Playlist", "Susunan favoritmu", Icons.Rounded.Favorite, onOpenPlaylists)
                )
                QuickAccessRow(
                    first = QuickTile("Jelajahi", "Lagu online gratis", KyoutifyIcons.CloudFetch, onOpenExplore),
                    second = QuickTile("Mixer & EQ", "Atur suara sesuai selera", Icons.Rounded.Equalizer, onOpenMixer)
                )
            }
        }

        if (newTracks.isNotEmpty()) {
            item {
                SectionTitle(title = "Baru ditambahkan", subtitle = "Segar dari koleksimu")
            }
            items(newTracks, key = { it.id }) { track ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayTrack(track) },
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard.copy(alpha = 0.8f),
                    border = BorderStroke(0.5.dp, SoftOutlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KyoutifyAlbumArt(
                            artworkUri = track.artworkUri,
                            contentDescription = "Sampul ${track.title}",
                            size = 44.dp,
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (track.id == currentTrackId) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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

@Composable
private fun AccountAvatar(account: GoogleAccount?, onClick: () -> Unit) {
    val context = LocalContext.current
    val fallback = painterResource(id = R.drawable.ic_kyoutify_foreground)
    Surface(
        shape = CircleShape,
        color = SurfaceElevated,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .size(52.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (account?.photoUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(account.photoUrl).crossfade(true).build(),
                    contentDescription = "Foto profil ${account.displayName}",
                    placeholder = fallback,
                    error = fallback,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Akun Google",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onAction)
            )
        }
    }
}

@Composable
private fun SpotlightTrackCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.width(132.dp).clickable(onClick = onClick)) {
        Box {
            KyoutifyAlbumArt(
                artworkUri = track.artworkUri,
                contentDescription = "Sampul ${track.title}",
                size = 132.dp,
                shape = RoundedCornerShape(18.dp)
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Putar ${track.title}",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = if (isCurrent && isPlaying) "Sedang diputar" else track.artist,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MixCard(
    title: String,
    subtitle: String,
    artworkUri: String?,
    tintIndex: Long,
    onClick: () -> Unit
) {
    val palettes = listOf(
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
    )
    val colors = palettes[(tintIndex.coerceAtLeast(0) % palettes.size.toLong()).toInt()]
    Surface(
        modifier = Modifier
            .size(width = 168.dp, height = 202.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = colors.first.copy(alpha = 0.85f),
        border = BorderStroke(0.5.dp, SoftOutlineVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.first, SurfaceCard)))
                .padding(14.dp)
        ) {
            KyoutifyAlbumArt(
                artworkUri = artworkUri,
                contentDescription = null,
                size = 96.dp,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.align(Alignment.TopCenter)
            )
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OnlineCard(track: OnlineTrack, onClick: () -> Unit) {
    val context = LocalContext.current
    val fallback = painterResource(id = R.drawable.img_default_album_art)
    Column(modifier = Modifier.width(132.dp).clickable(onClick = onClick)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfaceElevated,
            border = BorderStroke(0.5.dp, SoftOutlineVariant)
        ) {
            Box {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(track.artworkUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Sampul ${track.title}",
                    placeholder = fallback,
                    error = fallback,
                    fallback = fallback,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(132.dp).clip(RoundedCornerShape(18.dp))
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Putar ${track.title}",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

data class QuickTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun QuickAccessRow(first: QuickTile, second: QuickTile) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuickAccessTile(tile = first, modifier = Modifier.weight(1f))
        QuickAccessTile(tile = second, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun QuickAccessTile(tile: QuickTile, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .height(86.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = tile.onClick),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(0.5.dp, SoftOutlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = tile.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun greetingOfDay(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..17 -> "Selamat sore"
    else -> "Selamat malam"
}
