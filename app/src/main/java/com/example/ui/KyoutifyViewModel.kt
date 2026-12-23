package com.example.ui

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.BuildConfig
import com.example.auth.GoogleAccount
import com.example.data.remote.CloudProfileSyncPayload
import com.example.data.remote.CloudSonicBlendPayload
import com.example.data.remote.CloudUserProfile
import com.example.data.repository.AppUpdateChecker
import com.example.data.repository.AppUpdateInfo
import com.example.data.repository.AutoFetchOutcome
import com.example.data.repository.LibraryHealthReport
import com.example.data.repository.LibrarySearchAndM3u
import com.example.data.repository.ListeningStatsSummary
import com.example.data.repository.MonthlyRecapSummary
import com.example.data.repository.DaylistMix
import com.example.data.repository.OnlineMusicRepository
import com.example.data.repository.OnlineSort
import com.example.data.repository.OnlineTrackDownloader
import com.example.data.repository.SmartMixEngine
import com.example.data.repository.SonicBlendEngine
import com.example.data.repository.SonicBlendProfile
import com.example.data.repository.SonicBlendResult
import com.example.data.repository.UpdateCheckResult
import com.example.model.AudioLabPreset
import com.example.model.AudioMixerState
import com.example.model.EqualizerPreset
import com.example.model.LyricsData
import com.example.model.OnlineTrack
import com.example.model.PlaylistDetail
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.example.playback.PlaybackUiState
import com.example.ui.theme.KyoutifyAccentTheme
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.channels.awaitClose

enum class LibraryFilter(val label: String) {
    ALL("Semua"),
    FAVORITES("Disukai"),
    WITH_LYRICS("Berlirik"),
    HIRES("Hi-Res")
}

enum class LibraryGroupMode(val label: String) {
    SONGS("Lagu"),
    ARTISTS("Artis"),
    ALBUMS("Album"),
    FOLDERS("Folder")
}

data class LibraryGroupItem(
    val name: String,
    val trackCount: Int,
    val coverArtworkUri: String?
)

sealed interface CloudProfileState {
    data object SignedOut : CloudProfileState
    data object Loading : CloudProfileState
    data class Ready(val profile: CloudUserProfile?) : CloudProfileState
    data class Error(val message: String) : CloudProfileState
}

