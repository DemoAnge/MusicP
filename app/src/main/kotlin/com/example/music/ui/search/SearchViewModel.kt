package com.example.music.ui.search

import android.content.Context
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
import com.example.music.domain.usecase.SearchYouTubeUseCase
import com.example.music.player.web.BraveSupport
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
    @ApplicationContext context: Context,
    private val searchTracks: SearchTracksUseCase,
    private val searchYouTube: SearchYouTubeUseCase,
    observePlayerState: ObservePlayerStateUseCase,
    private val prefs: ObserveLibraryPrefsUseCase,
    private val playTrack: PlayTrackUseCase,
    private val controls: ControlPlaybackUseCase,
    private val inAppYouTube: InAppYouTubeSearch,
) : ViewModel() {

    val braveInstalled: Boolean = BraveSupport.installedPackage(context) != null

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _pane = MutableStateFlow(SearchPane.PHONE)
    val pane: StateFlow<SearchPane> = _pane.asStateFlow()

    private val _local = MutableStateFlow(GroupedLocalSearch())
    val local: StateFlow<GroupedLocalSearch> = _local.asStateFlow()

    private val _youtubeResults = MutableStateFlow<List<Track>>(emptyList())
    val youtubeResults: StateFlow<List<Track>> = _youtubeResults.asStateFlow()

    private val _youtubeUrl = MutableStateFlow("")
    val youtubeUrl: StateFlow<String> = _youtubeUrl.asStateFlow()

    private val _showAllSongs = MutableStateFlow(false)
    val showAllSongs: StateFlow<Boolean> = _showAllSongs.asStateFlow()

    val hasYouTubeKey: Boolean = searchYouTube.hasApiKey()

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
    private var youtubeJob: Job? = null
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
            refreshYouTube(_query.value)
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
            if (braveInstalled) {
                viewModelScope.launch {
                    val queue = _youtubeResults.value.ifEmpty { listOf(track) }
                    runCatching { playTrack(track, queue) }
                }
                return
            }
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

    fun openBraveSearch() {
        val q = _query.value.trim()
        if (q.isEmpty() || !braveInstalled) return
        rememberQuery(q)
        viewModelScope.launch {
            val tracks = _youtubeResults.value.ifEmpty {
                runCatching { searchYouTube(q) }.getOrDefault(emptyList()).take(5)
            }
            val queue = tracks.ifEmpty { listOf(searchYouTube.placeholder(q)) }
            runCatching { playTrack(queue.first(), queue) }
        }
    }

    fun pauseLocal() {
        controls.pause()
    }

    private fun showYouTube(value: String) {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            _pane.value = SearchPane.YOUTUBE
            return
        }
        _pane.value = SearchPane.YOUTUBE
        _query.value = trimmed
        _showAllSongs.value = false
        rememberQuery(trimmed)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _local.value = runCatching { searchTracks(trimmed) }.getOrDefault(GroupedLocalSearch())
        }
        refreshYouTube(trimmed)
    }

    private fun refreshYouTube(value: String) {
        val trimmed = value.trim()
        cancelYouTubeLoads()
        if (trimmed.isEmpty()) {
            clearYouTube()
            return
        }
        if (braveInstalled) {
            publishPage("")
            if (hasYouTubeKey) {
                youtubeJob = viewModelScope.launch {
                    delay(400)
                    _youtubeResults.value = runCatching { searchYouTube(trimmed) }
                        .getOrDefault(emptyList())
                        .take(5)
                }
            } else {
                _youtubeResults.value = emptyList()
            }
            return
        }
        _youtubeResults.value = emptyList()
        val generation = ++pageGeneration
        pageJob = viewModelScope.launch {
            delay(300)
            if (generation == pageGeneration) {
                publishPage(YouTubePageLinks.resultsUrl(trimmed))
            }
        }
    }

    private fun cancelYouTubeLoads() {
        youtubeJob?.cancel()
        pageJob?.cancel()
    }

    private fun clearYouTube() {
        cancelYouTubeLoads()
        pageGeneration++
        _youtubeResults.value = emptyList()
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
