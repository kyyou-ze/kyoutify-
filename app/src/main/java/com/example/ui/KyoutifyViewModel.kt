package com.example.ui

import android.app.Activity
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.auth.GoogleAccount
import com.example.data.repository.AutoFetchOutcome
import com.example.data.repository.LibraryHealthReport
import com.example.data.repository.LibrarySearchAndM3u
import com.example.data.repository.ListeningStatsSummary
import com.example.data.repository.MonthlyRecapSummary
import com.example.data.repository.OnlineMusicRepository
import com.example.data.repository.OnlineSort
import com.example.model.AudioMixerState
import com.example.model.EqualizerPreset
import com.example.model.LyricsData
import com.example.model.OnlineTrack
import com.example.model.PlaylistDetail
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.example.playback.PlaybackUiState
import com.example.ui.theme.KyoutifyAccentTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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

@OptIn(ExperimentalCoroutinesApi::class)
class KyoutifyViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val repository = container.musicRepository
    private val playback = container.playbackController
    private val mixer = container.audioMixerController
    private val onlineRepository = OnlineMusicRepository
    private val googleAuth = container.googleSignInManager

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

    private val _isLoadingOnline = MutableStateFlow(false)
    val isLoadingOnline: StateFlow<Boolean> = _isLoadingOnline.asStateFlow()

    private val _onlineError = MutableStateFlow<String?>(null)
    val onlineError: StateFlow<String?> = _onlineError.asStateFlow()

    val googleAccount: StateFlow<GoogleAccount?> = googleAuth.account
    val isGoogleSignInConfigured: Boolean get() = googleAuth.isConfigured
    val googleSetupMessage: String get() = googleAuth.setupMessage

    val playbackState: StateFlow<PlaybackUiState> = playback.uiState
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

    val isScanning: StateFlow<Boolean> = repository.isScanning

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

            val metaScore = maxOf(
                LibrarySearchAndM3u.fuzzyMatchScore(q, track.title),
                LibrarySearchAndM3u.fuzzyMatchScore(q, track.artist),
                LibrarySearchAndM3u.fuzzyMatchScore(q, track.album),
                LibrarySearchAndM3u.fuzzyMatchScore(q, track.folderName)
            )
            val lyricHit = if (q.length >= 2 && lyricsMap[track.id]?.contains(q) == true) 65 else -1
            val bestScore = maxOf(metaScore, lyricHit)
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
        playbackState.map { it.currentTrack }.distinctUntilChanged(),
        _lyricsRefreshTrigger
    ) { track, _ -> track }
        .flatMapLatest { track ->
            flow {
                if (track == null) {
                    emit(LyricsData())
                } else {
                    emit(repository.loadLyricsForTrack(track))
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LyricsData())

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

    fun playNext(track: Track) = playback.addToQueueNext(track)
    fun moveQueueItem(fromIndex: Int, toIndex: Int) = playback.moveQueueItem(fromIndex, toIndex)
    fun removeFromQueue(index: Int) = playback.removeFromQueue(index)
    fun togglePlayPause() = playback.togglePlayPause()
    fun seekTo(positionMs: Long) = playback.seekTo(positionMs)
    fun restartFromBeginning() = playback.restartFromBeginning()
    fun toggleManualBookmark() = playback.toggleManualBookmark()
    fun skipNext() = playback.skipNext()
    fun skipPrevious() = playback.skipPrevious()
    fun toggleShuffle() = playback.toggleShuffle()
    fun cycleRepeatMode() = playback.cycleRepeatMode()
    fun jumpToQueueIndex(index: Int) = playback.jumpToQueueIndex(index)
    fun setSleepTimer(minutes: Int?) = playback.setSleepTimer(minutes)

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
        if (_isFetchingRemote.value) return
        viewModelScope.launch {
            _isFetchingRemote.value = true
            val outcome = repository.autoFetchLyricsAndArtwork(track, forceLyrics, forceArtwork)
            _isFetchingRemote.value = false
            _lyricsRefreshTrigger.value += 1
            onComplete(outcome)
        }
    }

    // Online catalog (Internet Archive)
    fun updateOnlineSearchQuery(query: String) {
        _onlineSearchQuery.value = query
    }

    fun loadOnlineMusic(
        query: String? = null,
        sort: OnlineSort = _onlineSort.value
    ) {
        if (_isLoadingOnline.value) return
        val term = query ?: _onlineSearchQuery.value
        _onlineSearchQuery.value = term
        _onlineSort.value = sort
        viewModelScope.launch {
            fetchOnlinePage(term, page = 1, sort = sort, append = false)
        }
    }

    fun loadMoreOnlineMusic() {
        if (_isLoadingOnline.value || !_onlineHasMore.value) return
        val nextPage = _onlinePage.value + 1
        viewModelScope.launch {
            fetchOnlinePage(_onlineSearchQuery.value, nextPage, _onlineSort.value, append = true)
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
        }.onFailure { error ->
            _onlineError.value = error.message ?: "Gagal memuat lagu online"
        }
        _isLoadingOnline.value = false
    }

    fun playOnlineTrack(track: OnlineTrack, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val resolved = runCatching { onlineRepository.resolveSingle(track) }.getOrNull()
            if (resolved?.isPlayable != true) {
                onResult(false)
                return@launch
            }
            playback.playTracks(listOf(resolved.toTrack()), 0)
            onResult(true)
        }
    }

    fun playOnlineCollection(track: OnlineTrack, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val resolved = runCatching { onlineRepository.resolvePlayableFiles(track) }
                .getOrNull()
                .orEmpty()
                .filter { it.isPlayable }
            if (resolved.isEmpty()) {
                onResult(false)
                return@launch
            }
            playback.playTracks(resolved.map { it.toTrack() }, 0)
            onResult(true)
        }
    }

    fun signInWithGoogle(activity: Activity, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val result = googleAuth.signIn(activity)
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
        googleAuth.signOut()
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
    fun toggleFolderBlacklisted(folderName: String) = mixer.toggleFolderBlacklisted(folderName)
    fun setFolderBlacklisted(folderName: String, blacklisted: Boolean) = mixer.setFolderBlacklisted(folderName, blacklisted)
    fun resetMixer() = mixer.resetAll()

    companion object {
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
