package com.example.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.KyoutifyApplication
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class KyoutifyPlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private lateinit var mixerController: AudioMixerController

    private var crossfadeWatcherJob: Job? = null
    private var isCrossfading = false

    override fun onCreate() {
        super.onCreate()
        mixerController = (application as KyoutifyApplication).container.audioMixerController

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(mixerController.dspProcessor))
                    .build()
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus= */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setPauseAtEndOfMediaItems(false)
            .build()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncWidget()
                if (isPlaying) startCrossfadeWatcher() else crossfadeWatcherJob?.cancel()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncWidget()
            }
        })

        mixerController.setPlaybackParamsCallback { speed, pitch ->
            player.playbackParameters = PlaybackParameters(speed, pitch)
        }

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_NOW_PLAYING, true)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityIntent)
            .build()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelName(R.string.notification_channel_name)
            .setChannelId(CHANNEL_ID)
            .setNotificationId(NOTIFICATION_ID)
            .build().apply {
                setSmallIcon(R.drawable.ic_music_notification)
            }
        setMediaNotificationProvider(notificationProvider)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            KyoutifyWidgetProvider.ACTION_PLAY_PAUSE -> {
                if (player.isPlaying) player.pause() else if (player.mediaItemCount > 0) player.play()
                syncWidget()
            }
            KyoutifyWidgetProvider.ACTION_NEXT -> {
                if (player.hasNextMediaItem()) player.seekToNextMediaItem()
                syncWidget()
            }
            KyoutifyWidgetProvider.ACTION_PREV -> {
                if (player.currentPosition > 3000L) player.seekTo(0L)
                else if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem()
                syncWidget()
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun startCrossfadeWatcher() {
        if (crossfadeWatcherJob?.isActive == true) return
        crossfadeWatcherJob = serviceScope.launch {
            while (isActive && player.isPlaying) {
                val crossfadeSec = mixerController.state.value.crossfadeSeconds
                val crossfadeMs = crossfadeSec * 1000L
                val duration = player.duration
                val position = player.currentPosition
                val remaining = duration - position

                if (!isCrossfading &&
                    crossfadeMs >= 1000L &&
                    player.hasNextMediaItem() &&
                    duration > crossfadeMs + 1500L &&
                    remaining in 200L..crossfadeMs
                ) {
                    performCrossfade(crossfadeMs, player.currentMediaItem, position)
                }
                delay(180L)
            }
        }
    }

    private fun performCrossfade(
        crossfadeMs: Long,
        outgoingItem: MediaItem?,
        outgoingPositionMs: Long
    ) {
        if (outgoingItem == null) return
        isCrossfading = true

        // Spawn temporary fade-out player for overlapping outgoing tail
        val outgoingPlayer = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus= */ false
            )
            setMediaItem(outgoingItem, outgoingPositionMs)
            volume = 1f
            prepare()
            play()
        }

        // Advance primary player immediately with smooth fade-in
        player.volume = 0f
        player.seekToNextMediaItem()

        serviceScope.launch {
            val steps = 20
            val stepDelay = (crossfadeMs / steps).coerceAtLeast(30L)
            for (step in 1..steps) {
                val t = step.toFloat() / steps.toFloat()
                player.volume = t
                outgoingPlayer.volume = (1f - t).coerceAtLeast(0f)
                delay(stepDelay)
            }
            player.volume = 1f
            runCatching { outgoingPlayer.release() }
            isCrossfading = false
        }
    }

    private fun syncWidget() {
        val item = player.currentMediaItem
        val title = item?.mediaMetadata?.title?.toString() ?: "Kyoutify"
        val artist = item?.mediaMetadata?.artist?.toString() ?: "Ketuk untuk memutar musik"
        val artUri = item?.mediaMetadata?.artworkUri?.toString()
        KyoutifyWidgetProvider.updateWidgetState(
            context = this,
            title = title,
            artist = artist,
            isPlaying = player.isPlaying,
            artworkUri = artUri
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mixerController.release()
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "kyoutify_playback_channel"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_OPEN_NOW_PLAYING = "extra_open_now_playing"
    }
}
