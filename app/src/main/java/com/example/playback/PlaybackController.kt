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
import com.example.R
import com.example.data.repository.MusicLibraryRepository
import com.example.data.repository.PlaybackQueueSnapshot
import com.example.model.Track
import com.example.model.formatDuration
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

enum class PomodoroPhase(val label: String) {
    FOCUS("Fokus"),
    BREAK("Istirahat")
}

data class PomodoroState(
    val isActive: Boolean = false,
    val isRunning: Boolean = false,
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val focusMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val remainingMs: Long = 25 * 60_000L,
    val completedCycles: Int = 0
)

data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val sleepTimerRemainingMs: Long? = null,
    val sleepAtTrackEnd: Boolean = false,
    val isWindDownActive: Boolean = false,
    val resumedFromBookmarkMs: Long? = null,
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null,
    val pomodoro: PomodoroState = PomodoroState()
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
    private var stopAtTrackEnd = false
    private var pomodoroJob: Job? = null
    private var lastRecordedTrackId: Long? = null
    private var statsAccMs: Long = 0L
    private var bookmarkAccMs: Long = 0L

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                if (_uiState.value.sleepTimerRemainingMs == null) {
                    mixerController.dspProcessor.masterFadeGain = 1.0f
                    mixerController.dspProcessor.windDownAmount = 0.0f
                }
            } else {
                saveBookmarkSnapshotIfNeeded()
                persistQueueSnapshot()
            }
            syncStateFromPlayer()
            if (isPlaying) startPositionTicker() else stopPositionTicker()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val isSameTrackPlaylistEdit = reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED &&
                mediaItem?.mediaId?.toLongOrNull() == lastRecordedTrackId
            if (!isSameTrackPlaylistEdit) {
                saveBookmarkSnapshotIfNeeded()
                _uiState.value = _uiState.value.copy(abLoopStartMs = null, abLoopEndMs = null)
            }
            syncStateFromPlayer()
            if (!isSameTrackPlaylistEdit) {
                onCurrentTrackChanged()
                persistQueueSnapshot(0L)
                if (stopAtTrackEnd && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    finishTrackEndSleep()
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncStateFromPlayer()
            if (stopAtTrackEnd && playbackState == Player.STATE_ENDED) {
                finishTrackEndSleep()
            }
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
                restoreLastQueueIfNeeded(controller)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    /** Memulihkan antrean lokal terakhir tanpa memaksa audio langsung berputar. */
    private fun restoreLastQueueIfNeeded(controller: MediaController) {
        if (activeQueue.isNotEmpty() || controller.mediaItemCount > 0) return
        scope.launch {
            val snapshot = repository.loadPlaybackQueueSnapshot() ?: return@launch
            val tracks = repository.resolveTracksByContentUris(snapshot.contentUris)
            if (tracks.isEmpty() || mediaController == null || activeQueue.isNotEmpty()) return@launch
            val safeIndex = snapshot.currentIndex.coerceIn(0, tracks.lastIndex)
            activeQueue = tracks
            controller.setMediaItems(
                tracks.map { it.toMediaItem() },
                safeIndex,
                snapshot.positionMs.coerceAtLeast(0L)
            )
            controller.shuffleModeEnabled = snapshot.shuffleEnabled
            controller.repeatMode = snapshot.repeatMode
            controller.prepare()
            syncStateFromPlayer()
        }
    }

    private fun persistQueueSnapshot(positionMsOverride: Long? = null) {
        val controller = mediaController ?: return
        val queue = activeQueue
        if (queue.isEmpty() || queue.any { it.isOnline || it.contentUri.isBlank() }) return
        val snapshot = PlaybackQueueSnapshot(
            contentUris = queue.map { it.contentUri },
            currentIndex = controller.currentMediaItemIndex.coerceIn(0, queue.lastIndex),
            positionMs = positionMsOverride ?: controller.currentPosition.coerceAtLeast(0L),
            shuffleEnabled = controller.shuffleModeEnabled,
            repeatMode = controller.repeatMode
        )
        scope.launch { repository.savePlaybackQueueSnapshot(snapshot) }
    }

    fun disconnect() {
        persistQueueSnapshot()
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
        mixerController.dspProcessor.windDownAmount = 0.0f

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
        scope.launch {
            val target = tracks[startIndex]
            val startPos = if (!target.isOnline &&
                (target.isLongFormAudio || target.bookmarkPositionMs > 5_000L)
            ) {
                repository.getBookmarkPosition(target.id)?.takeIf {
                    it > 5_000L && (target.durationMs <= 0L || it < target.durationMs - 8_000L)
                } ?: 0L
            } else {
                0L
            }
            val mediaItems = tracks.map { it.toMediaItem() }
            controller.setMediaItems(mediaItems, startIndex, startPos)
            controller.prepare()
            controller.play()
            _uiState.value = _uiState.value.copy(
                resumedFromBookmarkMs = startPos.takeIf { it > 0L },
                abLoopStartMs = null,
                abLoopEndMs = null
            )
            syncStateFromPlayer()
            onCurrentTrackChanged()
            persistQueueSnapshot(startPos)
        }
    }

    private fun onCurrentTrackChanged() {
        val track = _uiState.value.currentTrack ?: return
        if (track.id != lastRecordedTrackId) {
            lastRecordedTrackId = track.id
            if (track.isOnline) {
                // Lagu online tidak mencatat statistik/bookmark ke database lokal.
                mixerController.dspProcessor.setActiveTrackReplayGainDb(null)
                mixerController.applyAutoGenreTimeEqIfEnabled(track.genre)
                return
            }
            scope.launch {
                repository.recordTrackPlayed(track.id)
                val info = repository.inspectTrackAudioSpecsIfNeeded(track)
                mixerController.dspProcessor.setActiveTrackReplayGainDb(
                    info?.replayGainDb ?: track.replayGainDb
                )
                mixerController.applyAutoGenreTimeEqIfEnabled(info?.genre ?: track.genre)
            }
        } else {
            mixerController.dspProcessor.setActiveTrackReplayGainDb(track.replayGainDb)
            mixerController.applyAutoGenreTimeEqIfEnabled(track.genre)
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
        persistQueueSnapshot()
    }

    /**
     * Memperkaya antrean di sekitar lagu yang sedang diputar tanpa memutus/mengulang audio aktif,
     * sehingga tombol Next/Previous langsung bekerja untuk hasil pencarian online.
     */
    fun replaceSurroundingsInQueueKeepingCurrent(currentTrack: Track, fullQueue: List<Track>) {
        val controller = mediaController ?: return
        val curIdx = controller.currentMediaItemIndex
        val playingItem = activeQueue.getOrNull(curIdx) ?: return
        if (playingItem.id != currentTrack.id) return
        if (controller.currentMediaItem?.mediaId != currentTrack.id.toString()) return

        val targetIdx = fullQueue.indexOfFirst { it.id == currentTrack.id }
        if (targetIdx < 0) return

        val before = fullQueue.subList(0, targetIdx)
            .filter { it.contentUri.isNotBlank() && it.id != currentTrack.id }
        val after = fullQueue.subList(targetIdx + 1, fullQueue.size)
            .filter { it.contentUri.isNotBlank() && it.id != currentTrack.id }
        if (before.isEmpty() && after.isEmpty()) return

        // Perbarui activeQueue sejalan dengan setiap mutasi timeline MediaController
        // agar onMediaItemTransition tidak pernah membaca indeks yang meleset.
        for (idx in controller.mediaItemCount - 1 downTo 0) {
            if (idx != curIdx) {
                controller.removeMediaItem(idx)
            }
        }
        activeQueue = listOf(playingItem)

        if (after.isNotEmpty()) {
            activeQueue = listOf(playingItem) + after
            controller.addMediaItems(1, after.map { it.toMediaItem() })
        }
        if (before.isNotEmpty()) {
            activeQueue = before + activeQueue
            controller.addMediaItems(0, before.map { it.toMediaItem() })
        }
        syncStateFromPlayer()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        if (fromIndex !in activeQueue.indices || toIndex !in activeQueue.indices || fromIndex == toIndex) return
        val mutable = activeQueue.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        activeQueue = mutable
        controller.moveMediaItem(fromIndex, toIndex)
        syncStateFromPlayer()
        persistQueueSnapshot()
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        if (index !in activeQueue.indices || activeQueue.size <= 1) return
        val mutable = activeQueue.toMutableList()
        mutable.removeAt(index)
        activeQueue = mutable
        controller.removeMediaItem(index)
        syncStateFromPlayer()
        persistQueueSnapshot()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            saveBookmarkSnapshotIfNeeded()
            controller.pause()
        } else {
            if (_uiState.value.sleepTimerRemainingMs == null) {
                mixerController.dspProcessor.masterFadeGain = 1.0f
                mixerController.dspProcessor.windDownAmount = 0.0f
            }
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
        _uiState.value = _uiState.value.copy(
            positionMs = clamped,
            resumedFromBookmarkMs = null
        )
    }

    fun seekByDelta(deltaMs: Long) {
        val controller = mediaController ?: return
        val dur = controller.duration.takeIf { it > 0L } ?: _uiState.value.durationMs
        if (dur <= 0L) return
        val target = (controller.currentPosition + deltaMs).coerceIn(0L, dur)
        seekTo(target)
    }

    fun toggleAbLoopPoint() {
        val controller = mediaController ?: return
        val current = _uiState.value
        val pos = controller.currentPosition.coerceAtLeast(0L)
        val start = current.abLoopStartMs
        val end = current.abLoopEndMs
        when {
            start == null -> {
                _uiState.value = current.copy(abLoopStartMs = pos, abLoopEndMs = null)
            }
            end == null -> {
                if (pos > start + 800L) {
                    _uiState.value = current.copy(abLoopEndMs = pos)
                    controller.seekTo(start)
                } else {
                    _uiState.value = current.copy(abLoopStartMs = null, abLoopEndMs = null)
                }
            }
            else -> {
                _uiState.value = current.copy(abLoopStartMs = null, abLoopEndMs = null)
            }
        }
    }

    fun clearAbLoop() {
        _uiState.value = _uiState.value.copy(abLoopStartMs = null, abLoopEndMs = null)
    }

    fun restartFromBeginning() {
        val track = _uiState.value.currentTrack ?: return
        seekTo(0L)
        if (!track.isOnline) {
            scope.launch { repository.clearBookmark(track.id) }
        }
    }

    fun toggleManualBookmark() {
        val track = _uiState.value.currentTrack ?: return
        if (track.isOnline) return
        val pos = _uiState.value.positionMs
        val dur = _uiState.value.durationMs
        scope.launch {
            if (track.bookmarkPositionMs > 0L && kotlin.math.abs(track.bookmarkPositionMs - pos) < 8_000L) {
                repository.clearBookmark(track.id)
            } else {
                repository.saveBookmark(track.id, pos, dur)
            }
        }
    }

    fun skipNext() {
        saveBookmarkSnapshotIfNeeded()
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekTo(0, 0L)
        }
    }

    fun skipPrevious() {
        saveBookmarkSnapshotIfNeeded()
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
            saveBookmarkSnapshotIfNeeded()
            controller.seekTo(index, 0L)
            controller.play()
            persistQueueSnapshot(0L)
        }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        stopAtTrackEnd = false
        mixerController.dspProcessor.masterFadeGain = 1.0f
        mixerController.dspProcessor.windDownAmount = 0.0f
        if (minutes == null || minutes <= 0) {
            _uiState.value = _uiState.value.copy(
                sleepTimerRemainingMs = null,
                sleepAtTrackEnd = false,
                isWindDownActive = false
            )
            if (!_uiState.value.pomodoro.isActive) {
                KyoutifyPlaybackService.updateFocusNotification(context, false, "", "")
            }
            return
        }
        val totalMs = minutes * 60_000L
        val windDownEnabled = mixerController.state.value.windDownOnSleepTimer
        val windDownWindowMs = if (windDownEnabled) minOf(60_000L, totalMs / 2L) else 10_000L
        _uiState.value = _uiState.value.copy(
            sleepTimerRemainingMs = totalMs,
            sleepAtTrackEnd = false,
            isWindDownActive = false
        )
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (remaining > 0L && isActive) {
                delay(500L)
                remaining = (remaining - 500L).coerceAtLeast(0L)
                val inWindDown = remaining <= windDownWindowMs
                if (inWindDown) {
                    val progress = 1f - (remaining.toFloat() / windDownWindowMs.coerceAtLeast(1L).toFloat())
                    val gain = (1f - progress).coerceIn(0f, 1f)
                    mixerController.dspProcessor.masterFadeGain = gain
                    mixerController.dspProcessor.windDownAmount =
                        if (mixerController.state.value.windDownOnSleepTimer) progress.coerceIn(0f, 1f) else 0f
                }
                _uiState.value = _uiState.value.copy(
                    sleepTimerRemainingMs = remaining,
                    isWindDownActive = inWindDown && mixerController.state.value.windDownOnSleepTimer
                )
                if (!_uiState.value.pomodoro.isActive && (remaining % 5000L < 500L || inWindDown)) {
                    val title = if (inWindDown && mixerController.state.value.windDownOnSleepTimer) {
                        "Wind-Down Malam Aktif"
                    } else {
                        "Pengatur Waktu Tidur Kyoutify"
                    }
                    KyoutifyPlaybackService.updateFocusNotification(
                        context = context,
                        active = true,
                        title = title,
                        body = "Musik akan berhenti lembut dalam ${formatDuration(remaining)}"
                    )
                }
            }
            if (isActive) {
                saveBookmarkSnapshotIfNeeded()
                persistQueueSnapshot()
                mediaController?.pause()
                mixerController.dspProcessor.masterFadeGain = 1.0f
                mixerController.dspProcessor.windDownAmount = 0.0f
                _uiState.value = _uiState.value.copy(
                    sleepTimerRemainingMs = null,
                    isWindDownActive = false
                )
                if (!_uiState.value.pomodoro.isActive) {
                    KyoutifyPlaybackService.updateFocusNotification(context, false, "", "")
                }
            }
        }
    }

    /** Siklus cepat untuk widget / tombol headset: mati → 30 menit → 60 menit → mati. */
    fun cycleSleepTimer() {
        val remaining = _uiState.value.sleepTimerRemainingMs
        when {
            _uiState.value.sleepAtTrackEnd -> setSleepTimer(null)
            remaining == null -> setSleepTimer(30)
            remaining <= 31 * 60_000L -> setSleepTimer(60)
            else -> setSleepTimer(null)
        }
    }

    /** Menghentikan pemutaran otomatis setelah lagu yang sedang berjalan selesai. */
    fun setSleepTimerUntilTrackEnd() {
        setSleepTimer(null)
        stopAtTrackEnd = true
        _uiState.value = _uiState.value.copy(sleepAtTrackEnd = true)
    }

    private fun finishTrackEndSleep() {
        if (!stopAtTrackEnd) return
        stopAtTrackEnd = false
        saveBookmarkSnapshotIfNeeded()
        persistQueueSnapshot()
        mediaController?.pause()
        mixerController.dspProcessor.masterFadeGain = 1.0f
        mixerController.dspProcessor.windDownAmount = 0.0f
        _uiState.value = _uiState.value.copy(
            sleepAtTrackEnd = false,
            isWindDownActive = false
        )
        if (!_uiState.value.pomodoro.isActive) {
            KyoutifyPlaybackService.updateFocusNotification(context, false, "", "")
        }
    }

    // Pomodoro Focus Mode
    fun startPomodoro(focusMinutes: Int = 25, breakMinutes: Int = 5) {
        pomodoroJob?.cancel()
        val fMin = focusMinutes.coerceIn(5, 90)
        val bMin = breakMinutes.coerceIn(1, 30)
        val initialMs = fMin * 60_000L
        val state = PomodoroState(
            isActive = true,
            isRunning = true,
            phase = PomodoroPhase.FOCUS,
            focusMinutes = fMin,
            breakMinutes = bMin,
            remainingMs = initialMs,
            completedCycles = 0
        )
        _uiState.value = _uiState.value.copy(pomodoro = state)
        if (mediaController?.isPlaying == false && (mediaController?.mediaItemCount ?: 0) > 0) {
            mediaController?.play()
        }
        runPomodoroLoop()
    }

    fun togglePomodoroPause() {
        val current = _uiState.value.pomodoro
        if (!current.isActive) return
        val nowRunning = !current.isRunning
        _uiState.value = _uiState.value.copy(pomodoro = current.copy(isRunning = nowRunning))
        if (nowRunning) {
            runPomodoroLoop()
        } else {
            pomodoroJob?.cancel()
            KyoutifyPlaybackService.updateFocusNotification(
                context = context,
                active = true,
                title = "Pomodoro Dijeda (${current.phase.label})",
                body = "Sisa ${formatDuration(current.remainingMs)} • Siklus ke-${current.completedCycles + 1}"
            )
        }
    }

    fun stopPomodoro() {
        pomodoroJob?.cancel()
        mixerController.dspProcessor.masterFadeGain = 1.0f
        _uiState.value = _uiState.value.copy(pomodoro = PomodoroState())
        KyoutifyPlaybackService.updateFocusNotification(context, false, "", "")
    }

    private fun runPomodoroLoop() {
        pomodoroJob?.cancel()
        pomodoroJob = scope.launch {
            while (isActive) {
                val p = _uiState.value.pomodoro
                if (!p.isActive || !p.isRunning) break

                KyoutifyPlaybackService.updateFocusNotification(
                    context = context,
                    active = true,
                    title = "Pomodoro ${p.phase.label} • Kyoutify",
                    body = "Sisa ${formatDuration(p.remainingMs)} • Siklus ${p.completedCycles + 1}"
                )

                delay(1000L)
                val latest = _uiState.value.pomodoro
                if (!latest.isActive || !latest.isRunning) break

                val nextRem = (latest.remainingMs - 1000L).coerceAtLeast(0L)
                if (nextRem == 0L) {
                    // Gentle transition cue via soft volume breath
                    launch {
                        mixerController.dspProcessor.masterFadeGain = 0.25f
                        delay(450L)
                        mixerController.dspProcessor.masterFadeGain = 1.0f
                    }
                    val nextPhase = if (latest.phase == PomodoroPhase.FOCUS) {
                        PomodoroPhase.BREAK
                    } else {
                        PomodoroPhase.FOCUS
                    }
                    val nextCycles = if (latest.phase == PomodoroPhase.BREAK) {
                        latest.completedCycles + 1
                    } else {
                        latest.completedCycles
                    }
                    val nextDur = if (nextPhase == PomodoroPhase.FOCUS) {
                        latest.focusMinutes * 60_000L
                    } else {
                        latest.breakMinutes * 60_000L
                    }
                    _uiState.value = _uiState.value.copy(
                        pomodoro = latest.copy(
                            phase = nextPhase,
                            remainingMs = nextDur,
                            completedCycles = nextCycles
                        )
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        pomodoro = latest.copy(remainingMs = nextRem)
                    )
                }
            }
        }
    }

    private fun saveBookmarkSnapshotIfNeeded() {
        val controller = mediaController ?: return
        val track = _uiState.value.currentTrack ?: return
        if (track.isOnline || !track.isLongFormAudio) return
        val pos = controller.currentPosition
        val dur = controller.duration.takeIf { it > 0L } ?: track.durationMs
        scope.launch {
            repository.saveBookmark(track.id, pos, dur)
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
                artworkUri = item.mediaMetadata.artworkUri?.toString(),
                isOnline = item.mediaMetadata.extras?.getBoolean(KyoutifyPlaybackService.EXTRA_IS_ONLINE, false) == true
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
                    val stateSnap = _uiState.value
                    val abStart = stateSnap.abLoopStartMs
                    val abEnd = stateSnap.abLoopEndMs
                    if (controller.isPlaying && abStart != null && abEnd != null &&
                        abEnd > abStart + 800L && pos >= abEnd
                    ) {
                        controller.seekTo(abStart)
                        _uiState.value = stateSnap.copy(positionMs = abStart, durationMs = dur)
                    } else if (stateSnap.positionMs != pos || stateSnap.durationMs != dur) {
                        _uiState.value = stateSnap.copy(
                            positionMs = pos,
                            durationMs = dur
                        )
                    }
                    if (controller.isPlaying) {
                        statsAccMs += 200L
                        bookmarkAccMs += 200L
                        val currentTrack = _uiState.value.currentTrack
                        if (statsAccMs >= 5000L) {
                            val delta = statsAccMs
                            statsAccMs = 0L
                            if (currentTrack != null && !currentTrack.isOnline) {
                                launch { repository.addListeningDuration(currentTrack.id, delta) }
                            }
                        }
                        if (bookmarkAccMs >= 5000L) {
                            bookmarkAccMs = 0L
                            persistQueueSnapshot(pos)
                            if (currentTrack != null && !currentTrack.isOnline &&
                                currentTrack.isLongFormAudio
                            ) {
                                launch { repository.saveBookmark(currentTrack.id, pos, dur) }
                            }
                        }
                    }
                }
                delay(200L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun Track.toMediaItem(): MediaItem {
        val defaultArtUri = Uri.parse(
            "android.resource://${context.packageName}/${R.drawable.img_default_album_art}"
        )
        val resolvedArtUri = artworkUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) } ?: defaultArtUri
        val subtitleText = compactAudioBadge ?: album.takeIf { it.isNotBlank() }
        val extras = android.os.Bundle().apply {
            putBoolean(KyoutifyPlaybackService.EXTRA_IS_ONLINE, isOnline)
        }
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setSubtitle(subtitleText)
            .setArtworkUri(resolvedArtUri)
            .setExtras(extras)
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(Uri.parse(contentUri))
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }
}
