package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AudioLabPreset
import com.example.model.AudioMixerState
import com.example.model.AudioOutputType
import com.example.model.EqualizerPreset
import com.example.ui.components.KyoutifyIcons
import com.example.ui.components.LiquidGlassBox
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SoftOutlineVariant
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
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
    onSelectAudioLabPreset: (AudioLabPreset) -> Unit = {},
    onReverbChange: (Float) -> Unit = {},
    onSpatial8dChange: (Float) -> Unit = {},
    onVinylWarmthChange: (Float) -> Unit = {},
    onAutoLevelChange: (Boolean) -> Unit,
    onReplayGainChange: (Boolean) -> Unit = {},
    onReplayGainPreampChange: (Float) -> Unit = {},
    onGaplessChange: (Boolean) -> Unit = {},
    onSkipSilenceChange: (Boolean) -> Unit = {},
    onWindDownChange: (Boolean) -> Unit = {},
    onAutoGenreTimeEqChange: (Boolean) -> Unit = {},
    onCrossfadeChange: (Int) -> Unit,
    onAutoDeviceProfileChange: (Boolean) -> Unit,
    onAmbientRainChange: (Float) -> Unit,
    onAmbientCafeChange: (Float) -> Unit,
    onAmbientFireChange: (Float) -> Unit,
    onAmbientVinylChange: (Float) -> Unit,
    onVocalReductionChange: (Float) -> Unit = {},
    onOpenThemeBackup: () -> Unit,
    onResetAll: () -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val deviceIcon = when (mixerState.activeOutputType) {
        AudioOutputType.SPEAKER -> Icons.Rounded.Speaker
        AudioOutputType.WIRED_HEADSET -> Icons.Rounded.Headphones
        AudioOutputType.BLUETOOTH -> Icons.Rounded.BluetoothAudio
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 10.dp,
            bottom = bottomContentPadding + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Liquid Glass Studio Header
        item {
            LiquidGlassCard(
                elevated = true,
                tintColor = MaterialTheme.colorScheme.primary
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DSP STUDIO // LIQUID GLASS",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                            Text(
                                text = "Studio Audio",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = TextPrimary
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiquidGlassIconButton(
                                onClick = onOpenThemeBackup,
                                size = 48.dp,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("mixer_theme_backup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = "Tema dan cadangan data",
                                    tint = TextPrimary
                                )
                            }

                            LiquidGlassPill(
                                selected = false,
                                onClick = onResetAll,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                                modifier = Modifier.testTag("mixer_reset_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = null,
                                        tint = TextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Reset",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassMetricChip(
                            icon = deviceIcon,
                            label = mixerState.activeOutputType.label,
                            accent = MaterialTheme.colorScheme.primary
                        )
                        GlassMetricChip(
                            icon = KyoutifyIcons.SpatialWave,
                            label = "Lab: ${mixerState.audioLabPreset.displayName}",
                            accent = MaterialTheme.colorScheme.secondary
                        )
                        GlassMetricChip(
                            icon = Icons.Rounded.GraphicEq,
                            label = if (mixerState.eqEnabled) "EQ: ${mixerState.selectedPreset.displayName}" else "EQ Nonaktif",
                            accent = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        // Card 1: Audio Lab DSP (Slowed + Reverb, 8D Spatial, Vinyl Warmth, Nightcore)
        item {
            MixerSectionCard(
                title = "Lab Efek Audio (Real-Time DSP)",
                icon = KyoutifyIcons.SpatialWave,
                tintColor = MaterialTheme.colorScheme.secondary
            ) {
                Text(
                    text = mixerState.audioLabPreset.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val selectable = AudioLabPreset.entries.filter { it != AudioLabPreset.CUSTOM }
                    items(selectable, key = { it.name }) { preset ->
                        val selected = mixerState.audioLabPreset == preset
                        val icon = when (preset) {
                            AudioLabPreset.NORMAL -> Icons.Rounded.GraphicEq
                            AudioLabPreset.SLOWED_REVERB -> Icons.Rounded.AutoAwesome
                            AudioLabPreset.SPATIAL_8D -> KyoutifyIcons.SpatialWave
                            AudioLabPreset.VINYL_WARMTH -> KyoutifyIcons.VinylLab
                            AudioLabPreset.NIGHTCORE -> Icons.Rounded.Speed
                            AudioLabPreset.CUSTOM -> Icons.Rounded.GraphicEq
                        }
                        val cardAccent = when (preset) {
                            AudioLabPreset.SLOWED_REVERB -> MaterialTheme.colorScheme.tertiary
                            AudioLabPreset.SPATIAL_8D -> MaterialTheme.colorScheme.primary
                            AudioLabPreset.VINYL_WARMTH -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        LiquidGlassBox(
                            shape = RoundedCornerShape(18.dp),
                            tintColor = cardAccent,
                            elevated = selected,
                            onClick = { onSelectAudioLabPreset(preset) },
                            modifier = Modifier
                                .width(138.dp)
                                .testTag("audio_lab_preset_${preset.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            if (selected) {
                                                listOf(cardAccent.copy(alpha = 0.34f), cardAccent.copy(alpha = 0.14f))
                                            } else {
                                                listOf(Color.White.copy(alpha = 0.07f), SurfaceElevated.copy(alpha = 0.45f))
                                            }
                                        )
                                    )
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) cardAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (preset == AudioLabPreset.NORMAL) "Jernih 1.0x"
                                    else "Tempo ${"%.2f".format(preset.speed)}x",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (selected) cardAccent else TextMuted
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LabEffectSliderRow(
                    label = "Gema Ruang (Stereo Reverb)",
                    value = mixerState.reverbAmount,
                    accent = MaterialTheme.colorScheme.tertiary,
                    onValueChange = onReverbChange,
                    testTag = "lab_reverb_slider"
                )
                LabEffectSliderRow(
                    label = "Orbit 8D Spatial (Auto-Pan 360°)",
                    value = mixerState.spatial8dAmount,
                    accent = MaterialTheme.colorScheme.primary,
                    onValueChange = onSpatial8dChange,
                    testTag = "lab_spatial_8d_slider"
                )
                LabEffectSliderRow(
                    label = "Kehangatan Vinyl Analog",
                    value = mixerState.vinylWarmthAmount,
                    accent = MaterialTheme.colorScheme.secondary,
                    onValueChange = onVinylWarmthChange,
                    testTag = "lab_vinyl_warmth_slider"
                )
            }
        }

        // Card 2: 5-Band Equalizer
        item {
            MixerSectionCard(
                title = "Equalizer 5-Band (DSP)",
                icon = Icons.Rounded.GraphicEq,
                headerTrailing = {
                    Switch(
                        checked = mixerState.eqEnabled,
                        onCheckedChange = onToggleEq,
                        modifier = Modifier.testTag("eq_master_switch")
                    )
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Preset EQ Otomatis (Genre & Waktu)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = mixerState.activeAutoEqReason
                                ?: "Sesuaikan karakter suara otomatis sesuai genre & jam",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (mixerState.activeAutoEqReason != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Switch(
                        checked = mixerState.autoGenreTimeEqEnabled,
                        onCheckedChange = onAutoGenreTimeEqChange,
                        modifier = Modifier.testTag("auto_genre_time_eq_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(EqualizerPreset.entries) { preset ->
                        LiquidGlassPill(
                            selected = mixerState.selectedPreset == preset,
                            onClick = { onSelectPreset(preset) },
                            modifier = Modifier.testTag("eq_preset_${preset.name.lowercase()}")
                        ) {
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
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

        // Card 3: Output Device Auto-Profile & Normalization
        item {
            MixerSectionCard(
                title = "Perangkat, Normalisasi & Transisi",
                icon = deviceIcon
            ) {
                LiquidGlassBox(
                    shape = RoundedCornerShape(16.dp),
                    tintColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = deviceIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Output Aktif: ${mixerState.activeOutputType.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Setelan EQ & mixer otomatis tersimpan per output",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                MixerSwitchRow(
                    title = "Profil Otomatis Perangkat",
                    subtitle = "Muat ulang profil saat ganti earphone / speaker",
                    checked = mixerState.autoDeviceProfileEnabled,
                    onCheckedChange = onAutoDeviceProfileChange,
                    testTag = "auto_device_profile_switch"
                )
                MixerSwitchRow(
                    title = "Normalisasi Volume (Auto-Level)",
                    subtitle = "Samakan kenyaringan antar lagu secara halus",
                    checked = mixerState.autoLevelEnabled,
                    onCheckedChange = onAutoLevelChange,
                    testTag = "auto_level_switch"
                )
                MixerSwitchRow(
                    title = "Normalisasi ReplayGain",
                    subtitle = "Baca tag ReplayGain / R128 per lagu antar album",
                    checked = mixerState.replayGainEnabled,
                    onCheckedChange = onReplayGainChange,
                    testTag = "replay_gain_switch"
                )

                if (mixerState.replayGainEnabled) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Preamp ReplayGain", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "%+.1f dB".format(mixerState.replayGainPreampDb),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = mixerState.replayGainPreampDb,
                        onValueChange = onReplayGainPreampChange,
                        valueRange = -6f..6f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("replay_gain_preamp_slider")
                    )
                }

                MixerSwitchRow(
                    title = "Pemutaran Tanpa Jeda (Gapless)",
                    subtitle = "Transisi mulus untuk album live atau bersambung",
                    checked = mixerState.gaplessEnabled,
                    onCheckedChange = onGaplessChange,
                    testTag = "gapless_switch"
                )
                MixerSwitchRow(
                    title = "Lewati Bagian Hening (Skip Silence)",
                    subtitle = "Pangkas jeda senyap panjang secara real-time",
                    checked = mixerState.skipSilenceEnabled,
                    onCheckedChange = onSkipSilenceChange,
                    testTag = "skip_silence_switch"
                )
                MixerSwitchRow(
                    title = "Mode Wind-Down Malam",
                    subtitle = "Kecilkan volume & lembutkan treble jelang timer tidur habis",
                    checked = mixerState.windDownOnSleepTimer,
                    onCheckedChange = onWindDownChange,
                    testTag = "wind_down_switch"
                )
            }
        }

        // Card 4: Audio Balance & Stereo Channel Mixer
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
                    val label = when {
                        mixerState.stereoBalance < -0.04f -> "Kiri ${(-mixerState.stereoBalance * 100).roundToInt()}%"
                        mixerState.stereoBalance > 0.04f -> "Kanan ${(mixerState.stereoBalance * 100).roundToInt()}%"
                        else -> "Seimbang (Tengah)"
                    }
                    LiquidGlassPill(
                        selected = kotlin.math.abs(mixerState.stereoBalance) < 0.04f,
                        onClick = { onStereoBalanceChange(0f) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("balance_center_button")
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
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
                    valueRange = -12f..12f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preamp_slider")
                )

                MixerSwitchRow(
                    title = "Audio Mono (L + R)",
                    subtitle = "Nyaman saat memakai satu earphone",
                    checked = mixerState.isMono,
                    onCheckedChange = onMonoChange,
                    testTag = "mono_audio_switch"
                )
            }
        }

        // Card 5: Warmth, Spatial Widener, Crossfade & Karaoke Sing
        item {
            MixerSectionCard(
                title = "Kedalaman, Crossfade & Karaoke",
                icon = Icons.Rounded.SurroundSound
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Bass Boost (Low-Shelf 95Hz)", style = MaterialTheme.typography.titleSmall)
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
                    Text("Ruang Akustik (Mid/Side Widener)", style = MaterialTheme.typography.titleSmall)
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

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Crossfade Transisi Lagu", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (mixerState.crossfadeSeconds == 0) {
                            "Gapless (0 dtk)"
                        } else {
                            "${mixerState.crossfadeSeconds} detik"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = mixerState.crossfadeSeconds.toFloat(),
                    onValueChange = { onCrossfadeChange(it.roundToInt()) },
                    valueRange = 0f..10f,
                    steps = 9,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crossfade_slider")
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mode Karaoke Sing (Redam Vokal)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Kurangi vokal tengah stereo untuk bernyanyi bersama lirik ELRC",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${(mixerState.vocalReductionAmount * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Slider(
                    value = mixerState.vocalReductionAmount,
                    onValueChange = onVocalReductionChange,
                    valueRange = 0f..1f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vocal_reduction_slider")
                )
            }
        }

        // Card 6: Ambient Sound Layering (Procedural Synth)
        item {
            MixerSectionCard(
                title = "Lapisan Suara Ambien",
                icon = Icons.Rounded.Spa
            ) {
                Text(
                    text = "Padukan suasana lembut di belakang lagu untuk fokus atau relaksasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                AmbientSliderRow(
                    label = "Hujan Lembut",
                    value = mixerState.ambientRainVolume,
                    onValueChange = onAmbientRainChange,
                    testTag = "ambient_rain_slider"
                )
                AmbientSliderRow(
                    label = "Kafe Tenang",
                    value = mixerState.ambientCafeVolume,
                    onValueChange = onAmbientCafeChange,
                    testTag = "ambient_cafe_slider"
                )
                AmbientSliderRow(
                    label = "Api Unggun",
                    value = mixerState.ambientFireVolume,
                    onValueChange = onAmbientFireChange,
                    testTag = "ambient_fire_slider"
                )
                AmbientSliderRow(
                    label = "Vinyl Klasik",
                    value = mixerState.ambientVinylVolume,
                    onValueChange = onAmbientVinylChange,
                    testTag = "ambient_vinyl_slider"
                )
            }
        }

        // Card 7: Speed & Pitch (terhubung dengan preset Lab Audio)
        item {
            MixerSectionCard(
                title = "Tempo & Karakter Nada",
                icon = Icons.Rounded.Speed
            ) {
                Text(
                    text = "Preset Lab Efek Audio (Slowed + Reverb / Nightcore) ikut menyelaraskan tempo & nada di sini secara otomatis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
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
private fun GlassMetricChip(
    icon: ImageVector,
    label: String,
    accent: Color
) {
    LiquidGlassBox(
        shape = RoundedCornerShape(50),
        tintColor = accent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MixerSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun LabEffectSliderRow(
    label: String,
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Text(
            text = "${(value * 100f).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
            color = accent
        )
    }
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = 0f..1f,
        colors = SliderDefaults.colors(
            thumbColor = accent,
            activeTrackColor = accent,
            inactiveTrackColor = SurfaceElevated
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun AmbientSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Text(
            text = "${(value * 100f).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = 0f..1f,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun MixerSectionCard(
    title: String,
    icon: ImageVector,
    tintColor: Color = MaterialTheme.colorScheme.primary,
    headerTrailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        tintColor = tintColor,
        modifier = Modifier.fillMaxWidth()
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
                    LiquidGlassBox(
                        shape = RoundedCornerShape(12.dp),
                        tintColor = tintColor,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tintColor,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(20.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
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
    val trackColor = SurfaceElevated.copy(alpha = 0.72f)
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

                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, paddingY),
                    size = Size(trackWidth, usableHeight),
                    cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
                )

                drawLine(
                    color = centerLineColor,
                    start = Offset(left - 6.dp.toPx(), centerY),
                    end = Offset(left + trackWidth + 6.dp.toPx(), centerY),
                    strokeWidth = 1.5.dp.toPx()
                )

                val thumbY = paddingY + usableHeight * (1f - fraction)
                val fillTop = minOf(centerY, thumbY)
                val fillHeight = kotlin.math.abs(centerY - thumbY)
                if (fillHeight > 1f) {
                    drawRoundRect(
                        color = primaryColor.copy(alpha = 0.78f),
                        topLeft = Offset(left, fillTop),
                        size = Size(trackWidth, fillHeight),
                        cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
                    )
                }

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
