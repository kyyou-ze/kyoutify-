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
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material.icons.rounded.MoreVert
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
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
import com.example.model.AudioLabPreset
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    lyrics: LyricsData,
    visualizerBarsFlow: StateFlow<List<Float>>,
    isFavorite: Boolean,
    isFetchingRemote: Boolean = false,
    windDownEnabled: Boolean = true,
    playbackSpeed: Float = 1.0f,
    vocalReductionAmount: Float = 0f,
    activeAudioLabPreset: AudioLabPreset = AudioLabPreset.NORMAL,
    onSelectAudioLabPreset: (AudioLabPreset) -> Unit = {},
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekByDelta: (Long) -> Unit = {},
    onToggleAbLoop: () -> Unit = {},
    onClearAbLoop: () -> Unit = {},
    onToggleKaraoke: () -> Unit = {},
    onCycleSpeed: () -> Unit = {},
    onStartRadio: (Track) -> Unit = {},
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
    onSetSleepTimerUntilTrackEnd: () -> Unit = {},
    isTrackDisliked: Boolean = false,
    onToggleTrackDisliked: () -> Unit = {},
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
    var showMoreMenu by remember { mutableStateOf(false) }
    var showDualLanguage by remember { mutableStateOf(true) }
    var showAudioTechDialog by remember { mutableStateOf(false) }
    var showAudioLabSheet by remember { mutableStateOf(false) }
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
            .background(BgDeep)
    ) {
        LiquidGlassBackdrop()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                            Color.Transparent,
                            BgDeep.copy(alpha = 0.72f)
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
                LiquidGlassIconButton(
                    onClick = onCollapse,
                    size = 44.dp,
                    modifier = Modifier.testTag("now_playing_collapse")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Tutup pemutar",
                        modifier = Modifier.size(26.dp)
                    )
                }

                LiquidGlassBox(
                    shape = RoundedCornerShape(50.dp),
                    elevated = false
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassPill(
                            selected = !showLyricsTab,
                            onClick = { showLyricsTab = false },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                            modifier = Modifier.testTag("tab_cover_view")
                        ) {
                            Text(
                                text = "Sampul",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (!showLyricsTab) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (!showLyricsTab) TextPrimary else TextSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        LiquidGlassPill(
                            selected = showLyricsTab,
                            onClick = { showLyricsTab = true },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                            modifier = Modifier.testTag("tab_lyrics_view")
                        ) {
                            Text(
                                text = "Lirik",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (showLyricsTab) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (showLyricsTab) TextPrimary else TextSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box {
                        LiquidGlassIconButton(
                            onClick = { showTimerMenu = true },
                            size = 44.dp,
                            active = playbackState.sleepTimerRemainingMs != null,
                            modifier = Modifier.testTag("sleep_timer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = "Pengatur waktu tidur",
                                tint = if (playbackState.sleepTimerRemainingMs != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    TextPrimary
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showTimerMenu,
                            onDismissRequest = { showTimerMenu = false },
                            containerColor = SurfaceElevated.copy(alpha = 0.96f)
                        ) {
                            listOf(null to "Matikan timer", 15 to "15 menit", 30 to "30 menit", 60 to "60 menit")
                                .forEach { (mins, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label, color = TextPrimary) },
                                        onClick = {
                                            showTimerMenu = false
                                            onSetSleepTimer(mins)
                                        }
                                    )
                                }
                            HorizontalDivider(color = SoftOutlineVariant)
                            DropdownMenuItem(
                                text = { Text("Akhir lagu ini", color = TextPrimary) },
                                onClick = {
                                    showTimerMenu = false
                                    onSetSleepTimerUntilTrackEnd()
                                }
                            )
                            HorizontalDivider(color = SoftOutlineVariant)
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Wind-Down Malam", color = TextPrimary, modifier = Modifier.weight(1f))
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

                    Box {
                        LiquidGlassIconButton(
                            onClick = { showMoreMenu = true },
                            size = 44.dp,
                            active = playbackState.pomodoro.isActive,
                            modifier = Modifier.testTag("now_playing_more_menu")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Opsi pemutar lainnya",
                                tint = if (playbackState.pomodoro.isActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    TextPrimary
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            containerColor = SurfaceElevated.copy(alpha = 0.96f)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (playbackState.pomodoro.isActive) {
                                            "Fokus Pomodoro (Aktif)"
                                        } else {
                                            "Mode Fokus Pomodoro"
                                        },
                                        color = if (playbackState.pomodoro.isActive) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            TextPrimary
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = KyoutifyIcons.TimerFocus,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenPomodoro()
                                },
                                modifier = Modifier.testTag("now_playing_pomodoro_button")
                            )
                            DropdownMenuItem(
                                text = { Text("Mode Berkendara", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = KyoutifyIcons.DirectionsCar,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenCarMode()
                                },
                                modifier = Modifier.testTag("now_playing_car_mode_button")
                            )
                            DropdownMenuItem(
                                text = { Text("Lab Efek Audio Instan", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = KyoutifyIcons.SpatialWave,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showAudioLabSheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Detail Teknis Audio", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Album,
                                        contentDescription = null,
                                        tint = TextSecondary
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showAudioTechDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isTrackDisliked) "Pulihkan rekomendasi lagu ini" else "Jangan rekomendasikan lagu ini",
                                        color = TextPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isTrackDisliked) KyoutifyIcons.ThumbUp else KyoutifyIcons.ThumbDown,
                                        contentDescription = null,
                                        tint = if (isTrackDisliked) MaterialTheme.colorScheme.primary else TextSecondary
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleTrackDisliked()
                                }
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
                if (playbackState.sleepAtTrackEnd) {
                    StatusPillBadge(text = "Timer: akhir lagu ini")
                }
                if (isTrackDisliked) {
                    StatusPillBadge(text = "Tidak direkomendasikan")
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
                val abStart = playbackState.abLoopStartMs
                val abEnd = playbackState.abLoopEndMs
                if (abStart != null) {
                    val abText = if (abEnd != null) {
                        "Loop A-B: ${formatDuration(abStart)}–${formatDuration(abEnd)} • Hapus"
                    } else {
                        "Titik A: ${formatDuration(abStart)} • Ketuk A-B untuk B"
                    }
                    StatusPillBadge(
                        text = abText,
                        onClick = onClearAbLoop
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val availableWidth = maxWidth
                val availableHeight = maxHeight
                val isWide = availableWidth >= 700.dp

                val latestPositionMs by rememberUpdatedState(playbackState.positionMs)
                val latestDurationMs by rememberUpdatedState(playbackState.durationMs)
                val artworkGestureModifier = Modifier.pointerInput(track.id) {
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
                            val dur = latestDurationMs
                            if (abs(delta) >= 1000L && dur > 0L) {
                                val target = (latestPositionMs + delta)
                                    .coerceIn(0L, dur)
                                onSeekTo(target)
                            }
                            gestureSeekDeltaMs = null
                        }
                    )
                }

                if (isWide) {
                    val wideDiscSize = (availableHeight - 76.dp).coerceIn(180.dp, 300.dp)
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
                                        discSize = wideDiscSize
                                    )
                                } else {
                                    CoverArtHero(track = track, maxArtSize = (wideDiscSize - 16.dp).coerceAtLeast(160.dp))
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
                            LiveFrequencyVisualizerHost(
                                visualizerBarsFlow = visualizerBarsFlow,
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
                                val heroSize = minOf(
                                    availableWidth - 40.dp,
                                    (availableHeight - 74.dp).coerceAtLeast(148.dp)
                                ).coerceIn(148.dp, 284.dp)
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
                                            maxArtSize = (heroSize - 16.dp).coerceAtLeast(140.dp)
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
                                LiveFrequencyVisualizerHost(
                                    visualizerBarsFlow = visualizerBarsFlow,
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LiquidGlassPill(
                            selected = track.isHiRes,
                            onClick = { showAudioTechDialog = true },
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("audio_tech_badge")
                        ) {
                            Text(
                                text = track.compactAudioBadge ?: "Info Audio Lokal",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily
                                ),
                                color = if (track.isHiRes) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    TextSecondary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (activeAudioLabPreset != AudioLabPreset.NORMAL) {
                            LiquidGlassPill(
                                selected = true,
                                onClick = { showAudioLabSheet = true },
                                accentColor = MaterialTheme.colorScheme.secondary,
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("now_playing_active_lab_badge")
                            ) {
                                Text(
                                    text = "LAB: ${activeAudioLabPreset.displayName}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily
                                    ),
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (!track.isOnline) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val hasBookmark = track.bookmarkPositionMs > 5_000L
                        LiquidGlassIconButton(
                            onClick = onToggleManualBookmark,
                            size = 42.dp,
                            active = hasBookmark,
                            tintColor = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.testTag("now_playing_bookmark")
                        ) {
                            Icon(
                                imageVector = if (hasBookmark) KyoutifyIcons.BookmarkFilled else KyoutifyIcons.BookmarkOutline,
                                contentDescription = "Simpan / hapus bookmark posisi",
                                tint = if (hasBookmark) MaterialTheme.colorScheme.tertiary else TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        LiquidGlassIconButton(
                            onClick = onToggleFavorite,
                            size = 42.dp,
                            active = isFavorite,
                            tintColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("now_playing_favorite")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavorite) "Hapus dari disukai" else "Sukai lagu",
                                tint = if (isFavorite) MaterialTheme.colorScheme.secondary else TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        LiquidGlassIconButton(
                            onClick = { onAddToPlaylist(track) },
                            size = 42.dp,
                            modifier = Modifier.testTag("now_playing_add_playlist")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = "Tambah ke playlist",
                                tint = TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                } else {
                    LiquidGlassPill(
                        selected = true,
                        onClick = {},
                        enabled = false,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Streaming",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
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

            Spacer(modifier = Modifier.height(6.dp))

            // Quick Pro Strip: Lab DSP, +/-10s, A-B Loop, Karaoke Sing, Speed, Song Radio
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    val labActive = activeAudioLabPreset != AudioLabPreset.NORMAL
                    ProControlPill(
                        label = if (labActive) activeAudioLabPreset.displayName else "Lab DSP",
                        icon = KyoutifyIcons.SpatialWave,
                        active = labActive,
                        onClick = { showAudioLabSheet = true },
                        testTag = "pro_audio_lab_button"
                    )
                }
                item {
                    ProControlPill(
                        label = "-10d",
                        active = false,
                        onClick = { onSeekByDelta(-10_000L) },
                        testTag = "pro_seek_back_10"
                    )
                }
                item {
                    ProControlPill(
                        label = "+10d",
                        active = false,
                        onClick = { onSeekByDelta(10_000L) },
                        testTag = "pro_seek_forward_10"
                    )
                }
                item {
                    val abActive = playbackState.abLoopStartMs != null
                    val abLabel = when {
                        playbackState.abLoopStartMs == null -> "Loop A-B"
                        playbackState.abLoopEndMs == null -> "Set B"
                        else -> "A-B Aktif"
                    }
                    ProControlPill(
                        label = abLabel,
                        active = abActive,
                        onClick = onToggleAbLoop,
                        testTag = "pro_ab_loop_button"
                    )
                }
                item {
                    val karaokeOn = vocalReductionAmount > 0.1f
                    ProControlPill(
                        label = if (karaokeOn) "Karaoke On" else "Sing",
                        icon = KyoutifyIcons.KaraokeMic,
                        active = karaokeOn,
                        onClick = {
                            onToggleKaraoke()
                            onFeedback(
                                if (karaokeOn) "Mode Karaoke Sing dimatikan"
                                else "Mode Karaoke Sing aktif (vokal diredam)"
                            )
                        },
                        testTag = "pro_karaoke_button"
                    )
                }
                item {
                    val speedLabel = if (kotlin.math.abs(playbackSpeed - 1.0f) < 0.02f) {
                        "1.0x"
                    } else {
                        "${"%.2f".format(playbackSpeed).trimEnd('0').trimEnd('.')}x"
                    }
                    ProControlPill(
                        label = speedLabel,
                        active = kotlin.math.abs(playbackSpeed - 1.0f) >= 0.02f,
                        onClick = onCycleSpeed,
                        testTag = "pro_speed_button"
                    )
                }
                if (!track.isOnline) {
                    item {
                        ProControlPill(
                            label = "Radio",
                            icon = KyoutifyIcons.RadioWave,
                            active = false,
                            onClick = {
                                onStartRadio(track)
                                onFeedback("Memutar Radio Lagu berdasarkan \"${track.title}\"")
                            },
                            testTag = "pro_song_radio_button"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconButton(
                    onClick = onToggleShuffle,
                    size = 46.dp,
                    active = playbackState.shuffleEnabled,
                    modifier = Modifier.testTag("now_playing_shuffle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Acak lagu",
                        tint = if (playbackState.shuffleEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            TextSecondary
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }

                LiquidGlassIconButton(
                    onClick = onSkipPrevious,
                    size = 54.dp,
                    modifier = Modifier.testTag("now_playing_prev")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Lagu sebelumnya",
                        tint = TextPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                LiquidGlassIconButton(
                    onClick = onTogglePlayPause,
                    size = 68.dp,
                    shape = RoundedCornerShape(24.dp),
                    active = true,
                    tintColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("now_playing_play_pause")
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Jeda" else "Putar",
                        tint = TextPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                LiquidGlassIconButton(
                    onClick = onSkipNext,
                    size = 54.dp,
                    modifier = Modifier.testTag("now_playing_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Lagu berikutnya",
                        tint = TextPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                LiquidGlassIconButton(
                    onClick = onCycleRepeat,
                    size = 46.dp,
                    active = playbackState.repeatMode != Player.REPEAT_MODE_OFF,
                    modifier = Modifier.testTag("now_playing_repeat")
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
                            TextSecondary
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassButton(
                    onClick = { showQueueSheet = true },
                    prominent = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("now_playing_queue_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Antrean (${playbackState.queue.size})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                LiquidGlassButton(
                    onClick = {
                        onCollapse()
                        onOpenMixer()
                    },
                    prominent = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("now_playing_mixer_button")
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Mixer & EQ",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = SurfaceElevated.copy(alpha = 0.96f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Antrean Putar Cerdas",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Atur urutan lagu atau hapus dari antrean",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(playbackState.queue, key = { idx, item -> "${item.id}_$idx" }) { index, item ->
                        val active = index == playbackState.currentIndex
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            elevated = active,
                            onClick = {
                                onJumpToQueueIndex(index)
                                showQueueSheet = false
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = KyoutifyIcons.DragHandle,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                KyoutifyAlbumArt(
                                    artworkUri = item.artworkUri,
                                    contentDescription = null,
                                    size = 40.dp,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (active) MaterialTheme.colorScheme.primary else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.artist} • ${formatDuration(item.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (index > 0) {
                                    LiquidGlassIconButton(
                                        onClick = { onMoveQueueItem(index, index - 1) },
                                        size = 36.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = "Naikkan urutan",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (index < playbackState.queue.lastIndex) {
                                    LiquidGlassIconButton(
                                        onClick = { onMoveQueueItem(index, index + 1) },
                                        size = 36.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = "Turunkan urutan",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (!active) {
                                    LiquidGlassIconButton(
                                        onClick = { onRemoveFromQueue(index) },
                                        size = 36.dp,
                                        tintColor = MaterialTheme.colorScheme.error
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Hapus dari antrean",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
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

    if (showAudioLabSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAudioLabSheet = false },
            containerColor = SurfaceElevated.copy(alpha = 0.96f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Lab Efek Audio Instan",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Ubah suasana suara real-time untuk \"${track.title}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                AudioLabPreset.entries.filter { it != AudioLabPreset.CUSTOM }.forEach { preset ->
                    val selected = activeAudioLabPreset == preset
                    LiquidGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        tintColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        elevated = selected,
                        onClick = {
                            onSelectAudioLabPreset(preset)
                            showAudioLabSheet = false
                            onFeedback("Lab Audio: ${preset.displayName}")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("now_playing_lab_preset_${preset.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else TextPrimary
                                )
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            if (selected) {
                                Text(
                                    text = "AKTIF",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                LiquidGlassButton(
                    onClick = {
                        showAudioLabSheet = false
                        onCollapse()
                        onOpenMixer()
                    },
                    prominent = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Atur Slider Reverb, 8D & Vinyl di Mixer", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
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
    LiquidGlassPill(
        selected = true,
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProControlPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val primary = MaterialTheme.colorScheme.primary
    LiquidGlassPill(
        selected = active,
        onClick = onClick,
        accentColor = primary,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) primary else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = if (active) primary else TextPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun SeekGestureHudOverlay(
    deltaMs: Long,
    targetPosMs: Long
) {
    val sign = if (deltaMs >= 0) "+" else "-"
    val absSecs = abs(deltaMs) / 1000L
    LiquidGlassBox(
        shape = RoundedCornerShape(18.dp),
        elevated = true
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
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun LiveFrequencyVisualizerHost(
    visualizerBarsFlow: StateFlow<List<Float>>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val bars by visualizerBarsFlow.collectAsStateWithLifecycle()
    AudioFrequencyVisualizer(
        frequencyBands = bars,
        isPlaying = isPlaying,
        modifier = modifier
    )
}

@Composable
private fun CoverArtHero(
    track: Track,
    maxArtSize: Dp
) {
    LiquidGlassBox(
        shape = RoundedCornerShape(28.dp),
        elevated = true
    ) {
        KyoutifyAlbumArt(
            artworkUri = track.artworkUri,
            contentDescription = "Sampul album ${track.album}",
            size = maxArtSize,
            shape = RoundedCornerShape(28.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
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

    LaunchedEffect(track.id, lyrics.rawText) {
        listState.scrollToItem(0)
    }

    LaunchedEffect(track.id, activeLineIndex, lyrics.lines.size) {
        if (lyrics.isSynced && activeLineIndex in lyrics.lines.indices) {
            val target = (activeLineIndex - 2).coerceIn(0, lyrics.lines.lastIndex)
            listState.animateScrollToItem(index = target)
        }
    }

    LiquidGlassBox(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(24.dp),
        elevated = false
    ) {
        if (lyrics.lines.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LiquidGlassBox(
                    shape = CircleShape,
                    elevated = true,
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Lirik belum tersedia",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Unduh otomatis lirik tersinkron, impor file .lrc / ELRC, atau tulis lirik untuk \"${track.title}\".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                LiquidGlassButton(
                    onClick = onAutoFetchLyrics,
                    enabled = !isFetchingRemote,
                    prominent = true,
                    modifier = Modifier.testTag("auto_fetch_lyrics_empty_button")
                ) {
                    Icon(KyoutifyIcons.CloudFetch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isFetchingRemote) "Mengunduh…" else "Cari Lirik Otomatis")
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassButton(
                        onClick = onImportLrcFile,
                        prominent = false
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Impor .lrc")
                    }
                    LiquidGlassButton(
                        onClick = onEditLyrics,
                        prominent = false
                    ) {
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
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (lyrics.hasDualLanguage) {
                            LiquidGlassIconButton(
                                onClick = onToggleDualLanguage,
                                size = 36.dp,
                                active = showDualLanguage,
                                modifier = Modifier.testTag("toggle_dual_language_button")
                            ) {
                                Icon(
                                    imageVector = KyoutifyIcons.TranslateDual,
                                    contentDescription = "Tampilkan/sembunyikan terjemahan",
                                    tint = if (showDualLanguage) MaterialTheme.colorScheme.primary else TextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        LiquidGlassIconButton(
                            onClick = { onOpenLyricCard(activeLineIndex.coerceAtLeast(0)) },
                            size = 36.dp,
                            modifier = Modifier.testTag("open_lyric_card_button")
                        ) {
                            Icon(
                                imageVector = KyoutifyIcons.ShareCard,
                                contentDescription = "Ekspor kartu lirik",
                                tint = TextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        LiquidGlassIconButton(
                            onClick = onAutoFetchLyrics,
                            enabled = !isFetchingRemote,
                            size = 36.dp
                        ) {
                            if (isFetchingRemote) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = KyoutifyIcons.CloudFetch,
                                    contentDescription = "Muat ulang lirik online",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        LiquidGlassIconButton(
                            onClick = onEditLyrics,
                            size = 36.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Ubah lirik",
                                tint = TextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // Real-time Lyric Sync Offset Quick Bar (+/- 0.5 detik)
                if (lyrics.isSynced) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Sinkron:",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        LiquidGlassPill(
                            selected = false,
                            onClick = { onAdjustOffset(-500L, false) },
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.testTag("lyric_offset_minus")
                        ) {
                            Text(
                                text = "-0,5d",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                        LiquidGlassPill(
                            selected = false,
                            onClick = { onAdjustOffset(500L, false) },
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.testTag("lyric_offset_plus")
                        ) {
                            Text(
                                text = "+0,5d",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                        val offsetSec = lyrics.userOffsetMs / 1000f
                        Text(
                            text = "%+.1fd".format(offsetSec),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (lyrics.userOffsetMs != 0L) MaterialTheme.colorScheme.primary else TextSecondary,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        if (lyrics.userOffsetMs != 0L) {
                            LiquidGlassPill(
                                selected = true,
                                onClick = { onAdjustOffset(0L, true) },
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Reset",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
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
