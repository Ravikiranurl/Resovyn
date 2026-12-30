package com.resovyn.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resovyn.music.domain.DetailType
import com.resovyn.music.domain.Song
import com.resovyn.music.ui.components.CreatePlaylistDialog
import com.resovyn.music.ui.components.EqualizerBottomSheet
import com.resovyn.music.ui.components.FeedbackBottomSheet
import com.resovyn.music.ui.components.FloatingMiniPlayer
import com.resovyn.music.ui.components.FullPlayerOverlay
import com.resovyn.music.ui.components.PlaylistPickerSheet
import com.resovyn.music.ui.components.ResovynMotion
import com.resovyn.music.ui.components.SongOptionsSheet
import com.resovyn.music.ui.components.waterDropBounce
import com.resovyn.music.ui.components.waterDropBurst
import com.resovyn.music.ui.screens.DetailScreen
import com.resovyn.music.ui.screens.HomeScreen
import com.resovyn.music.ui.screens.LibraryScreen
import com.resovyn.music.ui.screens.SearchScreen
import com.resovyn.music.ui.screens.SettingsScreen
import com.resovyn.music.ui.screens.YouTubeLoginScreen
import com.resovyn.music.ui.theme.LocalResovynColors

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    SEARCH("Search", Icons.Rounded.Search, Icons.Outlined.Search),
    LIBRARY("Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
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
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val downloadedSongs by viewModel.downloadedSongs.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedIds.collectAsStateWithLifecycle()
    val downloadTotalBytes by viewModel.downloadTotalBytes.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val localSongs by viewModel.localSongs.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var searchFocusTrigger by remember { mutableIntStateOf(0) }
    var lastSearchTapMs by remember { mutableLongStateOf(0L) }
    var showingDetail by remember { mutableStateOf(false) }
    var showingLogin by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showFeedbackSheet by remember { mutableStateOf(false) }
    var lastDetailRequest by remember { mutableStateOf<Pair<String, DetailType>?>(null) }
    var playerExpanded by remember { mutableStateOf(false) }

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

    BackHandler(enabled = showingLogin) {
        showingLogin = false
    }
    BackHandler(enabled = !showingLogin && playerExpanded) {
        playerExpanded = false
    }
    BackHandler(enabled = !showingLogin && !playerExpanded && showingDetail) {
        showingDetail = false
    }

    val openRemoteDetail: (String, DetailType) -> Unit = { id, type ->
        lastDetailRequest = id to type
        showingDetail = true
        viewModel.openRemoteDetail(id, type)
    }

    val handleTabSelect: (MainTab) -> Unit = { tab ->
        if (tab == MainTab.SEARCH) {
            val now = android.os.SystemClock.uptimeMillis()
            val isDoubleTap = (now - lastSearchTapMs) in 1L..420L
            lastSearchTapMs = now
            activeTab = MainTab.SEARCH
            showingDetail = false
            if (isDoubleTap) {
                searchFocusTrigger++
            }
        } else {
            lastSearchTapMs = 0L
            activeTab = tab
            showingDetail = false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isTablet = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Adaptive Floating Capsule Navigation Rail on Tablets, Foldables & Landscape
            if (isTablet) {
                CrispNavRail(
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
                                if (isTablet) 86.dp else 160.dp
                            } else {
                                if (isTablet) 24.dp else 88.dp
                            }
                        )
                    )
                },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(androidx.compose.ui.graphics.Color.Transparent)
                            .then(if (isTablet) Modifier.navigationBarsPadding() else Modifier),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FloatingMiniPlayer(
                            playerState = playerState,
                            onExpand = { playerExpanded = true },
                            onTogglePlayPause = { viewModel.player.togglePlayPause() },
                            onSkipNext = { viewModel.player.skipNext() },
                            onSkipPrevious = { viewModel.player.skipPrevious() }
                        )
                        if (!isTablet) {
                            CrispBottomBar(
                                activeTab = activeTab,
                                onSelectTab = handleTabSelect
                            )
                        }
                    }
                }
            ) { innerPadding ->
                val contentBottomPadding = PaddingValues(
                    bottom = innerPadding.calculateBottomPadding()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    AnimatedContent(
                        targetState = if (showingDetail) null else activeTab,
                        transitionSpec = {
                            val fromIdx = initialState?.ordinal ?: -1
                            val toIdx = targetState?.ordinal ?: -1
                            val forward = toIdx >= fromIdx
                            val isDetailTransition = initialState == null || targetState == null
                            if (isDetailTransition) {
                                (scaleIn(ResovynMotion.gentleSpring(), initialScale = 0.96f) +
                                    fadeIn(tween(180))) togetherWith
                                    (scaleOut(ResovynMotion.gentleSpring(), targetScale = 1.03f) +
                                        fadeOut(tween(120)))
                            } else {
                                (slideInHorizontally(ResovynMotion.offsetSpring()) { w ->
                                    if (forward) w / 6 else -w / 6
                                } + scaleIn(ResovynMotion.gentleSpring(), initialScale = 0.97f) +
                                    fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally(ResovynMotion.offsetSpring()) { w ->
                                        if (forward) -w / 8 else w / 8
                                    } + fadeOut(tween(120)))
                            }
                        },
                        label = "tabLiquidTransition"
                    ) { tab ->
                        if (tab == null) {
                            DetailScreen(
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
                        } else {
                            when (tab) {
                                MainTab.HOME -> HomeScreen(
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
                                    onPlaySong = { song -> viewModel.player.playSong(song, "Home") },
                                    onPlayQueue = { songs, startIdx, label ->
                                        viewModel.player.playQueue(songs, startIdx, label, false)
                                    },
                                    onSongMore = { song ->
                                        optionSong = song
                                        optionRemoveFromPlaylistId = null
                                    },
                                    onQuickSearchClick = { activeTab = MainTab.SEARCH },
                                    onOpenEqualizer = { showEqSheet = true },
                                    onAccountClick = {
                                        if (settings.isSignedIn) activeTab = MainTab.SETTINGS
                                        else showingLogin = true
                                    },
                                    onRetry = {
                                        viewModel.loadHome(null)
                                        viewModel.loadHomeCategoryShelves(forceRefresh = true)
                                    }
                                )

                                MainTab.SEARCH -> SearchScreen(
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

                                MainTab.LIBRARY -> LibraryScreen(
                                    likedCount = likedSongs.size,
                                    downloadCount = downloadedSongs.size,
                                    playlists = playlists,
                                    localSongs = localSongs,
                                    recentlyPlayed = recentlyPlayed,
                                    currentSongId = playerState.currentSong?.id,
                                    isPlaying = playerState.isPlaying,
                                    downloadedIds = downloadedIds,
                                    bottomPadding = contentBottomPadding,
                                    onCreatePlaylist = {
                                        pendingSongForNewPlaylist = null
                                        showCreatePlaylistDialog = true
                                    },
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

                                MainTab.SETTINGS -> SettingsScreen(
                                    settings = settings.copy(eqSettings = eqState),
                                    downloadBytes = downloadTotalBytes,
                                    bottomPadding = contentBottomPadding,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onDynamicAccentChange = viewModel::setDynamicAccent,
                                    onAudioQualityChange = viewModel::setAudioQuality,
                                    onSkipSilenceChange = viewModel::setSkipSilence,
                                    onAutoplayRadioChange = viewModel::setAutoplayRadio,
                                    onClearLyricsCache = viewModel::clearLyricsCache,
                                    onClearHistory = viewModel::clearHistory,
                                    onSignInClick = { showingLogin = true },
                                    onSignOutClick = viewModel::signOutYouTube,
                                    onOpenEqualizer = { showEqSheet = true },
                                    onOpenFeedback = { showFeedbackSheet = true }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-screen Now Playing Overlay (fluid 165Hz spring slide + subtle depth scale)
        AnimatedVisibility(
            visible = playerExpanded && playerState.currentSong != null,
            enter = slideInVertically(ResovynMotion.liquidSpring(), initialOffsetY = { it }) +
                scaleIn(ResovynMotion.gentleSpring(), initialScale = 0.95f) +
                fadeIn(tween(180)),
            exit = slideOutVertically(ResovynMotion.gentleSpring(), targetOffsetY = { it }) +
                scaleOut(ResovynMotion.gentleSpring(), targetScale = 0.96f) +
                fadeOut(tween(140))
        ) {
            val currentSong = playerState.currentSong
            FullPlayerOverlay(
                playerState = playerState,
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

        // Clean full-screen Google Login WebView Overlay (fluid spring slide)
        AnimatedVisibility(
            visible = showingLogin,
            enter = slideInVertically(ResovynMotion.liquidSpring(), initialOffsetY = { it }) + fadeIn(tween(180)),
            exit = slideOutVertically(ResovynMotion.gentleSpring(), targetOffsetY = { it }) + fadeOut(tween(140))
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

    // Shared Bottom Sheets & Dialogs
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
private fun CrispNavRail(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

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
            // Resovyn coral play mark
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
                    tint = cs.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(Modifier.height(28.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val tint = if (selected) extra.accent else extra.textMuted
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.12f else 1f,
                        animationSpec = ResovynMotion.bounceSpring(),
                        label = "railIconScale"
                    )
                    Column(
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) extra.surfaceElevated else extra.navBarBackground)
                            .waterDropBounce(pressedScale = 0.91f) {
                                onSelectTab(tab)
                            }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                                .waterDropBurst(
                                    triggerKey = if (selected) tab else null,
                                    ringColor = extra.accent,
                                    popScale = 1.14f
                                )
                        )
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

@Composable
private fun CrispBottomBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val extra = LocalResovynColors.current
    val tabs = MainTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

    // Floating circular capsule bottom navigation bar (double-tap Search opens keyboard!)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(CircleShape)
                .background(extra.navBarBackground.copy(alpha = 0.96f))
                .border(0.9.dp, extra.hairline.copy(alpha = 0.85f), CircleShape)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / tabs.size
            val pillWidth = (slotWidth * 0.90f).coerceAtLeast(52.dp)
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex + (slotWidth - pillWidth) / 2f,
                animationSpec = ResovynMotion.liquidSpring(),
                label = "navDropPill"
            )
            // Liquid mercury stretch-and-squish when gliding between tabs
            val pillStretch = remember { androidx.compose.animation.core.Animatable(1f) }
            LaunchedEffect(selectedIndex) {
                pillStretch.snapTo(1.24f)
                pillStretch.animateTo(1f, ResovynMotion.superBounce())
            }

            // Fluid water-drop circular capsule gliding behind the active tab
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(pillWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val s = pillStretch.value
                        scaleX = s
                        scaleY = 1f / (0.85f + 0.15f * s)
                    }
                    .clip(CircleShape)
                    .background(extra.accent.copy(alpha = 0.20f))
                    .border(0.9.dp, extra.accent.copy(alpha = 0.36f), CircleShape)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = activeTab == tab
                    val tint = if (selected) extra.accent else extra.textMuted
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.12f else 1f,
                        animationSpec = ResovynMotion.bounceSpring(),
                        label = "navIconScale"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .waterDropBounce(pressedScale = 0.88f, rippleColor = extra.accent) {
                                onSelectTab(tab)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = if (tab == MainTab.SEARCH) "Search (double-tap for keyboard)" else tab.label,
                            tint = tint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                                .waterDropBurst(
                                    triggerKey = if (selected) tab else null,
                                    ringColor = extra.accent,
                                    popScale = 1.18f,
                                    maxScale = 1.55f
                                )
                        )
                        Spacer(Modifier.height(2.dp))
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
    }
}
