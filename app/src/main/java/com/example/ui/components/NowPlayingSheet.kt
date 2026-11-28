package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.example.model.LyricsData
import com.example.model.LyricsSource
import com.example.model.Track
import com.example.model.formatDuration
import com.example.playback.PlaybackUiState
import com.example.ui.theme.BgDeep
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.SoftOutlineVariant
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    lyrics: LyricsData,
    visualizerBars: List<Float>,
    isFavorite: Boolean,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenMixer: () -> Unit,
    onEditLyrics: (Track) -> Unit,
    onImportLrcFile: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onSetSleepTimer: (Int?) -> Unit
) {
    BackHandler(onBack = onCollapse)

    val track = playbackState.currentTrack ?: return
    var showLyricsTab by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showTimerMenu by remember { mutableStateOf(false) }

    val activeLineIndex = remember(lyrics, playbackState.positionMs) {
        lyrics.activeLineIndex(playbackState.positionMs)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        SurfaceBase,
                        BgDeep
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_collapse")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Tutup pemutar",
                        modifier = Modifier.size(28.dp)
                    )
                }

                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = !showLyricsTab,
                        onClick = { showLyricsTab = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = { Icon(Icons.Rounded.Album, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("tab_cover_view")
                    ) {
                        Text("Sampul", style = MaterialTheme.typography.labelLarge)
                    }
                    SegmentedButton(
                        selected = showLyricsTab,
                        onClick = { showLyricsTab = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = { Icon(Icons.Rounded.Lyrics, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("tab_lyrics_view")
                    ) {
                        Text("Lirik", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Box {
                    IconButton(
                        onClick = { showTimerMenu = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sleep_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = "Pengatur waktu tidur",
                            tint = if (playbackState.sleepTimerRemainingMs != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    DropdownMenu(
                        expanded = showTimerMenu,
                        onDismissRequest = { showTimerMenu = false },
                        containerColor = SurfaceElevated
                    ) {
                        listOf(null to "Matikan timer", 15 to "15 menit", 30 to "30 menit", 60 to "60 menit")
                            .forEach { (mins, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        showTimerMenu = false
                                        onSetSleepTimer(mins)
                                    }
                                )
                            }
                    }
                }
            }

            playbackState.sleepTimerRemainingMs?.let { remaining ->
                Text(
                    text = "Timer tidur (fade-out 10d): ${formatDuration(remaining)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val availableWidth = maxWidth
                val isWide = availableWidth >= 700.dp

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CoverArtHero(track = track, maxArtSize = 300.dp)
                            Spacer(modifier = Modifier.height(14.dp))
                            SoftWaveformVisualizer(
                                bars = visualizerBars,
                                isPlaying = playbackState.isPlaying,
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .height(34.dp)
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            SyncedLyricsPanel(
                                track = track,
                                lyrics = lyrics,
                                activeLineIndex = activeLineIndex,
                                onSeekToLine = onSeekTo,
                                onEditLyrics = { onEditLyrics(track) },
                                onImportLrcFile = onImportLrcFile
                            )
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = showLyricsTab,
                        label = "now_playing_content"
                    ) { lyricsMode ->
                        if (!lyricsMode) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CoverArtHero(
                                    track = track,
                                    maxArtSize = (availableWidth - 56.dp).coerceAtMost(290.dp)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                SoftWaveformVisualizer(
                                    bars = visualizerBars,
                                    isPlaying = playbackState.isPlaying,
                                    modifier = Modifier
                                        .fillMaxWidth(0.82f)
                                        .height(32.dp)
                                        .testTag("soft_waveform_visualizer")
                                )
                            }
                        } else {
                            SyncedLyricsPanel(
                                track = track,
                                lyrics = lyrics,
                                activeLineIndex = activeLineIndex,
                                onSeekToLine = onSeekTo,
                                onEditLyrics = { onEditLyrics(track) },
                                onImportLrcFile = onImportLrcFile
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${track.artist} • ${track.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_favorite")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) "Hapus dari disukai" else "Sukai lagu",
                        tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { onAddToPlaylist(track) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_add_playlist")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Tambah ke playlist",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val durationMs = playbackState.durationMs.coerceAtLeast(1L)
            var isSeeking by remember { mutableStateOf(false) }
            var sliderDraft by remember { mutableFloatStateOf(0f) }

            val displayPos = if (isSeeking) {
                (sliderDraft * durationMs).toLong()
            } else {
                playbackState.positionMs
            }

            Slider(
                value = if (isSeeking) sliderDraft else (playbackState.positionMs.toFloat() / durationMs).coerceIn(0f, 1f),
                onValueChange = { fraction ->
                    isSeeking = true
                    sliderDraft = fraction
                },
                onValueChangeFinished = {
                    onSeekTo((sliderDraft * durationMs).toLong())
                    isSeeking = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("now_playing_seekbar")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(displayPos),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatDuration(playbackState.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_shuffle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Acak lagu",
                        tint = if (playbackState.shuffleEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            TextMuted
                        }
                    )
                }

                IconButton(
                    onClick = onSkipPrevious,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("now_playing_prev")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Lagu sebelumnya",
                        modifier = Modifier.size(32.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowElevation = 6.dp
                ) {
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(66.dp)
                            .testTag("now_playing_play_pause")
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Jeda" else "Putar",
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("now_playing_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Lagu berikutnya",
                        modifier = Modifier.size(32.dp)
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_repeat")
                ) {
                    Icon(
                        imageVector = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        },
                        contentDescription = "Mode ulangi",
                        tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            TextMuted
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showQueueSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("now_playing_queue_button"),
                    border = BorderStroke(1.dp, SoftOutlineVariant)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Antrean (${playbackState.queue.size})")
                }

                FilledTonalButton(
                    onClick = {
                        onCollapse()
                        onOpenMixer()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("now_playing_mixer_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mixer & EQ")
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = SurfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Antrean Pemutaran",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(playbackState.queue) { index, item ->
                        val active = index == playbackState.currentIndex
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onJumpToQueueIndex(index)
                                    showQueueSheet = false
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                SurfaceCard
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KyoutifyAlbumArt(
                                    artworkUri = item.artworkUri,
                                    contentDescription = null,
                                    size = 42.dp,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = formatDuration(item.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoftWaveformVisualizer(
    bars: List<Float>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Canvas(modifier = modifier) {
        val count = bars.size.coerceAtLeast(1)
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f

        for (i in 0 until count) {
            val raw = if (isPlaying) bars.getOrElse(i) { 0.1f } else 0.08f
            val h = (raw.coerceIn(0.08f, 1f) * size.height).coerceAtLeast(4.dp.toPx())
            val x = i * (barWidth + gap)
            val top = centerY - h / 2f
            val color = if (i % 3 == 0) secondary.copy(alpha = 0.65f) else primary.copy(alpha = 0.78f)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, top),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun CoverArtHero(
    track: Track,
    maxArtSize: Dp
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 8.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, SoftOutlineVariant),
        color = SurfaceCard
    ) {
        KyoutifyAlbumArt(
            artworkUri = track.artworkUri,
            contentDescription = "Sampul album ${track.album}",
            size = maxArtSize,
            shape = RoundedCornerShape(28.dp)
        )
    }
}

@Composable
private fun SyncedLyricsPanel(
    track: Track,
    lyrics: LyricsData,
    activeLineIndex: Int,
    onSeekToLine: (Long) -> Unit,
    onEditLyrics: () -> Unit,
    onImportLrcFile: () -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(activeLineIndex) {
        if (activeLineIndex >= 0 && lyrics.isSynced) {
            listState.animateScrollToItem(
                index = (activeLineIndex - 2).coerceAtLeast(0)
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard.copy(alpha = 0.65f),
        border = BorderStroke(0.5.dp, SoftOutlineVariant)
    ) {
        if (lyrics.lines.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Lirik belum tersedia",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Impor file .lrc atau tulis lirik tersinkron untuk \"${track.title}\".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onImportLrcFile) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Impor .lrc")
                    }
                    FilledTonalButton(onClick = onEditLyrics) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tulis Lirik")
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sourceLabel = when (lyrics.source) {
                        LyricsSource.LOCAL_SIDECAR -> if (lyrics.isSynced) "File .lrc lokal • Tersinkron" else "Lirik lokal"
                        LyricsSource.USER_SAVED -> if (lyrics.isSynced) "Tersinkron • Ketuk baris untuk loncat" else "Teks lirik"
                        else -> "Lirik"
                    }
                    Text(
                        text = sourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = onEditLyrics,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Ubah lirik",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(lyrics.lines) { index, line ->
                        val isActive = lyrics.isSynced && index == activeLineIndex
                        val scale by animateFloatAsState(
                            targetValue = if (isActive) 1.03f else 0.96f,
                            animationSpec = spring(),
                            label = "lyric_scale"
                        )
                        val alpha by animateFloatAsState(
                            targetValue = if (!lyrics.isSynced || isActive) 1f else 0.42f,
                            animationSpec = tween(250),
                            label = "lyric_alpha"
                        )
                        val color by animateColorAsState(
                            targetValue = if (isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            animationSpec = tween(250),
                            label = "lyric_color"
                        )

                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = if (isActive) FrauncesFontFamily else MaterialTheme.typography.titleLarge.fontFamily,
                                fontSize = if (isActive) 22.sp else 18.sp,
                                lineHeight = if (isActive) 30.sp else 26.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = color,
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(scale)
                                .alpha(alpha)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = lyrics.isSynced) {
                                    onSeekToLine(line.timestampMs)
                                }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
