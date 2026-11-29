package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DynamicAccentPalette(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val tertiary: Color
)

fun KyoutifyAccentTheme.toDynamicPalette(): DynamicAccentPalette = DynamicAccentPalette(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    secondaryContainer = secondaryContainer,
    tertiary = SlateTertiary
)

private val artworkPaletteCache = object : LinkedHashMap<String, DynamicAccentPalette>(24, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, DynamicAccentPalette>?): Boolean {
        return size > 24
    }
}

@Composable
fun rememberArtworkAccentPalette(
    artworkUri: String?,
    fallbackTheme: KyoutifyAccentTheme,
    enabled: Boolean
): DynamicAccentPalette {
    val context = LocalContext.current
    val fallback = remember(fallbackTheme) { fallbackTheme.toDynamicPalette() }
    var extracted by remember(artworkUri, enabled) {
        mutableStateOf(
            if (enabled && !artworkUri.isNullOrBlank()) {
                synchronized(artworkPaletteCache) { artworkPaletteCache[artworkUri] }
            } else {
                null
            }
        )
    }

    LaunchedEffect(artworkUri, enabled) {
        if (!enabled || artworkUri.isNullOrBlank()) {
            extracted = null
            return@LaunchedEffect
        }
        val cached = synchronized(artworkPaletteCache) { artworkPaletteCache[artworkUri] }
        if (cached != null) {
            extracted = cached
            return@LaunchedEffect
        }
        val computed = withContext(Dispatchers.IO) {
            loadSampledBitmap(context, artworkUri)?.let { bmp ->
                try {
                    extractSoftPaletteFromBitmap(bmp)
                } finally {
                    bmp.recycle()
                }
            }
        }
        if (computed != null) {
            synchronized(artworkPaletteCache) { artworkPaletteCache[artworkUri] = computed }
        }
        extracted = computed
    }

    return if (enabled && extracted != null) extracted!! else fallback
}

private fun loadSampledBitmap(context: Context, uriString: String): Bitmap? {
    return runCatching {
        val uri = Uri.parse(uriString)
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openUriStream(context, uri, uriString)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        var sample = 1
        while (maxDim / sample > 96) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        openUriStream(context, uri, uriString)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }.getOrNull()
}

private fun openUriStream(context: Context, uri: Uri, raw: String) =
    if (uri.scheme == "file" || raw.startsWith("/")) {
        val path = uri.path ?: raw
        File(path).takeIf { it.exists() }?.inputStream()
    } else {
        context.contentResolver.openInputStream(uri)
    }

fun extractSoftPaletteFromBitmap(bitmap: Bitmap): DynamicAccentPalette? {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    return extractSoftPaletteFromPixels(pixels)
}

/**
 * Quantizes pixels into 24 hue buckets and normalizes the chosen hues into
 * Kyoutify's soft nocturnal non-neon dark palette.
 */
