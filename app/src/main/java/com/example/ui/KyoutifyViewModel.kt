package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.model.AudioMixerState
import com.example.model.EqualizerPreset
import com.example.model.LyricsData
import com.example.model.PlaylistDetail
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.example.playback.PlaybackUiState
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

    private val _lyricsRefreshTrigger = MutableStateFlow(0)

    val allTracks: StateFlow<List<Track>> = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = repository.favoriteTrackIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val trackIdsWithLyrics: StateFlow<Set<Long>> = repository.trackIdsWithLyrics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val playlists: StateFlow<List<PlaylistSummary>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isScanning: StateFlow<Boolean> = repository.isScanning

    val playbackState: StateFlow<PlaybackUiState> = playback.uiState
    val mixerState: StateFlow<AudioMixerState> = mixer.state

    val filteredTracks: StateFlow<List<Track>> = combine(
        allTracks,
        _searchQuery,
        _selectedFilter,
        favoriteIds,
        trackIdsWithLyrics
    ) { tracks, query, filter, favs, lyricIds ->
        val q = query.trim().lowercase()
        tracks.filter { track ->
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.FAVORITES -> track.id in favs
                LibraryFilter.WITH_LYRICS -> track.id in lyricIds
            }
            val matchesQuery = q.isEmpty() ||
                track.title.lowercase().contains(q) ||
                track.artist.lowercase().contains(q) ||
                track.album.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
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

    fun playTrack(track: Track, queue: List<Track> = filteredTracks.value) {
        val listToPlay = if (queue.any { it.id == track.id }) queue else listOf(track)
        val startIndex = listToPlay.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playback.playTracks(listToPlay, startIndex)
    }

    fun shuffleAndPlay(tracks: List<Track> = filteredTracks.value) {
        if (tracks.isEmpty()) return
        playback.playTracks(tracks.shuffled(), 0)
    }

    fun playNext(track: Track) {
        playback.addToQueueNext(track)
    }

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
