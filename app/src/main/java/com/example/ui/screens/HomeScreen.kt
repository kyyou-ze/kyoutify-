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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.auth.GoogleAccount
import com.example.data.repository.DaylistMix
import com.example.model.AudioLabPreset
import com.example.model.OnlineTrack
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.example.ui.components.KyoutifyAlbumArt
import com.example.ui.components.KyoutifyIcons
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SoftOutlineVariant
import com.example.ui.theme.SurfaceElevated
import java.util.Calendar

private enum class SpotlightMode(val label: String) {
    RECENT("Dengar lagi"),
    POPULAR("Terpopuler"),
    FAVORITES("Disukai")
}

private data class PreparedMix(
    val key: String,
    val title: String,
    val subtitle: String,
    val artworkUri: String?,
    val tintIndex: Long,
    val tracks: List<Track>
)

/**
 * Beranda Liquid Glass Kyoutify: hero kaca transparan dengan akses Paspor Sonic & Sonic Blend,
 * Lab Suara Instan 1-ketuk, Daylist adaptif, sorotan lokal, dan katalog online Internet Archive.
 */
@Composable
fun HomeScreen(
    allTracks: List<Track>,
    playlists: List<PlaylistSummary>,
    recentlyPlayed: List<Track>,
    mostPlayed: List<Track>,
    favoriteIds: Set<Long>,
    onlineTracks: List<OnlineTrack>,
    resolvingOnlineId: String?,
    isLoadingOnline: Boolean,
    onlineError: String?,
    account: GoogleAccount?,
    profileAlias: String,
    currentTrackId: Long?,
    isPlaying: Boolean,
    daylistMix: DaylistMix? = null,
    activeAudioLabPreset: AudioLabPreset = AudioLabPreset.NORMAL,
    onSelectAudioLabPreset: (AudioLabPreset) -> Unit = {},
    onPlayTrack: (Track) -> Unit,
    onPlayTrackList: (List<Track>) -> Unit,
    onPlayOnline: (OnlineTrack) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenExplore: () -> Unit,
    onReloadOnline: () -> Unit,
    onOpenProfile: () -> Unit,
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

    val preparedMixes = remember(allTracks, favoriteIds) {
        val moodSpecs = listOf(
            "Fokus" to setOf("Hujan", "Fokus", "Larut Malam"),
            "Santai" to setOf("Santai", "Nostalgia"),
            "Semangat" to setOf("Semangat", "Pagi")
        )
        val moodMixes = moodSpecs.mapIndexedNotNull { index, (title, tags) ->
            val matched = allTracks.filter { track -> track.moodTags.any { it in tags } }
            if (matched.isEmpty()) null
            else PreparedMix(
                key = "mood_$title",
                title = title,
                subtitle = "${matched.size} lagu suasana",
                artworkUri = matched.firstOrNull { it.artworkUri != null }?.artworkUri,
                tintIndex = index + 20L,
                tracks = matched
            )
        }
        if (moodMixes.isNotEmpty() || playlists.isNotEmpty()) {
            moodMixes
        } else {
            buildList {
                val favTracks = allTracks.filter { it.id in favoriteIds }
                if (favTracks.isNotEmpty()) {
                    add(
                        PreparedMix(
                            key = "auto_fav",
                            title = "Lagu Pilihanmu",
                            subtitle = "${favTracks.size} lagu favorit",
                            artworkUri = favTracks.firstOrNull { it.artworkUri != null }?.artworkUri,
                            tintIndex = 1L,
                            tracks = favTracks
                        )
                    )
                }
                val hiResTracks = allTracks.filter { it.isHiRes || it.formatLabel in setOf("FLAC", "WAV", "ALAC") }
                if (hiResTracks.isNotEmpty()) {
                    add(
                        PreparedMix(
                            key = "auto_hires",
                            title = "Koleksi Hi-Res",
                            subtitle = "${hiResTracks.size} trek audio detail",
                            artworkUri = hiResTracks.firstOrNull { it.artworkUri != null }?.artworkUri,
                            tintIndex = 2L,
                            tracks = hiResTracks
                        )
                    )
                }
                if (allTracks.isNotEmpty()) {
                    add(
                        PreparedMix(
                            key = "auto_shuffle",
                            title = "Mix Harian",
                            subtitle = "${allTracks.size} lagu di perangkat",
                            artworkUri = allTracks.firstOrNull { it.artworkUri != null }?.artworkUri,
                            tintIndex = 3L,
                            tracks = allTracks
                        )
                    )
                }
            }
        }
    }

    val newTracks = remember(allTracks) { allTracks.sortedByDescending { it.dateAdded }.take(5) }
    val greeting = remember { greetingOfDay() }
    val displayFirstName = remember(profileAlias, account) {
        profileAlias.trim().takeIf { it.isNotBlank() }?.substringBefore(' ')
            ?: account?.displayName?.substringBefore(' ')
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 8.dp,
            bottom = bottomContentPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Liquid Glass Hero Header + Paspor Sonic entry
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                elevated = true,
                tintColor = MaterialTheme.colorScheme.primary
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (account != null) "KYOUTIFY // PASPOR CLOUD" else "KYOUTIFY // RUANG DENGAR",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = displayFirstName?.let { "$greeting, $it" } ?: greeting,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Cerita baik dimulai dari satu lagu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        AccountAvatar(
                            account = account,
                            alias = profileAlias,
                            onClick = onOpenProfile
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (allTracks.isNotEmpty()) {
                            LiquidGlassButton(
                                onClick = { onPlayTrackList(allTracks) },
                                prominent = true,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Putar Acak",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        LiquidGlassPill(
                            selected = true,
                            onClick = onOpenProfile,
                            accentColor = MaterialTheme.colorScheme.primary,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("home_paspor_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = KyoutifyIcons.BlendOrbit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (allTracks.isEmpty()) "Paspor & Sonic Blend" else "Paspor",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (daylistMix != null && daylistMix.tracks.isNotEmpty()) {
            item {
                DaylistBannerCard(
                    daylist = daylistMix,
                    onPlay = { onPlayTrackList(daylistMix.tracks) }
                )
            }
        }

        // Lab Suara Instan (Quick 1-Tap DSP Preset Row)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle(
                    title = "Lab Suara Instan",
                    subtitle = "Ubah nuansa audio real-time dengan satu sentuhan",
                    actionLabel = "Studio",
                    onAction = onOpenMixer
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    val presets = AudioLabPreset.entries.filter { it != AudioLabPreset.CUSTOM }
                    items(presets, key = { it.name }) { preset ->
                        val selected = activeAudioLabPreset == preset
                        val icon = when (preset) {
                            AudioLabPreset.NORMAL -> Icons.Rounded.GraphicEq
                            AudioLabPreset.SLOWED_REVERB -> Icons.Rounded.AutoAwesome
                            AudioLabPreset.SPATIAL_8D -> KyoutifyIcons.SpatialWave
                            AudioLabPreset.VINYL_WARMTH -> KyoutifyIcons.VinylLab
                            AudioLabPreset.NIGHTCORE -> Icons.Rounded.Speed
                            AudioLabPreset.CUSTOM -> Icons.Rounded.GraphicEq
                        }
                        LiquidGlassPill(
                            selected = selected,
                            onClick = { onSelectAudioLabPreset(preset) },
                            accentColor = if (preset == AudioLabPreset.SLOWED_REVERB) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.testTag("home_lab_pill_${preset.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (spotlightTracks.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(
                        title = "Sorotan Pilihan",
                        subtitle = "Koleksi yang paling sering menemanimu",
                        actionLabel = "Koleksi",
                        onAction = onOpenLibrary
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(SpotlightMode.entries, key = { it.name }) { mode ->
                            val selected = mode == selectedSpotlight
                            LiquidGlassPill(
                                selected = selected,
                                onClick = { selectedSpotlight = mode }
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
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

        if (playlists.isNotEmpty() || preparedMixes.isNotEmpty()) {
            item {
                SectionTitle(
                    title = "Dibuat untukmu",
                    subtitle = "Campuran dari playlist dan mood harian",
                    actionLabel = "Playlist",
                    onAction = onOpenPlaylists
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(playlists.take(6), key = { "pl_${it.id}" }) { playlist ->
                        MixCard(
                            title = playlist.name,
                            subtitle = "${playlist.trackCount} lagu",
                            artworkUri = playlist.coverArtworkUri,
                            tintIndex = playlist.id,
                            onClick = { onOpenPlaylist(playlist.id) }
                        )
                    }
                    items(preparedMixes, key = { it.key }) { mix ->
                        MixCard(
                            title = mix.title,
                            subtitle = mix.subtitle,
                            artworkUri = mix.artworkUri,
                            tintIndex = mix.tintIndex,
                            onClick = { onPlayTrackList(mix.tracks) }
                        )
                    }
                }
            }
        }

        item {
            SectionTitle(
                title = "Lagu dari Internet",
                subtitle = "Internet Archive • streaming gratis bebas kuota",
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
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = onlineError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        LiquidGlassButton(
                            onClick = onReloadOnline,
                            prominent = false
                        ) {
                            Text("Coba lagi")
                        }
                    }
                }
                onlineTracks.isEmpty() -> {
                    Text(
                        text = "Belum ada lagu online. Buka Online untuk memuat katalog.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(onlineTracks.take(10), key = { it.identifier + it.title }) { track ->
                            OnlineCard(
                                track = track,
                                isResolving = resolvingOnlineId == track.identifier,
                                onClick = { onPlayOnline(track) }
                            )
                        }
                    }
                }
            }
        }

        if (newTracks.isNotEmpty()) {
            item {
                SectionTitle(title = "Baru ditambahkan", subtitle = "Segar dari koleksimu")
            }
            items(newTracks, key = { it.id }) { track ->
                LiquidGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    onClick = { onPlayTrack(track) },
                    modifier = Modifier.fillMaxWidth()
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
private fun AccountAvatar(
    account: GoogleAccount?,
    alias: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val fallback = painterResource(id = R.drawable.ic_kyoutify_emblem)
    Surface(
        shape = CircleShape,
        color = SurfaceElevated.copy(alpha = 0.72f),
        border = BorderStroke(
            1.4.dp,
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.5f), MaterialTheme.colorScheme.primary)
            )
        ),
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("home_profile_avatar_button")
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                account?.photoUrl != null -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(account.photoUrl).crossfade(true).build(),
                        contentDescription = "Buka Profil ${account.displayName}",
                        placeholder = fallback,
                        error = fallback,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(54.dp).clip(CircleShape)
                    )
                }
                alias.isNotBlank() -> {
                    Text(
                        text = alias.trim().take(2).uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = "Buka Profil Pendengar",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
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
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 10.dp)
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
    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        onClick = onClick,
        modifier = Modifier.width(142.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box {
                KyoutifyAlbumArt(
                    artworkUri = track.artworkUri,
                    contentDescription = "Sampul ${track.title}",
                    size = 126.dp,
                    shape = RoundedCornerShape(14.dp)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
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
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary
    )
    val accent = palettes[(tintIndex.coerceAtLeast(0) % palettes.size.toLong()).toInt()]
    LiquidGlassCard(
        modifier = Modifier.width(164.dp),
        shape = RoundedCornerShape(22.dp),
        tintColor = accent,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KyoutifyAlbumArt(
                artworkUri = artworkUri,
                contentDescription = null,
                size = 112.dp,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OnlineCard(
    track: OnlineTrack,
    isResolving: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val fallback = painterResource(id = R.drawable.img_default_album_art)
    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.width(142.dp),
        onClick = if (!isResolving) onClick else null
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceElevated,
                border = BorderStroke(
                    if (isResolving) 1.5.dp else 0.5.dp,
                    if (isResolving) MaterialTheme.colorScheme.primary else SoftOutlineVariant
                )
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
                        modifier = Modifier.size(126.dp).clip(RoundedCornerShape(14.dp))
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
                            if (isResolving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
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
                text = if (isResolving) "Menyiapkan stream…" else track.artist,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isResolving) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}



private fun greetingOfDay(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..17 -> "Selamat sore"
    else -> "Selamat malam"
}

@Composable
private fun DaylistBannerCard(
    daylist: DaylistMix,
    onPlay: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_daylist_card"),
        shape = RoundedCornerShape(24.dp),
        tintColor = MaterialTheme.colorScheme.secondary,
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KyoutifyAlbumArt(
                artworkUri = daylist.tracks.firstOrNull { it.artworkUri != null }?.artworkUri,
                contentDescription = "Sampul ${daylist.title}",
                size = 64.dp,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DAYLIST • ${daylist.timeTag}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = daylist.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = daylist.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Putar ${daylist.title}",
                        tint = MaterialTheme.colorScheme.onSecondary
                    )
                }
            }
        }
    }
}