@OptIn(ExperimentalCoroutinesApi::class)
class KyoutifyViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val repository = container.musicRepository
    private val playback = container.playbackController
    private val mixer = container.audioMixerController
    private val preferences = container.mixerPreferences
    private val onlineRepository = OnlineMusicRepository
    private val googleAuth = container.googleSignInManager
    private val firestoreProfile = container.firestoreProfileRepository

    /** Status koneksi real-time untuk mode offline & pesan katalog online. */
    val isOnline: StateFlow<Boolean> = callbackFlow {
        val manager = container.appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (manager == null) {
            trySend(true)
            awaitClose { }
            return@callbackFlow
        }
        fun hasNetwork(): Boolean {
            val active = manager.activeNetwork ?: return false
            val caps = manager.getNetworkCapabilities(active) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }
        trySend(hasNetwork())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(true) }
            override fun onLost(network: Network) { trySend(hasNetwork()) }
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                trySend(hasNetwork())
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { runCatching { manager.unregisterNetworkCallback(callback) } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), true)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(LibraryFilter.ALL)
    val selectedFilter: StateFlow<LibraryFilter> = _selectedFilter.asStateFlow()

    private val _selectedMoodFilter = MutableStateFlow<String?>(null)
    val selectedMoodFilter: StateFlow<String?> = _selectedMoodFilter.asStateFlow()

    private val _groupMode = MutableStateFlow(LibraryGroupMode.SONGS)
    val groupMode: StateFlow<LibraryGroupMode> = _groupMode.asStateFlow()

    private val _selectedGroupKey = MutableStateFlow<String?>(null)
    val selectedGroupKey: StateFlow<String?> = _selectedGroupKey.asStateFlow()

    private val _lyricsRefreshTrigger = MutableStateFlow(0)

    private val _libraryHealthReport = MutableStateFlow<LibraryHealthReport?>(null)
    val libraryHealthReport: StateFlow<LibraryHealthReport?> = _libraryHealthReport.asStateFlow()

    private val _isScanningHealth = MutableStateFlow(false)
    val isScanningHealth: StateFlow<Boolean> = _isScanningHealth.asStateFlow()

    private val _isFetchingRemote = MutableStateFlow(false)
    val isFetchingRemote: StateFlow<Boolean> = _isFetchingRemote.asStateFlow()

    // Katalog lagu online (Internet Archive) — bebas API key & tanpa kuota harian.
    private val _onlineTracks = MutableStateFlow<List<OnlineTrack>>(emptyList())
    val onlineTracks: StateFlow<List<OnlineTrack>> = _onlineTracks.asStateFlow()

    private val _onlineTotal = MutableStateFlow(0)
    val onlineTotal: StateFlow<Int> = _onlineTotal.asStateFlow()

    private val _onlineHasMore = MutableStateFlow(false)
    val onlineHasMore: StateFlow<Boolean> = _onlineHasMore.asStateFlow()

    private val _onlinePage = MutableStateFlow(1)

    private val _onlineSearchQuery = MutableStateFlow("")
    val onlineSearchQuery: StateFlow<String> = _onlineSearchQuery.asStateFlow()

    private val _onlineSort = MutableStateFlow(OnlineSort.POPULAR)
    val onlineSort: StateFlow<OnlineSort> = _onlineSort.asStateFlow()

    private var onlineLoadJob: kotlinx.coroutines.Job? = null
    private var onlineSearchDebounceJob: kotlinx.coroutines.Job? = null
    private var onlineQueuePopulateJob: kotlinx.coroutines.Job? = null
    private var autoFetchJob: kotlinx.coroutines.Job? = null
    private var autoFetchToken: Long = 0L
    private val autoFetchedOnlineTrackIds = mutableSetOf<Long>()
    private val autoFetchAttemptCounts = mutableMapOf<Long, Int>()

    private val _isLoadingOnline = MutableStateFlow(false)
    val isLoadingOnline: StateFlow<Boolean> = _isLoadingOnline.asStateFlow()

    private val _onlineError = MutableStateFlow<String?>(null)
    val onlineError: StateFlow<String?> = _onlineError.asStateFlow()

    private val _resolvingOnlineId = MutableStateFlow<String?>(null)
    val resolvingOnlineId: StateFlow<String?> = _resolvingOnlineId.asStateFlow()

    private val _downloadingOnlineId = MutableStateFlow<String?>(null)
    val downloadingOnlineId: StateFlow<String?> = _downloadingOnlineId.asStateFlow()

    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress.asStateFlow()

    private val _isSyncingCloudProfile = MutableStateFlow(false)
    val isSyncingCloudProfile: StateFlow<Boolean> = _isSyncingCloudProfile.asStateFlow()

    private val _sonicBlendResult = MutableStateFlow<SonicBlendResult?>(null)
    val sonicBlendResult: StateFlow<SonicBlendResult?> = _sonicBlendResult.asStateFlow()

    private val _isLoadingBlend = MutableStateFlow(false)
    val isLoadingBlend: StateFlow<Boolean> = _isLoadingBlend.asStateFlow()

    private val _publishedBlendCode = MutableStateFlow<String?>(null)
    val publishedBlendCode: StateFlow<String?> = _publishedBlendCode.asStateFlow()

    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

    private val _isUpdateBannerDismissed = MutableStateFlow(false)
    val isUpdateBannerDismissed: StateFlow<Boolean> = _isUpdateBannerDismissed.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateStatusMessage = MutableStateFlow<String?>(null)
    val updateStatusMessage: StateFlow<String?> = _updateStatusMessage.asStateFlow()

    val customUpdateSource: StateFlow<String> = preferences.customUpdateSourceFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val googleAccount: StateFlow<GoogleAccount?> = googleAuth.account
    val isGoogleSignInConfigured: Boolean get() = googleAuth.isConfigured
    val googleSetupMessage: String get() = googleAuth.setupMessage

    val playbackState: StateFlow<PlaybackUiState> = playback.uiState
    val currentArtworkUri: StateFlow<String?> = playbackState
        .map { it.currentTrack?.artworkUri }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val mixerState: StateFlow<AudioMixerState> = mixer.state
    val visualizerBars: StateFlow<List<Float>> = mixer.visualizerBars

    val rawAllTracks: StateFlow<List<Track>> = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTracks: StateFlow<List<Track>> = combine(
        rawAllTracks,
        mixerState.map { it.blacklistedFolders }.distinctUntilChanged()
    ) { tracks, blacklisted ->
        if (blacklisted.isEmpty()) tracks
        else tracks.filter { it.folderName !in blacklisted }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val availableFolders: StateFlow<List<String>> = rawAllTracks
        .map { tracks -> tracks.map { it.folderName }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = repository.favoriteTrackIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val trackIdsWithLyrics: StateFlow<Set<Long>> = repository.trackIdsWithLyrics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val allMoodTags: StateFlow<List<String>> = repository.allMoodTags
        .map { dbTags ->
            (DEFAULT_MOOD_PRESETS + dbTags).distinct()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DEFAULT_MOOD_PRESETS)

    private val lyricTextIndex: StateFlow<Map<Long, String>> = repository.lyricTextIndex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val playlists: StateFlow<List<PlaylistSummary>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val listeningStats: StateFlow<ListeningStatsSummary> = repository.listeningStatsSummary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ListeningStatsSummary())

    val monthlyRecap: StateFlow<MonthlyRecapSummary> = repository.monthlyRecapSummary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonthlyRecapSummary())

    val dislikedTrackIds: StateFlow<Set<Long>> = preferences.dislikedTrackIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val daylistMix: StateFlow<DaylistMix?> = combine(allTracks, favoriteIds, dislikedTrackIds) { tracks, favs, disliked ->
        SmartMixEngine.buildDaylist(tracks, favs, dislikedIds = disliked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Tandai lagu agar tidak muncul lagi di Daylist & Song Radio. */
    fun toggleTrackDisliked(trackId: Long) {
        viewModelScope.launch {
            runCatching { preferences.toggleDislikedTrack(trackId) }
        }
    }

    /** "Kenangan Hari Ini": lagu yang pernah diputar pada tanggal yang sama di tahun/bulan lain. */
    val onThisDayTracks: StateFlow<List<Track>> = rawAllTracks.map { tracks ->
        val now = java.util.Calendar.getInstance()
        val todayDay = now.get(java.util.Calendar.DAY_OF_MONTH)
        val todayMonth = now.get(java.util.Calendar.MONTH)
        val todayYear = now.get(java.util.Calendar.YEAR)
        val nowMs = System.currentTimeMillis()
        tracks.filter { it.playCount > 0 && it.lastPlayedAt > 0L }
            .map { track ->
                val played = java.util.Calendar.getInstance().apply { timeInMillis = track.lastPlayedAt }
                val sameDayMonth = played.get(java.util.Calendar.DAY_OF_MONTH) == todayDay &&
                    played.get(java.util.Calendar.MONTH) == todayMonth &&
                    played.get(java.util.Calendar.YEAR) < todayYear
                val sameDay = played.get(java.util.Calendar.DAY_OF_MONTH) == todayDay
                val daysAgo = (nowMs - track.lastPlayedAt) / 86_400_000L
                val score = (if (sameDayMonth) 120 else 0) +
                    (if (sameDay) 45 else 0) +
                    (if (daysAgo >= 30L) 25 else 0) +
                    track.playCount.coerceAtMost(20)
                track to score
            }
            .sortedWith(compareByDescending<Pair<Track, Int>> { it.second }
                .thenByDescending { it.first.lastPlayedAt })
            .take(5)
            .map { it.first }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isScanning: StateFlow<Boolean> = repository.isScanning

    // Firestore profile stream: strictly gated behind authenticated Google UID
    val cloudProfileState: StateFlow<CloudProfileState> = googleAccount
        .map { it?.uid?.takeIf { uid -> uid.isNotBlank() } }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid == null) {
                flowOf(CloudProfileState.SignedOut)
            } else {
                firestoreProfile.observeProfile(uid)
                    .map<CloudUserProfile?, CloudProfileState> { profile ->
                        CloudProfileState.Ready(profile)
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing cloud profile", rootError)
                        emit(
                            CloudProfileState.Error(
                                rootError.localizedMessage ?: "Gagal menyinkronkan profil cloud"
                            )
                        )
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudProfileState.Loading)

    val lyricMatchedTrackIds: StateFlow<Set<Long>> = combine(
        _searchQuery,
        lyricTextIndex
    ) { query, index ->
        val q = query.trim().lowercase()
        if (q.length < 2) emptySet()
        else index.filterValues { lyricText -> lyricText.contains(q) }.keys
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    @Suppress("UNCHECKED_CAST")
    val filteredTracks: StateFlow<List<Track>> = combine(
        allTracks,
        _searchQuery,
        _selectedFilter,
        _selectedMoodFilter,
        _groupMode,
        _selectedGroupKey,
        favoriteIds,
        trackIdsWithLyrics,
        lyricTextIndex
    ) { values ->
        val tracks = values[0] as List<Track>
        val query = values[1] as String
        val filter = values[2] as LibraryFilter
        val moodFilter = values[3] as String?
        val mode = values[4] as LibraryGroupMode
        val groupKey = values[5] as String?
        val favs = values[6] as Set<Long>
        val lyricIds = values[7] as Set<Long>
        val lyricsMap = values[8] as Map<Long, String>

        val q = query.trim().lowercase()
        val matchedWithScores = tracks.mapNotNull { track ->
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.FAVORITES -> track.id in favs
                LibraryFilter.WITH_LYRICS -> track.id in lyricIds
                LibraryFilter.HIRES -> track.isHiRes || track.formatLabel in setOf("FLAC", "WAV", "ALAC")
            }
            val matchesMood = moodFilter == null || moodFilter in track.moodTags
            val matchesGroup = if (groupKey == null || mode == LibraryGroupMode.SONGS) {
                true
            } else {
                when (mode) {
                    LibraryGroupMode.ARTISTS -> track.artist == groupKey
                    LibraryGroupMode.ALBUMS -> track.album == groupKey
                    LibraryGroupMode.FOLDERS -> track.folderName == groupKey
                    LibraryGroupMode.SONGS -> true
                }
            }
            if (!matchesFilter || !matchesMood || !matchesGroup) return@mapNotNull null

            if (q.isEmpty()) {
                return@mapNotNull track to 100
            }

            val bestScore = LibrarySearchAndM3u.scoreTrackMatch(
                queryRaw = q,
                track = track,
                lyricText = lyricsMap[track.id]
            )
            if (bestScore >= 0) track to bestScore else null
        }

        if (q.isEmpty()) {
            matchedWithScores.map { it.first }
        } else {
            matchedWithScores.sortedByDescending { it.second }.map { it.first }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val libraryGroups: StateFlow<List<LibraryGroupItem>> = combine(
        allTracks,
        _groupMode,
        _searchQuery
    ) { tracks, mode, query ->
        if (mode == LibraryGroupMode.SONGS) return@combine emptyList()
        val q = query.trim().lowercase()
        val grouped = when (mode) {
            LibraryGroupMode.ARTISTS -> tracks.groupBy { it.artist }
            LibraryGroupMode.ALBUMS -> tracks.groupBy { it.album }
            LibraryGroupMode.FOLDERS -> tracks.groupBy { it.folderName }
            LibraryGroupMode.SONGS -> emptyMap()
        }
        grouped.entries
            .filter { (name, _) -> q.isEmpty() || LibrarySearchAndM3u.fuzzyMatchScore(q, name) >= 0 }
            .map { (name, items) ->
                LibraryGroupItem(
                    name = name,
                    trackCount = items.size,
                    coverArtworkUri = items.firstOrNull { it.artworkUri != null }?.artworkUri
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentLyrics: StateFlow<LyricsData> = combine(
        playbackState.map { it.currentTrack }.distinctUntilChangedBy { track ->
            track?.let { "${it.id}|${it.isOnline}" }
        },
        _lyricsRefreshTrigger
    ) { track, _ -> track }
        .flatMapLatest { track ->
            if (track == null) {
                flowOf(LyricsData())
            } else {
                repository.observeLyricsForTrack(track)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LyricsData())

    init {
        viewModelScope.launch {
            playbackState
                .map { it.currentTrack }
                .distinctUntilChangedBy { track ->
                    track?.let { "${it.id}|${it.title}|${it.artist}|${it.isOnline}" }
                }
                .collect { track ->
                    if (track != null && track.isOnline && track.id !in autoFetchedOnlineTrackIds) {
                        val attempts = autoFetchAttemptCounts[track.id] ?: 0
                        if (attempts >= 2) return@collect
                        val existing = repository.loadLyricsForTrack(track)
                        if (existing.lines.isEmpty()) {
                            autoFetchAttemptCounts[track.id] = attempts + 1
                            autoFetchJob?.cancel()
                            val myToken = ++autoFetchToken
                            autoFetchJob = viewModelScope.launch {
                                _isFetchingRemote.value = true
                                try {
                                    val outcome = repository.autoFetchLyricsAndArtwork(
                                        track = track,
                                        forceLyrics = true,
                                        forceArtwork = false
                                    )
                                    if (outcome.lyricsFound) {
                                        autoFetchedOnlineTrackIds.add(track.id)
                                        _lyricsRefreshTrigger.value += 1
                                    }
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (_: Exception) {
                                    // Biarkan dicoba ulang saat lagu dipilih lagi atau lewat tombol manual
                                } finally {
                                    if (autoFetchToken == myToken) {
                                        _isFetchingRemote.value = false
                                    }
                                }
                            }
                        } else {
                            autoFetchedOnlineTrackIds.add(track.id)
                        }
                    }
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: LibraryFilter) {
        _selectedFilter.value = filter
    }

    fun selectMoodFilter(mood: String?) {
        _selectedMoodFilter.value = if (_selectedMoodFilter.value == mood) null else mood
    }

    fun selectGroupMode(mode: LibraryGroupMode) {
        _groupMode.value = mode
        _selectedGroupKey.value = null
    }

    fun selectGroupKey(key: String?) {
        _selectedGroupKey.value = key
    }

    fun scanDeviceMusic() {
        viewModelScope.launch {
            repository.scanDeviceMusic()
        }
    }

    fun importAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            repository.importAudioUris(uris)
        }
    }

    fun saveTrackMetadataOverride(
        track: Track,
        title: String,
        artist: String,
        album: String,
        pickedImageUri: Uri?
    ) {
        viewModelScope.launch {
            repository.saveTrackMetadataOverride(
                trackId = track.id,
                title = title.ifBlank { track.title },
                artist = artist.ifBlank { track.artist },
                album = album.ifBlank { track.album },
                pickedImageUri = pickedImageUri,
                existingCustomArtworkUri = track.artworkUri
            )
        }
    }

    fun playTrack(track: Track, queue: List<Track> = filteredTracks.value) {
        val listToPlay = if (queue.any { it.id == track.id }) queue else listOf(track)
        val startIndex = listToPlay.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playback.playTracks(listToPlay, startIndex)
    }

    fun shuffleAndPlay(tracks: List<Track> = filteredTracks.value) {
        if (tracks.isEmpty()) return
        playback.playTracks(tracks.shuffled(), 0)
    }

    fun startSongRadio(seedTrack: Track) {
        val radioQueue = SmartMixEngine.buildSongRadio(
            seedTrack = seedTrack,
            allTracks = allTracks.value,
            dislikedIds = dislikedTrackIds.value
        )
        playback.playTracks(radioQueue, 0)
    }

    fun playNext(track: Track) = playback.addToQueueNext(track)
    fun moveQueueItem(fromIndex: Int, toIndex: Int) = playback.moveQueueItem(fromIndex, toIndex)
    fun removeFromQueue(index: Int) = playback.removeFromQueue(index)
    fun togglePlayPause() = playback.togglePlayPause()
    fun seekTo(positionMs: Long) = playback.seekTo(positionMs)
    fun seekByDelta(deltaMs: Long) = playback.seekByDelta(deltaMs)
    fun toggleAbLoopPoint() = playback.toggleAbLoopPoint()
    fun clearAbLoop() = playback.clearAbLoop()
    fun restartFromBeginning() = playback.restartFromBeginning()
    fun toggleManualBookmark() = playback.toggleManualBookmark()
    fun skipNext() = playback.skipNext()
    fun skipPrevious() = playback.skipPrevious()
    fun toggleShuffle() = playback.toggleShuffle()
    fun cycleRepeatMode() = playback.cycleRepeatMode()
    fun jumpToQueueIndex(index: Int) = playback.jumpToQueueIndex(index)
    fun setSleepTimer(minutes: Int?) = playback.setSleepTimer(minutes)
    fun setSleepTimerUntilTrackEnd() = playback.setSleepTimerUntilTrackEnd()

    // Pomodoro Focus Timer
    fun startPomodoro(focusMin: Int, breakMin: Int) = playback.startPomodoro(focusMin, breakMin)
    fun togglePomodoroPause() = playback.togglePomodoroPause()
    fun stopPomodoro() = playback.stopPomodoro()

    fun toggleFavorite(trackId: Long) {
        val isFav = trackId in favoriteIds.value
        viewModelScope.launch {
            repository.toggleFavorite(trackId, isFav)
        }
    }

    fun addMoodTag(trackId: Long, tag: String) {
        viewModelScope.launch {
            repository.addMoodTag(trackId, tag)
        }
    }

    fun removeMoodTag(trackId: Long, tag: String) {
        viewModelScope.launch {
            repository.removeMoodTag(trackId, tag)
        }
    }

    // Playlist actions
    fun observePlaylistDetail(playlistId: Long): Flow<PlaylistDetail?> =
        repository.observePlaylistDetail(playlistId)

    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name, description)
        }
    }

    fun createPlaylistAndAddTrack(name: String, description: String, trackId: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repository.createPlaylist(name, description)
            repository.addTrackToPlaylist(newId, trackId)
        }
    }

    fun updatePlaylist(playlistId: Long, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updatePlaylist(playlistId, name, description)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun moveTrackInPlaylist(playlistId: Long, currentTracks: List<Track>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in currentTracks.indices || toIndex !in currentTracks.indices || fromIndex == toIndex) return
        val mutable = currentTracks.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        viewModelScope.launch {
            repository.reorderPlaylistTracks(playlistId, mutable.map { it.id })
        }
    }

    // M3U / M3U8 Import & Export
    fun exportPlaylistM3u8(uri: Uri, playlistName: String, tracks: List<Track>, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.exportPlaylistToM3uUri(uri, playlistName, tracks)
            onComplete(ok)
        }
    }

    fun importPlaylistM3u8(uri: Uri, onComplete: (Pair<String, Int>?) -> Unit) {
        viewModelScope.launch {
            val res = repository.importPlaylistFromM3uUri(uri, rawAllTracks.value)
            onComplete(res)
        }
    }

    // Lyrics & Remote Auto-Fetch
    fun saveCustomLyrics(trackId: Long, rawLrc: String) {
        viewModelScope.launch {
            repository.saveCustomLyrics(trackId, rawLrc)
            _lyricsRefreshTrigger.value += 1
        }
    }

    fun adjustLyricsSyncOffset(track: Track, deltaMs: Long, reset: Boolean = false) {
        viewModelScope.launch {
            repository.adjustLyricsSyncOffset(track, deltaMs, reset)
            _lyricsRefreshTrigger.value += 1
        }
    }

    fun importLrcFile(trackId: Long, uri: Uri) {
        viewModelScope.launch {
            repository.importLrcFromUri(trackId, uri)
            _lyricsRefreshTrigger.value += 1
        }
    }

    fun autoFetchLyricsAndArtwork(
        track: Track,
        forceLyrics: Boolean = false,
        forceArtwork: Boolean = false,
        onComplete: (AutoFetchOutcome) -> Unit
    ) {
        if (track.isOnline) {
            autoFetchedOnlineTrackIds.remove(track.id)
            autoFetchAttemptCounts.remove(track.id)
        }
        autoFetchJob?.cancel()
        val myToken = ++autoFetchToken
        autoFetchJob = viewModelScope.launch {
            _isFetchingRemote.value = true
            var outcome = AutoFetchOutcome(lyricsFound = false, isSyncedLyrics = false, artworkUpdated = false)
            try {
                outcome = repository.autoFetchLyricsAndArtwork(track, forceLyrics, forceArtwork)
                if (track.isOnline && outcome.lyricsFound) {
                    autoFetchedOnlineTrackIds.add(track.id)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                // Kembalikan outcome default agar snackbar tetap memberi kabar ke pengguna
            } finally {
                if (autoFetchToken == myToken) {
                    _isFetchingRemote.value = false
                }
                _lyricsRefreshTrigger.value += 1
            }
            onComplete(outcome)
        }
    }

    // Online catalog (iTunes Music Search + Internet Archive)
    fun updateOnlineSearchQuery(query: String) {
        _onlineSearchQuery.value = query
        onlineSearchDebounceJob?.cancel()
        onlineSearchDebounceJob = viewModelScope.launch {
            delay(if (query.isBlank()) 180L else 380L)
            val trimmed = query.trim()
            val targetSort = if (trimmed.isNotEmpty()) OnlineSort.RELEVANT else OnlineSort.POPULAR
            _onlineSort.value = targetSort
            onlineLoadJob?.cancel()
            onlineLoadJob = viewModelScope.launch {
                fetchOnlinePage(trimmed, page = 1, sort = targetSort, append = false)
            }
        }
    }

    fun loadOnlineMusic(
        query: String? = null,
        sort: OnlineSort? = null
    ) {
        onlineSearchDebounceJob?.cancel()
        val rawQuery = query ?: _onlineSearchQuery.value
        val term = rawQuery.trim()
        val effectiveSort = sort ?: if (term.isNotEmpty()) OnlineSort.RELEVANT else OnlineSort.POPULAR
        _onlineSearchQuery.value = rawQuery
        _onlineSort.value = effectiveSort
        onlineLoadJob?.cancel()
        onlineLoadJob = viewModelScope.launch {
            fetchOnlinePage(term, page = 1, sort = effectiveSort, append = false)
        }
    }

    fun loadMoreOnlineMusic() {
        if (_isLoadingOnline.value || !_onlineHasMore.value) return
        val nextPage = _onlinePage.value + 1
        onlineLoadJob = viewModelScope.launch {
            fetchOnlinePage(_onlineSearchQuery.value.trim(), nextPage, _onlineSort.value, append = true)
        }
    }

    private suspend fun fetchOnlinePage(
        term: String,
        page: Int,
        sort: OnlineSort,
        append: Boolean
    ) {
        _isLoadingOnline.value = true
        _onlineError.value = null
        val result = runCatching { onlineRepository.browse(term, page, sort) }
        result.onSuccess { response ->
            val merged = if (append) _onlineTracks.value + response.items else response.items
            _onlineTracks.value = merged.distinctBy { it.identifier + it.title }
            _onlineTotal.value = response.total
            _onlinePage.value = page
            _onlineHasMore.value = response.items.isNotEmpty() && merged.size < response.total
            if (term.isBlank() && page == 1 && !append && response.items.isNotEmpty()) {
                cacheOnlineCatalog(response.items)
            }
        }.onFailure { error ->
            if (error is CancellationException) throw error
            if (term.isBlank() && page == 1 && !append) {
                val cached = readCachedOnlineCatalog()
                if (cached.isNotEmpty()) {
                    _onlineTracks.value = cached
                    _onlineTotal.value = cached.size
                    _onlinePage.value = 1
                    _onlineHasMore.value = false
                    _onlineError.value = "Katalog online tidak tersedia · menampilkan salinan terakhir"
                    _isLoadingOnline.value = false
                    return
                }
            }
            _onlineError.value = error.message ?: "Gagal memuat lagu online"
        }
        _isLoadingOnline.value = false
    }

    /** Salinan manifest katalog populer terakhir agar tetap bisa dijelajah saat offline. */
    private fun cacheOnlineCatalog(items: List<OnlineTrack>) {
        runCatching {
            val array = JSONArray()
            items.take(80).forEach { track ->
                array.put(JSONObject().apply {
                    put("identifier", track.identifier)
                    put("title", track.title)
                    put("artist", track.artist)
                    put("publisher", track.publisher.orEmpty())
                    put("artworkUrl", track.artworkUrl.orEmpty())
                    put("streamUrl", track.streamUrl.orEmpty())
                    put("fileName", track.fileName.orEmpty())
                    put("durationMs", track.durationMs)
                    put("bitrateKbps", track.bitrateKbps)
                    put("sourceLabel", track.sourceLabel)
                })
            }
            container.appContext
                .getSharedPreferences("kyoutify_catalog_cache", Context.MODE_PRIVATE)
                .edit()
                .putString("last_catalog", array.toString())
                .putLong("cached_at", System.currentTimeMillis())
                .apply()
        }
    }

    private fun readCachedOnlineCatalog(): List<OnlineTrack> {
        return runCatching {
            val raw = container.appContext
                .getSharedPreferences("kyoutify_catalog_cache", Context.MODE_PRIVATE)
                .getString("last_catalog", null)
                ?: return@runCatching emptyList()
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null
                OnlineTrack(
                    identifier = obj.optString("identifier"),
                    title = obj.optString("title"),
                    artist = obj.optString("artist"),
                    publisher = obj.optString("publisher").ifBlank { null },
                    artworkUrl = obj.optString("artworkUrl").ifBlank { null },
                    streamUrl = obj.optString("streamUrl").ifBlank { null },
                    fileName = obj.optString("fileName").ifBlank { null },
                    durationMs = obj.optLong("durationMs"),
                    bitrateKbps = obj.optInt("bitrateKbps"),
                    sourceLabel = obj.optString("sourceLabel").ifBlank { "Lagu Penuh" }
                )
            }.filter { it.identifier.isNotBlank() && it.title.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun playOnlineTrack(track: OnlineTrack, onResult: (Boolean) -> Unit) {
        if (_resolvingOnlineId.value != null) return
        onlineQueuePopulateJob?.cancel()
        viewModelScope.launch {
            _resolvingOnlineId.value = track.identifier
            val resolved = runCatching { onlineRepository.resolveSingle(track) }.getOrNull()
            _resolvingOnlineId.value = null
            if (resolved?.isPlayable != true) {
                onResult(false)
                return@launch
            }
            val currentTrack = resolved.toTrack()
            playback.playTracks(listOf(currentTrack), 0)
            onResult(true)

            // Isi antrean sebelum & sesudah lagu ini dari hasil pencarian setelah aliran audio stabil
            // agar tombol Next/Previous bekerja tanpa berebut bandwidth dengan ExoPlayer.
            val catalog = _onlineTracks.value
            if (catalog.size > 1) {
                onlineQueuePopulateJob = viewModelScope.launch {
                    // Mulai sesegera mungkin dengan lagu berikutnya agar tombol Next instan.
                    delay(250L)
                    val idx = catalog.indexOfFirst { it.identifier == track.identifier }
                    val window = if (idx >= 0) {
                        val next = catalog.drop(idx + 1).take(3)
                        val previous = catalog.subList((idx - 2).coerceAtLeast(0), idx)
                        val later = catalog.drop(idx + 4).take(3)
                        previous + listOf(track) + next + later
                    } else {
                        listOf(resolved) + catalog.filterNot { it.identifier == track.identifier }.take(8)
                    }
                    val resolvedList = mutableListOf<OnlineTrack>()
                    for (item in window) {
                        if (item.identifier == track.identifier) {
                            resolvedList.add(resolved)
                        } else if (!item.streamUrl.isNullOrBlank()) {
                            // Audius sudah membawa URL stream penuh tanpa perlu HTTP ekstra
                            resolvedList.add(item)
                        } else {
                            val fetched = withTimeoutOrNull(4000L) {
                                runCatching { onlineRepository.resolveSingle(item) }.getOrNull()
                            }
                            if (fetched?.isPlayable == true) {
                                resolvedList.add(fetched)
                            }
                        }
                    }

                    if (resolvedList.size > 1) {
                        playback.replaceSurroundingsInQueueKeepingCurrent(
                            currentTrack = currentTrack,
                            fullQueue = resolvedList.map { it.toTrack() }
                        )
                    }
                }
            }
        }
    }

    fun playOnlineCollection(track: OnlineTrack, onResult: (Int) -> Unit) {
        if (_resolvingOnlineId.value != null) return
        viewModelScope.launch {
            _resolvingOnlineId.value = track.identifier
            val resolved = runCatching {
                onlineRepository.resolveQueueFromCatalog(
                    target = track,
                    catalog = _onlineTracks.value
                )
            }.getOrNull().orEmpty().filter { it.isPlayable }
            _resolvingOnlineId.value = null
            if (resolved.isEmpty()) {
                onResult(0)
                return@launch
            }
            playback.playTracks(resolved.map { it.toTrack() }, 0)
            onResult(resolved.size)
        }
    }

    /** Unduh lagu online ke Music/Kyoutify dan daftarkan ke pustaka lokal. */
    fun downloadOnlineTrack(
        track: OnlineTrack,
        onResult: (Boolean, String?) -> Unit
    ) {
        if (_downloadingOnlineId.value != null) return
        viewModelScope.launch {
            _downloadingOnlineId.value = track.identifier
            _downloadProgress.value = 0f
            val result = OnlineTrackDownloader.download(container.appContext, track) { progress ->
                _downloadProgress.value = progress
            }
            val saved = result.uri?.let { uri ->
                runCatching {
                    repository.addDownloadedTrack(
                        uri = uri,
                        title = track.title,
                        artist = track.artist,
                        durationMs = result.durationMs
                    )
                }.isSuccess
            } == true
            onResult(saved, if (saved) null else (result.error ?: "Gagal menyimpan lagu"))
            _downloadingOnlineId.value = null
            _downloadProgress.value = 0f
        }
    }

    /** Unduh semua lagu online dalam playlist ke pustaka lokal agar bisa diputar tanpa internet. */
    fun downloadPlaylistForOffline(
        tracks: List<Track>,
        onProgress: (done: Int, total: Int) -> Unit
    ) {
        val catalogById = _onlineTracks.value.associateBy { it.toTrack().id }
        val targets = tracks.mapNotNull { catalogById[it.id] }.distinctBy { it.identifier }
        if (targets.isEmpty()) {
            onProgress(0, 0)
            return
        }
        viewModelScope.launch {
            var done = 0
            for (track in targets) {
                val result = OnlineTrackDownloader.download(container.appContext, track) { }
                result.uri?.let { uri ->
                    runCatching {
                        repository.addDownloadedTrack(
                            uri = uri,
                            title = track.title,
                            artist = track.artist,
                            durationMs = result.durationMs
                        )
                    }
                    done++
                }
                onProgress(done, targets.size)
            }
        }
    }

    fun signInWithGoogle(activity: Activity, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val result = googleAuth.signIn(activity)
            result.onSuccess {
                syncCloudProfileInternal(it.uid)
            }
            val message = result.fold(
                onSuccess = { account -> "Masuk sebagai ${account.displayName}" },
                onFailure = { error ->
                    error.message?.takeIf { it.isNotBlank() } ?: "Gagal masuk dengan Google"
                }
            )
            onResult(message)
        }
    }

    fun signOutGoogle() {
        viewModelScope.launch {
            googleAuth.signOut()
        }
    }

    fun syncCloudProfile(onResult: (String) -> Unit) {
        val uid = googleAccount.value?.uid
        if (uid.isNullOrBlank()) {
            onResult("Masuk dengan Google terlebih dahulu untuk sinkronisasi cloud.")
            return
        }
        viewModelScope.launch {
            val res = syncCloudProfileInternal(uid)
            onResult(
                res.fold(
                    onSuccess = { "Paspor Sonic tersinkron ke Firestore" },
                    onFailure = { err ->
                        err.localizedMessage ?: "Gagal menyinkronkan profil cloud"
                    }
                )
            )
        }
    }

    fun applyCloudProfileToLocal(cloud: CloudUserProfile) {
        if (cloud.alias.isNotBlank() || cloud.bio.isNotBlank()) {
            mixer.updateProfileIdentity(
                alias = cloud.alias.ifBlank { mixerState.value.profileAlias },
                bio = cloud.bio.ifBlank { mixerState.value.profileBio }
            )
        }
        if (cloud.dailyGoalMinutes in 10L..600L) {
            mixer.setProfileDailyGoalMinutes(cloud.dailyGoalMinutes.toInt())
        }
        KyoutifyAccentTheme.entries.firstOrNull { it.name == cloud.accentTheme }?.let { theme ->
            mixer.setAccentTheme(theme)
        }
    }

    private suspend fun syncCloudProfileInternal(uid: String): Result<Unit> {
        if (_isSyncingCloudProfile.value) return Result.success(Unit)
        _isSyncingCloudProfile.value = true
        return try {
            val account = googleAccount.value
            val mixerVal = mixerState.value
            val stats = listeningStats.value
            val tracks = allTracks.value
            val signature = tracks.firstOrNull { it.id == mixerVal.profileSignatureTrackId }
            val archetype = computeListenerArchetype(
                tracks = tracks,
                tracksWithLyrics = trackIdsWithLyrics.value,
                playlistCount = playlists.value.size,
                totalMinutes = stats.totalMinutes
            )
            val payload = CloudProfileSyncPayload(
                alias = mixerVal.profileAlias.ifBlank { account?.displayName ?: "Pendengar Kyoutify" },
                bio = mixerVal.profileBio,
                dailyGoalMinutes = mixerVal.profileDailyGoalMinutes,
                archetype = archetype.title,
                totalMinutes = stats.totalMinutes,
                totalPlays = stats.totalPlays,
                topArtist = stats.topArtist.orEmpty(),
                signatureTitle = signature?.title.orEmpty(),
                signatureArtist = signature?.artist.orEmpty(),
                accentTheme = mixerVal.accentTheme.name
            )
            firestoreProfile.syncProfile(uid, payload)
        } finally {
            _isSyncingCloudProfile.value = false
        }
    }

    fun currentMyBlendProfile(): SonicBlendProfile {
        val mixerVal = mixerState.value
        val tracks = allTracks.value
        val stats = listeningStats.value
        val account = googleAccount.value
        val archetype = computeListenerArchetype(
            tracks = tracks,
            tracksWithLyrics = trackIdsWithLyrics.value,
            playlistCount = playlists.value.size,
            totalMinutes = stats.totalMinutes
        )
        val signature = tracks.firstOrNull { it.id == mixerVal.profileSignatureTrackId }
        val alias = mixerVal.profileAlias.ifBlank { account?.displayName ?: "Pendengar Kyoutify" }
        return SonicBlendEngine.buildMyProfile(
            alias = alias,
            archetypeTitle = archetype.title,
            badgeCode = archetype.badgeCode,
            axes = archetype.axes,
            topArtist = stats.topArtist,
            allTracks = tracks,
            signatureTrack = signature,
            accentTheme = mixerVal.accentTheme.name
        )
    }

    fun currentShareableBlendCode(): String {
        return SonicBlendEngine.encodeBlendCode(currentMyBlendProfile())
    }

    fun publishMySonicBlendToCloud(onResult: (String) -> Unit) {
        val uid = googleAccount.value?.uid
        if (uid.isNullOrBlank()) {
            onResult("Masuk dengan Google terlebih dahulu untuk menerbitkan kode cloud pendek.")
            return
        }
        viewModelScope.launch {
            _isLoadingBlend.value = true
            val mine = currentMyBlendProfile()
            val payloadCode = SonicBlendEngine.encodeBlendCode(mine)
            val shortCode = SonicBlendEngine.shortBlendIdForUid(uid)
            val res = firestoreProfile.publishSonicBlend(
                CloudSonicBlendPayload(
                    blendCode = shortCode,
                    alias = mine.alias,
                    archetypeTitle = mine.archetypeTitle,
                    badgeCode = mine.badgeCode,
                    payloadCode = payloadCode,
                    topArtist = mine.topArtist.orEmpty(),
                    accentTheme = mine.accentTheme
                )
            )
            _isLoadingBlend.value = false
            res.fold(
                onSuccess = {
                    _publishedBlendCode.value = shortCode
                    onResult("Kode Cloud Sonic Blend diterbitkan: $shortCode")
                },
                onFailure = { err ->
                    onResult(err.localizedMessage ?: "Gagal menerbitkan Sonic Blend ke Firestore")
                }
            )
        }
    }

    fun matchFriendBlendCode(rawInput: String, onResult: (String) -> Unit) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            onResult("Tempel kode Sonic Blend teman terlebih dahulu.")
            return
        }
        val mine = currentMyBlendProfile()
        val offlineDecoded = SonicBlendEngine.decodeBlendCode(trimmed)
        if (offlineDecoded != null) {
            val result = SonicBlendEngine.computeBlendMatch(mine, offlineDecoded, allTracks.value)
            _sonicBlendResult.value = result
            onResult("Kecocokan ${result.compatibilityPercent}% dengan ${offlineDecoded.alias}!")
            return
        }

        if (SonicBlendEngine.looksLikeCloudBlendCode(trimmed)) {
            viewModelScope.launch {
                _isLoadingBlend.value = true
                val fetchRes = firestoreProfile.fetchSonicBlendByCode(trimmed)
                _isLoadingBlend.value = false
                fetchRes.fold(
                    onSuccess = { cloud ->
                        if (cloud == null) {
                            onResult("Kode \"$trimmed\" tidak ditemukan di Firestore.")
                        } else {
                            val friendProfile = SonicBlendEngine.decodeBlendCode(cloud.payloadCode)
                                ?: SonicBlendProfile(
                                    alias = cloud.alias.ifBlank { "Teman Sonic" },
                                    archetypeTitle = cloud.archetypeTitle.ifBlank { "Penjelajah Nada" },
                                    badgeCode = cloud.badgeCode.ifBlank { "KYO-EX" },
                                    axisScores = listOf(0.55f, 0.5f, 0.6f, 0.45f, 0.5f),
                                    topArtist = cloud.topArtist.takeIf { it.isNotBlank() },
                                    accentTheme = cloud.accentTheme
                                )
                            val result = SonicBlendEngine.computeBlendMatch(mine, friendProfile, allTracks.value)
                            _sonicBlendResult.value = result
                            onResult("Kecocokan ${result.compatibilityPercent}% dengan ${friendProfile.alias}!")
                        }
                    },
                    onFailure = { err ->
                        onResult(err.localizedMessage ?: "Gagal mengambil kode Sonic Blend")
                    }
                )
            }
        } else {
            onResult("Format kode tidak dikenali. Gunakan kode KYB1:... atau kode cloud KYB...")
        }
    }

    fun clearSonicBlendResult() {
        _sonicBlendResult.value = null
    }

    // Library Health: Duplicates & Corrupt Files
    fun scanLibraryHealth() {
        if (_isScanningHealth.value) return
        viewModelScope.launch {
            _isScanningHealth.value = true
            _libraryHealthReport.value = repository.scanLibraryHealth(rawAllTracks.value)
            _isScanningHealth.value = false
        }
    }

    fun removeImportedTrack(trackId: Long) {
        viewModelScope.launch {
            repository.removeImportedTrack(trackId)
            _libraryHealthReport.value = repository.scanLibraryHealth(rawAllTracks.value)
        }
    }

    // Backup / Restore
    fun exportBackup(uri: Uri, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.exportBackupToUri(uri, rawAllTracks.value)
            onComplete(ok)
        }
    }

    fun exportListeningStatsCsv(uri: Uri, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.exportListeningStatsCsv(uri)
            onComplete(ok)
        }
    }

    fun importBackup(uri: Uri, onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.importBackupFromUri(uri, rawAllTracks.value)
            _lyricsRefreshTrigger.value += 1
            onComplete(count)
        }
    }

    // Audio Mixer, ReplayGain, Gapless, Skip Silence, Wind-Down, Auto EQ & Blacklist
    fun setEqEnabled(enabled: Boolean) = mixer.setEqEnabled(enabled)
    fun selectEqPreset(preset: EqualizerPreset) = mixer.selectPreset(preset)
    fun setEqBandLevel(bandIndex: Int, levelMb: Int) = mixer.setBandLevel(bandIndex, levelMb)
    fun setStereoBalance(balance: Float) = mixer.setStereoBalance(balance)
    fun setMono(isMono: Boolean) = mixer.setMono(isMono)
    fun setPreampDb(preampDb: Float) = mixer.setPreampDb(preampDb)
    fun setBassBoost(strength: Int) = mixer.setBassBoost(strength)
    fun setVirtualizer(strength: Int) = mixer.setVirtualizer(strength)
    fun setPlaybackSpeed(speed: Float) = mixer.setPlaybackSpeed(speed)
    fun setPlaybackPitch(pitch: Float) = mixer.setPlaybackPitch(pitch)
    fun selectAudioLabPreset(preset: AudioLabPreset) = mixer.selectAudioLabPreset(preset)
    fun setReverbAmount(amount: Float) = mixer.setReverbAmount(amount)
    fun setSpatial8dAmount(amount: Float) = mixer.setSpatial8dAmount(amount)
    fun setVinylWarmthAmount(amount: Float) = mixer.setVinylWarmthAmount(amount)
    fun setAutoLevelEnabled(enabled: Boolean) = mixer.setAutoLevelEnabled(enabled)
    fun setReplayGainEnabled(enabled: Boolean) = mixer.setReplayGainEnabled(enabled)
    fun setReplayGainPreampDb(db: Float) = mixer.setReplayGainPreampDb(db)
    fun setGaplessEnabled(enabled: Boolean) = mixer.setGaplessEnabled(enabled)
    fun setSkipSilenceEnabled(enabled: Boolean) = mixer.setSkipSilenceEnabled(enabled)
    fun setWindDownOnSleepTimer(enabled: Boolean) = mixer.setWindDownOnSleepTimer(enabled)
    fun setAutoGenreTimeEqEnabled(enabled: Boolean) = mixer.setAutoGenreTimeEqEnabled(enabled)
    fun setCrossfadeSeconds(seconds: Int) = mixer.setCrossfadeSeconds(seconds)
    fun setAutoDeviceProfileEnabled(enabled: Boolean) = mixer.setAutoDeviceProfileEnabled(enabled)
    fun setAmbientRainVolume(vol: Float) = mixer.setAmbientRainVolume(vol)
    fun setAmbientCafeVolume(vol: Float) = mixer.setAmbientCafeVolume(vol)
    fun setAmbientFireVolume(vol: Float) = mixer.setAmbientFireVolume(vol)
    fun setAmbientVinylVolume(vol: Float) = mixer.setAmbientVinylVolume(vol)
    fun setAccentTheme(theme: KyoutifyAccentTheme) = mixer.setAccentTheme(theme)
    fun setDynamicArtworkThemeEnabled(enabled: Boolean) = mixer.setDynamicArtworkThemeEnabled(enabled)
    fun setAmoledDarkEnabled(enabled: Boolean) = mixer.setAmoledDarkEnabled(enabled)
    fun toggleFolderBlacklisted(folderName: String) = mixer.toggleFolderBlacklisted(folderName)
    fun setFolderBlacklisted(folderName: String, blacklisted: Boolean) = mixer.setFolderBlacklisted(folderName, blacklisted)
    fun updateProfileIdentity(alias: String, bio: String) = mixer.updateProfileIdentity(alias, bio)
    fun setProfileSignatureTrack(trackId: Long?) = mixer.setProfileSignatureTrack(trackId)
    fun setProfileDailyGoalMinutes(minutes: Int) = mixer.setProfileDailyGoalMinutes(minutes)
    fun setVocalReductionAmount(amount: Float) = mixer.setVocalReductionAmount(amount)
    fun toggleVocalReduction() {
        val next = if (mixerState.value.vocalReductionAmount > 0.1f) 0f else 0.85f
        mixer.setVocalReductionAmount(next)
    }
    fun resetMixer() = mixer.resetAll()

    fun checkForAppUpdates(manual: Boolean = false) {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            if (manual) {
                _updateStatusMessage.value = "Memeriksa pembaruan…"
            }
            val customSource = runCatching { preferences.customUpdateSourceFlow.first() }.getOrDefault("")
            val skippedTag = runCatching { preferences.skippedUpdateTagFlow.first() }.getOrDefault("")
            val result = AppUpdateChecker.checkForUpdate(
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME,
                configuredRepo = BuildConfig.UPDATE_REPO,
                configuredManifestUrl = BuildConfig.UPDATE_MANIFEST_URL,
                customSourceOverride = customSource
            )
            when (result) {
                is UpdateCheckResult.Available -> {
                    val isSkipped = !manual && skippedTag.isNotBlank() && skippedTag == result.info.tagName
                    if (!isSkipped) {
                        _availableUpdate.value = result.info
                        if (manual) _isUpdateBannerDismissed.value = false
                    }
                    _updateStatusMessage.value = "Tersedia versi baru v${result.info.versionName}"
                }
                is UpdateCheckResult.UpToDate -> {
                    _availableUpdate.value = null
                    _updateStatusMessage.value = if (manual) {
                        "Kyoutify sudah versi terbaru (v${result.currentVersionName})"
                    } else null
                }
                is UpdateCheckResult.Error -> {
                    _updateStatusMessage.value = if (manual) result.message else null
                }
                UpdateCheckResult.NotConfigured -> {
                    _updateStatusMessage.value = if (manual) {
                        "Isi sumber rilis (owner/repo GitHub atau URL JSON) untuk memeriksa pembaruan."
                    } else null
                }
            }
            _isCheckingUpdate.value = false
        }
    }

    fun dismissUpdateBannerForSession() {
        _isUpdateBannerDismissed.value = true
    }

    fun skipUpdateVersion(tagName: String) {
        viewModelScope.launch {
            preferences.setSkippedUpdateTag(tagName)
            _availableUpdate.value = null
            _isUpdateBannerDismissed.value = true
        }
    }

    fun saveCustomUpdateSource(source: String) {
        viewModelScope.launch {
            preferences.setCustomUpdateSource(source)
            checkForAppUpdates(manual = true)
        }
    }

    companion object {
        private const val TAG = "KyoutifyVM"

        val DEFAULT_MOOD_PRESETS = listOf(
            "Hujan",
            "Fokus",
            "Larut Malam",
            "Santai",
            "Nostalgia",
            "Semangat"
        )

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return KyoutifyViewModel(container) as T
                }
            }
    }
}

