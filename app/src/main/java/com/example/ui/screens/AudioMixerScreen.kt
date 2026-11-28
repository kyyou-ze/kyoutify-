package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AudioMixerState
import com.example.model.EqualizerPreset
import com.example.ui.theme.SoftOutlineVariant
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import kotlin.math.roundToInt

@Composable
fun AudioMixerScreen(
    mixerState: AudioMixerState,
    onToggleEq: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onStereoBalanceChange: (Float) -> Unit,
    onMonoChange: (Boolean) -> Unit,
    onPreampChange: (Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onPlaybackPitchChange: (Float) -> Unit,
    onResetAll: () -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 10.dp,
            bottom = bottomContentPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mixer & Equalizer",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Sesuaikan keseimbangan suara dan warna audio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = onResetAll,
                    border = BorderStroke(1.dp, SoftOutlineVariant),
                    modifier = Modifier.testTag("mixer_reset_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset")
                }
            }
        }

        // Card 1: Audio Balance & Stereo Channel Mixer
        item {
            MixerSectionCard(
                title = "Keseimbangan Suara (Mixer L / R)",
                icon = Icons.Rounded.Balance
            ) {
                val leftGainPct = if (mixerState.stereoBalance > 0f) {
                    ((1f - mixerState.stereoBalance) * 100f).roundToInt()
                } else 100
                val rightGainPct = if (mixerState.stereoBalance < 0f) {
                    ((1f + mixerState.stereoBalance) * 100f).roundToInt()
                } else 100

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Keseimbangan Stereo",
                        style = MaterialTheme.typography.titleSmall
                    )
                    TextButton(
                        onClick = { onStereoBalanceChange(0f) },
                        modifier = Modifier.testTag("balance_center_button")
                    ) {
                        val label = when {
                            mixerState.stereoBalance < -0.04f -> "Kiri ${(-mixerState.stereoBalance * 100).roundToInt()}%"
                            mixerState.stereoBalance > 0.04f -> "Kanan ${(mixerState.stereoBalance * 100).roundToInt()}%"
                            else -> "Seimbang (Tengah)"
                        }
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Slider(
                    value = mixerState.stereoBalance,
                    onValueChange = onStereoBalanceChange,
                    valueRange = -1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = SurfaceElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stereo_balance_slider")
                )

                // Real-time L / R Output Meter Bars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Kiri (L)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("$leftGainPct%", style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { leftGainPct / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = SurfaceElevated
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Kanan (R)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("$rightGainPct%", style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { rightGainPct / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = SurfaceElevated
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Preamp Gain
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Penguatan Lembut (Preamp)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "%+.1f dB".format(mixerState.preampDb),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = mixerState.preampDb,
                    onValueChange = onPreampChange,
                    valueRange = -6f..6f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preamp_slider")
                )

                // Mono Fold-down Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Audio Mono (L + R)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Nyaman saat memakai satu earphone",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = mixerState.isMono,
                        onCheckedChange = onMonoChange,
                        modifier = Modifier.testTag("mono_audio_switch")
                    )
                }
            }
        }

        // Card 2: Simple 5-Band Equalizer
        item {
            MixerSectionCard(
                title = "Equalizer Sederhana",
                icon = Icons.Rounded.GraphicEq,
                headerTrailing = {
                    Switch(
                        checked = mixerState.eqEnabled,
                        onCheckedChange = onToggleEq,
                        modifier = Modifier.testTag("eq_master_switch")
                    )
                }
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(EqualizerPreset.entries) { preset ->
                        FilterChip(
                            selected = mixerState.selectedPreset == preset,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(preset.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("eq_preset_${preset.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    mixerState.bandLevelsMb.forEachIndexed { index, levelMb ->
                        val freqHz = mixerState.bandCenterFreqsHz.getOrElse(index) { 1000 }
                        val freqLabel = if (freqHz >= 1000) {
                            "${(freqHz / 1000f).let { if (it % 1f == 0f) it.toInt().toString() else "%.1f".format(it) }}k"
                        } else {
                            "${freqHz}Hz"
                        }
                        VerticalEqFader(
                            freqLabel = freqLabel,
                            levelMb = levelMb,
                            minMb = mixerState.minBandMb,
                            maxMb = mixerState.maxBandMb,
                            enabled = mixerState.eqEnabled,
                            onLevelChange = { newMb -> onBandLevelChange(index, newMb) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("eq_band_$index")
                        )
                    }
                }
            }
        }

        // Card 3: Warmth & Spatial Effects
        item {
            MixerSectionCard(
                title = "Kedalaman & Ruang Suara",
                icon = Icons.Rounded.SurroundSound
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Bass Boost", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${(mixerState.bassBoostStrength / 10f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Slider(
                    value = mixerState.bassBoostStrength.toFloat(),
                    onValueChange = { onBassBoostChange(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bass_boost_slider")
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Ruang Akustik (Virtualizer)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${(mixerState.virtualizerStrength / 10f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Slider(
                    value = mixerState.virtualizerStrength.toFloat(),
                    onValueChange = { onVirtualizerChange(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("virtualizer_slider")
                )
            }
        }

        // Card 4: Speed & Pitch
        item {
            MixerSectionCard(
                title = "Tempo & Karakter Nada",
                icon = Icons.Rounded.Speed
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Kecepatan Putar", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "%.2fx".format(mixerState.playbackSpeed),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = mixerState.playbackSpeed,
                    onValueChange = onPlaybackSpeedChange,
                    valueRange = 0.75f..1.5f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playback_speed_slider")
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Nada (Pitch)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "%.2fx".format(mixerState.playbackPitch),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Slider(
                    value = mixerState.playbackPitch,
                    onValueChange = onPlaybackPitchChange,
                    valueRange = 0.8f..1.2f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playback_pitch_slider")
                )
            }
        }
    }
}

@Composable
private fun MixerSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    headerTrailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(0.5.dp, SoftOutlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                headerTrailing?.invoke()
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun VerticalEqFader(
    freqLabel: String,
    levelMb: Int,
    minMb: Int,
    maxMb: Int,
    enabled: Boolean,
    onLevelChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val span = (maxMb - minMb).coerceAtLeast(1)
    val fraction = ((levelMb - minMb).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    val primaryColor = if (enabled) MaterialTheme.colorScheme.primary else TextMuted
    val trackColor = SurfaceElevated
    val centerLineColor = SoftOutlineVariant

    var boxHeightPx by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "%+.0f".format(levelMb / 100f),
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else TextMuted
        )
        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .width(48.dp)
                .onSizeChanged { boxHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(enabled, minMb, maxMb) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val newFrac = (1f - (offset.y / boxHeightPx)).coerceIn(0f, 1f)
                        onLevelChange((minMb + newFrac * span).roundToInt())
                    }
                }
                .pointerInput(enabled, minMb, maxMb) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val newFrac = (1f - (change.position.y / boxHeightPx)).coerceIn(0f, 1f)
                        onLevelChange((minMb + newFrac * span).roundToInt())
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackWidth = 8.dp.toPx()
                val left = (size.width - trackWidth) / 2f
                val paddingY = 10.dp.toPx()
                val usableHeight = (size.height - paddingY * 2f).coerceAtLeast(1f)
                val centerY = paddingY + usableHeight * 0.5f

                // Track background
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, paddingY),
                    size = Size(trackWidth, usableHeight),
                    cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
                )

                // Zero dB tick mark
                drawLine(
                    color = centerLineColor,
                    start = Offset(left - 6.dp.toPx(), centerY),
                    end = Offset(left + trackWidth + 6.dp.toPx(), centerY),
                    strokeWidth = 1.5.dp.toPx()
                )

                // Active fill from center to thumb
                val thumbY = paddingY + usableHeight * (1f - fraction)
                val fillTop = minOf(centerY, thumbY)
                val fillHeight = kotlin.math.abs(centerY - thumbY)
                if (fillHeight > 1f) {
                    drawRoundRect(
                        color = primaryColor.copy(alpha = 0.7f),
                        topLeft = Offset(left, fillTop),
                        size = Size(trackWidth, fillHeight),
                        cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
                    )
                }

                // Soft circular thumb
                drawCircle(
                    color = primaryColor,
                    radius = 9.dp.toPx(),
                    center = Offset(size.width / 2f, thumbY)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = freqLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
