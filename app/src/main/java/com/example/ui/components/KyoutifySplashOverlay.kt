package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BgDeep
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun KyoutifySplashOverlay(
    visible: Boolean,
    statusText: String = "Menyiapkan ruang dengar…",
    modifier: Modifier = Modifier
) {
    val wordmark = "kyoutify"
    val letterAlphas = remember { List(wordmark.length) { Animatable(0f) } }
    val letterOffsets = remember { List(wordmark.length) { Animatable(24f) } }
    val letterScales = remember { List(wordmark.length) { Animatable(0.86f) } }
    val underlineProgress = remember { Animatable(0f) }
    val subtitleAlpha = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            wordmark.indices.forEach { index ->
                launch {
                    delay(index * 55L)
                    launch {
                        letterAlphas[index].animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                        )
                    }
                    launch {
                        letterOffsets[index].animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                        )
                    }
                    launch {
                        letterScales[index].animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                        )
                    }
                }
            }
            delay(360L)
            launch {
                underlineProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
                )
            }
            launch {
                subtitleAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(420)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgDeep)
                .testTag("kyoutify_loading_screen"),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassBackdrop()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                SageContainer.copy(alpha = 0.28f),
                                SurfaceBase.copy(alpha = 0.52f),
                                BgDeep.copy(alpha = 0.85f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        wordmark.forEachIndexed { index, ch ->
                            Text(
                                text = ch.toString(),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = FrauncesFontFamily,
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = if (index == 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    TextPrimary
                                },
                                modifier = Modifier
                                    .alpha(letterAlphas[index].value)
                                    .offset { IntOffset(0, letterOffsets[index].value.roundToInt()) }
                                    .scale(letterScales[index].value)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .width(128.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(128.dp * underlineProgress.value)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.alpha(subtitleAlpha.value)
                    )
                }
            }
        }
    }
}
