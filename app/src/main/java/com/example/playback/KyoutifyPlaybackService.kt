package com.example.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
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
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.KyoutifyApplication
import com.example.MainActivity
import com.example.R
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class KyoutifyPlaybackService : MediaLibraryService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaLibrarySession: MediaLibrarySession? = null
    private lateinit var player: ExoPlayer
    private lateinit var mixerController: AudioMixerController
    private lateinit var repository: com.example.data.repository.MusicLibraryRepository

    private var crossfadeWatcherJob: Job? = null
    private var isCrossfading = false
    private var currentFavoriteIds: Set<Long> = emptySet()

    private val cmdToggleFavorite = SessionCommand(ACTION_TOGGLE_FAVORITE, Bundle.EMPTY)
    private val cmdCycleRepeat = SessionCommand(ACTION_CYCLE_REPEAT, Bundle.EMPTY)
    private val cmdToggleShuffle = SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY)
    private val cmdCycleSleepTimer = SessionCommand(ACTION_CYCLE_SLEEP_TIMER, Bundle.EMPTY)

    override fun onCreate() {
        super.onCreate()
        val container = (application as KyoutifyApplication).container
        mixerController = container.audioMixerController
        repository = container.musicRepository

        ensureFocusNotificationChannel()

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

        val httpDataSourceFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent("Kyoutify-Android/1.0")
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
        val extractorsFactory = androidx.media3.extractor.DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setConstantBitrateSeekingAlwaysEnabled(true)
        val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(this, extractorsFactory)
            .setDataSourceFactory(
                androidx.media3.datasource.DefaultDataSource.Factory(this, httpDataSourceFactory)
            )
            .setLoadErrorHandlingPolicy(
                androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy(6)
            )
        val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 20_000,
                /* maxBufferMs = */ 60_000,
                /* bufferForPlaybackMs = */ 2_500,
                /* bufferForPlaybackAfterRebufferMs = */ 5_000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus= */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setPauseAtEndOfMediaItems(false)
            .build()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncWidget()
                refreshMediaButtonPreferences()
                val mixerSnap = mixerController.state.value
                val crossfadeActive = !mixerSnap.gaplessEnabled && mixerSnap.crossfadeSeconds >= 1
                if (isPlaying && crossfadeActive) {
                    startCrossfadeWatcher()
                } else {
                    crossfadeWatcherJob?.cancel()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncWidget()
                refreshMediaButtonPreferences()
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                refreshMediaButtonPreferences()
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                refreshMediaButtonPreferences()
            }
        })

        mixerController.setPlaybackParamsCallback { speed, pitch ->
            player.playbackParameters = PlaybackParameters(speed, pitch)
        }
        mixerController.setSkipSilenceCallback { skipSilence ->
            player.skipSilenceEnabled = skipSilence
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

        mediaLibrarySession = MediaLibrarySession.Builder(this, player, KyoutifySessionCallback(container))
            .setSessionActivity(sessionActivityIntent)
            .setMediaButtonPreferences(buildMediaButtonPreferences())
            .build()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelName(R.string.notification_channel_name)
            .setChannelId(CHANNEL_ID)
            .setNotificationId(NOTIFICATION_ID)
            .build().apply {
                setSmallIcon(R.drawable.ic_music_notification)
            }
        setMediaNotificationProvider(notificationProvider)

        serviceScope.launch {
            repository.favoriteTrackIds.collectLatest { favIds ->
                currentFavoriteIds = favIds
                refreshMediaButtonPreferences()
            }
        }

        serviceScope.launch {
            mixerController.state.collectLatest { mixerSnap ->
                val crossfadeActive = !mixerSnap.gaplessEnabled && mixerSnap.crossfadeSeconds >= 1
                if (crossfadeActive && player.isPlaying) {
                    startCrossfadeWatcher()
                } else {
                    crossfadeWatcherJob?.cancel()
                }
            }
        }
    }

    private fun <T> serviceFuture(block: suspend () -> T): ListenableFuture<T> {
        val future = SettableFuture.create<T>()
        serviceScope.launch {
            runCatching { block() }
                .onSuccess { future.set(it) }
                .onFailure { future.setException(it) }
        }
        return future
    }

    private inner class KyoutifySessionCallback(
        private val container: com.example.AppContainer
    ) : MediaLibrarySession.Callback {

        private fun acceptedCommands(session: MediaSession): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(cmdToggleFavorite)
                .add(cmdCycleRepeat)
                .add(cmdToggleShuffle)
                .add(cmdCycleSleepTimer)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult = acceptedCommands(session)

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            controller: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            return Futures.immediateFuture(
                LibraryResult.ofItem(KyoutifyMediaLibraryTree.rootItem(), params)
            )
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            controller: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            return serviceFuture {
                LibraryResult.ofItemList(
                    KyoutifyMediaLibraryTree.children(parentId, page, pageSize, this@KyoutifyPlaybackService, container.musicRepository),
                    params
                )
            }
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            controller: MediaSession.ControllerInfo,
            mediaId: String
        ): ListenableFuture<LibraryResult<MediaItem>> {
            return serviceFuture {
                val item = KyoutifyMediaLibraryTree.findItem(mediaId, this@KyoutifyPlaybackService, container.musicRepository)
                if (item != null) LibraryResult.ofItem(item, null)
                else LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE)
            }
        }

        override fun onGetSearchResult(
            session: MediaLibrarySession,
            controller: MediaSession.ControllerInfo,
            query: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            return serviceFuture {
                LibraryResult.ofItemList(
                    KyoutifyMediaLibraryTree.search(query, page, pageSize, this@KyoutifyPlaybackService, container.musicRepository),
                    params
                )
            }
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                ACTION_TOGGLE_FAVORITE -> {
                    val currentItem = session.player.currentMediaItem
                    val isOnline = currentItem?.mediaMetadata?.extras?.getBoolean(EXTRA_IS_ONLINE, false) == true
                    val trackId = currentItem?.mediaId?.toLongOrNull()
                    if (!isOnline && trackId != null) {
                        val isCurrentlyFav = trackId in currentFavoriteIds
                        serviceScope.launch {
                            container.musicRepository.toggleFavorite(trackId, isCurrentlyFav)
                        }
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_CYCLE_REPEAT -> {
                    session.player.repeatMode = when (session.player.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                    refreshMediaButtonPreferences()
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_TOGGLE_SHUFFLE -> {
                    session.player.shuffleModeEnabled = !session.player.shuffleModeEnabled
                    refreshMediaButtonPreferences()
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                ACTION_CYCLE_SLEEP_TIMER -> {
                    (application as? KyoutifyApplication)?.container?.playbackController?.cycleSleepTimer()
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    private fun buildMediaButtonPreferences(): ImmutableList<CommandButton> {
        val currentItem = player.currentMediaItem
        val isOnline = currentItem?.mediaMetadata?.extras?.getBoolean(EXTRA_IS_ONLINE, false) == true
        val currentTrackId = currentItem?.mediaId?.toLongOrNull()
        val isFav = !isOnline && currentTrackId != null && currentTrackId in currentFavoriteIds

        val repeatIcon = when (player.repeatMode) {
            Player.REPEAT_MODE_ONE -> CommandButton.ICON_REPEAT_ONE
            Player.REPEAT_MODE_ALL -> CommandButton.ICON_REPEAT_ALL
            else -> CommandButton.ICON_REPEAT_OFF
        }
        val repeatButton = CommandButton.Builder(repeatIcon)
            .setDisplayName("Mode Ulangi")
            .setSessionCommand(cmdCycleRepeat)
            .setSlots(CommandButton.SLOT_OVERFLOW)
            .build()

        val shuffleButton = CommandButton.Builder(
            if (player.shuffleModeEnabled) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF
        )
            .setDisplayName("Acak Lagu")
            .setSessionCommand(cmdToggleShuffle)
            .setSlots(CommandButton.SLOT_OVERFLOW)
            .build()

        val sleepTimerButton = CommandButton.Builder(CommandButton.ICON_MINUS_CIRCLE_UNFILLED)
            .setDisplayName("Pengatur Waktu Tidur")
            .setSessionCommand(cmdCycleSleepTimer)
            .setSlots(CommandButton.SLOT_OVERFLOW)
            .build()

        if (isOnline) {
            return ImmutableList.of(repeatButton, shuffleButton, sleepTimerButton)
        }

        val favoriteButton = CommandButton.Builder(
            if (isFav) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED
        )
            .setDisplayName(if (isFav) "Hapus dari Disukai" else "Sukai Lagu")
            .setSessionCommand(cmdToggleFavorite)
            .setSlots(CommandButton.SLOT_OVERFLOW)
            .build()

        return ImmutableList.of(favoriteButton, repeatButton, shuffleButton, sleepTimerButton)
    }

    private fun refreshMediaButtonPreferences() {
        mediaLibrarySession?.setMediaButtonPreferences(buildMediaButtonPreferences())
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
            KyoutifyWidgetProvider.ACTION_FAVORITE -> {
                val currentItem = player.currentMediaItem
                val isOnline = currentItem?.mediaMetadata?.extras?.getBoolean(EXTRA_IS_ONLINE, false) == true
                val trackId = currentItem?.mediaId?.toLongOrNull()
                if (!isOnline && trackId != null) {
                    val isCurrentlyFav = trackId in currentFavoriteIds
                    serviceScope.launch {
                        runCatching { repository.toggleFavorite(trackId, isCurrentlyFav) }
                    }
                }
                syncWidget()
            }
            KyoutifyWidgetProvider.ACTION_SLEEP_TIMER -> {
                (application as? KyoutifyApplication)?.container?.playbackController?.cycleSleepTimer()
            }
            ACTION_UPDATE_FOCUS_NOTIFICATION -> {
                val title = intent.getStringExtra(EXTRA_FOCUS_TITLE)
                val body = intent.getStringExtra(EXTRA_FOCUS_BODY)
                val active = intent.getBooleanExtra(EXTRA_FOCUS_ACTIVE, false)
                updateFocusNotification(this, active, title.orEmpty(), body.orEmpty())
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun ensureFocusNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                FOCUS_CHANNEL_ID,
                getString(R.string.focus_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.focus_channel_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun startCrossfadeWatcher() {
        if (crossfadeWatcherJob?.isActive == true) return
        crossfadeWatcherJob = serviceScope.launch {
            while (isActive && player.isPlaying) {
                val mixerSnapshot = mixerController.state.value
                val crossfadeSec = if (mixerSnapshot.gaplessEnabled) 0 else mixerSnapshot.crossfadeSeconds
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

        val httpFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent("Kyoutify-Android/1.0")
        val sourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(this)
            .setDataSourceFactory(
                androidx.media3.datasource.DefaultDataSource.Factory(this, httpFactory)
            )

        val outgoingPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(sourceFactory)
            .build().apply {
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
        val isOnline = item?.mediaMetadata?.extras?.getBoolean(EXTRA_IS_ONLINE, false) == true
        val trackId = item?.mediaId?.toLongOrNull()
        val isFavorite = !isOnline && trackId != null && trackId in currentFavoriteIds
        KyoutifyWidgetProvider.updateWidgetState(
            context = this,
            title = title,
            artist = artist,
            isPlaying = player.isPlaying,
            artworkUri = artUri,
            isFavorite = isFavorite,
            positionMs = player.currentPosition,
            durationMs = player.duration
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaLibrarySession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mixerController.release()
        serviceScope.cancel()
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "kyoutify_playback_channel"
        const val FOCUS_CHANNEL_ID = "kyoutify_focus_channel"
        const val NOTIFICATION_ID = 1001
        const val FOCUS_NOTIFICATION_ID = 1002
        const val EXTRA_OPEN_NOW_PLAYING = "extra_open_now_playing"
        const val EXTRA_IS_ONLINE = "extra_is_online"

        const val ACTION_TOGGLE_FAVORITE = "com.example.kyoutify.ACTION_TOGGLE_FAVORITE"
        const val ACTION_CYCLE_REPEAT = "com.example.kyoutify.ACTION_CYCLE_REPEAT"
        const val ACTION_TOGGLE_SHUFFLE = "com.example.kyoutify.ACTION_TOGGLE_SHUFFLE"
        const val ACTION_CYCLE_SLEEP_TIMER = "com.example.kyoutify.ACTION_CYCLE_SLEEP_TIMER"

        const val ACTION_UPDATE_FOCUS_NOTIFICATION = "com.example.kyoutify.UPDATE_FOCUS_NOTIFICATION"
        const val EXTRA_FOCUS_ACTIVE = "extra_focus_active"
        const val EXTRA_FOCUS_TITLE = "extra_focus_title"
        const val EXTRA_FOCUS_BODY = "extra_focus_body"

        fun updateFocusNotification(
            context: Context,
            active: Boolean,
            title: String,
            body: String
        ) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (!active) {
                nm.cancel(FOCUS_NOTIFICATION_ID)
                return
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    FOCUS_CHANNEL_ID,
                    context.getString(R.string.focus_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.focus_channel_desc)
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
            val openAppIntent = PendingIntent.getActivity(
                context,
                12,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val notification = NotificationCompat.Builder(context, FOCUS_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_timer)
                .setContentTitle(title)
                .setContentText(body)
                .setOngoing(true)
                .setSilent(true)
                .setContentIntent(openAppIntent)
                .build()
            runCatching { nm.notify(FOCUS_NOTIFICATION_ID, notification) }
        }
    }
}
