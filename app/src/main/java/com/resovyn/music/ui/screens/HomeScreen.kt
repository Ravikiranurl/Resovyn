package com.resovyn.music.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.resovyn.music.domain.HomeShelfItem
import com.resovyn.music.domain.ShelfItemType
import com.resovyn.music.domain.Song
import com.resovyn.music.ui.HomeCategoryShelf
import com.resovyn.music.ui.HomeUiState
import com.resovyn.music.ui.components.ArtworkImage
import com.resovyn.music.ui.components.EqualizerBars
import com.resovyn.music.ui.components.ErrorStateView
import com.resovyn.music.ui.components.LoadingShimmerCards
import com.resovyn.music.ui.components.ResovynMotion
import com.resovyn.music.ui.components.waterDropBounce
import com.resovyn.music.ui.theme.LocalResovynColors

/**
 * YouTube Music–style Home screen with zero sign-in clutter:
 * - Clean Resovyn brand header (Search + EQ + Google Account shortcuts)
 * - Horizontal Category filter chips (All, Bollywood, Anime & AMV, Hip-Hop, Phonk, Lo-Fi, Workout, Pop Hits, Classics)
 * - "Listen again" horizontal card shelf
 * - "Recommended albums" horizontal card shelf
 * - "Quick picks" 4-row horizontally paged YouTube Music columns + "Play all"
 * - Live Browse Category Shelves styled EXACTLY like "Listen again" & "Recommended albums"!
 */