data class ListenerArchetype(
    val title: String,
    val subtitle: String,
    val badgeCode: String,
    val axes: List<Pair<String, Float>>
)

fun computeListenerArchetype(
    tracks: List<Track>,
    tracksWithLyrics: Set<Long>,
    playlistCount: Int,
    totalMinutes: Long
): ListenerArchetype {
    val total = tracks.size.coerceAtLeast(1)
    val distinctArtists = tracks.map { it.artist }.distinct().size
    val hiResCount = tracks.count { it.isHiRes || it.formatLabel in setOf("FLAC", "WAV", "ALAC") }
    val lyricCount = tracks.count { it.id in tracksWithLyrics }

    val eksplorasi = (distinctArtists.toFloat() / total.toFloat()).coerceIn(0.18f, 1f)
    val lirik = (lyricCount.toFloat() / total.toFloat()).coerceIn(0.15f, 1f)
    val fokus = (totalMinutes.toFloat() / 180f).coerceIn(0.2f, 1f)
    val hires = (hiResCount.toFloat() / total.toFloat()).coerceIn(0.16f, 1f)
    val kurasi = (playlistCount.toFloat() / 6f).coerceIn(0.2f, 1f)

    val axes = listOf(
        "Eksplorasi" to eksplorasi,
        "Lirik" to lirik,
        "Fokus" to fokus,
        "Hi-Res" to hires,
        "Kurasi" to kurasi
    )

    val topAxis = axes.maxByOrNull { it.second }?.first ?: "Fokus"
    return when {
        tracks.isEmpty() -> ListenerArchetype(
            title = "Pengelana Baru",
            subtitle = "Ruang dengar siap menampung cerita suaramu.",
            badgeCode = "KYO-00",
            axes = axes
        )
        topAxis == "Hi-Res" && hires >= 0.4f -> ListenerArchetype(
            title = "Purist Akustik",
            subtitle = "Menghargai detail lossless dan dinamika nada alami.",
            badgeCode = "KYO-HR",
            axes = axes
        )
        topAxis == "Lirik" -> ListenerArchetype(
            title = "Puitis Sinkron",
            subtitle = "Menikmati lagu kata demi kata hingga makna terdalam.",
            badgeCode = "KYO-EL",
            axes = axes
        )
        topAxis == "Kurasi" -> ListenerArchetype(
            title = "Kurator Suasana",
            subtitle = "Merangkai playlist tematik untuk setiap babak hari.",
            badgeCode = "KYO-CR",
            axes = axes
        )
        topAxis == "Eksplorasi" -> ListenerArchetype(
            title = "Penjelajah Nada",
            subtitle = "Koleksi kaya beragam artis, era, dan lanskap bunyi.",
            badgeCode = "KYO-EX",
            axes = axes
        )
        else -> ListenerArchetype(
            title = "Arsitek Fokus",
            subtitle = "Mendengarkan dengan tenang tanpa tergesa-gesa.",
            badgeCode = "KYO-FC",
            axes = axes
        )
    }
}
