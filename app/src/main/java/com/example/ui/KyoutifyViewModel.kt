package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.repository.ListeningStatsSummary
import com.example.model.AudioMixerState
import com.example.model.EqualizerPreset
import com.example.model.LyricsData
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
    WITH_LYRICS("Berlirik")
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

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(LibraryFilter.ALL)
    val selectedFilter: StateFlow<LibraryFilter> = _selectedFilter.asStateFlow()

    private val _groupMode = MutableStateFlow(LibraryGroupMode.SONGS)
    val groupMode: StateFlow<LibraryGroupMode> = _groupMode.asStateFlow()

    private val _selectedGroupKey = MutableStateFlow<String?>(null)
    val selectedGroupKey: StateFlow<String?> = _selectedGroupKey.asStateFlow()

    private val _lyricsRefreshTrigger = MutableStateFlow(0)

    val allTracks: StateFlow<List<Track>> = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = repository.favoriteTrackIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val trackIdsWithLyrics: StateFlow<Set<Long>> = repository.trackIdsWithLyrics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val playlists: StateFlow<List<PlaylistSummary>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val listeningStats: StateFlow<ListeningStatsSummary> = repository.listeningStatsSummary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ListeningStatsSummary())

    val isScanning: StateFlow<Boolean> = repository.isScanning

    val playbackState: StateFlow<PlaybackUiState> = playback.uiState
    val mixerState: StateFlow<AudioMixerState> = mixer.state
    val visualizerBars: StateFlow<List<Float>> = mixer.visualizerBars

    val filteredTracks: StateFlow<List<Track>> = combine(
        allTracks,
        _searchQuery,
        _selectedFilter,
        _groupMode,
        _selectedGroupKey,
        favoriteIds,
        trackIdsWithLyrics
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val tracks = values[0] as List<Track>
        val query = values[1] as String
        val filter = values[2] as LibraryFilter
        val mode = values[3] as LibraryGroupMode
        val groupKey = values[4] as String?
        @Suppress("UNCHECKED_CAST")
        val favs = values[5] as Set<Long>
        @Suppress("UNCHECKED_CAST")
        val lyricIds = values[6] as Set<Long>

        val q = query.trim().lowercase()
        tracks.filter { track ->
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.FAVORITES -> track.id in favs
                LibraryFilter.WITH_LYRICS -> track.id in lyricIds
            }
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
            val matchesQuery = q.isEmpty() ||
                track.title.lowercase().contains(q) ||
                track.artist.lowercase().contains(q) ||
                track.album.lowercase().contains(q) ||
                track.folderName.lowercase().contains(q)
            matchesFilter && matchesGroup && matchesQuery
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
            .filter { (name, _) -> q.isEmpty() || name.lowercase().contains(q) }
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
    fun togglePlayPause() = playback.togglePlayPause()
    fun seekTo(positionMs: Long) = playback.seekTo(positionMs)
    fun skipNext() = playback.skipNext()
    fun skipPrevious() = playback.skipPrevious()
    fun toggleShuffle() = playback.toggleShuffle()
    fun cycleRepeatMode() = playback.cycleRepeatMode()
    fun jumpToQueueIndex(index: Int) = playback.jumpToQueueIndex(index)
    fun setSleepTimer(minutes: Int?) = playback.setSleepTimer(minutes)

    fun toggleFavorite(trackId: Long) {
        val isFav = trackId in favoriteIds.value
        viewModelScope.launch {
            repository.toggleFavorite(trackId, isFav)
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

    // Lyrics actions
    fun saveCustomLyrics(trackId: Long, rawLrc: String) {
        viewModelScope.launch {
            repository.saveCustomLyrics(trackId, rawLrc)
            _lyricsRefreshTrigger.value += 1
        }
    }

    fun importLrcFile(trackId: Long, uri: Uri) {
        viewModelScope.launch {
            repository.importLrcFromUri(trackId, uri)
            _lyricsRefreshTrigger.value += 1
        }
    }

    // Backup / Restore
    fun exportBackup(uri: Uri, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.exportBackupToUri(uri, allTracks.value)
            onComplete(ok)
        }
    }

    fun importBackup(uri: Uri, onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.importBackupFromUri(uri, allTracks.value)
            _lyricsRefreshTrigger.value += 1
            onComplete(count)
        }
    }

    // Audio Mixer & Equalizer actions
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
    fun setCrossfadeSeconds(seconds: Int) = mixer.setCrossfadeSeconds(seconds)
    fun setAutoDeviceProfileEnabled(enabled: Boolean) = mixer.setAutoDeviceProfileEnabled(enabled)
    fun setAmbientRainVolume(vol: Float) = mixer.setAmbientRainVolume(vol)
    fun setAmbientCafeVolume(vol: Float) = mixer.setAmbientCafeVolume(vol)
    fun setAmbientFireVolume(vol: Float) = mixer.setAmbientFireVolume(vol)
    fun setAmbientVinylVolume(vol: Float) = mixer.setAmbientVinylVolume(vol)
    fun setAccentTheme(theme: KyoutifyAccentTheme) = mixer.setAccentTheme(theme)
    fun resetMixer() = mixer.resetAll()

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return KyoutifyViewModel(container) as T
                }
            }
    }
}
