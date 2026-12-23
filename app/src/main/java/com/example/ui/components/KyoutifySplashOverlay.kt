package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.R
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.SplashBarEnd
import com.example.ui.theme.SplashBarStart
import com.example.ui.theme.SplashBg
import com.example.ui.theme.SplashGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SPLASH_FALLBACK_MS = 3_600L

/** ImageLoader khusus untuk latar doodle SVG dari aset splash. */
@Composable
private fun rememberKyoutifySvgLoader(): ImageLoader {
    val context = LocalContext.current
    return remember(context) {
        ImageLoader.Builder(context)
            .components { add(SvgDecoder.Factory()) }
            .build()
    }
}

/** Latar splash/loading: SVG doodle kyoutify + gradasi sesuai warna aset. */
@Composable
private fun KyoutifyStartupBackdrop() {
    val context = LocalContext.current
    val svgLoader = rememberKyoutifySvgLoader()
    val backgroundUri = remember(context) {
        Uri.parse("android.resource://${context.packageName}/raw/kyoutify_background")
    }
    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = backgroundUri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            imageLoader = svgLoader,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            SplashGlow.copy(alpha = 0.34f),
                            SplashBg.copy(alpha = 0.72f),
                            SplashBg.copy(alpha = 0.94f)
                        )
                    )
                )
        )
    }
}

/**
 * Splash saat aplikasi dibuka. Animasi Lottie diputar sekali (sekitar 3 detik),
 * lalu [onFinished] dipanggil untuk berpindah ke fase loading / beranda.
 */
@Composable
fun KyoutifySplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val composition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.kyoutify_splash)
    )
    val animationState = animateLottieCompositionAsState(
        composition = composition,
        isPlaying = visible,
        iterations = 1
    )
    val textAlpha = remember { Animatable(0f) }
    var finished by remember(visible) { mutableStateOf(false) }
    var fallbackJob by remember { mutableStateOf<Job?>(null) }

    fun finish() {
        if (!finished) {
            finished = true
            fallbackJob?.cancel()
            onFinished()
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            textAlpha.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
            fallbackJob = launch {
                delay(SPLASH_FALLBACK_MS)
                finish()
            }
        } else {
            textAlpha.snapTo(0f)
        }
    }
    LaunchedEffect(visible, animationState.isAtEnd) {
        if (visible && animationState.isAtEnd) finish()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(420)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SplashBg)
                .testTag("kyoutify_splash_screen"),
            contentAlignment = Alignment.Center
        ) {
            KyoutifyStartupBackdrop()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                LottieAnimation(
                    composition = composition,
                    progress = { animationState.progress },
                    modifier = Modifier.size(248.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Kyoutify",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = FrauncesFontFamily,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = TextPrimary,
                    modifier = Modifier.alpha(textAlpha.value)
                )
                Text(
                    text = "Musikmu, suasanamu",
                    style = MaterialTheme.typography.bodySmall,
                    color = SplashBarStart,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .alpha(textAlpha.value)
                )
            }
        }
    }
}

/**
 * Layar loading saat data awal masih disiapkan. Ikon Lottie berputar terus
 * sampai [visible] menjadi false.
 */
@Composable
fun KyoutifyLoadingOverlay(
    visible: Boolean,
    statusText: String = "Menyiapkan musikmu…",
    modifier: Modifier = Modifier
) {
    val composition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.kyoutify_loading_icon)
    )
    val animationState = animateLottieCompositionAsState(
        composition = composition,
        isPlaying = visible,
        iterations = LottieConstants.IterateForever
    )

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(360)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SplashBg)
                .testTag("kyoutify_loading_screen"),
            contentAlignment = Alignment.Center
        ) {
            KyoutifyStartupBackdrop()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                if (composition == null) {
                    CircularProgressIndicator(
                        color = SplashBarStart,
                        modifier = Modifier.size(72.dp)
                    )
                } else {
                    LottieAnimation(
                        composition = composition,
                        progress = { animationState.progress },
                        modifier = Modifier.size(96.dp)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .width(128.dp)
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(SplashBarStart, SplashBarEnd)
                            )
                        )
                )
            }
        }
    }
}
