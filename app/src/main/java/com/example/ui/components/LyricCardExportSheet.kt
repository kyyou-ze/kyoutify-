package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.LyricLine
import com.example.model.Track
import com.example.ui.theme.BgDeep
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.SoftOutlineVariant
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricCardExportSheet(
    track: Track,
    lines: List<LyricLine>,
    initialFocusIndex: Int,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectableLines = remember(lines) { lines.filter { it.text.isNotBlank() } }

    val selectedIndices = remember(selectableLines, initialFocusIndex) {
        mutableStateListOf<Int>().apply {
            val safeStart = initialFocusIndex.coerceIn(0, (selectableLines.size - 1).coerceAtLeast(0))
            if (selectableLines.isNotEmpty()) {
                add(safeStart)
                if (safeStart + 1 < selectableLines.size) add(safeStart + 1)
            }
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Ekspor Kartu Kutipan Lirik",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Pilih hingga 4 baris lirik untuk dijadikan gambar kutipan estetik",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Live Mini Card Preview
            val previewQuotes = selectedIndices.sorted().mapNotNull { selectableLines.getOrNull(it) }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = containerColor.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KyoutifyAlbumArt(
                            artworkUri = track.artworkUri,
                            contentDescription = null,
                            size = 44.dp,
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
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
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (previewQuotes.isEmpty()) {
                        Text(
                            text = "Pilih minimal 1 baris lirik di bawah…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        previewQuotes.forEach { q ->
                            Text(
                                text = q.text,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FrauncesFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = onSurfaceColor
                            )
                            q.secondaryText?.let { sec ->
                                Text(
                                    text = sec,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = primaryColor
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "KYOUTIFY",
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryColor.copy(alpha = 0.85f)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(selectableLines) { index, line ->
                    val checked = index in selectedIndices
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (checked) containerColor.copy(alpha = 0.45f) else SurfaceCard,
                        border = BorderStroke(0.5.dp, SoftOutlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (checked) {
                                    selectedIndices.remove(index)
                                } else if (selectedIndices.size < 4) {
                                    selectedIndices.add(index)
                                } else {
                                    onFeedback("Maksimal 4 baris lirik per kartu")
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = line.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                line.secondaryText?.let { sec ->
                                    Text(
                                        text = sec,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (previewQuotes.isEmpty()) return@OutlinedButton
                        scope.launch {
                            val saved = saveLyricCardToGallery(
                                context = context,
                                track = track,
                                quotes = previewQuotes,
                                primaryColorArgb = primaryColor.toArgb(),
                                containerColorArgb = containerColor.toArgb(),
                                bgDeepArgb = BgDeep.toArgb()
                            )
                            onFeedback(
                                if (saved) "Kartu lirik tersimpan di Galeri (Pictures/Kyoutify)"
                                else "Gagal menyimpan kartu lirik"
                            )
                            if (saved) onDismiss()
                        }
                    },
                    enabled = previewQuotes.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_lyric_card_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan Gambar")
                }

                Button(
                    onClick = {
                        if (previewQuotes.isEmpty()) return@Button
                        scope.launch {
                            val shareUri = renderAndGetShareUri(
                                context = context,
                                track = track,
                                quotes = previewQuotes,
                                primaryColorArgb = primaryColor.toArgb(),
                                containerColorArgb = containerColor.toArgb(),
                                bgDeepArgb = BgDeep.toArgb()
                            )
                            if (shareUri != null) {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, shareUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(intent, "Bagikan Kartu Lirik Kyoutify")
                                )
                            } else {
                                onFeedback("Gagal menyiapkan gambar kartu")
                            }
                        }
                    },
                    enabled = previewQuotes.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_lyric_card_button")
                ) {
                    Icon(KyoutifyIcons.ShareCard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bagikan")
                }
            }
        }
    }
}

private suspend fun renderLyricCardBitmap(
    context: Context,
    track: Track,
    quotes: List<LyricLine>,
    primaryColorArgb: Int,
    containerColorArgb: Int,
    bgDeepArgb: Int
): Bitmap = withContext(Dispatchers.IO) {
    val width = 1080
    val padding = 88f

    val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 54f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val secPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColorArgb
        textSize = 36f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    val quoteText = quotes.joinToString("\n\n") { line ->
        if (line.secondaryText != null) "${line.text}\n${line.secondaryText}" else line.text
    }

    val textWidth = (width - padding * 2).toInt()
    val layout = StaticLayout.Builder
        .obtain(quoteText, 0, quoteText.length, quotePaint, textWidth)
        .setLineSpacing(12f, 1.15f)
        .build()

    val height = (420 + layout.height + 200).coerceIn(960, 1920)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(containerColorArgb, bgDeepArgb),
            null,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    // Subtle soft card overlay
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(46, 255, 255, 255)
    }
    canvas.drawRoundRect(
        RectF(44f, 44f, width - 44f, height - 44f),
        48f, 48f, cardPaint
    )

    // Load cover bitmap
    val coverBmp = loadTrackBitmap(context, track.artworkUri)
    val coverSize = 148f
    val coverRect = RectF(padding, padding, padding + coverSize, padding + coverSize)
    if (coverBmp != null) {
        val scaled = Bitmap.createScaledBitmap(coverBmp, coverSize.toInt(), coverSize.toInt(), true)
        canvas.save()
        val clipPath = android.graphics.Path().apply {
            addRoundRect(coverRect, 28f, 28f, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        canvas.drawBitmap(scaled, coverRect.left, coverRect.top, null)
        canvas.restore()
    }

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 40f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(200, 230, 235, 240)
        textSize = 32f
    }

    val metaX = padding + coverSize + 32f
    canvas.drawText(
        track.title.take(28),
        metaX,
        padding + 62f,
        titlePaint
    )
    canvas.drawText(
        track.artist.take(32),
        metaX,
        padding + 114f,
        artistPaint
    )

    // Draw quotes
    canvas.save()
    canvas.translate(padding, padding + coverSize + 96f)
    layout.draw(canvas)
    canvas.restore()

    // Kyoutify subtle footer
    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColorArgb
        textSize = 30f
        letterSpacing = 0.25f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText("KYOUTIFY", padding, height - 90f, brandPaint)

    bitmap
}

private fun loadTrackBitmap(context: Context, artworkUri: String?): Bitmap? {
    if (!artworkUri.isNullOrBlank()) {
        runCatching {
            context.contentResolver.openInputStream(Uri.parse(artworkUri))?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()?.let { return it }
    }
    return runCatching {
        BitmapFactory.decodeResource(context.resources, R.drawable.img_default_album_art)
    }.getOrNull()
}

private suspend fun saveLyricCardToGallery(
    context: Context,
    track: Track,
    quotes: List<LyricLine>,
    primaryColorArgb: Int,
    containerColorArgb: Int,
    bgDeepArgb: Int
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val bmp = renderLyricCardBitmap(
            context, track, quotes, primaryColorArgb, containerColorArgb, bgDeepArgb
        )
        val fileName = "Kyoutify_Lyric_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Kyoutify")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext false
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        }
        true
    }.getOrDefault(false)
}

private suspend fun renderAndGetShareUri(
    context: Context,
    track: Track,
    quotes: List<LyricLine>,
    primaryColorArgb: Int,
    containerColorArgb: Int,
    bgDeepArgb: Int
): Uri? = withContext(Dispatchers.IO) {
    runCatching {
        val bmp = renderLyricCardBitmap(
            context, track, quotes, primaryColorArgb, containerColorArgb, bgDeepArgb
        )
        val dir = File(context.cacheDir, "lyric_cards").apply { mkdirs() }
        val file = File(dir, "kyoutify_lyric_${System.currentTimeMillis()}.png")
        file.outputStream().use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}
