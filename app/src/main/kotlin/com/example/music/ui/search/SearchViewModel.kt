package com.example.music.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.music.domain.model.GroupedLocalSearch
import com.example.music.domain.model.LibraryGroup
import com.example.music.domain.model.PlaybackSource
import com.example.music.domain.model.PlayerState
import com.example.music.domain.model.Track
import com.example.music.domain.player.YouTubePageLinks
import com.example.music.domain.usecase.ControlPlaybackUseCase
import com.example.music.domain.usecase.ObserveLibraryPrefsUseCase
import com.example.music.domain.usecase.ObservePlayerStateUseCase
import com.example.music.domain.usecase.PlayTrackUseCase
import com.example.music.domain.usecase.SearchTracksUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SearchPane { PHONE, YOUTUBE }

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchTracks: SearchTracksUseCase,
    observePlayerState: ObservePlayerStateUseCase,
    private val prefs: ObserveLibraryPrefsUseCase,
    private val playTrack: PlayTrackUseCase,
    private val controls: ControlPlaybackUseCase,
    private val inAppYouTube: InAppYouTubeSearch,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _pane = MutableStateFlow(SearchPane.PHONE)
    val pane: StateFlow<SearchPane> = _pane.asStateFlow()

    private val _local = MutableStateFlow(GroupedLocalSearch())
    val local: StateFlow<GroupedLocalSearch> = _local.asStateFlow()

    private val _youtubeUrl = MutableStateFlow("")
    val youtubeUrl: StateFlow<String> = _youtubeUrl.asStateFlow()

    private val _showAllSongs = MutableStateFlow(false)
    val showAllSongs: StateFlow<Boolean> = _showAllSongs.asStateFlow()

    val history: StateFlow<List<String>> = prefs.searchHistory().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    val playerState: StateFlow<PlayerState> = observePlayerState().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        PlayerState(),
    )

    private var searchJob: Job? = null
    private var pageJob: Job? = null
    private var pageGeneration = 0

    init {
        viewModelScope.launch {
            inAppYouTube.query.collect { incoming ->
                val query = incoming?.trim().orEmpty()
                if (query.isEmpty()) return@collect
                inAppYouTube.consume()
                showYouTube(query)
            }
        }
    }

    fun selectPane(pane: SearchPane) {
        if (_pane.value == pane) return
        _pane.value = pane
        if (pane == SearchPane.YOUTUBE) {
            refreshYouTube(_query.value, immediate = true)
        } else {
            cancelYouTubeLoads()
        }
    }

    fun onQueryChange(value: String) {
        _query.value = value
        _showAllSongs.value = false
        searchJob?.cancel()
        if (value.isBlank()) {
            _local.value = GroupedLocalSearch()
            clearYouTube()
            return
        }
        searchJob = viewModelScope.launch {
            delay(250)
            _local.value = runCatching { searchTracks(value) }.getOrDefault(GroupedLocalSearch())
        }
        if (_pane.value == SearchPane.YOUTUBE) {
            refreshYouTube(value)
        } else {
            clearYouTube()
        }
    }

    fun expandSongs() {
        _showAllSongs.value = true
    }

    fun applyHistory(value: String) {
        if (_pane.value == SearchPane.YOUTUBE) {
            showYouTube(value)
        } else {
            onQueryChange(value)
            rememberQuery(value)
        }
    }

    fun removeHistory(value: String) {
        viewModelScope.launch { runCatching { prefs.removeSearchQuery(value) } }
    }

    fun clearHistory() {
        viewModelScope.launch { runCatching { prefs.clearSearchHistory() } }
    }

    fun play(track: Track) {
        rememberQuery(_query.value)
        if (track.source == PlaybackSource.WEB) {
            val watch = YouTubePageLinks.videoIdOfMedia(track.mediaUri)
                ?.let(YouTubePageLinks::watchUrl)
                .orEmpty()
            if (watch.isNotEmpty()) {
                _pane.value = SearchPane.YOUTUBE
                cancelYouTubeLoads()
                pageGeneration++
                publishPage(watch)
            }
            return
        }
        viewModelScope.launch {
            val queue = _local.value.songs.ifEmpty { listOf(track) }
            runCatching { playTrack(track, queue) }
        }
    }

    fun playGroup(group: LibraryGroup) {
        val track = group.tracks.firstOrNull() ?: return
        rememberQuery(_query.value)
        viewModelScope.launch {
            runCatching { playTrack(track, group.tracks) }
        }
    }

    fun playNext(track: Track) {
        if (track.isVideo || track.source == PlaybackSource.WEB) return
        rememberQuery(_query.value)
        controls.playNext(track)
    }

    fun searchOnYouTube() {
        showYouTube(_query.value)
    }

    fun pauseLocal() {
        controls.pause()
    }

    private fun showYouTube(value: String) {
        val trimmed = value.trim()
        _pane.value = SearchPane.YOUTUBE
        if (trimmed.isEmpty()) {
            clearYouTube()
            return
        }
        _query.value = trimmed
        _showAllSongs.value = false
        rememberQuery(trimmed)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _local.value = runCatching { searchTracks(trimmed) }.getOrDefault(GroupedLocalSearch())
        }
        refreshYouTube(trimmed, immediate = true)
    }

    private fun refreshYouTube(value: String, immediate: Boolean = false) {
        val trimmed = value.trim()
        cancelYouTubeLoads()
        if (trimmed.isEmpty()) {
            clearYouTube()
            return
        }
        val generation = ++pageGeneration
        val url = YouTubePageLinks.resultsUrl(trimmed)
        if (immediate) {
            publishPage(url)
            return
        }
        pageJob = viewModelScope.launch {
            delay(300)
            if (generation == pageGeneration) publishPage(url)
        }
    }

    private fun cancelYouTubeLoads() {
        pageJob?.cancel()
    }

    private fun clearYouTube() {
        cancelYouTubeLoads()
        pageGeneration++
        publishPage("")
    }

    private fun publishPage(url: String) {
        _youtubeUrl.value = url
        inAppYouTube.setPage(url)
    }

    private fun rememberQuery(value: String) {
        viewModelScope.launch { runCatching { prefs.recordSearch(value) } }
    }
}