fun extractSoftPaletteFromPixels(pixels: IntArray): DynamicAccentPalette? {
    if (pixels.isEmpty()) return null

    val bucketCount = 24
    val bucketWeight = FloatArray(bucketCount)
    val bucketHueSin = FloatArray(bucketCount)
    val bucketHueCos = FloatArray(bucketCount)
    val bucketSatSum = FloatArray(bucketCount)
    val hsv = FloatArray(3)

    val step = (pixels.size / 600).coerceAtLeast(1)
    for (i in pixels.indices step step) {
        val argb = pixels[i]
        val alpha = (argb ushr 24) and 0xFF
        if (alpha < 128) continue

        rgbToHsv(argb, hsv)
        val hue = hsv[0]
        val sat = hsv[1]
        val value = hsv[2]

        // Ignore nearly black, nearly white, or colorless neutral pixels for dominant hue scoring
        if (value < 0.12f || (value > 0.95f && sat < 0.12f) || sat < 0.08f) continue

        val bucket = ((hue / 360f) * bucketCount).toInt().coerceIn(0, bucketCount - 1)
        val weight = (0.4f + sat * 1.4f) * (1f - kotlin.math.abs(value - 0.58f) * 0.5f)
        val rad = Math.toRadians(hue.toDouble())
        bucketWeight[bucket] += weight
        bucketHueSin[bucket] += (kotlin.math.sin(rad) * weight).toFloat()
        bucketHueCos[bucket] += (kotlin.math.cos(rad) * weight).toFloat()
        bucketSatSum[bucket] += sat * weight
    }

    var bestBucket = -1
    var bestWeight = 0f
    for (b in 0 until bucketCount) {
        if (bucketWeight[b] > bestWeight) {
            bestWeight = bucketWeight[b]
            bestBucket = b
        }
    }

    if (bestBucket == -1 || bestWeight <= 0f) {
        // Monochrome artwork -> gentle silver-sage slate
        return KyoutifyAccentTheme.SLATE.toDynamicPalette()
    }

    val primaryHue = normalizeDegrees(
        Math.toDegrees(kotlin.math.atan2(bucketHueSin[bestBucket].toDouble(), bucketHueCos[bestBucket].toDouble())).toFloat()
    )
    val avgSat = (bucketSatSum[bestBucket] / bestWeight).coerceIn(0f, 1f)

    // Find second distinct hue (>= 36 degrees apart) for secondary accent
    var secondBucket = -1
    var secondWeight = 0f
    for (b in 0 until bucketCount) {
        if (bucketWeight[b] <= 0f) continue
        val candHue = normalizeDegrees(
            Math.toDegrees(kotlin.math.atan2(bucketHueSin[b].toDouble(), bucketHueCos[b].toDouble())).toFloat()
        )
        if (hueDistance(primaryHue, candHue) >= 36f && bucketWeight[b] > secondWeight) {
            secondWeight = bucketWeight[b]
            secondBucket = b
        }
    }

    val secondaryHue = if (secondBucket != -1) {
        normalizeDegrees(
            Math.toDegrees(kotlin.math.atan2(bucketHueSin[secondBucket].toDouble(), bucketHueCos[secondBucket].toDouble())).toFloat()
        )
    } else {
        normalizeDegrees(primaryHue + 34f)
    }
    val tertiaryHue = normalizeDegrees(primaryHue - 42f)

    // Clamp saturation & lightness strictly to soft nocturnal ranges (never neon!)
    val softPrimarySat = (0.24f + avgSat * 0.18f).coerceIn(0.22f, 0.42f)
    val softSecondarySat = (0.22f + avgSat * 0.15f).coerceIn(0.20f, 0.38f)

    return DynamicAccentPalette(
        primary = hslToComposeColor(primaryHue, softPrimarySat, 0.72f),
        onPrimary = hslToComposeColor(primaryHue, 0.24f, 0.14f),
        primaryContainer = hslToComposeColor(primaryHue, (softPrimarySat * 0.8f).coerceIn(0.16f, 0.34f), 0.23f),
        onPrimaryContainer = hslToComposeColor(primaryHue, 0.34f, 0.88f),
        secondary = hslToComposeColor(secondaryHue, softSecondarySat, 0.73f),
        secondaryContainer = hslToComposeColor(secondaryHue, 0.24f, 0.22f),
        tertiary = hslToComposeColor(tertiaryHue, 0.28f, 0.73f)
    )
}

private fun normalizeDegrees(deg: Float): Float {
    var d = deg % 360f
    if (d < 0f) d += 360f
    return d
}

private fun hueDistance(a: Float, b: Float): Float {
    val diff = kotlin.math.abs(a - b) % 360f
    return if (diff > 180f) 360f - diff else diff
}

private fun rgbToHsv(argb: Int, out: FloatArray) {
    val r = ((argb ushr 16) and 0xFF) / 255f
    val g = ((argb ushr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val hue = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val sat = if (max == 0f) 0f else delta / max
    out[0] = hue
    out[1] = sat
    out[2] = max
}

private fun hslToComposeColor(hue: Float, saturation: Float, lightness: Float): Color {
    val c = (1f - kotlin.math.abs(2f * lightness - 1f)) * saturation
    val x = c * (1f - kotlin.math.abs((hue / 60f) % 2f - 1f))
    val m = lightness - c / 2f
    val (r1, g1, b1) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f
    )
}
