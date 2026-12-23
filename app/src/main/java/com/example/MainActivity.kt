package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.playback.KyoutifyPlaybackService
import com.example.ui.KyoutifyApp
import com.example.ui.KyoutifyViewModel
import com.example.ui.theme.KyoutifyTheme

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { (application as KyoutifyApplication).container }
    private val viewModel: KyoutifyViewModel by viewModels {
        KyoutifyViewModel.factory(appContainer)
    }

    private var openNowPlayingSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        handleIntent(intent)

        setContent {
            val mixerState by viewModel.mixerState.collectAsStateWithLifecycle()
            val artworkUri by viewModel.currentArtworkUri.collectAsStateWithLifecycle()
            KyoutifyTheme(
                accentTheme = mixerState.accentTheme,
                artworkUri = artworkUri,
                dynamicArtworkEnabled = mixerState.dynamicArtworkThemeEnabled,
                amoledDarkEnabled = mixerState.amoledDarkEnabled
            ) {
                KyoutifyApp(
                    viewModel = viewModel,
                    openNowPlayingSignal = openNowPlayingSignal
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        appContainer.playbackController.connect()
    }

    override fun onStop() {
        appContainer.playbackController.disconnect()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(KyoutifyPlaybackService.EXTRA_OPEN_NOW_PLAYING, false) == true) {
            openNowPlayingSignal += 1
        }
    }
}
