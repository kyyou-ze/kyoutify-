package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.repository.SonicBlendResult
import com.example.ui.ListenerArchetype
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SonicPassportRenderData(
    val alias: String,
    val bio: String,
    val archetype: ListenerArchetype,
    val totalMinutes: Long,
    val totalTracks: Int,
    val topArtist: String?,
    val signatureTitle: String?,
    val signatureArtist: String?,
    val primaryColorArgb: Int,
    val containerColorArgb: Int,
    val bgDeepArgb: Int
)

data class SonicBlendRenderData(
    val myAlias: String,
    val myArchetype: String,
    val blendResult: SonicBlendResult,
    val primaryColorArgb: Int,
    val secondaryColorArgb: Int,
    val containerColorArgb: Int,
    val bgDeepArgb: Int
)

object ProfilePassportExporter {

    suspend fun saveToGallery(
        context: Context,
        data: SonicPassportRenderData
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = renderPassportBitmap(data)
            val fileName = "Kyoutify_Passport_${System.currentTimeMillis()}.png"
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

    suspend fun createShareUri(
        context: Context,
        data: SonicPassportRenderData
    ): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = renderPassportBitmap(data)
            val dir = File(context.cacheDir, "passports").apply { mkdirs() }
            val file = File(dir, "kyoutify_passport_${System.currentTimeMillis()}.png")
            file.outputStream().use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    private fun renderPassportBitmap(data: SonicPassportRenderData): Bitmap {
        val width = 1080
        val height = 1480
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep nocturnal background with soft accent gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(data.containerColorArgb, data.bgDeepArgb, data.bgDeepArgb),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Outer passport frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = android.graphics.Color.argb(90, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 52f, 52f, framePaint)

        // Header line
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.primaryColorArgb
            textSize = 30f
            letterSpacing = 0.22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("KYOUTIFY // SONIC PASSPORT", 96f, 128f, labelPaint)
        canvas.drawText(data.archetype.badgeCode, width - 240f, 128f, labelPaint)

        // Alias & Archetype
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 70f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.primaryColorArgb
            textSize = 38f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(205, 232, 232, 228)
            textSize = 32f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        canvas.drawText(data.alias.ifBlank { "Pendengar Kyoutify" }.take(22), 96f, 226f, titlePaint)
        canvas.drawText(data.archetype.title, 96f, 286f, archPaint)
        canvas.drawText(data.bio.take(48), 96f, 342f, bodyPaint)

        // Polar Radar Chart centered
        val cx = width / 2f
        val cy = 690f
        val maxR = 230f
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = android.graphics.Color.argb(55, 255, 255, 255)
        }
        val axes = data.archetype.axes
        val count = axes.size.coerceAtLeast(3)

        listOf(0.33f, 0.66f, 1f).forEach { scale ->
            val p = Path()
            for (i in 0 until count) {
                val angle = (-PI / 2.0) + (2.0 * PI * i / count)
                val x = cx + (maxR * scale * cos(angle)).toFloat()
                val y = cy + (maxR * scale * sin(angle)).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            canvas.drawPath(p, gridPaint)
        }

        val dataPath = Path()
        axes.forEachIndexed { i, (_, value) ->
            val angle = (-PI / 2.0) + (2.0 * PI * i / count)
            val r = maxR * value.coerceIn(0.15f, 1f)
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) dataPath.moveTo(x, y) else dataPath.lineTo(x, y)
        }
        dataPath.close()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = data.primaryColorArgb
            alpha = 88
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = data.primaryColorArgb
        }
        canvas.drawPath(dataPath, fillPaint)
        canvas.drawPath(dataPath, strokePaint)

        val axisTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(220, 235, 235, 230)
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        axes.forEachIndexed { i, (label, _) ->
            val angle = (-PI / 2.0) + (2.0 * PI * i / count)
            val x = cx + ((maxR + 48f) * cos(angle)).toFloat()
            val y = cy + ((maxR + 48f) * sin(angle)).toFloat() + 10f
            canvas.drawText(label, x, y, axisTextPaint)
        }

