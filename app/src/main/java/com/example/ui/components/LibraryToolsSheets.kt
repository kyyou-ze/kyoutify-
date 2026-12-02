package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.repository.LibraryHealthReport
import com.example.model.Track
import com.example.model.formatDuration
import com.example.playback.PomodoroPhase
import com.example.playback.PomodoroState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderBlacklistSheet(
    availableFolders: List<String>,
    blacklistedFolders: Set<String>,
    onToggleFolder: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val suggestedNoisy = remember(availableFolders, blacklistedFolders) {
        (availableFolders + blacklistedFolders + listOf(
            "WhatsApp Audio",
            "WhatsApp Voice Notes",
            "CallRecordings",
            "Ringtones",
            "Notifications"
        )).distinct().sorted()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated.copy(alpha = 0.96f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = KyoutifyIcons.FolderOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Pengecualian Folder",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Sembunyikan folder nada dering, rekaman, atau pesan suara",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(suggestedNoisy) { folder ->
                    val isBlocked = folder in blacklistedFolders
                    LiquidGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        tintColor = if (isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        elevated = isBlocked,
                        onClick = { onToggleFolder(folder) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = if (isBlocked) MaterialTheme.colorScheme.error else TextSecondary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isBlocked) "Disembunyikan dari koleksi" else "Ditampilkan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = isBlocked,
                                onCheckedChange = { onToggleFolder(folder) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryHealthSheet(
    report: LibraryHealthReport?,
    isScanning: Boolean,
    onRunScan: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onExcludeFolder: (String) -> Unit,
    onRemoveImportedTrack: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated.copy(alpha = 0.96f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = KyoutifyIcons.HealthScan,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Kesehatan Pustaka Audio",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Deteksi lagu duplikat dan file rusak/tidak terbaca",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            LiquidGlassButton(
                onClick = onRunScan,
                enabled = !isScanning,
                prominent = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("run_library_health_scan_button")
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Memeriksa file audio…")
                } else {
                    Text(if (report == null) "Mulai Pindai Pustaka" else "Pindai Ulang")
                }
            }

            report?.let { r ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Grup Duplikat", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                text = "${r.duplicateGroups.size}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    LiquidGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("File Rusak/Kosong", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                text = "${r.brokenTracks.size}",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (r.brokenTracks.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                if (r.duplicateGroups.isEmpty() && r.brokenTracks.isEmpty()) {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        elevated = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Pustaka bersih! Dari ${r.scannedCount} lagu yang diperiksa, tidak ditemukan file duplikat maupun file rusak.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (r.brokenTracks.isNotEmpty()) {
                            item {
                                Text(
                                    text = "File Tidak Terbaca / Rusak",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            items(r.brokenTracks, key = { "broken_${it.id}" }) { broken ->
                                LiquidGlassCard(
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = broken.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${broken.folderName} • ${broken.artist}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (broken.isImported) {
                                            LiquidGlassIconButton(
                                                onClick = { onRemoveImportedTrack(broken.id) },
                                                size = 40.dp,
                                                tintColor = MaterialTheme.colorScheme.error
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Hapus file rusak",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            LiquidGlassPill(
                                                selected = false,
                                                onClick = { onExcludeFolder(broken.folderName) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "Sembunyikan",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (r.duplicateGroups.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Kemungkinan Lagu Duplikat",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(r.duplicateGroups) { group ->
                                LiquidGlassCard(
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val head = group.tracks.first()
                                        Text(
                                            text = "${head.title} — ${head.artist} (${group.tracks.size} salinan)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        group.tracks.forEach { dup ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onPlayTrack(dup) }
                                                    .padding(vertical = 4.dp, horizontal = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${dup.folderName} • ${formatDuration(dup.durationMs)} • ${dup.formatLabel ?: "Audio"}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (dup.isImported) {
                                                    LiquidGlassIconButton(
                                                        onClick = { onRemoveImportedTrack(dup.id) },
                                                        size = 34.dp,
                                                        tintColor = MaterialTheme.colorScheme.error
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DeleteOutline,
                                                            contentDescription = "Hapus salinan",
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
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodTagPickerDialog(
    track: Track,
    availableTags: List<String>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var customTag by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text("Tag Suasana Hati", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (availableTags + track.moodTags).distinct().forEach { tag ->
                        val active = tag in track.moodTags
                        LiquidGlassPill(
                            selected = active,
                            onClick = {
                                if (active) onRemoveTag(tag) else onAddTag(tag)
                            }
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) TextPrimary else TextSecondary
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassTextField(
                        value = customTag,
                        onValueChange = { customTag = it },
                        label = { Text("Tag kustom") },
                        placeholder = { Text("Misal: Senja, Kafe") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassIconButton(
                        onClick = {
                            if (customTag.isNotBlank()) {
                                onAddTag(customTag.trim())
                                customTag = ""
                            }
                        },
                        size = 50.dp,
                        shape = RoundedCornerShape(16.dp),
                        active = true
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah tag", tint = TextPrimary)
                    }
                }

                LiquidGlassButton(
                    onClick = onDismiss,
                    prominent = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Selesai")
                }
            }
        }
    }
}

@Composable
fun AudioTechInfoDialog(
    track: Track,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (track.isOnline) "Detail Audio Streaming" else "Detail Teknis Audio",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )

                LiquidGlassBox(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TechSpecRow(
                            "Sumber / Format",
                            track.formatLabel ?: if (track.isOnline) "Streaming Online" else "Audio Lokal"
                        )
                        TechSpecRow(
                            "Kualitas",
                            when {
                                track.isHiRes -> "Hi-Res Audio"
                                track.isOnline -> "Streaming Publik"
                                else -> "Standar"
                            }
                        )
                        if (track.sampleRateHz > 0) {
                            TechSpecRow("Sample Rate", "${track.sampleRateHz} Hz")
                        }
                        if (track.bitDepth > 0) {
                            TechSpecRow("Bit Depth", "${track.bitDepth}-bit")
                        }
                        if (track.bitrateKbps > 0) {
                            TechSpecRow("Bitrate", "${track.bitrateKbps} kbps")
                        }
                        if (!track.isOnline) {
                            TechSpecRow(
                                "ReplayGain Tag",
                                track.replayGainDb?.let { "%+.2f dB".format(it) } ?: "Auto-Level Dinamis"
                            )
                        }
                        track.genre?.let { TechSpecRow("Genre", it) }
                        TechSpecRow(if (track.isOnline) "Katalog" else "Folder", track.folderName)
                    }
                }

                LiquidGlassButton(
                    onClick = onDismiss,
                    prominent = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tutup")
                }
            }
        }
    }
}

@Composable
private fun TechSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Medium
            ),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PomodoroFocusSheet(
    pomodoro: PomodoroState,
    onStartPomodoro: (focusMinutes: Int, breakMinutes: Int) -> Unit,
    onTogglePause: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedPreset by remember { mutableIntStateOf(0) }
    val presets = listOf(
        Triple(25, 5, "Klasik • 25 mnt fokus / 5 mnt jeda"),
        Triple(50, 10, "Mendalam • 50 mnt fokus / 10 mnt jeda"),
        Triple(15, 3, "Ringkas • 15 mnt fokus / 3 mnt jeda")
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated.copy(alpha = 0.96f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = KyoutifyIcons.TimerFocus,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Mode Fokus Pomodoro Musik",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Sesi kerja terstruktur dengan jeda suara lembut otomatis",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            if (pomodoro.isActive) {
                LiquidGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (pomodoro.phase == PomodoroPhase.FOCUS) "SESI FOKUS" else "WAKTU ISTIRAHAT",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatDuration(pomodoro.remainingMs),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = JetBrainsMonoFamily
                            ),
                            color = TextPrimary
                        )
                        Text(
                            text = "Siklus selesai: ${pomodoro.completedCycles}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassButton(
                                onClick = onTogglePause,
                                prominent = true,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (pomodoro.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (pomodoro.isRunning) "Jeda" else "Lanjutkan")
                            }
                            LiquidGlassButton(
                                onClick = onStop,
                                prominent = false,
                                accentColor = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Hentikan")
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEachIndexed { idx, (_, _, label) ->
                        val selected = selectedPreset == idx
                        LiquidGlassCard(
                            shape = RoundedCornerShape(16.dp),
                            elevated = selected,
                            onClick = { selectedPreset = idx },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                LiquidGlassButton(
                    onClick = {
                        val p = presets[selectedPreset]
                        onStartPomodoro(p.first, p.second)
                        onDismiss()
                    },
                    prominent = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("start_pomodoro_button")
                ) {
                    Text("Mulai Sesi Pomodoro & Putar Musik")
                }
            }
        }
    }
}
