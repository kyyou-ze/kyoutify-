package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.example.model.LyricLine
import com.example.model.LyricsData
import com.example.model.LyricsSource
import com.example.model.Track
import com.example.model.formatDuration
import com.example.playback.PlaybackUiState
import com.example.ui.theme.BgDeep
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SoftOutlineVariant
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    lyrics: LyricsData,
    visualizerBars: List<Float>,
    isFavorite: Boolean,
    isFetchingRemote: Boolean = false,
    windDownEnabled: Boolean = true,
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
    onMoveQueueItem: (Int, Int) -> Unit = { _, _ -> },
    onRemoveFromQueue: (Int) -> Unit = {},
    onSetSleepTimer: (Int?) -> Unit,
    onToggleWindDown: (Boolean) -> Unit = {},
    onRestartFromBeginning: () -> Unit = {},
    onToggleManualBookmark: () -> Unit = {},
    onAdjustLyricsOffset: (Long, Boolean) -> Unit = { _, _ -> },
    onAutoFetchLyrics: (Track) -> Unit = {},
    onOpenCarMode: () -> Unit = {},
    onOpenPomodoro: () -> Unit = {},
    onFeedback: (String) -> Unit = {}
) {
    BackHandler(onBack = onCollapse)

    val track = playbackState.currentTrack ?: return
    var showLyricsTab by remember { mutableStateOf(false) }
    var useVinylStyle by remember { mutableStateOf(true) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showTimerMenu by remember { mutableStateOf(false) }
    var showDualLanguage by remember { mutableStateOf(true) }
    var showAudioTechDialog by remember { mutableStateOf(false) }
    var lyricCardStartLine by remember { mutableStateOf<Int?>(null) }

    // Full-screen gestures state: brightness dimmer (right-edge vertical drag) & precision seek (art horizontal drag)
    var screenDimmerAlpha by remember { mutableFloatStateOf(0f) }
    var gestureSeekDeltaMs by remember { mutableStateOf<Long?>(null) }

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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenPomodoro,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("now_playing_pomodoro_button")
                    ) {
                        Icon(
                            imageVector = KyoutifyIcons.TimerFocus,
                            contentDescription = "Mode Fokus Pomodoro",
                            tint = if (playbackState.pomodoro.isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenCarMode,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("now_playing_car_mode_button")
                    ) {
                        Icon(
                            imageVector = KyoutifyIcons.DirectionsCar,
                            contentDescription = "Mode Berkendara",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showTimerMenu = true },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("sleep_timer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = "Pengatur waktu tidur",
                                tint = if (playbackState.sleepTimerRemainingMs != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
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
                            HorizontalDivider(color = SoftOutlineVariant)
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Wind-Down Malam", modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = windDownEnabled,
                                            onCheckedChange = onToggleWindDown
                                        )
                                    }
                                },
                                onClick = { onToggleWindDown(!windDownEnabled) }
                            )
                        }
                    }
                }
            }

            // Status indicators row (Sleep timer, Wind-Down, Pomodoro, Bookmark resume, Brightness dimmer)
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                playbackState.sleepTimerRemainingMs?.let { remaining ->
                    StatusPillBadge(
                        text = if (playbackState.isWindDownActive) {
                            "Wind-Down Malam: ${formatDuration(remaining)}"
                        } else {
                            "Timer tidur: ${formatDuration(remaining)}"
                        }
                    )
                }
                if (playbackState.pomodoro.isActive) {
                    StatusPillBadge(
                        text = "${playbackState.pomodoro.phase.label}: ${formatDuration(playbackState.pomodoro.remainingMs)}",
                        onClick = onOpenPomodoro
                    )
                }
                playbackState.resumedFromBookmarkMs?.let { resumedMs ->
                    StatusPillBadge(
                        text = "Dilanjutkan ${formatDuration(resumedMs)} • Ulang awal",
                        onClick = onRestartFromBeginning
                    )
                }
                if (screenDimmerAlpha > 0.04f) {
                    StatusPillBadge(
                        text = "Redup ${(screenDimmerAlpha / 0.72f * 100).toInt()}% • Ketuk terang",
                        onClick = { screenDimmerAlpha = 0f }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val availableWidth = maxWidth
                val isWide = availableWidth >= 700.dp

                val artworkGestureModifier = Modifier.pointerInput(track.id, playbackState.durationMs, playbackState.positionMs) {
                    var accum = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { accum = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            accum += dragAmount
                            val deltaMs = (accum * 45f).toLong()
                            gestureSeekDeltaMs = deltaMs
                        },
                        onDragCancel = { gestureSeekDeltaMs = null },
                        onDragEnd = {
                            val delta = gestureSeekDeltaMs ?: 0L
                            if (abs(delta) >= 1000L && playbackState.durationMs > 0L) {
                                val target = (playbackState.positionMs + delta)
                                    .coerceIn(0L, playbackState.durationMs)
                                onSeekTo(target)
                            }
                            gestureSeekDeltaMs = null
                        }
                    )
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .then(artworkGestureModifier),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(28.dp))
                                    .clickable { useVinylStyle = !useVinylStyle }
                                    .testTag("toggle_vinyl_cover_style")
                            ) {
                                if (useVinylStyle) {
                                    VinylDiscArtwork(
                                        track = track,
                                        isPlaying = playbackState.isPlaying,
                                        discSize = 300.dp
                                    )
                                } else {
                                    CoverArtHero(track = track, maxArtSize = 280.dp)
                                }
                                gestureSeekDeltaMs?.let { delta ->
                                    SeekGestureHudOverlay(
                                        deltaMs = delta,
                                        targetPosMs = (playbackState.positionMs + delta)
                                            .coerceIn(0L, playbackState.durationMs.coerceAtLeast(1L))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            AudioFrequencyVisualizer(
                                frequencyBands = visualizerBars,
                                isPlaying = playbackState.isPlaying,
                                modifier = Modifier
                                    .fillMaxWidth(0.88f)
                                    .height(48.dp)
                                    .testTag("audio_frequency_visualizer")
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            SyncedLyricsPanel(
                                track = track,
                                lyrics = lyrics,
                                positionMs = playbackState.positionMs,
                                activeLineIndex = activeLineIndex,
                                showDualLanguage = showDualLanguage,
                                isFetchingRemote = isFetchingRemote,
                                onToggleDualLanguage = { showDualLanguage = !showDualLanguage },
                                onSeekToLine = onSeekTo,
                                onEditLyrics = { onEditLyrics(track) },
                                onImportLrcFile = onImportLrcFile,
                                onAdjustOffset = onAdjustLyricsOffset,
                                onAutoFetchLyrics = { onAutoFetchLyrics(track) },
                                onOpenLyricCard = { startIdx -> lyricCardStartLine = startIdx }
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
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(artworkGestureModifier),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                val heroSize = (availableWidth - 40.dp).coerceAtMost(284.dp)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(28.dp))
                                        .clickable { useVinylStyle = !useVinylStyle }
                                        .testTag("toggle_vinyl_cover_style")
                                ) {
                                    if (useVinylStyle) {
                                        VinylDiscArtwork(
                                            track = track,
                                            isPlaying = playbackState.isPlaying,
                                            discSize = heroSize
                                        )
                                    } else {
                                        CoverArtHero(
                                            track = track,
                                            maxArtSize = (heroSize - 16.dp).coerceAtLeast(180.dp)
                                        )
                                    }
                                    gestureSeekDeltaMs?.let { delta ->
                                        SeekGestureHudOverlay(
                                            deltaMs = delta,
                                            targetPosMs = (playbackState.positionMs + delta)
                                                .coerceIn(0L, playbackState.durationMs.coerceAtLeast(1L))
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                AudioFrequencyVisualizer(
                                    frequencyBands = visualizerBars,
                                    isPlaying = playbackState.isPlaying,
                                    modifier = Modifier
                                        .fillMaxWidth(0.88f)
                                        .height(46.dp)
                                        .testTag("audio_frequency_visualizer")
                                )
                            }
                        } else {
                            SyncedLyricsPanel(
                                track = track,
                                lyrics = lyrics,
                                positionMs = playbackState.positionMs,
                                activeLineIndex = activeLineIndex,
                                showDualLanguage = showDualLanguage,
                                isFetchingRemote = isFetchingRemote,
                                onToggleDualLanguage = { showDualLanguage = !showDualLanguage },
                                onSeekToLine = onSeekTo,
                                onEditLyrics = { onEditLyrics(track) },
                                onImportLrcFile = onImportLrcFile,
                                onAdjustOffset = onAdjustLyricsOffset,
                                onAutoFetchLyrics = { onAutoFetchLyrics(track) },
                                onOpenLyricCard = { startIdx -> lyricCardStartLine = startIdx }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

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
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (track.isHiRes) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            SurfaceCard
                        },
                        border = BorderStroke(0.5.dp, SoftOutlineVariant),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showAudioTechDialog = true }
                            .testTag("audio_tech_badge")
                    ) {
                        Text(
                            text = track.compactAudioBadge ?: "Info Audio Lokal",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily
                            ),
                            color = if (track.isHiRes) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleManualBookmark,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_bookmark")
                ) {
                    val hasBookmark = track.bookmarkPositionMs > 5_000L
                    Icon(
                        imageVector = if (hasBookmark) KyoutifyIcons.BookmarkFilled else KyoutifyIcons.BookmarkOutline,
                        contentDescription = "Simpan / hapus bookmark posisi",
                        tint = if (hasBookmark) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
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

            Spacer(modifier = Modifier.height(6.dp))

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

        // Right-edge invisible vertical drag zone for dimming screen in dark rooms
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(24.dp)
                .fillMaxHeight(0.55f)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        screenDimmerAlpha = (screenDimmerAlpha + dragAmount / 520f).coerceIn(0f, 0.72f)
                    }
                }
                .testTag("screen_dimmer_gesture_strip")
        )

        // Soft non-blocking dimmer overlay
        if (screenDimmerAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = screenDimmerAlpha))
            )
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
                    text = "Antrean Putar Cerdas",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Atur urutan lagu atau hapus dari antrean",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(playbackState.queue, key = { idx, item -> "${item.id}_$idx" }) { index, item ->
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
                                Icon(
                                    imageVector = KyoutifyIcons.DragHandle,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                KyoutifyAlbumArt(
                                    artworkUri = item.artworkUri,
                                    contentDescription = null,
                                    size = 40.dp,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.artist} • ${formatDuration(item.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (index > 0) {
                                    IconButton(
                                        onClick = { onMoveQueueItem(index, index - 1) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = "Naikkan urutan",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (index < playbackState.queue.lastIndex) {
                                    IconButton(
                                        onClick = { onMoveQueueItem(index, index + 1) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = "Turunkan urutan",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (!active) {
                                    IconButton(
                                        onClick = { onRemoveFromQueue(index) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Hapus dari antrean",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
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

    if (showAudioTechDialog) {
        AudioTechInfoDialog(
            track = track,
            onDismiss = { showAudioTechDialog = false }
        )
    }

    lyricCardStartLine?.let { startIdx ->
        LyricCardExportSheet(
            track = track,
            lines = lyrics.lines,
            initialFocusIndex = startIdx,
            onDismiss = { lyricCardStartLine = null },
            onFeedback = onFeedback
        )
    }
}

@Composable
private fun StatusPillBadge(
    text: String,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        modifier = if (onClick != null) {
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
        } else {
            Modifier
        }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SeekGestureHudOverlay(
    deltaMs: Long,
    targetPosMs: Long
) {
    val sign = if (deltaMs >= 0) "+" else "-"
    val absSecs = abs(deltaMs) / 1000L
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BgDeep.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$sign${absSecs}d",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Ke ${formatDuration(targetPosMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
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
    positionMs: Long,
    activeLineIndex: Int,
    showDualLanguage: Boolean,
    isFetchingRemote: Boolean,
    onToggleDualLanguage: () -> Unit,
    onSeekToLine: (Long) -> Unit,
    onEditLyrics: () -> Unit,
    onImportLrcFile: () -> Unit,
    onAdjustOffset: (deltaMs: Long, reset: Boolean) -> Unit,
    onAutoFetchLyrics: () -> Unit,
    onOpenLyricCard: (Int) -> Unit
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
                    text = "Unduh otomatis lirik tersinkron, impor file .lrc / ELRC, atau tulis lirik untuk \"${track.title}\".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                FilledTonalButton(
                    onClick = onAutoFetchLyrics,
                    enabled = !isFetchingRemote,
                    modifier = Modifier.testTag("auto_fetch_lyrics_empty_button")
                ) {
                    Icon(KyoutifyIcons.CloudFetch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isFetchingRemote) "Mengunduh…" else "Cari Lirik Otomatis")
                }
                Spacer(modifier = Modifier.height(10.dp))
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
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val baseLabel = when (lyrics.source) {
                        LyricsSource.LOCAL_SIDECAR -> if (lyrics.isSynced) "File .lrc lokal" else "Lirik lokal"
                        LyricsSource.REMOTE_LRCLIB -> if (lyrics.isSynced) "Lirik Online" else "Teks Online"
                        LyricsSource.USER_SAVED -> if (lyrics.isSynced) "Tersinkron" else "Teks lirik"
                        else -> "Lirik"
                    }
                    val sourceLabel = buildString {
                        append(baseLabel)
                        if (lyrics.hasEnhancedWords) append(" • ELRC")
                        if (lyrics.hasDualLanguage) append(" • 2 Bahasa")
                    }
                    Text(
                        text = sourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (lyrics.hasDualLanguage) {
                            IconButton(
                                onClick = onToggleDualLanguage,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("toggle_dual_language_button")
                            ) {
                                Icon(
                                    imageVector = KyoutifyIcons.TranslateDual,
                                    contentDescription = "Tampilkan/sembunyikan terjemahan",
                                    tint = if (showDualLanguage) MaterialTheme.colorScheme.primary else TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onOpenLyricCard(activeLineIndex.coerceAtLeast(0)) },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("open_lyric_card_button")
                        ) {
                            Icon(
                                imageVector = KyoutifyIcons.ShareCard,
                                contentDescription = "Ekspor kartu lirik",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onAutoFetchLyrics,
                            enabled = !isFetchingRemote,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = KyoutifyIcons.CloudFetch,
                                contentDescription = "Muat ulang lirik online",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onEditLyrics,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Ubah lirik",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Real-time Lyric Sync Offset Quick Bar (+/- 0.5 detik)
                if (lyrics.isSynced) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sinkron:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SurfaceElevated,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onAdjustOffset(-500L, false) }
                                .testTag("lyric_offset_minus")
                        ) {
                            Text(
                                text = "-0,5d",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SurfaceElevated,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onAdjustOffset(500L, false) }
                                .testTag("lyric_offset_plus")
                        ) {
                            Text(
                                text = "+0,5d",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        val offsetSec = lyrics.userOffsetMs / 1000f
                        Text(
                            text = "%+.1fd".format(offsetSec),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (lyrics.userOffsetMs != 0L) MaterialTheme.colorScheme.primary else TextMuted
                        )
                        if (lyrics.userOffsetMs != 0L) {
                            TextButton(
                                onClick = { onAdjustOffset(0L, true) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text("Reset", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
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
                            animationSpec = tween(220),
                            label = "lyric_alpha"
                        )
                        val inactiveColor = MaterialTheme.colorScheme.onSurface
                        val activePrimaryColor = MaterialTheme.colorScheme.primary
                        val sungSegmentColor = MaterialTheme.colorScheme.secondary

                        if (line.isInstrumental) {
                            Text(
                                text = "♪  •  •  •  ♪",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isActive) activePrimaryColor else TextMuted.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (isActive) 1f else 0.35f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = lyrics.isSynced) {
                                        onSeekToLine(line.timestampMs)
                                    }
                                    .padding(vertical = 2.dp)
                            )
                        } else if (isActive && line.segments.isNotEmpty()) {
                            val styledLine = buildEnhancedLineAnnotatedString(
                                line = line,
                                positionMs = positionMs,
                                currentWordColor = activePrimaryColor,
                                sungWordColor = sungSegmentColor,
                                upcomingWordColor = inactiveColor.copy(alpha = 0.45f)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .scale(scale)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSeekToLine(line.timestampMs) }
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = styledLine,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = FrauncesFontFamily,
                                        fontSize = 22.sp,
                                        lineHeight = 31.sp
                                    )
                                )
                                if (showDualLanguage && line.secondaryText != null) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = line.secondaryText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = sungSegmentColor.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        } else {
                            val lineColor by animateColorAsState(
                                targetValue = if (isActive) activePrimaryColor else inactiveColor,
                                animationSpec = tween(220),
                                label = "lyric_color"
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .scale(scale)
                                    .alpha(alpha)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = lyrics.isSynced) {
                                        onSeekToLine(line.timestampMs)
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = line.text,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = if (isActive) FrauncesFontFamily else MaterialTheme.typography.titleLarge.fontFamily,
                                        fontSize = if (isActive) 22.sp else 18.sp,
                                        lineHeight = if (isActive) 30.sp else 26.sp,
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = lineColor
                                )
                                if (showDualLanguage && line.secondaryText != null) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = line.secondaryText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isActive) sungSegmentColor else MaterialTheme.colorScheme.onSurfaceVariant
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

private fun buildEnhancedLineAnnotatedString(
    line: LyricLine,
    positionMs: Long,
    currentWordColor: androidx.compose.ui.graphics.Color,
    sungWordColor: androidx.compose.ui.graphics.Color,
    upcomingWordColor: androidx.compose.ui.graphics.Color
) = buildAnnotatedString {
    val activeSegIdx = line.activeSegmentIndex(positionMs)
    line.segments.forEachIndexed { idx, segment ->
        val segColor = when {
            idx < activeSegIdx -> sungWordColor
            idx == activeSegIdx -> currentWordColor
            else -> upcomingWordColor
        }
        val weight = when {
            idx == activeSegIdx -> FontWeight.Bold
            idx < activeSegIdx -> FontWeight.SemiBold
            else -> FontWeight.Normal
        }
        withStyle(SpanStyle(color = segColor, fontWeight = weight)) {
            append(segment.text)
        }
    }
}