@Composable
fun HomeScreen(
    homeState: HomeUiState,
    recentlyPlayed: List<Song>,
    currentSongId: String?,
    isPlaying: Boolean,
    accountAvatarUrl: String?,
    isSignedIn: Boolean,
    bottomPadding: PaddingValues,
    onShelfItemClick: (HomeShelfItem) -> Unit,
    onPlaySong: (Song) -> Unit,
    onPlayQueue: (List<Song>, Int, String) -> Unit,
    onSongMore: (Song) -> Unit,
    onQuickSearchClick: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onAccountClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var selectedCategoryTitle by remember { mutableStateOf<String?>(null) }

    val allSongs = remember(homeState.sections, recentlyPlayed) {
        val feedSongs = homeState.sections
            .flatMap { it.items }
            .filter { it.type == ShelfItemType.SONG }
            .map { it.toSong() }
        (recentlyPlayed + feedSongs).distinctBy { it.id }
    }

    val allAlbums = remember(homeState.sections) {
        homeState.sections
            .flatMap { it.items }
            .filter { it.type == ShelfItemType.ALBUM }
            .distinctBy { it.id }
    }

    val listenAgainSongs = remember(recentlyPlayed, allSongs) {
        (if (recentlyPlayed.size >= 4) recentlyPlayed else allSongs).take(12)
    }
    val quickPickSongs = remember(allSongs) { allSongs.take(16) }
    val quickPickColumns = remember(quickPickSongs) { quickPickSongs.chunked(4) }

    val selectedShelf: HomeCategoryShelf? = remember(selectedCategoryTitle, homeState.categoryShelves) {
        selectedCategoryTitle?.let { title ->
            homeState.categoryShelves.firstOrNull { it.title == title }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        val isMediumOrTablet = maxWidth >= 600.dp
        val isWideTablet = maxWidth >= 840.dp
        val quickColWidth = if (isMediumOrTablet) 330.dp else (maxWidth * 0.85f).coerceAtLeast(272.dp)
        val cardSize = if (isMediumOrTablet) 168.dp else 148.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 10.dp,
                bottom = bottomPadding.calculateBottomPadding() + 26.dp
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Clean YouTube Music–style Brand Header (NO useless sign-in icon!)
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(extra.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = cs.onPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Resovyn",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.7).sp
                            ),
                            color = cs.onBackground
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(extra.surfaceElevated)
                                .border(0.7.dp, extra.hairline.copy(alpha = 0.7f), CircleShape)
                                .waterDropBounce(pressedScale = 0.86f, rippleColor = extra.accent) {
                                    onOpenEqualizer()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Equalizer,
                                contentDescription = "Equalizer",
                                tint = cs.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(extra.surfaceElevated)
                                .border(0.7.dp, extra.hairline.copy(alpha = 0.7f), CircleShape)
                                .waterDropBounce(pressedScale = 0.86f, rippleColor = extra.accent) {
                                    onQuickSearchClick()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = cs.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(extra.surfaceElevated)
                                .border(0.7.dp, extra.hairline.copy(alpha = 0.7f), CircleShape)
                                .waterDropBounce(pressedScale = 0.86f, rippleColor = extra.accent) {
                                    onAccountClick()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSignedIn && !accountAvatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = accountAvatarUrl,
                                    contentDescription = "Account",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(34.dp).clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "Google Account",
                                    tint = if (isSignedIn) extra.accent else extra.textMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Horizontal Category Filter Chips (filters Home IN PLACE!)
            item(key = "category_chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "chip_all") {
                        HomeCategoryChip(
                            label = "All",
                            selected = selectedCategoryTitle == null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedCategoryTitle = null
                            }
                        )
                    }
                    items(homeState.categoryShelves, key = { "chip_${it.title}" }) { shelf ->
                        HomeCategoryChip(
                            label = shelf.title,
                            selected = selectedCategoryTitle == shelf.title,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedCategoryTitle = if (selectedCategoryTitle == shelf.title) null else shelf.title
                            }
                        )
                    }
                }
            }

            // Focused single-category view right on Home when user taps a category chip
            if (selectedShelf != null) {
                item(key = "focused_shelf_header") {
                    HomeShelfHeaderRow(
                        eyebrow = selectedShelf.eyebrow,
                        title = selectedShelf.title,
                        showPlayAll = selectedShelf.songs.isNotEmpty(),
                        onPlayAll = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPlayQueue(selectedShelf.songs, 0, selectedShelf.title)
                        }
                    )
                }

                when {
                    selectedShelf.isLoading && selectedShelf.songs.isEmpty() -> {
                        item(key = "focused_loading") { LoadingShelfRow(cardSize) }
                    }
                    selectedShelf.songs.isEmpty() -> {
                        item(key = "focused_empty") {
                            Text(
                                text = "Couldn't load ${selectedShelf.title} right now. Tap Retry below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extra.textMuted,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                    else -> {
                        item(key = "focused_cards") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(selectedShelf.songs, key = { "fc_${selectedShelf.title}_${it.id}" }) { song ->
                                    val idx = selectedShelf.songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                    HomeSquareSongCard(
                                        song = song,
                                        isCurrent = song.id == currentSongId,
                                        isPlaying = isPlaying,
                                        size = cardSize,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPlayQueue(selectedShelf.songs, idx, selectedShelf.title)
                                        }
                                    )
                                }
                            }
                        }

                        if (isWideTablet) {
                            val pairs = selectedShelf.songs.chunked(2)
                            items(pairs.size, key = { "ft_${selectedShelf.title}_$it" }) { pIdx ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    pairs[pIdx].forEach { song ->
                                        val idx = selectedShelf.songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                        HomeQuickPickRow(
                                            song = song,
                                            isCurrent = song.id == currentSongId,
                                            isPlaying = isPlaying,
                                            onClick = { onPlayQueue(selectedShelf.songs, idx, selectedShelf.title) },
                                            onMoreClick = { onSongMore(song) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pairs[pIdx].size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        } else {
                            items(selectedShelf.songs.size, key = { "fr_${selectedShelf.title}_${selectedShelf.songs[it].id}_$it" }) { idx ->
                                val song = selectedShelf.songs[idx]
                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    HomeQuickPickRow(
                                        song = song,
                                        isCurrent = song.id == currentSongId,
                                        isPlaying = isPlaying,
                                        onClick = { onPlayQueue(selectedShelf.songs, idx, selectedShelf.title) },
                                        onMoreClick = { onSongMore(song) }
                                    )
                                    if (idx < selectedShelf.songs.lastIndex) {
                                        HorizontalDivider(
                                            color = extra.hairline,
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 66.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // "All" Home Feed: Listen again + Recommended albums + Quick picks + Browse Category Shelves!
                when {
                    homeState.isLoading && homeState.sections.isEmpty() && homeState.categoryShelves.all { it.songs.isEmpty() } -> {
                        item(key = "loading") { LoadingShimmerCards() }
                    }
                    homeState.error != null && homeState.sections.isEmpty() && homeState.categoryShelves.all { it.songs.isEmpty() } -> {
                        item(key = "error") { ErrorStateView(message = homeState.error, onRetry = onRetry) }
                    }
                    else -> {
                        // 1. Listen again shelf
                        if (listenAgainSongs.isNotEmpty()) {
                            item(key = "listen_again") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    HomeShelfHeaderRow(
                                        eyebrow = if (recentlyPlayed.isNotEmpty()) "KEEP LISTENING" else "FOR YOU",
                                        title = if (recentlyPlayed.isNotEmpty()) "Listen again" else "Picked for you",
                                        showPlayAll = true,
                                        onPlayAll = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPlayQueue(listenAgainSongs, 0, "Listen again")
                                        }
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        itemsIndexed(listenAgainSongs, key = { _, it -> "la_${it.id}" }) { idx, song ->
                                            HomeSquareSongCard(
                                                song = song,
                                                isCurrent = song.id == currentSongId,
                                                isPlaying = isPlaying,
                                                size = cardSize,
                                                onClick = {
                                                    onPlayQueue(listenAgainSongs, idx, "Listen again")
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Recommended albums shelf
                        if (allAlbums.isNotEmpty()) {
                            item(key = "albums_shelf") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    HomeShelfHeaderRow(
                                        eyebrow = "DISCOVER",
                                        title = "Recommended albums",
                                        showPlayAll = false,
                                        onPlayAll = {}
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(allAlbums.take(16), key = { "alb_${it.id}" }) { album ->
                                            HomeAlbumCard(
                                                item = album,
                                                size = cardSize,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onShelfItemClick(album)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Quick picks (YouTube Music 4-row paged columns)
                        if (quickPickColumns.isNotEmpty()) {
                            item(key = "quick_picks") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    HomeShelfHeaderRow(
                                        eyebrow = "START RADIO FROM A SONG",
                                        title = "Quick picks",
                                        showPlayAll = true,
                                        onPlayAll = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPlayQueue(quickPickSongs, 0, "Quick picks")
                                        }
                                    )
                                    val quickRowState = rememberLazyListState()
                                    LazyRow(
                                        state = quickRowState,
                                        flingBehavior = rememberSnapFlingBehavior(lazyListState = quickRowState),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        items(quickPickColumns.size, key = { "qp_col_$it" }) { colIdx ->
                                            val columnSongs = quickPickColumns[colIdx]
                                            Column(
                                                modifier = Modifier.width(quickColWidth),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                columnSongs.forEachIndexed { rowIdx, song ->
                                                    val globalIdx = colIdx * 4 + rowIdx
                                                    HomeQuickPickRow(
                                                        song = song,
                                                        isCurrent = song.id == currentSongId,
                                                        isPlaying = isPlaying,
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onPlayQueue(quickPickSongs, globalIdx, "Quick picks")
                                                        },
                                                        onMoreClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSongMore(song)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Browse Category Shelves — styled EXACTLY like "Listen again" & "Recommended albums"!
                        items(
                            items = homeState.categoryShelves,
                            key = { "cat_shelf_${it.title}" }
                        ) { shelf ->
                            if (shelf.isLoading || shelf.songs.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    HomeShelfHeaderRow(
                                        eyebrow = shelf.eyebrow,
                                        title = shelf.title,
                                        showPlayAll = shelf.songs.isNotEmpty(),
                                        onPlayAll = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPlayQueue(shelf.songs, 0, shelf.title)
                                        }
                                    )
                                    if (shelf.isLoading && shelf.songs.isEmpty()) {
                                        LoadingShelfRow(cardSize)
                                    } else {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            items(shelf.songs, key = { "cs_${shelf.title}_${it.id}" }) { song ->
                                                val idx = shelf.songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                                HomeSquareSongCard(
                                                    song = song,
                                                    isCurrent = song.id == currentSongId,
                                                    isPlaying = isPlaying,
                                                    size = cardSize,
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onPlayQueue(shelf.songs, idx, shelf.title)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) cs.onBackground else extra.surfaceElevated,
        animationSpec = ResovynMotion.gentleSpring(),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) cs.background else cs.onBackground,
        animationSpec = ResovynMotion.gentleSpring(),
        label = "chipFg"
    )
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(0.7.dp, if (selected) Color.Transparent else extra.hairline.copy(alpha = 0.65f), CircleShape)
            .waterDropBounce(pressedScale = 0.90f, rippleColor = extra.accent, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun HomeShelfHeaderRow(
    eyebrow: String,
    title: String,
    showPlayAll: Boolean,
    onPlayAll: () -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = extra.textMuted
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showPlayAll) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .border(0.9.dp, extra.hairline, CircleShape)
                    .waterDropBounce(pressedScale = 0.91f, rippleColor = extra.accent, onClick = onPlayAll)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Play all",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onBackground
                )
            }
        }
    }
}

@Composable
private fun LoadingShelfRow(cardSize: Dp) {
    val extra = LocalResovynColors.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(4) {
            Column(modifier = Modifier.width(cardSize)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(extra.surfaceElevated)
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(extra.surfaceElevated)
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(extra.surfaceElevated)
                )
            }
        }
    }
}

@Composable
private fun HomeQuickPickRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(54.dp)) {
            ArtworkImage(
                url = song.thumbnailUrl,
                contentDescription = song.title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(6.dp),
                iconSize = 20.dp
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.56f)),
                    contentAlignment = Alignment.Center
                ) {
                    EqualizerBars(extra.accent, isPlaying)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (isCurrent) extra.accent else cs.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            val meta = buildString {
                append(song.displayArtist)
                if (song.formattedDuration.isNotEmpty()) {
                    append(" · ")
                    append(song.formattedDuration)
                }
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = extra.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onMoreClick, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Options",
                tint = extra.textMuted,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun HomeSquareSongCard(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    size: Dp,
    onClick: () -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(size)
            .waterDropBounce(pressedScale = 0.92f, rippleColor = extra.accent, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            ArtworkImage(
                url = song.thumbnailUrl,
                contentDescription = song.title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(16.dp),
                iconSize = 32.dp
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.52f)),
                    contentAlignment = Alignment.Center
                ) {
                    EqualizerBars(extra.accent, isPlaying)
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isCurrent) extra.accent else cs.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.displayArtist,
            style = MaterialTheme.typography.bodySmall,
            color = extra.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeAlbumCard(
    item: HomeShelfItem,
    size: Dp,
    onClick: () -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(size)
            .waterDropBounce(pressedScale = 0.92f, rippleColor = extra.accent, onClick = onClick)
    ) {
        ArtworkImage(
            url = item.thumbnailUrl,
            contentDescription = item.title,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            shape = RoundedCornerShape(16.dp),
            iconSize = 32.dp
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (item.subtitle.isNotBlank()) {
            Text(
                text = "Album · ${item.subtitle}",
                style = MaterialTheme.typography.bodySmall,
                color = extra.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
