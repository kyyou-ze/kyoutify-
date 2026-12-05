package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Custom Compose Canvas component rendering a real-time audio frequency spectrum
 * driven by the DSP FFT output (`frequencyBands`). Reuses pre-allocated geometry buffers
 * so frame rendering never causes GC/recomposition jitter.
 */
@Composable
fun AudioFrequencyVisualizer(
    frequencyBands: List<Float>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val bandCount = frequencyBands.size.coerceAtLeast(24)
    val peakCaps = remember(bandCount) { FloatArray(bandCount) { 0.05f } }
    var decayTick by remember { mutableIntStateOf(0) }

    // Single lightweight decay ticker without restarting LaunchedEffect per FFT frame
    LaunchedEffect(isPlaying) {
        while (true) {
            delay(55L)
            var changed = false
            for (i in 0 until bandCount) {
                if (peakCaps[i] > 0.055f) {
                    peakCaps[i] = (peakCaps[i] - 0.025f).coerceAtLeast(0.05f)
                    changed = true
                }
            }
            if (changed) decayTick++
            if (!isPlaying && !changed) break
        }
    }

    val idleAlpha by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.45f,
        animationSpec = tween(350),
        label = "visualizer_alpha"
    )

    val curvePath = remember { Path() }
    val fillPath = remember { Path() }
    val pointXs = remember(bandCount) { FloatArray(bandCount) }
    val pointYs = remember(bandCount) { FloatArray(bandCount) }

    Canvas(modifier = modifier) {
        // Baca decayTick agar canvas ter-invalidate lembut saat puncak meluruh
        @Suppress("UNUSED_VARIABLE")
        val tick = decayTick
        val count = bandCount.coerceAtLeast(1)
        val gap = 3.5.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
        val baseY = size.height - 2.dp.toPx()
        val usableHeight = (size.height - 6.dp.toPx()).coerceAtLeast(8.dp.toPx())

        curvePath.reset()
        fillPath.reset()

        for (i in 0 until count) {
            val rawLevel = if (isPlaying) {
                frequencyBands.getOrElse(i) { 0.04f }.coerceIn(0.04f, 1f)
            } else {
                0.06f
            }
            if (rawLevel >= peakCaps[i]) {
                peakCaps[i] = rawLevel
            }
            val barHeight = (rawLevel * usableHeight).coerceAtLeast(3.dp.toPx())
            pointXs[i] = i * (barWidth + gap) + barWidth / 2f
            pointYs[i] = baseY - barHeight
        }

        if (count >= 2) {
            curvePath.moveTo(pointXs[0], pointYs[0])
            fillPath.moveTo(pointXs[0], baseY)
            fillPath.lineTo(pointXs[0], pointYs[0])

            for (i in 0 until count - 1) {
                val x0 = pointXs[i]
                val y0 = pointYs[i]
                val midX = (x0 + pointXs[i + 1]) * 0.5f
                val midY = (y0 + pointYs[i + 1]) * 0.5f
                curvePath.quadraticTo(x0, y0, midX, midY)
                fillPath.quadraticTo(x0, y0, midX, midY)
            }
            val lastX = pointXs[count - 1]
            val lastY = pointYs[count - 1]
            curvePath.lineTo(lastX, lastY)
            fillPath.lineTo(lastX, lastY)
            fillPath.lineTo(lastX, baseY)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.22f * idleAlpha),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = baseY
                )
            )
            drawPath(
                path = curvePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.45f * idleAlpha),
                        secondary.copy(alpha = 0.45f * idleAlpha),
                        tertiary.copy(alpha = 0.45f * idleAlpha)
                    )
                ),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        for (i in 0 until count) {
            val level = if (isPlaying) {
                frequencyBands.getOrElse(i) { 0.04f }.coerceIn(0.04f, 1f)
            } else {
                0.06f
            }
            val t = i.toFloat() / (count - 1).coerceAtLeast(1)
            val barColor = if (t < 0.5f) {
                lerp(primary, secondary, t * 2f)
            } else {
                lerp(secondary, tertiary, (t - 0.5f) * 2f)
            }

            val barHeight = (level * usableHeight).coerceAtLeast(3.dp.toPx())
            val xLeft = i * (barWidth + gap)
            val yTop = baseY - barHeight

            drawRoundRect(
                color = barColor.copy(alpha = 0.85f * idleAlpha),
                topLeft = Offset(xLeft, yTop),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )

            val peakLevel = peakCaps[i].coerceIn(level, 1f)
            val peakY = (baseY - peakLevel * usableHeight - 2.5.dp.toPx()).coerceAtLeast(0f)
            drawRoundRect(
                color = barColor.copy(alpha = 0.6f * idleAlpha),
                topLeft = Offset(xLeft, peakY),
                size = Size(barWidth, 2.dp.toPx()),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
        }
    }
}
