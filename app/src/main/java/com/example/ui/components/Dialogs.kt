package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.BuildConfig
import com.example.model.LrcParser
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KyoutifyAccentTheme
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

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

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                LiquidGlassTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama playlist") },
                    placeholder = { Text("Misal: Senja Tenang") },
                    singleLine = true,
                    modifier = Modifier.testTag("playlist_name_input")
                )
                LiquidGlassTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Catatan singkat (opsional)") },
                    placeholder = { Text("Lagu lembut sebelum tidur") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.testTag("playlist_desc_input")
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassButton(
                        onClick = onDismiss,
                        prominent = false,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Batal")
                    }
                    LiquidGlassButton(
                        onClick = { onConfirm(name, description) },
                        enabled = name.isNotBlank(),
                        prominent = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("playlist_confirm_button")
                    ) {
                        Text(confirmLabel)
                    }
                }
            }
        }
    }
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
        containerColor = SurfaceElevated.copy(alpha = 0.96f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Tambah ke Playlist",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${track.title} — ${track.artist}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(16.dp))

            LiquidGlassButton(
                onClick = {
                    onDismiss()
                    onCreateNewPlaylist()
                },
                prominent = true,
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
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            onClick = {
                                onSelectPlaylist(playlist.id)
                                onDismiss()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGlassBox(
                                    modifier = Modifier.size(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    elevated = true
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LibraryMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${playlist.trackCount} lagu",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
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
                    Text(
                        text = "Lirik Tersinkron",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                LiquidGlassBox(
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LiquidGlassPill(
                            selected = !tapSyncMode,
                            onClick = { tapSyncMode = false },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Tulis / Edit",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (!tapSyncMode) TextPrimary else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        LiquidGlassPill(
                            selected = tapSyncMode,
                            onClick = {
                                stampedLines.clear()
                                syncCursor = 0
                                tapSyncMode = true
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Ketuk Sinkron",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (tapSyncMode) TextPrimary else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!tapSyncMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassButton(
                            onClick = onImportLrcFile,
                            prominent = false,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_lrc_button")
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Impor .lrc", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        LiquidGlassButton(
                            onClick = {
                                val stamp = LrcParser.formatTimestamp(currentPlaybackPositionMs)
                                lrcText = if (lrcText.isBlank()) "$stamp " else "$lrcText\n$stamp "
                            },
                            prominent = false,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("insert_timestamp_button")
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+ Waktu", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    LiquidGlassButton(
                        onClick = onAutoFetchLyrics,
                        enabled = !isFetchingRemote,
                        prominent = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auto_fetch_lyrics_dialog_button")
                    ) {
                        Icon(KyoutifyIcons.CloudFetch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isFetchingRemote) "Mencari lirik…" else "Cari Lirik Otomatis")
                    }

                    LiquidGlassTextField(
                        value = lrcText,
                        onValueChange = { lrcText = it },
                        label = { Text("Format LRC / ELRC / Dwi-Bahasa") },
                        placeholder = {
                            Text("[00:12.40]Baris asli || Terjemahan\n[00:18.00]Baris kedua lirik")
                        },
                        supportingText = {
                            Text("Tips dwi-bahasa: pisahkan dengan \"||\" atau gunakan timestamp sama di baris berikutnya.")
                        },
                        singleLine = false,
                        minLines = 5,
                        maxLines = 8,
                        textStyle = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.testTag("lyrics_text_input")
                    )
                } else {
                    if (strippedLines.isEmpty()) {
                        Text(
                            text = "Tempel dulu teks lirik (satu baris per kalimat) di tab \"Tulis / Edit\", lalu kembali ke sini untuk menyinkronkannya sambil memutar lagu.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        val activeLine = strippedLines.getOrNull(syncCursor)
                        LiquidGlassCard(
                            shape = RoundedCornerShape(18.dp),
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
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        LiquidGlassButton(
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
                            prominent = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tap_stamp_button")
                        ) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ketuk Saat Baris Ini Dinyanyikan")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassButton(
                        onClick = onDismiss,
                        prominent = false,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Batal")
                    }
                    LiquidGlassButton(
                        onClick = {
                            val finalRaw = if (tapSyncMode && stampedLines.isNotEmpty()) {
                                stampedLines.joinToString("\n")
                            } else {
                                lrcText
                            }
                            onSave(finalRaw)
                        },
                        prominent = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_lyrics_button")
                    ) {
                        Text("Simpan Lirik")
                    }
                }
            }
        }
    }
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Edit Info & Sampul",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LiquidGlassBox(
                        shape = RoundedCornerShape(16.dp),
                        elevated = true
                    ) {
                        KyoutifyAlbumArt(
                            artworkUri = pickedCoverUri?.toString() ?: track.artworkUri,
                            contentDescription = "Pratinjau sampul",
                            size = 68.dp,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            prominent = false,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_album_art_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pilih Sampul", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        LiquidGlassButton(
                            onClick = onAutoFetchMetadata,
                            enabled = !isFetchingRemote,
                            prominent = true,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auto_fetch_metadata_dialog_button")
                        ) {
                            Icon(KyoutifyIcons.CloudFetch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFetchingRemote) "Mencari…" else "Cari Sampul",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                LiquidGlassTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul lagu") },
                    singleLine = true
                )
                LiquidGlassTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artis") },
                    singleLine = true
                )
                LiquidGlassTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text("Album") },
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassButton(
                        onClick = onDismiss,
                        prominent = false,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Batal")
                    }
                    LiquidGlassButton(
                        onClick = { onSave(title, artist, album, pickedCoverUri) },
                        enabled = title.isNotBlank(),
                        prominent = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_tag_button")
                    ) {
                        Text("Simpan")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeAndBackupSheet(
    currentTheme: KyoutifyAccentTheme,
    dynamicArtworkEnabled: Boolean,
    amoledDarkEnabled: Boolean,
    onToggleDynamicArtwork: (Boolean) -> Unit,
    onToggleAmoledDark: (Boolean) -> Unit,
    onSelectTheme: (KyoutifyAccentTheme) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportStatsCsv: () -> Unit = {},
    onOpenFolderBlacklist: () -> Unit = {},
    onOpenLibraryHealth: () -> Unit = {},
    isCheckingUpdate: Boolean = false,
    updateStatusMessage: String? = null,
    customUpdateSource: String = "",
    hasPendingUpdate: Boolean = false,
    onCheckForUpdate: () -> Unit = {},
    onOpenUpdateDetails: () -> Unit = {},
    onSaveCustomUpdateSource: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    var editingUpdateSource by remember { mutableStateOf(false) }
    var draftUpdateSource by remember(customUpdateSource) {
        mutableStateOf(
            customUpdateSource.ifBlank { BuildConfig.UPDATE_MANIFEST_URL.ifBlank { BuildConfig.UPDATE_REPO } }
        )
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated.copy(alpha = 0.96f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Tampilan & Cadangan",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )

            LiquidGlassCard(
                shape = RoundedCornerShape(18.dp),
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
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Warna lembut mengikuti sampul lagu yang sedang diputar",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = dynamicArtworkEnabled,
                        onCheckedChange = onToggleDynamicArtwork,
                        modifier = Modifier.testTag("dynamic_artwork_theme_switch")
                    )
                }
            }

            LiquidGlassCard(
                shape = RoundedCornerShape(18.dp),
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
                            text = "Mode AMOLED Hitam Pekat",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Latar benar-benar hitam untuk layar OLED",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = amoledDarkEnabled,
                        onCheckedChange = onToggleAmoledDark,
                        modifier = Modifier.testTag("amoled_dark_switch")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (dynamicArtworkEnabled) "Palet Cadangan (Saat Tanpa Sampul)" else "Palet Aksen Lembut",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KyoutifyAccentTheme.entries.forEach { theme ->
                        val selected = theme == currentTheme
                        LiquidGlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            BorderStroke(1.5.dp, theme.primary),
                                            RoundedCornerShape(16.dp)
                                        )
                                    } else Modifier
                                )
                                .testTag("accent_theme_${theme.name.lowercase()}"),
                            shape = RoundedCornerShape(16.dp),
                            tintColor = theme.primary,
                            elevated = selected,
                            onClick = { onSelectTheme(theme) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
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
                                    color = TextPrimary,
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
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassButton(
                        onClick = {
                            onDismiss()
                            onExportBackup()
                        },
                        prominent = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_backup_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ekspor .json", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    LiquidGlassButton(
                        onClick = {
                            onDismiss()
                            onImportBackup()
                        },
                        prominent = false,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_backup_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Impor .json", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                LiquidGlassButton(
                    onClick = {
                        onDismiss()
                        onExportStatsCsv()
                    },
                    prominent = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_stats_csv_button")
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ekspor Statistik Dengarkan (.csv)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = "Cadangan .json mencakup playlist, favorit, lirik .lrc, metadata, mood, bookmark & statistik. CSV berisi rekap putaran per lagu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pengelolaan Pustaka Audio",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassButton(
                        onClick = {
                            onDismiss()
                            onOpenFolderBlacklist()
                        },
                        prominent = false,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_folder_blacklist_sheet_button")
                    ) {
                        Icon(KyoutifyIcons.FolderOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Filter Folder", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    LiquidGlassButton(
                        onClick = {
                            onDismiss()
                            onOpenLibraryHealth()
                        },
                        prominent = false,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_library_health_sheet_button")
                    ) {
                        Icon(KyoutifyIcons.HealthScan, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cek Duplikat", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pembaruan Aplikasi",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassButton(
                        onClick = onCheckForUpdate,
                        enabled = !isCheckingUpdate,
                        prominent = hasPendingUpdate,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("check_updates_button")
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCheckingUpdate) "Memeriksa…" else "Periksa Pembaruan",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasPendingUpdate) {
                        LiquidGlassButton(
                            onClick = {
                                onDismiss()
                                onOpenUpdateDetails()
                            },
                            prominent = true,
                            modifier = Modifier.testTag("open_update_details_from_sheet_button")
                        ) {
                            Icon(KyoutifyIcons.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Update", maxLines = 1)
                        }
                    }
                }

                if (!updateStatusMessage.isNullOrBlank()) {
                    Text(
                        text = updateStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasPendingUpdate) MaterialTheme.colorScheme.primary else TextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { editingUpdateSource = !editingUpdateSource }) {
                        Text(
                            text = if (editingUpdateSource) "Tutup Sumber Rilis" else "Atur Sumber Rilis",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }

                if (editingUpdateSource) {
                    LiquidGlassTextField(
                        value = draftUpdateSource,
                        onValueChange = { draftUpdateSource = it },
                        label = { Text("Repo GitHub (owner/repo) atau URL JSON") },
                        placeholder = { Text("contoh: user/kyoutify") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LiquidGlassButton(
                        onClick = {
                            onSaveCustomUpdateSource(draftUpdateSource.trim())
                            editingUpdateSource = false
                        },
                        prominent = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Simpan & Periksa Sekarang")
                    }
                }
            }
        }
    }
}
