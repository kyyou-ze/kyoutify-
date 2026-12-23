package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.model.EqualizerPreset
import com.example.model.OnlineTrack
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.example.model.formatDuration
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

private data class OnlineMoodStation(
    val title: String,
    val subtitle: String,
    val query: String,
    val badge: String,
    val colorSlot: Int
)

/**
 * Beranda editorial Liquid Glass Kyoutify yang kaya konten, terstruktur, dan selalu hidup
 * baik saat pustaka lokal sudah penuh maupun masih kosong.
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
    totalListeningMinutes: Long = 0L,
    totalListeningPlays: Int = 0,
    activeEqPreset: EqualizerPreset = EqualizerPreset.SOFT_NATURAL,
    daylistMix: DaylistMix? = null,
    onThisDayTracks: List<Track> = emptyList(),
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
    onExploreMoodQuery: (String) -> Unit = { onOpenExplore() },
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

    val preparedMixes = remember(allTracks, favoriteIds, playlists) {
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

    val onlineMoodStations = remember {
        listOf(
            OnlineMoodStation("Hits Terkini", "Lagu viral & rilis baru", "lagu indonesia viral terbaru", "TRENDING", 0),
            OnlineMoodStation("Pop Indonesia", "Pop terkini & sesi live", "pop indonesia hits", "ID", 1),
            OnlineMoodStation("J-Pop & Anime", "Lagu Jepang populer", "jpop", "JP", 2),
            OnlineMoodStation("Lo-Fi & Fokus", "Beat tenang belajar", "lofi", "CHILL", 0),
            OnlineMoodStation("Akustik Hangat", "Gitar & vokal intim", "acoustic", "WARM", 1),
            OnlineMoodStation("Klasik & Piano", "Instrumental elegan", "piano", "CLASSIC", 2),
            OnlineMoodStation("Musik Tidur", "Ambien lembut malam", "ambient", "SLEEP", 0)
        )
    }

    val newTracks = remember(allTracks) { allTracks.sortedByDescending { it.dateAdded }.take(5) }
    val greeting = remember { greetingOfDay() }
    val displayFirstName = remember(profileAlias, account) {
        profileAlias.trim().takeIf { it.isNotBlank() }?.substringBefore(' ')
            ?: account?.displayName?.substringBefore(' ')
    }
    val hiResCount = remember(allTracks) {
        allTracks.count { it.isHiRes || it.formatLabel in setOf("FLAC", "WAV", "ALAC") }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 8.dp,
            bottom = bottomContentPadding + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Editorial Hero Card + Acoustic Wave Mesh + Live Listening Pulse
        item {
            val primary = MaterialTheme.colorScheme.primary
            val secondary = MaterialTheme.colorScheme.secondary
            val tertiary = MaterialTheme.colorScheme.tertiary

            LiquidGlassCard(
                shape = RoundedCornerShape(28.dp),
                elevated = true,
                tintColor = primary
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Subtle layered harmonic wave illustration inside hero card
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                    ) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.24f), Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.18f),
                                radius = size.width * 0.52f
                            ),
                            radius = size.width * 0.52f,
                            center = Offset(size.width * 0.88f, size.height * 0.18f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tertiary.copy(alpha = 0.16f), Color.Transparent),
                                center = Offset(size.width * 0.14f, size.height * 0.92f),
                                radius = size.width * 0.45f
                            ),
                            radius = size.width * 0.45f,
                            center = Offset(size.width * 0.14f, size.height * 0.92f)
                        )
                        val wave = Path().apply {
                            val midY = size.height * 0.56f
                            moveTo(0f, midY)
                            cubicTo(
                                size.width * 0.28f, midY - 26.dp.toPx(),
                                size.width * 0.58f, midY + 24.dp.toPx(),
                                size.width, midY - 12.dp.toPx()
                            )
                        }
                        drawPath(
                            path = wave,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    primary.copy(alpha = 0.22f),
                                    secondary.copy(alpha = 0.18f),
                                    tertiary.copy(alpha = 0.22f)
                                )
                            ),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (account != null) "KYOUTIFY // PASPOR CLOUD" else "KYOUTIFY // RUANG DENGAR",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = primary
                                )
                                Text(
                                    text = displayFirstName?.let { "$greeting, $it" } ?: greeting,
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (isPlaying) {
                                        "Suasana sedang mengalir • Lab ${activeAudioLabPreset.displayName}"
                                    } else {
                                        "Ruang musik lossless & streaming lagu penuh tanpa batas."
                                    },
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

                        // Metric ribbon so the hero always feels informative & grounded
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroMetricChip(
                                label = "Koleksi",
                                value = "${allTracks.size}",
                                accent = primary,
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricChip(
                                label = "Putar",
                                value = "${totalListeningPlays}x",
                                accent = secondary,
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricChip(
                                label = "Menit",
                                value = "$totalListeningMinutes",
                                accent = tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricChip(
                                label = "Disukai",
                                value = "${favoriteIds.size}",
                                accent = primary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LiquidGlassButton(
                                onClick = onOpenLibrary,
                                prominent = false,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("nav_library")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (allTracks.isNotEmpty()) "Koleksi (${allTracks.size})" else "Buka Koleksi",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (allTracks.isNotEmpty()) {
                                LiquidGlassButton(
                                    onClick = { onPlayTrackList(allTracks) },
                                    prominent = true,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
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
                            } else {
                                LiquidGlassButton(
                                    onClick = onOpenExplore,
                                    prominent = true,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_explore_primary_button")
                                ) {
                                    Icon(
                                        imageVector = KyoutifyIcons.CloudFetch,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Putar Online",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Ruang Pintas Bento 2x2 — Selalu mengisi beranda dengan akses cepat fungsional
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle(
                    title = "Ruang Pintas",
                    subtitle = "Akses cepat ke fitur utama Kyoutify"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoShortcutCard(
                        title = "Jelajah Online",
                        subtitle = if (onlineTracks.isNotEmpty()) "${onlineTracks.size}+ lagu penuh siap putar" else "Streaming lagu penuh gratis",
                        badge = "STREAM",
                        icon = KyoutifyIcons.CloudFetch,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onOpenExplore,
                        modifier = Modifier.weight(1f)
                    )
                    BentoShortcutCard(
                        title = "Studio Audio",
                        subtitle = "EQ ${activeEqPreset.displayName} • ${activeAudioLabPreset.displayName}",
                        badge = "DSP PRO",
                        icon = Icons.Rounded.Tune,
                        accent = MaterialTheme.colorScheme.tertiary,
                        onClick = onOpenMixer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoShortcutCard(
                        title = "Playlist Kamu",
                        subtitle = if (playlists.isNotEmpty()) "${playlists.size} daftar putar tersimpan" else "Susun & impor M3U8",
                        badge = "KOLEKSI",
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenPlaylists,
                        modifier = Modifier.weight(1f)
                    )
                    BentoShortcutCard(
                        title = if (account != null) "Paspor Sonic" else "Pustaka Lokal",
                        subtitle = if (account != null) "Sinkron profil & Sonic Blend" else if (hiResCount > 0) "$hiResCount file Hi-Res tersedia" else "Pindai MP3 & FLAC perangkat",
                        badge = if (account != null) "CLOUD" else "OFFLINE",
                        icon = if (account != null) KyoutifyIcons.BlendOrbit else Icons.Rounded.LibraryMusic,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = if (account != null) onOpenProfile else onOpenLibrary,
                        modifier = Modifier.weight(1f)
                    )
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

        if (onThisDayTracks.isNotEmpty()) {
            item {
                LiquidGlassCard(
                    onClick = { onPlayTrackList(onThisDayTracks) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("on_this_day_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = KyoutifyIcons.TimerFocus,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Kenangan Hari Ini",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Putar semua",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        onThisDayTracks.take(3).forEach { track ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KyoutifyAlbumArt(
                                    artworkUri = track.artworkUri,
                                    contentDescription = track.title,
                                    size = 38.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Lab Suara Instan (Quick 1-Tap DSP Preset Row)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle(
                    title = "Lab Suara Instan",
                    subtitle = "Ubah karakter suara real-time dengan satu sentuhan",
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

        // 4. Stasiun Suasana Online (Selalu hadir & langsung mencari di katalog online saat diketuk)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle(
                    title = "Eksplorasi Suasana",
                    subtitle = "Pilih warna musik favorit untuk langsung streaming",
                    actionLabel = "Semua",
                    onAction = onOpenExplore
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(onlineMoodStations, key = { it.query }) { station ->
                        val accent = when (station.colorSlot) {
                            1 -> MaterialTheme.colorScheme.secondary
                            2 -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        MoodStationCard(
                            station = station,
                            accent = accent,
                            onClick = { onExploreMoodQuery(station.query) }
                        )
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

        // 5. Lagu Terkini & Katalog Penuh Online
        item {
            SectionTitle(
                title = "Lagu Terkini & Katalog Penuh",
                subtitle = "Hits terbaru, rilisan independen & arsip musik • putar penuh",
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
                    LiquidGlassCard(
                        shape = RoundedCornerShape(20.dp),
                        onClick = onReloadOnline,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = KyoutifyIcons.CloudFetch,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Muat Katalog Musik Online",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Ketuk untuk memuat lagu trending penuh sekarang.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(onlineTracks.take(10), key = { "card_${it.identifier}_${it.title}" }) { track ->
                                OnlineCard(
                                    track = track,
                                    isResolving = resolvingOnlineId == track.identifier,
                                    onClick = { onPlayOnline(track) }
                                )
                            }
                        }
                        if (allTracks.isEmpty() && onlineTracks.size > 3) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Pilihan Trending Cepat",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            onlineTracks.take(4).forEach { track ->
                                OnlineCompactRow(
                                    track = track,
                                    isResolving = resolvingOnlineId == track.identifier,
                                    onClick = { onPlayOnline(track) }
                                )
                            }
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
        } else {
            item {
                LiquidGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    tintColor = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenLibrary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tambahkan Koleksi Lokal",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pindai MP3/FLAC di perangkat untuk membuka Daylist Harian, Tag Mood, dan Statistik Rekapan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceElevated.copy(alpha = 0.62f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BentoShortcutCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        tintColor = accent,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.18f),
                    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = accent
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MoodStationCard(
    station: OnlineMoodStation,
    accent: Color,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        tintColor = accent,
        onClick = onClick,
        modifier = Modifier.width(152.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    )
                )
                .padding(13.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = station.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = station.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = station.subtitle,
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
private fun OnlineCompactRow(
    track: OnlineTrack,
    isResolving: Boolean,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(18.dp),
        onClick = if (!isResolving) onClick else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OnlineCoverThumbnail(
                artworkUrl = track.artworkUrl,
                contentDescription = "Sampul ${track.title}",
                size = 48.dp,
                cornerRadius = 12.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val durText = track.durationMs.takeIf { it > 0L }?.let { " • ${formatDuration(it)}" }.orEmpty()
                Text(
                    text = "${track.artist}$durText",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isResolving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Putar ${track.title}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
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
                    OnlineCoverThumbnail(
                        artworkUrl = track.artworkUrl,
                        contentDescription = "Sampul ${track.title}",
                        size = 126.dp,
                        cornerRadius = 14.dp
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
