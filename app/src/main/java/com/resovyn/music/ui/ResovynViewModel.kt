package com.resovyn.music.ui

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.resovyn.music.ResovynApp
import com.resovyn.music.data.db.PlaylistWithCount
import com.resovyn.music.data.prefs.UserSettings
import com.resovyn.music.domain.AudioQuality
import com.resovyn.music.domain.DetailPageData
import com.resovyn.music.domain.DetailType
import com.resovyn.music.domain.DownloadInfo
import com.resovyn.music.domain.HomeSection
import com.resovyn.music.domain.HomeShelfItem
import com.resovyn.music.domain.LyricsResult
import com.resovyn.music.domain.MoodChip
import com.resovyn.music.domain.SearchFilter
import com.resovyn.music.domain.SearchResults
import com.resovyn.music.domain.ShelfItemType
import com.resovyn.music.domain.SleepTimerOption
import com.resovyn.music.domain.Song
import com.resovyn.music.domain.ThemeMode
import com.resovyn.music.playback.PlayerUiState
import com.resovyn.music.ui.theme.DefaultAccent
import com.resovyn.music.ui.theme.extractAccentColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeCategoryShelf(
    val title: String,
    val eyebrow: String,
    val query: String,
    val songs: List<Song> = emptyList(),
    val isLoading: Boolean = true
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val moods: List<MoodChip> = emptyList(),
    val selectedMoodParams: String? = null,
    val sections: List<HomeSection> = emptyList(),
    val categoryShelves: List<HomeCategoryShelf> = DEFAULT_HOME_CATEGORIES
)

private val DEFAULT_HOME_CATEGORIES = listOf(
    HomeCategoryShelf("Bollywood", "TRENDING HINDI HITS", "Bollywood trending hits"),
    HomeCategoryShelf("Anime & AMV", "OPENINGS & OSTS", "Anime opening OST"),
    HomeCategoryShelf("Hip-Hop", "RAP & BEATS", "Hip hop rap hits"),
    HomeCategoryShelf("Phonk", "BASS & DRIFT", "Phonk drift bass"),
    HomeCategoryShelf("Lo-Fi", "CHILL & FOCUS", "Lofi chill beats"),
    HomeCategoryShelf("Workout", "HIGH-ENERGY PUMP", "Workout gym hits"),
    HomeCategoryShelf("Pop Hits", "GLOBAL CHARTS", "Top pop hits"),
    HomeCategoryShelf("Classics", "TIMELESS EVERGREENS", "Retro evergreen classics")
)

data class SearchUiState(
    val query: String = "",
    val activeFilter: SearchFilter = SearchFilter.ALL,
    val suggestions: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val error: String? = null,
    val results: SearchResults = SearchResults()
)

data class LyricsUiState(
    val songId: String? = null,
    val isLoading: Boolean = false,
    val result: LyricsResult = LyricsResult()
)

data class DetailUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val data: DetailPageData? = null
)

class ResovynViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ResovynApp
    private val repo = app.repository
    val player = app.playerController

    val settings: StateFlow<UserSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val playerState: StateFlow<PlayerUiState> = player.state
    val likedSongs: StateFlow<List<Song>> = repo.likedSongs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val likedIds: StateFlow<Set<String>> = repo.likedSongIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val recentlyPlayed: StateFlow<List<Song>> = repo.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val playlists: StateFlow<List<PlaylistWithCount>> = repo.playlists
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val downloadedSongs: StateFlow<List<Song>> = repo.downloadedSongs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val downloadedIds: StateFlow<Set<String>> = repo.downloadedIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val downloadTotalBytes: StateFlow<Long> = repo.downloadTotalBytes
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    val activeDownloads: StateFlow<Map<String, DownloadInfo>> = repo.activeDownloads

    private val _accentColor = MutableStateFlow(DefaultAccent)
    val accentColor: StateFlow<Color> = _accentColor.asStateFlow()

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _lyricsState = MutableStateFlow(LyricsUiState())
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    private val _detailState = MutableStateFlow(DetailUiState())
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    private val _localSongs = MutableStateFlow<List<Song>>(emptyList())
    val localSongs: StateFlow<List<Song>> = _localSongs.asStateFlow()

    private val _eqState = MutableStateFlow(com.resovyn.music.playback.EqSettings())
    val eqState: StateFlow<com.resovyn.music.playback.EqSettings> = _eqState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var suggestionJob: Job? = null
    private var searchJob: Job? = null
    private var detailObserveJob: Job? = null
    private var eqSaveJob: Job? = null
    private var eqStateInitialized = false
    private var lastAccentUrl: String? = null

    init {
        viewModelScope.launch {
            // Apply saved Google account cookie BEFORE the first YouTube Music Home fetch
            val initial = repo.settings.first()
            repo.applyAuthCookie(initial.ytCookie)
            if (!eqStateInitialized) {
                eqStateInitialized = true
                _eqState.value = initial.eqSettings
            }
            loadHome(null)
            loadHomeCategoryShelves()

            repo.settings.collect { s ->
                repo.applyAuthCookie(s.ytCookie)
                if (!eqStateInitialized) {
                    eqStateInitialized = true
                    _eqState.value = s.eqSettings
                }
            }
        }
        observeCurrentTrackForEffects()
    }

    private fun observeCurrentTrackForEffects() {
        viewModelScope.launch {
            player.state.collect { st ->
                val song = st.currentSong
                val url = song?.highResThumbnailUrl
                if (url != lastAccentUrl) {
                    lastAccentUrl = url
                    val extracted = extractAccentColor(app, url)
                    _accentColor.value = extracted
                }
                if (song != null && _lyricsState.value.songId != song.id) {
                    loadLyricsFor(song)
                }
            }
        }
    }

    fun loadHomeCategoryShelves(forceRefresh: Boolean = false) {
        val current = _homeState.value.categoryShelves
        if (!forceRefresh && current.all { it.songs.isNotEmpty() }) return
        current.forEachIndexed { index, shelf ->
            if (!forceRefresh && shelf.songs.isNotEmpty()) return@forEachIndexed
            viewModelScope.launch {
                val songs = runCatching {
                    repo.search(shelf.query, SearchFilter.SONGS).songs.take(12)
                }.getOrDefault(emptyList())
                _homeState.update { prev ->
                    val updated = prev.categoryShelves.toMutableList()
                    if (index < updated.size) {
                        updated[index] = updated[index].copy(songs = songs, isLoading = false)
                    }
                    prev.copy(categoryShelves = updated)
                }
            }
        }
    }

    fun loadHome(moodParams: String?) {
        viewModelScope.launch {
            _homeState.update { it.copy(isLoading = true, error = null, selectedMoodParams = moodParams) }
            runCatching { repo.fetchHome(moodParams) }
                .onSuccess { feed ->
                    _homeState.update { prev ->
                        prev.copy(
                            isLoading = false,
                            error = null,
                            moods = if (moodParams == null && feed.moods.isNotEmpty()) feed.moods else prev.moods,
                            sections = feed.sections
                        )
                    }
                }
                .onFailure { err ->
                    _homeState.update {
                        it.copy(
                            isLoading = false,
                            error = err.message ?: "Check your internet connection and try again."
                        )
                    }
                }
        }
    }

    fun onSearchQueryChange(newQuery: String) {
        _searchState.update { it.copy(query = newQuery) }
        suggestionJob?.cancel()
        if (newQuery.isBlank()) {
            _searchState.update { it.copy(suggestions = emptyList(), hasSearched = false, results = SearchResults(), error = null) }
            return
        }
        if (_searchState.value.activeFilter == SearchFilter.LOCAL) {
            executeSearch(newQuery, SearchFilter.LOCAL)
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(180L)
            val list = runCatching { repo.fetchSearchSuggestions(newQuery) }.getOrDefault(emptyList())
            _searchState.update { it.copy(suggestions = list) }
        }
    }

    fun onSearchFilterSelect(filter: SearchFilter) {
        _searchState.update { it.copy(activeFilter = filter) }
        val q = _searchState.value.query
        if (filter == SearchFilter.LOCAL) {
            executeSearch(q, filter)
        } else if (q.isNotBlank() && _searchState.value.hasSearched) {
            executeSearch(q, filter)
        }
    }

    fun executeSearch(query: String = _searchState.value.query, filter: SearchFilter = _searchState.value.activeFilter) {
        val trimmed = query.trim()
        searchJob?.cancel()
        if (filter == SearchFilter.LOCAL) {
            val filtered = if (trimmed.isBlank()) _localSongs.value else {
                _localSongs.value.filter {
                    it.title.contains(trimmed, true) || it.artist.contains(trimmed, true) ||
                        it.album.orEmpty().contains(trimmed, true)
                }
            }
            _searchState.update {
                it.copy(query = query, activeFilter = filter, isSearching = false, hasSearched = true, suggestions = emptyList(), error = null, results = SearchResults(songs = filtered))
            }
            return
        }
        if (trimmed.isBlank()) return
        viewModelScope.launch { repo.addRecentSearch(trimmed) }
        searchJob = viewModelScope.launch {
            _searchState.update {
                it.copy(query = trimmed, activeFilter = filter, isSearching = true, hasSearched = true, suggestions = emptyList(), error = null)
            }
            runCatching { repo.search(trimmed, filter) }
                .onSuccess { res ->
                    _searchState.update { it.copy(isSearching = false, results = res) }
                }
                .onFailure { err ->
                    _searchState.update { it.copy(isSearching = false, error = err.message ?: "Search failed. Please retry.") }
                }
        }
    }

    fun removeRecentSearch(q: String) {
        viewModelScope.launch { repo.removeRecentSearch(q) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { repo.clearRecentSearches() }
    }

    fun refreshLocalAudio() {
        viewModelScope.launch {
            _localSongs.value = repo.scanLocalAudio()
        }
    }

    fun loadLyricsFor(song: Song) {
        if (song.isLocal) {
            _lyricsState.value = LyricsUiState(songId = song.id, isLoading = false, result = LyricsResult())
            return
        }
        viewModelScope.launch {
            _lyricsState.value = LyricsUiState(songId = song.id, isLoading = true)
            val result = runCatching { repo.fetchLyrics(song) }.getOrDefault(LyricsResult())
            if (_lyricsState.value.songId == song.id) {
                _lyricsState.value = LyricsUiState(songId = song.id, isLoading = false, result = result)
            }
        }
    }

    fun openRemoteDetail(browseId: String, type: DetailType) {
        detailObserveJob?.cancel()
        viewModelScope.launch {
            _detailState.value = DetailUiState(isLoading = true)
            runCatching {
                when (type) {
                    DetailType.ARTIST -> repo.fetchArtist(browseId)
                    else -> repo.fetchAlbumOrPlaylist(browseId)
                }
            }.onSuccess { data ->
                _detailState.value = DetailUiState(isLoading = false, data = data)
            }.onFailure { err ->
                _detailState.value = DetailUiState(isLoading = false, error = err.message ?: "Failed to load page.")
            }
        }
    }

    fun openLikedSongsDetail() {
        detailObserveJob?.cancel()
        detailObserveJob = viewModelScope.launch {
            repo.likedSongs.collect { songs ->
                _detailState.value = DetailUiState(
                    isLoading = false,
                    data = DetailPageData(
                        id = "liked",
                        title = "Liked Songs",
                        subtitle = "${songs.size} songs",
                        type = DetailType.LIKED,
                        songs = songs,
                        thumbnailUrl = songs.firstOrNull()?.thumbnailUrl
                    )
                )
            }
        }
    }

    fun openDownloadsDetail() {
        detailObserveJob?.cancel()
        detailObserveJob = viewModelScope.launch {
            repo.downloadedSongs.collect { songs ->
                _detailState.value = DetailUiState(
                    isLoading = false,
                    data = DetailPageData(
                        id = "downloads",
                        title = "Downloads",
                        subtitle = "${songs.size} offline songs",
                        type = DetailType.DOWNLOADS,
                        songs = songs,
                        thumbnailUrl = songs.firstOrNull()?.thumbnailUrl
                    )
                )
            }
        }
    }

    fun openUserPlaylistDetail(playlistId: String) {
        detailObserveJob?.cancel()
        detailObserveJob = viewModelScope.launch {
            val meta = repo.getPlaylistMeta(playlistId)
            repo.observeSongsForPlaylist(playlistId).collect { songs ->
                _detailState.value = DetailUiState(
                    isLoading = false,
                    data = DetailPageData(
                        id = playlistId,
                        title = meta?.name ?: "Playlist",
                        subtitle = "${songs.size} songs",
                        description = meta?.description?.takeIf { it.isNotBlank() },
                        type = DetailType.PLAYLIST,
                        songs = songs,
                        thumbnailUrl = meta?.thumbnailUrl ?: songs.firstOrNull()?.thumbnailUrl,
                        isUserCreated = true
                    )
                )
            }
        }
    }

    fun handleShelfItemClick(item: HomeShelfItem, onNavigateDetail: (String, DetailType) -> Unit) {
        when (item.type) {
            ShelfItemType.SONG -> player.playSong(item.toSong(), sourceLabel = "Discover")
            ShelfItemType.ALBUM -> item.browseId?.let { onNavigateDetail(it, DetailType.ALBUM) }
            ShelfItemType.PLAYLIST -> item.browseId?.let { onNavigateDetail(it, DetailType.PLAYLIST) }
            ShelfItemType.ARTIST -> item.browseId?.let { onNavigateDetail(it, DetailType.ARTIST) }
        }
    }

    fun toggleLike(song: Song) {
        viewModelScope.launch {
            val liked = repo.toggleLike(song)
            showToast(if (liked) "Saved to Liked Songs" else "Removed from Liked Songs")
        }
    }

    fun createPlaylist(name: String, description: String = "", addSong: Song? = null) {
        viewModelScope.launch {
            val id = repo.createPlaylist(name, description)
            if (addSong != null) {
                repo.addSongToPlaylist(id, addSong)
                showToast("Added to \"$name\"")
            } else {
                showToast("Created \"$name\"")
            }
        }
    }

    fun renamePlaylist(id: String, name: String, description: String) {
        viewModelScope.launch {
            repo.renamePlaylist(id, name, description)
            val current = _detailState.value.data
            if (current?.id == id) {
                _detailState.update { it.copy(data = current.copy(title = name, description = description.ifBlank { null })) }
            }
            showToast("Playlist updated")
        }
    }

    fun deletePlaylist(id: String) {
        viewModelScope.launch {
            repo.deletePlaylist(id)
            showToast("Playlist deleted")
        }
    }

    fun addSongToPlaylist(playlistId: String, playlistName: String, song: Song) {
        viewModelScope.launch {
            repo.addSongToPlaylist(playlistId, song)
            showToast("Added to \"$playlistName\"")
        }
    }

    fun removeSongFromPlaylist(playlistId: String, songId: String) {
        viewModelScope.launch {
            repo.removeSongFromPlaylist(playlistId, songId)
            showToast("Removed from playlist")
        }
    }

    fun toggleDownload(song: Song) {
        viewModelScope.launch {
            if (song.id in downloadedIds.value) {
                repo.downloadManager.removeDownload(song.id)
                showToast("Download removed")
            } else {
                repo.downloadManager.startDownload(song, settings.value.audioQuality)
                showToast("Downloading \"${song.title}\"...")
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.setThemeMode(mode) }
    }

    fun setDynamicAccent(enabled: Boolean) {
        viewModelScope.launch { repo.setDynamicAccent(enabled) }
    }

    fun setAudioQuality(quality: AudioQuality) {
        viewModelScope.launch {
            repo.setAudioQuality(quality)
            player.applyAudioQuality(quality)
        }
    }

    fun setSkipSilence(enabled: Boolean) {
        viewModelScope.launch {
            repo.setSkipSilence(enabled)
            player.applySkipSilence(enabled)
        }
    }

    fun setAutoplayRadio(enabled: Boolean) {
        viewModelScope.launch { repo.setAutoplayRadio(enabled) }
    }

    private fun updateEq(eq: com.resovyn.music.playback.EqSettings, immediateSave: Boolean = true) {
        eqStateInitialized = true
        _eqState.value = eq
        player.applyEqSettings(eq)
        eqSaveJob?.cancel()
        if (immediateSave) {
            viewModelScope.launch { repo.setEqSettings(eq) }
        } else {
            eqSaveJob = viewModelScope.launch {
                delay(180L)
                repo.setEqSettings(eq)
            }
        }
    }

    fun toggleEqEnabled(enabled: Boolean) {
        updateEq(_eqState.value.copy(enabled = enabled), immediateSave = true)
    }

    fun selectEqPreset(preset: com.resovyn.music.playback.EqPreset) {
        updateEq(
            _eqState.value.copy(
                enabled = true,
                preset = preset,
                bandsDb = preset.bandsDb,
                bassBoostPercent = preset.bassPercent
            ),
            immediateSave = true
        )
    }

    fun updateEqBand(index: Int, valueDb: Float) {
        val current = _eqState.value
        val mutable = current.bandsDb.toMutableList()
        if (index in mutable.indices) {
            mutable[index] = valueDb.coerceIn(-12f, 12f)
        }
        updateEq(
            current.copy(enabled = true, preset = com.resovyn.music.playback.EqPreset.CUSTOM, bandsDb = mutable),
            immediateSave = false
        )
    }

    fun updateEqBassBoost(percent: Int) {
        val current = _eqState.value
        updateEq(current.copy(enabled = true, bassBoostPercent = percent.coerceIn(0, 100)), immediateSave = false)
    }

    fun resetEq() {
        updateEq(
            com.resovyn.music.playback.EqSettings(
                enabled = true,
                preset = com.resovyn.music.playback.EqPreset.FLAT,
                bandsDb = com.resovyn.music.playback.EqPreset.FLAT.bandsDb,
                bassBoostPercent = 0
            ),
            immediateSave = true
        )
    }

    fun setSleepTimer(option: SleepTimerOption) {
        player.setSleepTimer(option)
        val msg = when (option) {
            SleepTimerOption.OFF -> "Sleep timer turned off"
            SleepTimerOption.END_OF_TRACK -> "Sleep timer set to end of track"
            else -> "Sleep timer set for ${option.label}"
        }
        showToast(msg)
    }

    fun clearLyricsCache() {
        viewModelScope.launch {
            repo.clearLyricsCache()
            showToast("Lyrics cache cleared")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repo.clearHistory()
            showToast("Listening history cleared")
        }
    }

    fun onYouTubeLoginSuccess(cookie: String) {
        viewModelScope.launch {
            val info = repo.saveYouTubeLogin(cookie)
            val label = info?.name ?: "YouTube Music"
            showToast("Signed in as $label")
            loadHome(null)
        }
    }

    fun signOutYouTube() {
        viewModelScope.launch {
            runCatching {
                android.webkit.CookieManager.getInstance().removeAllCookies(null)
                android.webkit.CookieManager.getInstance().flush()
            }
            repo.signOutYouTube()
            showToast("Signed out of YouTube Music")
            loadHome(null)
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun consumeToast() {
        _toastMessage.value = null
    }
}
