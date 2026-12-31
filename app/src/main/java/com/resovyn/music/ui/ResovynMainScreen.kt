package com.resovyn.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resovyn.music.domain.DetailType
import com.resovyn.music.domain.Song
import com.resovyn.music.ui.components.AccountMenuDialog
import com.resovyn.music.ui.components.CreatePlaylistDialog
import com.resovyn.music.ui.components.EqualizerBottomSheet
import com.resovyn.music.ui.components.FeedbackBottomSheet
import com.resovyn.music.ui.components.FloatingMiniPlayer
import com.resovyn.music.ui.components.FullPlayerOverlay
import com.resovyn.music.ui.components.PlaylistPickerSheet
import com.resovyn.music.ui.components.ResovynMotion
import com.resovyn.music.ui.components.SongOptionsSheet
import com.resovyn.music.ui.components.m3Clickable
import com.resovyn.music.ui.screens.DetailScreen
import com.resovyn.music.ui.screens.HomeScreen
import com.resovyn.music.ui.screens.LibraryScreen
import com.resovyn.music.ui.screens.SearchScreen
import com.resovyn.music.ui.screens.SettingsScreen
import com.resovyn.music.ui.screens.StatisticsScreen
import com.resovyn.music.ui.screens.YouTubeLoginScreen
import com.resovyn.music.ui.theme.LocalResovynColors

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    SEARCH("Search", Icons.Rounded.Search, Icons.Outlined.Search),
    LIBRARY("Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic)
}

