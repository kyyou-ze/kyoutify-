package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AudioLabPreset
import com.example.model.Track
import com.example.model.formatDuration
import com.example.ui.theme.BgDeep
import com.example.ui.theme.SoftOutlineVariant
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import kotlin.math.roundToInt

@Composable
fun KyoutifyAlbumArt(
    artworkUri: String?,
    contentDescription: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    val context = LocalContext.current
    val fallbackPainter = painterResource(id = R.drawable.img_default_album_art)

    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = SurfaceElevated,
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f))
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(artworkUri)
                .crossfade(250)
                .build(),
            contentDescription = contentDescription,
            placeholder = fallbackPainter,
            error = fallbackPainter,
            fallback = fallbackPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(shape)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackListRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    hasLyrics: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onEditLyrics: () -> Unit,
    onEditMetadata: () -> Unit,
    modifier: Modifier = Modifier,
    matchedViaLyric: Boolean = false,
    onEditMoodTags: () -> Unit = {},
    onAutoFetchMetadata: () -> Unit = {},
    onStartRadio: () -> Unit = {},
    trailingExtraContent: (@Composable () -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val maxSwipePx = remember(density) { with(density) { 108.dp.toPx() } }
    val triggerSwipePx = remember(density) { with(density) { 64.dp.toPx() } }
    var rawDragOffset by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = rawDragOffset,
        animationSpec = spring(),
        label = "swipe_queue_offset"
    )

    val rowBg by animateColorAsState(
        targetValue = if (isCurrent) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            SurfaceCard.copy(alpha = 0.50f)
        },
        animationSpec = tween(220),
        label = "track_row_bg"
    )

    val titleColor by animateColorAsState(
        targetValue = if (isCurrent) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(220),
        label = "track_title_color"
    )

    val rimBrush = if (isCurrent) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.42f),
                MaterialTheme.colorScheme.primary.copy(alpha = 0.62f),
                Color.White.copy(alpha = 0.12f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
    ) {
        if (animatedOffset > 6f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (rawDragOffset >= triggerSwipePx) "Lepas: Putar Berikutnya" else "Geser untuk antrean",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .pointerInput(track.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (rawDragOffset >= triggerSwipePx) {
                                onPlayNext()
                            }
                            rawDragOffset = 0f
                        },
                        onDragCancel = { rawDragOffset = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            val next = (rawDragOffset + dragAmount).coerceIn(0f, maxSwipePx)
                            if (next > 0f || dragAmount > 0f) {
                                change.consume()
                                rawDragOffset = next
                            }
                        }
                    )
                }
                .testTag("track_row_${track.id}")
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, rimBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isCurrent) 0.12f else 0.08f),
                                rowBg,
                                BgDeep.copy(alpha = 0.54f)
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(contentAlignment = Alignment.Center) {
                    KyoutifyAlbumArt(
                        artworkUri = track.artworkUri,
                        contentDescription = "Sampul ${track.title}",
                        size = 52.dp,
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Equalizer else Icons.Rounded.Pause,
                                contentDescription = if (isPlaying) "Sedang diputar" else "Dijeda",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (hasLyrics) {
                            MiniBadgeChip(
                                text = "LRC",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                                contentColor = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (track.isHiRes) {
                            MiniBadgeChip(
                                text = "HI-RES",
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "• ${formatDuration(track.durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    val hasSubChips = matchedViaLyric || track.bookmarkPositionMs > 5_000L || track.moodTags.isNotEmpty()
                    if (hasSubChips) {
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (matchedViaLyric) {
                                MiniBadgeChip(
                                    text = "Cocok di lirik",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (track.bookmarkPositionMs > 5_000L) {
                                MiniBadgeChip(
                                    text = "Lanjut ${formatDuration(track.bookmarkPositionMs)}",
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                    contentColor = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            track.moodTags.take(2).forEach { tag ->
                                MiniBadgeChip(
                                    text = tag,
                                    containerColor = SurfaceElevated,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (trailingExtraContent != null) {
                    trailingExtraContent()
                } else {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("favorite_button_${track.id}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "Hapus dari disukai" else "Sukai lagu",
                            tint = if (isFavorite) MaterialTheme.colorScheme.secondary else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("track_more_button_${track.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Opsi lagu ${track.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = SurfaceElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text("Putar berikutnya") },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onPlayNext()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Putar radio lagu") },
                            leadingIcon = {
                                Icon(KyoutifyIcons.RadioWave, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onStartRadio()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Tambah ke playlist") },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onAddToPlaylist()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Tag suasana hati") },
                            leadingIcon = {
                                Icon(KyoutifyIcons.TagMood, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onEditMoodTags()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Atur lirik tersinkron") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Lyrics, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onEditLyrics()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Cari lirik & sampul otomatis") },
                            leadingIcon = {
                                Icon(KyoutifyIcons.CloudFetch, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onAutoFetchMetadata()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit info & sampul") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Edit, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onEditMetadata()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBadgeChip(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor.copy(alpha = 0.72f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun MiniPlayerBar(
    track: Track,
    isPlaying: Boolean,
    progressFraction: Float,
    activeAudioLabPreset: AudioLabPreset = AudioLabPreset.NORMAL,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit = {},
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val maxSwipePx = remember(density) { with(density) { 88.dp.toPx() } }
    val triggerSwipePx = remember(density) { with(density) { 52.dp.toPx() } }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = spring(),
        label = "mini_player_swipe_offset"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.34f),
            primaryColor.copy(alpha = 0.36f),
            Color.White.copy(alpha = 0.08f)
        )
    )
    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.14f),
            primaryColor.copy(alpha = 0.10f),
            SurfaceElevated.copy(alpha = 0.72f),
            BgDeep.copy(alpha = 0.80f)
        )
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(animatedOffset.roundToInt(), 0) }
            .pointerInput(track.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragOffset <= -triggerSwipePx -> onSkipNext()
                            dragOffset >= triggerSwipePx -> onSkipPrevious()
                        }
                        dragOffset = 0f
                    },
                    onDragCancel = { dragOffset = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragOffset = (dragOffset + dragAmount).coerceIn(-maxSwipePx, maxSwipePx)
                    }
                )
            }
            .testTag("mini_player_bar")
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onOpenNowPlaying),
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        tonalElevation = 6.dp,
        border = BorderStroke(1.dp, rimBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(fillBrush)
        ) {
            LinearProgressIndicator(
                progress = { progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = primaryColor,
                trackColor = Color.White.copy(alpha = 0.08f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KyoutifyAlbumArt(
                    artworkUri = track.artworkUri,
                    contentDescription = "Sampul ${track.title}",
                    size = 44.dp,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (activeAudioLabPreset != AudioLabPreset.NORMAL) {
                            MiniBadgeChip(
                                text = activeAudioLabPreset.displayName,
                                containerColor = primaryColor.copy(alpha = 0.22f),
                                contentColor = primaryColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                LiquidGlassIconButton(
                    onClick = onTogglePlayPause,
                    size = 48.dp,
                    active = true,
                    tintColor = primaryColor,
                    modifier = Modifier.testTag("mini_player_play_pause")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Jeda" else "Putar",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                LiquidGlassIconButton(
                    onClick = onSkipNext,
                    size = 48.dp,
                    tintColor = primaryColor,
                    modifier = Modifier.testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Lagu berikutnya",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
