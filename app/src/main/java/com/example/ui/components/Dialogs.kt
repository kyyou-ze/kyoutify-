package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LrcParser
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.example.ui.theme.KyoutifyAccentTheme
import com.example.ui.theme.SoftOutlineVariant
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated

@Composable
fun PlaylistEditorDialog(
    title: String,
    initialName: String = "",
    initialDescription: String = "",
    confirmLabel: String = "Simpan",
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama playlist") },
                    placeholder = { Text("Misal: Senja Tenang") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Catatan singkat (opsional)") },
                    placeholder = { Text("Lagu lembut sebelum tidur") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_desc_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, description) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("playlist_confirm_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistBottomSheet(
    track: Track,
    playlists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Long) -> Unit,
    onCreateNewPlaylist: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Tambah ke Playlist",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${track.title} — ${track.artist}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(16.dp))

            FilledTonalButton(
                onClick = {
                    onDismiss()
                    onCreateNewPlaylist()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_create_playlist_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buat Playlist Baru")
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (playlists.isEmpty()) {
                Text(
                    text = "Belum ada playlist kustom. Buat playlist pertamamu di atas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectPlaylist(playlist.id)
                                    onDismiss()
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceCard,
                            border = BorderStroke(0.5.dp, SoftOutlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier.size(42.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LibraryMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${playlist.trackCount} lagu",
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
    }
}

@Composable
fun LyricsEditorDialog(
    track: Track,
    initialRawLrc: String,
    currentPlaybackPositionMs: Long,
    isFetchingRemote: Boolean = false,
    onAutoFetchLyrics: () -> Unit = {},
    onImportLrcFile: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var lrcText by remember(initialRawLrc) { mutableStateOf(initialRawLrc) }
    var tapSyncMode by remember { mutableStateOf(false) }

    val strippedLines = remember(lrcText) {
        LrcParser.stripAllTimestamps(lrcText)
            .lines()
            .filter { it.isNotBlank() }
    }
    var syncCursor by remember(tapSyncMode) { mutableIntStateOf(0) }
    val stampedLines = remember(tapSyncMode) { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = {
            Column {
                Text(
                    text = "Lirik Tersinkron",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !tapSyncMode,
                        onClick = { tapSyncMode = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) {
                        Text("Tulis / Edit")
                    }
                    SegmentedButton(
                        selected = tapSyncMode,
                        onClick = {
                            stampedLines.clear()
                            syncCursor = 0
                            tapSyncMode = true
                        },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) {
                        Text("Ketuk Sinkron")
                    }
                }

                if (!tapSyncMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onImportLrcFile,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_lrc_button")
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Impor .lrc", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = {
                                val stamp = LrcParser.formatTimestamp(currentPlaybackPositionMs)
                                lrcText = if (lrcText.isBlank()) "$stamp " else "$lrcText\n$stamp "
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("insert_timestamp_button")
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+ Waktu", maxLines = 1)
                        }
                    }

                    FilledTonalButton(
                        onClick = onAutoFetchLyrics,
                        enabled = !isFetchingRemote,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auto_fetch_lyrics_dialog_button")
                    ) {
                        Icon(KyoutifyIcons.CloudFetch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isFetchingRemote) "Mencari lirik…" else "Cari Lirik Otomatis")
                    }

                    OutlinedTextField(
                        value = lrcText,
                        onValueChange = { lrcText = it },
                        label = { Text("Format LRC / ELRC / Dwi-Bahasa") },
                        placeholder = {
                            Text("[00:12.40]Baris asli || Terjemahan\n[00:18.00]Baris kedua lirik")
                        },
                        supportingText = {
                            Text("Tips dwi-bahasa: pisahkan dengan \"||\" atau gunakan timestamp sama di baris berikutnya.")
                        },
                        minLines = 6,
                        maxLines = 9,
                        textStyle = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lyrics_text_input")
                    )
                } else {
                    if (strippedLines.isEmpty()) {
                        Text(
                            text = "Tempel dulu teks lirik (satu baris per kalimat) di tab \"Tulis / Edit\", lalu kembali ke sini untuk menyinkronkannya sambil memutar lagu.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val activeLine = strippedLines.getOrNull(syncCursor)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceCard,
                            border = BorderStroke(0.5.dp, SoftOutlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (activeLine != null) {
                                        "Baris ${syncCursor + 1} dari ${strippedLines.size}"
                                    } else {
                                        "Semua baris selesai disinkronkan!"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = activeLine ?: "Ketuk Simpan Lirik untuk menerapkan.",
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (syncCursor < strippedLines.size) {
                                    val stamp = LrcParser.formatTimestamp(currentPlaybackPositionMs)
                                    stampedLines.add("$stamp${strippedLines[syncCursor]}")
                                    syncCursor++
                                    if (syncCursor >= strippedLines.size) {
                                        lrcText = stampedLines.joinToString("\n")
                                    }
                                }
                            },
                            enabled = syncCursor < strippedLines.size,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("tap_stamp_button")
                        ) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ketuk Saat Baris Ini Dinyanyikan")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalRaw = if (tapSyncMode && stampedLines.isNotEmpty()) {
                        stampedLines.joinToString("\n")
                    } else {
                        lrcText
                    }
                    onSave(finalRaw)
                },
                colors = ButtonDefaults.buttonColors(),
                modifier = Modifier.testTag("save_lyrics_button")
            ) {
                Text("Simpan Lirik")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun TrackTagEditorDialog(
    track: Track,
    isFetchingRemote: Boolean = false,
    onAutoFetchMetadata: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (title: String, artist: String, album: String, pickedCoverUri: Uri?) -> Unit
) {
    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var album by remember(track.id) { mutableStateOf(track.album) }
    var pickedCoverUri by remember(track.id) { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedCoverUri = uri
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = {
            Text("Edit Info & Sampul", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KyoutifyAlbumArt(
                        artworkUri = pickedCoverUri?.toString() ?: track.artworkUri,
                        contentDescription = "Pratinjau sampul",
                        size = 68.dp,
                        shape = RoundedCornerShape(16.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_album_art_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pilih Sampul")
                        }
                        FilledTonalButton(
                            onClick = onAutoFetchMetadata,
                            enabled = !isFetchingRemote,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auto_fetch_metadata_dialog_button")
                        ) {
                            Icon(KyoutifyIcons.CloudFetch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isFetchingRemote) "Mencari…" else "Cari Sampul & Lirik", maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul lagu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artis") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text("Album") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, artist, album, pickedCoverUri) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_tag_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeAndBackupSheet(
    currentTheme: KyoutifyAccentTheme,
    dynamicArtworkEnabled: Boolean,
    onToggleDynamicArtwork: (Boolean) -> Unit,
    onSelectTheme: (KyoutifyAccentTheme) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onOpenFolderBlacklist: () -> Unit = {},
    onOpenLibraryHealth: () -> Unit = {},
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Tampilan & Cadangan",
                style = MaterialTheme.typography.titleLarge
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(0.5.dp, SoftOutlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sesuaikan Tema dengan Sampul Lagu",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Warna lembut mengikuti sampul lagu yang sedang diputar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    androidx.compose.material3.Switch(
                        checked = dynamicArtworkEnabled,
                        onCheckedChange = onToggleDynamicArtwork,
                        modifier = Modifier.testTag("dynamic_artwork_theme_switch")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (dynamicArtworkEnabled) "Palet Cadangan (Saat Tanpa Sampul)" else "Palet Aksen Lembut",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KyoutifyAccentTheme.entries.forEach { theme ->
                        val selected = theme == currentTheme
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTheme(theme) }
                                .testTag("accent_theme_${theme.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceCard,
                            border = BorderStroke(
                                if (selected) 1.5.dp else 0.5.dp,
                                if (selected) theme.primary else SoftOutlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(theme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = theme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = theme.displayName.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Cadangkan & Pulihkan Data Lokal",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            onDismiss()
                            onExportBackup()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_backup_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ekspor .json")
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onImportBackup()
                        },
                        border = BorderStroke(1.dp, SoftOutlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_backup_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Impor .json")
                    }
                }
                Text(
                    text = "Mencadangkan playlist kustom, lagu disukai, lirik .lrc, dan editan metadata.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pengelolaan Pustaka Audio",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenFolderBlacklist()
                        },
                        border = BorderStroke(1.dp, SoftOutlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_folder_blacklist_sheet_button")
                    ) {
                        Icon(KyoutifyIcons.FolderOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Filter Folder", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenLibraryHealth()
                        },
                        border = BorderStroke(1.dp, SoftOutlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_library_health_sheet_button")
                    ) {
                        Icon(KyoutifyIcons.HealthScan, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cek Duplikat", maxLines = 1)
                    }
                }
            }
        }
    }
}