@Composable
fun ResovynMainScreen(viewModel: ResovynViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val eqState by viewModel.eqState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val likedSongs by viewModel.likedSongs.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val mostPlayedSongs by viewModel.mostPlayedSongs.collectAsStateWithLifecycle()
    val totalPlays by viewModel.totalPlays.collectAsStateWithLifecycle()
    val topArtists by viewModel.topArtists.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val downloadedSongs by viewModel.downloadedSongs.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedIds.collectAsStateWithLifecycle()
    val downloadTotalBytes by viewModel.downloadTotalBytes.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val localSongs by viewModel.localSongs.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val isImportingSpotify by viewModel.isImportingSpotify.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var searchFocusTrigger by remember { mutableIntStateOf(0) }
    var lastSearchTapMs by remember { mutableLongStateOf(0L) }
    var showingDetail by remember { mutableStateOf(false) }
    var showingSettings by remember { mutableStateOf(false) }
    var showingStatistics by remember { mutableStateOf(false) }
    var showingAccountMenu by remember { mutableStateOf(false) }
    var showingLogin by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showFeedbackSheet by remember { mutableStateOf(false) }
    var showSpotifyImportDialog by remember { mutableStateOf(false) }
    var lastDetailRequest by remember { mutableStateOf<Pair<String, DetailType>?>(null) }
    var playerExpanded by remember { mutableStateOf(false) }
    var lastPlayerState by remember { mutableStateOf(playerState) }
    if (playerState.currentSong != null) {
        lastPlayerState = playerState
    }

    var optionSong by remember { mutableStateOf<Song?>(null) }
    var optionRemoveFromPlaylistId by remember { mutableStateOf<String?>(null) }
    var pickerSong by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var pendingSongForNewPlaylist by remember { mutableStateOf<Song?>(null) }
    var editingPlaylist by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    BackHandler(enabled = showingLogin) { showingLogin = false }
    BackHandler(enabled = !showingLogin && playerExpanded) { playerExpanded = false }
    BackHandler(enabled = !showingLogin && !playerExpanded && showingSettings) { showingSettings = false }
    BackHandler(enabled = !showingLogin && !playerExpanded && !showingSettings && showingStatistics) { showingStatistics = false }
    BackHandler(enabled = !showingLogin && !playerExpanded && !showingSettings && !showingStatistics && showingDetail) {
        showingDetail = false
    }

    val openRemoteDetail: (String, DetailType) -> Unit = { id, type ->
        lastDetailRequest = id to type
        showingSettings = false
        showingStatistics = false
        showingDetail = true
        viewModel.openRemoteDetail(id, type)
    }

    val handleTabSelect: (MainTab) -> Unit = { tab ->
        showingDetail = false
        showingSettings = false
        showingStatistics = false
        if (tab == MainTab.SEARCH) {
            val now = android.os.SystemClock.uptimeMillis()
            val isDoubleTap = (now - lastSearchTapMs) in 1L..420L
            lastSearchTapMs = now
            activeTab = MainTab.SEARCH
            if (isDoubleTap) {
                searchFocusTrigger++
            }
        } else {
            lastSearchTapMs = 0L
            activeTab = tab
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isTablet = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isTablet) {
                ExpressiveNavRail(
                    activeTab = activeTab,
                    onSelectTab = handleTabSelect
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(
                            bottom = if (playerState.currentSong != null) {
                                if (isTablet) 86.dp else 156.dp
                            } else {
                                if (isTablet) 24.dp else 86.dp
                            }
                        )
                    )
                },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Transparent)
                            .then(if (isTablet) Modifier.navigationBarsPadding() else Modifier)
                    ) {
                        AnimatedVisibility(
                            visible = playerState.currentSong != null,
                            enter = slideInVertically(
                                animationSpec = ResovynMotion.spatialDefault(),
                                initialOffsetY = { it }
                            ) + fadeIn(tween(200, easing = ResovynMotion.EmphasizedDecelerate)) +
                                expandVertically(animationSpec = ResovynMotion.spatialDefault()),
                            exit = slideOutVertically(
                                animationSpec = tween(220, easing = ResovynMotion.EmphasizedAccelerate),
                                targetOffsetY = { it }
                            ) + fadeOut(tween(140)) +
                                shrinkVertically(animationSpec = tween(220, easing = ResovynMotion.EmphasizedAccelerate))
                        ) {
                            FloatingMiniPlayer(
                                playerState = lastPlayerState,
                                positionFlow = viewModel.playbackPosition,
                                onExpand = { playerExpanded = true },
                                onTogglePlayPause = { viewModel.player.togglePlayPause() },
                                onSkipNext = { viewModel.player.skipNext() },
                                onSkipPrevious = { viewModel.player.skipPrevious() }
                            )
                        }
                        if (!isTablet) {
                            ExpressiveBottomBar(
                                activeTab = activeTab,
                                onSelectTab = handleTabSelect
                            )
                        }
                    }
                }
            ) { innerPadding ->
                val contentBottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                val destinationKey = when {
                    showingSettings -> "settings"
                    showingStatistics -> "statistics"
                    showingDetail -> "detail"
                    else -> activeTab.name
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    AnimatedContent(
                        targetState = destinationKey,
                        transitionSpec = {
                            val hierarchical = setOf("settings", "statistics", "detail")
                            val toHier = targetState in hierarchical
                            val fromHier = initialState in hierarchical
                            when {
                                toHier && !fromHier -> ResovynMotion.sharedAxisY(forward = true)
                                !toHier && fromHier -> ResovynMotion.sharedAxisY(forward = false)
                                else -> ResovynMotion.fadeThrough()
                            }
                        },
                        label = "mainScreenTransition"
                    ) { dest ->
                        when (dest) {
                            "settings" -> SettingsScreen(
                                settings = settings.copy(eqSettings = eqState),
                                downloadBytes = downloadTotalBytes,
                                bottomPadding = contentBottomPadding,
                                onThemeModeChange = viewModel::setThemeMode,
                                onDynamicAccentChange = viewModel::setDynamicAccent,
                                onAudioQualityChange = viewModel::setAudioQuality,
                                onSkipSilenceChange = viewModel::setSkipSilence,
                                onLoudnessNormChange = viewModel::setLoudnessNormalization,
                                onHighRefreshRateChange = viewModel::setHighRefreshRate,
                                onAutoplayRadioChange = viewModel::setAutoplayRadio,
                                onClearDownloads = viewModel::clearAllDownloads,
                                onClearLyricsCache = viewModel::clearLyricsCache,
                                onClearHistory = viewModel::clearHistory,
                                onSignInClick = { showingLogin = true },
                                onSignOutClick = viewModel::signOutYouTube,
                                onOpenEqualizer = { showEqSheet = true },
                                onOpenFeedback = { showFeedbackSheet = true },
                                onBack = { showingSettings = false }
                            )

                            "statistics" -> StatisticsScreen(
                                totalPlays = totalPlays,
                                likedCount = likedSongs.size,
                                mostPlayedSongs = mostPlayedSongs,
                                topArtists = topArtists,
                                bottomPadding = contentBottomPadding,
                                onBack = { showingStatistics = false },
                                onPlaySong = { songs, idx ->
                                    viewModel.player.playQueue(songs, idx, "Most played")
                                }
                            )

                            "detail" -> DetailScreen(
                                detailState = detailState,
                                currentSongId = playerState.currentSong?.id,
                                isPlaying = playerState.isPlaying,
                                downloadedIds = downloadedIds,
                                bottomPadding = contentBottomPadding,
                                onBack = { showingDetail = false },
                                onRetry = {
                                    lastDetailRequest?.let { (id, type) -> viewModel.openRemoteDetail(id, type) }
                                },
                                onPlayAll = { songs, startIdx, label, shuffle ->
                                    viewModel.player.playQueue(songs, startIdx, label, shuffle)
                                },
                                onSongMore = { song ->
                                    optionSong = song
                                    val curDetail = detailState.data
                                    optionRemoveFromPlaylistId = if (curDetail?.isUserCreated == true) curDetail.id else null
                                },
                                onOpenAlbum = { albumId -> openRemoteDetail(albumId, DetailType.ALBUM) },
                                onEditPlaylist = { id, name, desc -> editingPlaylist = Triple(id, name, desc) },
                                onDeletePlaylist = { id ->
                                    viewModel.deletePlaylist(id)
                                    showingDetail = false
                                }
                            )

                            MainTab.HOME.name -> HomeScreen(
                                homeState = homeState,
                                recentlyPlayed = recentlyPlayed,
                                currentSongId = playerState.currentSong?.id,
                                isPlaying = playerState.isPlaying,
                                accountAvatarUrl = settings.ytAccountAvatarUrl,
                                isSignedIn = settings.isSignedIn,
                                bottomPadding = contentBottomPadding,
                                onShelfItemClick = { item ->
                                    viewModel.handleShelfItemClick(item, openRemoteDetail)
                                },
                                onPlaySong = { song -> viewModel.player.playSong(song, "Speed dial") },
                                onPlayRandom = { pool -> viewModel.player.playRandomSong(pool, "Random pick") },
                                onPlayQueue = { songs, startIdx, label ->
                                    viewModel.player.playQueue(songs, startIdx, label, false)
                                },
                                onSongMore = { song ->
                                    optionSong = song
                                    optionRemoveFromPlaylistId = null
                                },
                                onSelectCategory = { title ->
                                    viewModel.ensureCategoryShelfLoaded(title)
                                },
                                onOpenStatistics = { showingStatistics = true },
                                onOpenEqualizer = { showEqSheet = true },
                                onAccountClick = { showingAccountMenu = true },
                                onRetry = { viewModel.loadHome(null) }
                            )

                            MainTab.SEARCH.name -> SearchScreen(
                                searchState = searchState,
                                recentSearches = settings.recentSearches,
                                currentSongId = playerState.currentSong?.id,
                                isPlaying = playerState.isPlaying,
                                downloadedIds = downloadedIds,
                                bottomPadding = contentBottomPadding,
                                focusKeyboardTrigger = searchFocusTrigger,
                                onQueryChange = viewModel::onSearchQueryChange,
                                onSearch = { q -> viewModel.executeSearch(q) },
                                onFilterSelect = viewModel::onSearchFilterSelect,
                                onRemoveRecent = viewModel::removeRecentSearch,
                                onClearRecents = viewModel::clearRecentSearches,
                                onPlaySong = { song -> viewModel.player.playSong(song, "Search") },
                                onSongMore = { song ->
                                    optionSong = song
                                    optionRemoveFromPlaylistId = null
                                },
                                onOpenDetail = openRemoteDetail
                            )

                            MainTab.LIBRARY.name -> LibraryScreen(
                                likedCount = likedSongs.size,
                                downloadCount = downloadedSongs.size,
                                playlists = playlists,
                                localSongs = localSongs,
                                recentlyPlayed = recentlyPlayed,
                                currentSongId = playerState.currentSong?.id,
                                isPlaying = playerState.isPlaying,
                                downloadedIds = downloadedIds,
                                isImportingSpotify = isImportingSpotify,
                                bottomPadding = contentBottomPadding,
                                onCreatePlaylist = {
                                    pendingSongForNewPlaylist = null
                                    showCreatePlaylistDialog = true
                                },
                                onImportSpotify = { showSpotifyImportDialog = true },
                                onOpenLiked = {
                                    lastDetailRequest = null
                                    showingDetail = true
                                    viewModel.openLikedSongsDetail()
                                },
                                onOpenDownloads = {
                                    lastDetailRequest = null
                                    showingDetail = true
                                    viewModel.openDownloadsDetail()
                                },
                                onOpenPlaylist = { plId ->
                                    lastDetailRequest = null
                                    showingDetail = true
                                    viewModel.openUserPlaylistDetail(plId)
                                },
                                onScanLocal = viewModel::refreshLocalAudio,
                                onPlaySong = { song, list, label ->
                                    val idx = list.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                    viewModel.player.playQueue(list, idx, label)
                                },
                                onSongMore = { song ->
                                    optionSong = song
                                    optionRemoveFromPlaylistId = null
                                }
                            )
                        }
                    }
                }
            }
        }

        // Full-screen Expressive Player Overlay with Material container slide + scale motion
        AnimatedVisibility(
            visible = playerExpanded && playerState.currentSong != null,
            enter = slideInVertically(
                animationSpec = tween(durationMillis = 380, easing = ResovynMotion.EmphasizedDecelerate),
                initialOffsetY = { (it * 0.25f).toInt() }
            ) + scaleIn(
                initialScale = 0.94f,
                animationSpec = tween(durationMillis = 380, easing = ResovynMotion.EmphasizedDecelerate)
            ) + fadeIn(tween(durationMillis = 220, easing = ResovynMotion.EmphasizedDecelerate)),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 260, easing = ResovynMotion.EmphasizedAccelerate),
                targetOffsetY = { (it * 0.3f).toInt() }
            ) + scaleOut(
                targetScale = 0.95f,
                animationSpec = tween(durationMillis = 240, easing = ResovynMotion.EmphasizedAccelerate)
            ) + fadeOut(tween(durationMillis = 180, easing = ResovynMotion.EmphasizedAccelerate))
        ) {
            val activePlayerState = if (playerState.currentSong != null) playerState else lastPlayerState
            val currentSong = activePlayerState.currentSong
            FullPlayerOverlay(
                playerState = activePlayerState,
                positionFlow = viewModel.playbackPosition,
                lyricsState = lyricsState,
                eqSettings = eqState,
                isLiked = currentSong?.id in likedIds,
                skipSilence = settings.skipSilence,
                onDismiss = { playerExpanded = false },
                onTogglePlayPause = { viewModel.player.togglePlayPause() },
                onSeek = { ms -> viewModel.player.seekTo(ms) },
                onSkipNext = { viewModel.player.skipNext() },
                onSkipPrevious = { viewModel.player.skipPrevious() },
                onToggleShuffle = { viewModel.player.toggleShuffle() },
                onCycleRepeat = { viewModel.player.cycleRepeatMode() },
                onToggleLike = { currentSong?.let(viewModel::toggleLike) },
                onSetVideoMode = { enabled -> viewModel.player.setVideoMode(enabled) },
                onMoreOptions = {
                    currentSong?.let {
                        optionSong = it
                        optionRemoveFromPlaylistId = null
                    }
                },
                onRetry = { viewModel.player.retryCurrent() },
                onSelectQueueIndex = { idx -> viewModel.player.skipToQueueIndex(idx) },
                onMoveQueueItem = { from, to -> viewModel.player.moveQueueItem(from, to) },
                onRemoveQueueItem = { idx -> viewModel.player.removeFromQueue(idx) },
                onClearQueue = { viewModel.player.clearQueue() },
                onSetSpeed = { sp -> viewModel.player.setPlaybackSpeed(sp) },
                onSetSleepTimer = viewModel::setSleepTimer,
                onToggleSkipSilence = viewModel::setSkipSilence,
                onToggleEqEnabled = viewModel::toggleEqEnabled,
                onSelectEqPreset = viewModel::selectEqPreset,
                onEqBandChange = viewModel::updateEqBand,
                onEqBassBoostChange = viewModel::updateEqBassBoost,
                onResetEq = viewModel::resetEq
            )
        }

        AnimatedVisibility(
            visible = showingLogin,
            enter = slideInVertically(
                animationSpec = tween(durationMillis = 340, easing = ResovynMotion.EmphasizedDecelerate),
                initialOffsetY = { it / 3 }
            ) + fadeIn(tween(220, easing = ResovynMotion.EmphasizedDecelerate)),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 220, easing = ResovynMotion.EmphasizedAccelerate),
                targetOffsetY = { it / 3 }
            ) + fadeOut(tween(150))
        ) {
            YouTubeLoginScreen(
                onBack = { showingLogin = false },
                onLoginSuccess = { cookie ->
                    showingLogin = false
                    viewModel.onYouTubeLoginSuccess(cookie)
                }
            )
        }
    }

    if (showingAccountMenu) {
        AccountMenuDialog(
            settings = settings.copy(eqSettings = eqState),
            onDismiss = { showingAccountMenu = false },
            onSignIn = { showingLogin = true },
            onSignOut = viewModel::signOutYouTube,
            onOpenStatistics = {
                showingSettings = false
                showingStatistics = true
            },
            onOpenEqualizer = { showEqSheet = true },
            onOpenSettings = {
                showingStatistics = false
                showingSettings = true
            },
            onOpenFeedback = { showFeedbackSheet = true }
        )
    }

    optionSong?.let { song ->
        val removeFromId = optionRemoveFromPlaylistId
        SongOptionsSheet(
            song = song,
            isLiked = song.id in likedIds,
            isDownloaded = song.id in downloadedIds,
            downloadInfo = activeDownloads[song.id],
            onDismiss = {
                optionSong = null
                optionRemoveFromPlaylistId = null
            },
            onToggleLike = { viewModel.toggleLike(song) },
            onAddToPlaylist = { pickerSong = song },
            onPlayNext = {
                viewModel.player.addToQueueNext(song)
                viewModel.showToast("Will play next")
            },
            onAddToQueue = {
                viewModel.player.addToQueueEnd(song)
                viewModel.showToast("Added to queue")
            },
            onToggleDownload = { viewModel.toggleDownload(song) },
            onOpenArtist = song.artistId?.let { artistId ->
                {
                    playerExpanded = false
                    openRemoteDetail(artistId, DetailType.ARTIST)
                }
            },
            onRemoveFromPlaylist = removeFromId?.let { plId ->
                { viewModel.removeSongFromPlaylist(plId, song.id) }
            }
        )
    }

    pickerSong?.let { song ->
        PlaylistPickerSheet(
            playlists = playlists,
            onDismiss = { pickerSong = null },
            onSelectPlaylist = { pl -> viewModel.addSongToPlaylist(pl.id, pl.name, song) },
            onCreateNew = {
                pendingSongForNewPlaylist = song
                showCreatePlaylistDialog = true
            }
        )
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = {
                showCreatePlaylistDialog = false
                pendingSongForNewPlaylist = null
            },
            onConfirm = { name, desc ->
                viewModel.createPlaylist(name, desc, pendingSongForNewPlaylist)
                showCreatePlaylistDialog = false
                pendingSongForNewPlaylist = null
            }
        )
    }

    if (showSpotifyImportDialog) {
        var spotifyUrlInput by remember { mutableStateOf("") }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSpotifyImportDialog = false },
            title = { Text("Import Spotify list") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste a public Spotify playlist, album, or track link. Every song is matched to its original YouTube Music track.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalResovynColors.current.textMuted
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = spotifyUrlInput,
                        onValueChange = { spotifyUrlInput = it },
                        singleLine = true,
                        placeholder = { Text("https://open.spotify.com/playlist/...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    enabled = spotifyUrlInput.isNotBlank(),
                    onClick = {
                        val url = spotifyUrlInput.trim()
                        showSpotifyImportDialog = false
                        viewModel.importSpotifyList(url) { playlistId ->
                            lastDetailRequest = null
                            showingDetail = true
                            viewModel.openUserPlaylistDetail(playlistId)
                        }
                    }
                ) {
                    Text("Import", color = LocalResovynColors.current.accent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showSpotifyImportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showEqSheet) {
        EqualizerBottomSheet(
            eqSettings = eqState,
            onDismiss = { showEqSheet = false },
            onToggleEnabled = viewModel::toggleEqEnabled,
            onSelectPreset = viewModel::selectEqPreset,
            onBandChange = viewModel::updateEqBand,
            onBassBoostChange = viewModel::updateEqBassBoost,
            onReset = viewModel::resetEq
        )
    }

    if (showFeedbackSheet) {
        FeedbackBottomSheet(
            onDismiss = { showFeedbackSheet = false },
            onFeedbackCopied = { viewModel.showToast("Feedback copied to clipboard") }
        )
    }

    editingPlaylist?.let { (id, name, desc) ->
        CreatePlaylistDialog(
            initialName = name,
            initialDescription = desc,
            title = "Edit playlist",
            confirmLabel = "Save",
            onDismiss = { editingPlaylist = null },
            onConfirm = { newName, newDesc ->
                viewModel.renamePlaylist(id, newName, newDesc)
                editingPlaylist = null
            }
        )
    }
}

@Composable
private fun ExpressiveNavRail(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val extra = LocalResovynColors.current
    Row(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(84.dp)
                .fillMaxHeight()
                .background(extra.navBarBackground)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(extra.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Resovyn",
                    tint = extra.onAccent,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(Modifier.height(28.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val tint by animateColorAsState(
                        targetValue = if (selected) extra.accent else extra.textMuted,
                        animationSpec = ResovynMotion.effectsDefault(),
                        label = "railTint_${tab.name}"
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) extra.tonalPill else Color.Transparent,
                        animationSpec = ResovynMotion.effectsDefault(),
                        label = "railPillColor_${tab.name}"
                    )
                    val pillWidth by animateDpAsState(
                        targetValue = if (selected) 52.dp else 20.dp,
                        animationSpec = ResovynMotion.spatialFast(),
                        label = "railPillWidth_${tab.name}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1f,
                        animationSpec = ResovynMotion.spatialFast(),
                        label = "railIconScale_${tab.name}"
                    )

                    Column(
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .m3Clickable(pressedScale = 0.92f, haptic = false) { onSelectTab(tab) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(30.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(pillWidth)
                                    .height(30.dp)
                                    .clip(CircleShape)
                                    .background(pillColor)
                            )
                            Crossfade(
                                targetState = selected,
                                animationSpec = tween(160, easing = ResovynMotion.StandardEasing),
                                label = "railIcon_${tab.name}"
                            ) { isSel ->
                                Icon(
                                    imageVector = if (isSel) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                            }
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        VerticalDivider(color = extra.hairline, thickness = 0.5.dp)
    }
}

/**
 * Clean 3-tab Material 3 Expressive bottom navigation bar with animated pill indicator,
 * icon morph crossfade, and spring press feedback.
 */
@Composable
private fun ExpressiveBottomBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(extra.navBarBackground)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val tint by animateColorAsState(
                    targetValue = if (selected) extra.accent else extra.textMuted,
                    animationSpec = ResovynMotion.effectsDefault(),
                    label = "navTint_${tab.name}"
                )
                val labelTint by animateColorAsState(
                    targetValue = if (selected) extra.accent else cs.onSurfaceVariant,
                    animationSpec = ResovynMotion.effectsDefault(),
                    label = "navLabelTint_${tab.name}"
                )
                val pillColor by animateColorAsState(
                    targetValue = if (selected) extra.tonalPill else Color.Transparent,
                    animationSpec = ResovynMotion.effectsDefault(),
                    label = "navPillColor_${tab.name}"
                )
                val pillWidth by animateDpAsState(
                    targetValue = if (selected) 60.dp else 20.dp,
                    animationSpec = ResovynMotion.spatialFast(),
                    label = "navPillWidth_${tab.name}"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.08f else 1f,
                    animationSpec = ResovynMotion.spatialFast(),
                    label = "navIconScale_${tab.name}"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .m3Clickable(pressedScale = 0.93f, haptic = false) { onSelectTab(tab) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .height(30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(30.dp)
                                .clip(CircleShape)
                                .background(pillColor)
                        )
                        Crossfade(
                            targetState = selected,
                            animationSpec = tween(160, easing = ResovynMotion.StandardEasing),
                            label = "navIcon_${tab.name}"
                        ) { isSel ->
                            Icon(
                                imageVector = if (isSel) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = if (tab == MainTab.SEARCH) "Search (double-tap for keyboard)" else tab.label,
                                tint = tint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                        }
                    }
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = labelTint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
