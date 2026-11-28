package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.repository.MusicLibraryRepository
import com.example.model.Track
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val sleepTimerRemainingMs: Long? = null
)

class PlaybackController(
    private val context: Context,
    private val repository: MusicLibraryRepository,
    private val mixerController: AudioMixerController
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var activeQueue: List<Track> = emptyList()
    private var positionTickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var lastRecordedTrackId: Long? = null
    private var statsAccMs: Long = 0L

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                mixerController.dspProcessor.masterFadeGain = 1.0f
            }
            syncStateFromPlayer()
            if (isPlaying) startPositionTicker() else stopPositionTicker()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncStateFromPlayer()
            recordCurrentTrackPlay()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncStateFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncStateFromPlayer()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncStateFromPlayer()
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, KyoutifyPlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val controller = future.get()
                mediaController = controller
                controller.addListener(playerListener)
                syncStateFromPlayer()
                if (controller.isPlaying) startPositionTicker()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun disconnect() {
        stopPositionTicker()
        mediaController?.removeListener(playerListener)
        mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        activeQueue = tracks
        mixerController.dspProcessor.masterFadeGain = 1.0f

        val controller = mediaController
        if (controller == null) {
            connect()
            scope.launch {
                var attempts = 0
                while (mediaController == null && attempts < 20) {
                    delay(100)
                    attempts++
                }
                mediaController?.let { startQueueOnController(it, tracks, safeIndex) }
            }
            return
        }
        startQueueOnController(controller, tracks, safeIndex)
    }

    private fun startQueueOnController(
        controller: MediaController,
        tracks: List<Track>,
        startIndex: Int
    ) {
        val mediaItems = tracks.map { it.toMediaItem() }
        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.prepare()
        controller.play()
        syncStateFromPlayer()
        recordCurrentTrackPlay()
    }

    private fun recordCurrentTrackPlay() {
        val track = _uiState.value.currentTrack ?: return
        if (track.id != lastRecordedTrackId) {
            lastRecordedTrackId = track.id
            scope.launch {
                repository.recordTrackPlayed(track.id)
            }
        }
    }

    fun addToQueueNext(track: Track) {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) {
            playTracks(listOf(track), 0)
            return
        }
        val insertIndex = (controller.currentMediaItemIndex + 1)
            .coerceIn(0, activeQueue.size)
        val updatedQueue = activeQueue.toMutableList().apply {
            add(insertIndex, track)
        }
        activeQueue = updatedQueue
        controller.addMediaItem(insertIndex, track.toMediaItem())
        syncStateFromPlayer()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            mixerController.dspProcessor.masterFadeGain = 1.0f
            if (controller.playbackState == Player.STATE_IDLE && activeQueue.isNotEmpty()) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val clamped = positionMs.coerceIn(0L, controller.duration.coerceAtLeast(0L))
        controller.seekTo(clamped)
        _uiState.value = _uiState.value.copy(positionMs = clamped)
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekTo(0, 0L)
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
        syncStateFromPlayer()
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncStateFromPlayer()
    }

    fun jumpToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekTo(index, 0L)
            controller.play()
        }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        mixerController.dspProcessor.masterFadeGain = 1.0f
        if (minutes == null || minutes <= 0) {
            _uiState.value = _uiState.value.copy(sleepTimerRemainingMs = null)
            return
        }
        val totalMs = minutes * 60_000L
        _uiState.value = _uiState.value.copy(sleepTimerRemainingMs = totalMs)
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            val fadeWindowMs = 10_000L
            while (remaining > 0L && isActive) {
                delay(500L)
                remaining = (remaining - 500L).coerceAtLeast(0L)
                if (remaining <= fadeWindowMs) {
                    val gain = (remaining.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
                    mixerController.dspProcessor.masterFadeGain = gain
                }
                _uiState.value = _uiState.value.copy(sleepTimerRemainingMs = remaining)
            }
            if (isActive) {
                mediaController?.pause()
                mixerController.dspProcessor.masterFadeGain = 1.0f
                _uiState.value = _uiState.value.copy(sleepTimerRemainingMs = null)
            }
        }
    }

    private fun syncStateFromPlayer() {
        val controller = mediaController ?: return
        val index = controller.currentMediaItemIndex
        val track = activeQueue.getOrNull(index) ?: controller.currentMediaItem?.let { item ->
            Track(
                id = item.mediaId.toLongOrNull() ?: -1L,
                title = item.mediaMetadata.title?.toString() ?: "Sedang Diputar",
                artist = item.mediaMetadata.artist?.toString() ?: "Artis Tidak Diketahui",
                album = item.mediaMetadata.albumTitle?.toString() ?: "",
                albumId = -1L,
                durationMs = controller.duration.coerceAtLeast(0L),
                contentUri = item.localConfiguration?.uri?.toString().orEmpty(),
                artworkUri = item.mediaMetadata.artworkUri?.toString()
            )
        }
        val duration = controller.duration.takeIf { it > 0L } ?: track?.durationMs ?: 0L
        _uiState.value = _uiState.value.copy(
            currentTrack = track,
            queue = activeQueue,
            currentIndex = index,
            isPlaying = controller.isPlaying,
            positionMs = controller.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            shuffleEnabled = controller.shuffleModeEnabled,
            repeatMode = controller.repeatMode
        )
    }

    private fun startPositionTicker() {
        if (positionTickerJob?.isActive == true) return
        positionTickerJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L }
                        ?: _uiState.value.durationMs
                    _uiState.value = _uiState.value.copy(
                        positionMs = pos,
                        durationMs = dur
                    )
                    if (controller.isPlaying) {
                        statsAccMs += 120L
                        if (statsAccMs >= 5000L) {
                            val trackId = _uiState.value.currentTrack?.id
                            val delta = statsAccMs
                            statsAccMs = 0L
                            if (trackId != null) {
                                launch { repository.addListeningDuration(trackId, delta) }
                            }
                        }
                    }
                }
                delay(120L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun Track.toMediaItem(): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
        if (!artworkUri.isNullOrBlank()) {
            metadataBuilder.setArtworkUri(Uri.parse(artworkUri))
        }
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(Uri.parse(contentUri))
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }
}
