package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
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
 * driven by the DSP FFT output (`frequencyBands`). Includes:
 * - Soft cubic Bezier harmonic aura behind the bars
 * - 24 rounded frequency bars spanning low-bass to brilliance
 * - Smoothly decaying peak-hold caps above each frequency band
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
    val peakCaps = remember(bandCount) {
        mutableStateListOf<Float>().apply { repeat(bandCount) { add(0.05f) } }
    }

    LaunchedEffect(frequencyBands, isPlaying) {
        for (i in 0 until bandCount) {
            val target = if (isPlaying) frequencyBands.getOrElse(i) { 0.04f } else 0.04f
            if (target >= peakCaps[i]) {
                peakCaps[i] = target
            } else {
                peakCaps[i] = (peakCaps[i] - 0.035f).coerceAtLeast(target)
            }
        }
    }

    // Gentle decay ticker when paused or between frames
    LaunchedEffect(isPlaying) {
        while (true) {
            delay(50L)
            var changed = false
            for (i in 0 until bandCount) {
                val floorVal = if (isPlaying) frequencyBands.getOrElse(i) { 0.04f } else 0.04f
                if (peakCaps[i] > floorVal + 0.005f) {
                    peakCaps[i] = (peakCaps[i] - 0.025f).coerceAtLeast(floorVal)
                    changed = true
                }
            }
            if (!isPlaying && !changed) break
        }
    }

    val idleAlpha by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.45f,
        animationSpec = tween(350),
        label = "visualizer_alpha"
    )

    Canvas(modifier = modifier) {
        val count = bandCount.coerceAtLeast(1)
        val gap = 3.5.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
        val baseY = size.height - 2.dp.toPx()
        val usableHeight = (size.height - 6.dp.toPx()).coerceAtLeast(8.dp.toPx())

        val curvePath = Path()
        val fillPath = Path()
        val points = ArrayList<Offset>(count)

        for (i in 0 until count) {
            val level = if (isPlaying) {
                frequencyBands.getOrElse(i) { 0.04f }.coerceIn(0.04f, 1f)
            } else {
                0.06f
            }
            val barHeight = (level * usableHeight).coerceAtLeast(3.dp.toPx())
            val xCenter = i * (barWidth + gap) + barWidth / 2f
            val yTop = baseY - barHeight
            points.add(Offset(xCenter, yTop))
        }

        if (points.size >= 2) {
            curvePath.moveTo(points.first().x, points.first().y)
            fillPath.moveTo(points.first().x, baseY)
            fillPath.lineTo(points.first().x, points.first().y)

            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) / 2f
                val midY = (p0.y + p1.y) / 2f
                curvePath.quadraticTo(p0.x, p0.y, midX, midY)
                fillPath.quadraticTo(p0.x, p0.y, midX, midY)
            }
            val last = points.last()
            curvePath.lineTo(last.x, last.y)
            fillPath.lineTo(last.x, last.y)
            fillPath.lineTo(last.x, baseY)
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

            // Peak-hold cap floating subtly above the bar
            val peakLevel = peakCaps.getOrElse(i) { level }.coerceIn(level, 1f)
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