        // Bottom metrics & signature track ticket
        val ticketRect = RectF(96f, 1030f, width - 96f, 1340f)
        val ticketBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(42, 255, 255, 255)
        }
        canvas.drawRoundRect(ticketRect, 36f, 36f, ticketBg)

        canvas.drawText("TOTAL MENIT DENGAR: ${data.totalMinutes}m  •  KOLEKSI: ${data.totalTracks} LAGU", 136f, 1105f, labelPaint)
        canvas.drawText(
            "ARTIS TERATAS: ${(data.topArtist ?: "Belum tercatat").take(26)}",
            136f,
            1170f,
            bodyPaint
        )
        val sigLine = if (!data.signatureTitle.isNullOrBlank()) {
            "LAGU PENANDA: ${data.signatureTitle.take(22)} — ${data.signatureArtist.orEmpty().take(16)}"
        } else {
            "LAGU PENANDA: Pilih lagu favorit di layar Profil"
        }
        canvas.drawText(sigLine, 136f, 1235f, bodyPaint)
        canvas.drawText("DIBUAT DI PERANGKAT • KYOUTIFY", 136f, 1300f, labelPaint)

        return bitmap
    }

    suspend fun saveBlendToGallery(
        context: Context,
        data: SonicBlendRenderData
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = renderSonicBlendBitmap(data)
            val fileName = "Kyoutify_SonicBlend_${System.currentTimeMillis()}.png"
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

    suspend fun createBlendShareUri(
        context: Context,
        data: SonicBlendRenderData
    ): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = renderSonicBlendBitmap(data)
            val dir = File(context.cacheDir, "passports").apply { mkdirs() }
            val file = File(dir, "kyoutify_blend_${System.currentTimeMillis()}.png")
            file.outputStream().use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    private fun renderSonicBlendBitmap(data: SonicBlendRenderData): Bitmap {
        val width = 1080
        val height = 1480
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(data.containerColorArgb, data.bgDeepArgb, data.bgDeepArgb),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Liquid glass outer specular frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = android.graphics.Color.argb(105, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 54f, 54f, framePaint)

        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.primaryColorArgb
            textSize = 28f
            letterSpacing = 0.20f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 58f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(215, 232, 234, 232)
            textSize = 31f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        canvas.drawText("KYOUTIFY // SONIC BLEND", 96f, 128f, monoPaint)
        canvas.drawText(
            "${data.myAlias.take(15)}  ×  ${data.blendResult.friend.alias.take(15)}",
            96f,
            210f,
            titlePaint
        )
        canvas.drawText(
            "${data.myArchetype}  •  ${data.blendResult.friend.archetypeTitle}",
            96f,
            266f,
            subPaint
        )

        // Compatibility Ring
        val cx = width / 2f
        val cy = 500f
        val ringR = 148f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 22f
            color = android.graphics.Color.argb(45, 255, 255, 255)
        }
        canvas.drawCircle(cx, cy, ringR, trackPaint)

        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 22f
            strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(
                cx - ringR, cy, cx + ringR, cy,
                data.primaryColorArgb,
                data.secondaryColorArgb,
                Shader.TileMode.CLAMP
            )
        }
        val sweep = (data.blendResult.compatibilityPercent / 100f) * 360f
        canvas.drawArc(
            RectF(cx - ringR, cy - ringR, cx + ringR, cy + ringR),
            -90f,
            sweep,
            false,
            arcPaint
        )

        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 86f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val pctLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.primaryColorArgb
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("${data.blendResult.compatibilityPercent}%", cx, cy + 26f, pctPaint)
        canvas.drawText("KECOCOKAN", cx, cy + 70f, pctLabelPaint)

        // Duet Title
        val duetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.primaryColorArgb
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(data.blendResult.duetTitle.take(40), cx, 718f, duetPaint)

        // Axis comparison glass panel
        val panelRect = RectF(88f, 770f, width - 88f, 1290f)
        val panelBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(38, 255, 255, 255)
        }
        canvas.drawRoundRect(panelRect, 36f, 36f, panelBg)

        val axisLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val barBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(35, 255, 255, 255)
        }
        val myBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.primaryColorArgb
        }
        val friendBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = data.secondaryColorArgb
        }

        var rowY = 842f
        val barLeft = 320f
        val barWidth = width - 132f - barLeft
        data.blendResult.axisComparisons.forEach { axis ->
            canvas.drawText(axis.label, 128f, rowY, axisLabelPaint)
            canvas.drawRoundRect(
                RectF(barLeft, rowY - 24f, barLeft + barWidth, rowY - 10f),
                8f, 8f, barBgPaint
            )
            canvas.drawRoundRect(
                RectF(barLeft, rowY - 24f, barLeft + barWidth * axis.myScore.coerceIn(0.05f, 1f), rowY - 10f),
                8f, 8f, myBarPaint
            )
            canvas.drawRoundRect(
                RectF(barLeft, rowY - 4f, barLeft + barWidth, rowY + 10f),
                8f, 8f, barBgPaint
            )
            canvas.drawRoundRect(
                RectF(barLeft, rowY - 4f, barLeft + barWidth * axis.friendScore.coerceIn(0.05f, 1f), rowY + 10f),
                8f, 8f, friendBarPaint
            )
            rowY += 86f
        }

        val sharedMoodLine = if (data.blendResult.sharedMoods.isNotEmpty()) {
            "MOOD SELARAS: ${data.blendResult.sharedMoods.joinToString(" • ")}"
        } else {
            "DUET PASPOR SONIC • KYOUTIFY"
        }
        canvas.drawText(sharedMoodLine.take(44), 96f, 1372f, monoPaint)

        return bitmap
    }
}
