package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.Track
import com.example.ui.theme.BgDeep
import com.example.ui.theme.SoftOutlineVariant
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextSecondary

/**
 * Spinning vinyl turntable artwork component.
 * Smoothly rotates while playing and preserves its exact angle when paused,
 * complete with concentric vinyl grooves, subtle stationary light sheen,
 * center album label, and an animated pivoting tonearm.
 */
@Composable
fun VinylDiscArtwork(
    track: Track,
    isPlaying: Boolean,
    discSize: Dp,
    modifier: Modifier = Modifier
) {
    var rotationDegrees by remember(track.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, track.id) {
        if (!isPlaying) return@LaunchedEffect
        var lastFrameNs = withFrameNanos { it }
        while (true) {
            val frameNs = withFrameNanos { it }
            val dtSec = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.1f)
            lastFrameNs = frameNs
            // Calm 24 deg/sec spin (15 seconds per revolution)
            rotationDegrees = (rotationDegrees + dtSec * 24f) % 360f
        }
    }

    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f else 2f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "vinyl_tonearm_angle"
    )

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier.size(discSize),
        contentAlignment = Alignment.Center
    ) {
        // Soft ambient halo behind the vinyl record
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.24f),
                        secondary.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                ),
                radius = size.minDimension * 0.54f
            )
        }

        // Rotating vinyl disc + center album artwork label
        val recordDiameter = discSize * 0.90f
        Box(
            modifier = Modifier
                .size(recordDiameter)
                .graphicsLayer { rotationZ = rotationDegrees },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Dark matte vinyl body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1F2126),
                            Color(0xFF141518),
                            Color(0xFF0E0F12)
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )

                // Concentric micro-grooves
                val innerLabelRatio = 0.58f
                val grooveCount = 12
                for (g in 1..grooveCount) {
                    val t = g.toFloat() / (grooveCount + 1)
                    val r = radius * (innerLabelRatio + (0.97f - innerLabelRatio) * t)
                    val grooveColor = if (g % 4 == 0) {
                        primary.copy(alpha = 0.16f)
                    } else {
                        Color.White.copy(alpha = 0.06f)
                    }
                    drawCircle(
                        color = grooveColor,
                        radius = r,
                        center = center,
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }

                // Subtle outer rim highlight
                drawCircle(
                    color = SoftOutlineVariant.copy(alpha = 0.9f),
                    radius = radius - 1.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Center album art label
            Surface(
                shape = CircleShape,
                color = SurfaceElevated,
                border = BorderStroke(2.dp, primary.copy(alpha = 0.55f)),
                shadowElevation = 6.dp
            ) {
                KyoutifyAlbumArt(
                    artworkUri = track.artworkUri,
                    contentDescription = "Vinyl sampul album ${track.album}",
                    size = recordDiameter * 0.54f,
                    shape = CircleShape
                )
            }

            // Spindle center hole
            Canvas(modifier = Modifier.size(18.dp)) {
                drawCircle(
                    color = SurfaceElevated,
                    radius = size.minDimension / 2f
                )
                drawCircle(
                    color = BgDeep,
                    radius = size.minDimension * 0.28f
                )
            }
        }

        // Stationary diagonal specular light sheen across the spinning vinyl
        Canvas(modifier = Modifier.size(recordDiameter)) {
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.09f),
                        Color.Transparent,
                        Color.Transparent,
                        Color.White.copy(alpha = 0.05f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                ),
                radius = size.minDimension / 2f
            )
        }

        // Minimalist pivoting tonearm (top-right corner)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val pivot = Offset(size.width * 0.88f, size.height * 0.12f)
            val armLength = size.minDimension * 0.40f

            // Pivot base
            drawCircle(
                color = SurfaceElevated,
                radius = 12.dp.toPx(),
                center = pivot
            )
            drawCircle(
                color = primary.copy(alpha = 0.65f),
                radius = 5.dp.toPx(),
                center = pivot
            )

            rotate(degrees = tonearmAngle, pivot = pivot) {
                val endPoint = Offset(pivot.x - armLength * 0.26f, pivot.y + armLength * 0.92f)
                val counterWeight = Offset(pivot.x + armLength * 0.05f, pivot.y - armLength * 0.18f)

                drawLine(
                    color = TextSecondary.copy(alpha = 0.85f),
                    start = counterWeight,
                    end = endPoint,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Headshell cartridge
                val cartridgeTip = Offset(endPoint.x - 6.dp.toPx(), endPoint.y + 10.dp.toPx())
                drawLine(
                    color = primary,
                    start = endPoint,
                    end = cartridgeTip,
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
