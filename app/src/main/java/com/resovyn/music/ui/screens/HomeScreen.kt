package com.resovyn.music.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.resovyn.music.ui.components.ScallopBadgeShape
import com.resovyn.music.ui.components.m3Clickable
import com.resovyn.music.ui.theme.LocalResovynColors

/**
 * Material 3 Expressive Home screen matching the reference design:
 * - Clean "Home" header + History, Statistics, and Scalloped Account avatar
 * - Horizontal tonal category filter chips (lazy-load on tap!)
 * - "Speed dial" 3×3 horizontally paged grid with pager dots & 5-dot Dice random tile
 * - "SIMILAR TO" / artist & album shelves
 * - Floating secondary EQ button + large rounded-square Shuffle FAB bottom-right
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
    onPlayRandom: (List<Song>) -> Unit,
    onPlayQueue: (List<Song>, Int, String) -> Unit,
    onSongMore: (Song) -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenStatistics: () -> Unit,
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

    // Build Speed Dial pages: page 1 has 8 tiles + 1 Dice random button; next pages have 9 tiles each
    val speedDialPages = remember(allSongs) {
        if (allSongs.isEmpty()) emptyList()
        else {
            val pages = mutableListOf<List<Song>>()
            pages.add(allSongs.take(8))
            val remaining = allSongs.drop(8).chunked(9).take(2)
            pages.addAll(remaining)
            pages
        }
    }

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
        val cardSize = if (isMediumOrTablet) 168.dp else 148.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Top Header: "Home" + History, Stats, Scalloped Avatar
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Home",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = cs.onBackground
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(onClick = onOpenStatistics) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Listening history & stats",
                                tint = extra.textMuted,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        IconButton(onClick = onOpenStatistics) {
                            Icon(
                                imageVector = Icons.Rounded.ShowChart,
                                contentDescription = "Statistics",
                                tint = extra.textMuted,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clickable(onClick = onAccountClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(ScallopBadgeShape)
                                    .background(extra.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSignedIn && !accountAvatarUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = accountAvatarUrl,
                                        contentDescription = "Account menu",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = "Account menu",
                                        tint = extra.accent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            if (!isSignedIn) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 1.dp, y = (-1).dp)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(extra.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "!",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = extra.onAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Horizontal Tonal Category Filter Pills (lazy-loads on tap!)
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
                                val next = if (selectedCategoryTitle == shelf.title) null else shelf.title
                                selectedCategoryTitle = next
                                if (next != null) {
                                    onSelectCategory(next)
                                }
                            }
                        )
                    }
                }
            }

            if (selectedShelf != null) {
                item(key = "focused_shelf_header") {
                    ExpressiveSectionHeader(
                        eyebrow = selectedShelf.eyebrow,
                        title = selectedShelf.title,
                        onActionClick = if (selectedShelf.songs.isNotEmpty()) {
                            { onPlayQueue(selectedShelf.songs, 0, selectedShelf.title) }
                        } else null
                    )
                }

                when {
                    selectedShelf.isLoading && selectedShelf.songs.isEmpty() -> {
                        item(key = "focused_loading") { LoadingShelfRow(cardSize) }
                    }
                    selectedShelf.songs.isEmpty() -> {
                        item(key = "focused_empty") {
                            Text(
                                text = "Couldn't load ${selectedShelf.title} right now. Pull or tap another mood.",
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
                                itemsIndexed(selectedShelf.songs, key = { _, it -> "fc_${selectedShelf.title}_${it.id}" }) { idx, song ->
                                    HomeSquareSongCard(
                                        song = song,
                                        isCurrent = song.id == currentSongId,
                                        isPlaying = isPlaying,
                                        size = cardSize,
                                        onClick = { onPlayQueue(selectedShelf.songs, idx, selectedShelf.title) }
                                    )
                                }
                            }
                        }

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
            } else {
                when {
                    homeState.isLoading && homeState.sections.isEmpty() -> {
                        item(key = "loading") { LoadingShimmerCards() }
                    }
                    homeState.error != null && homeState.sections.isEmpty() -> {
                        item(key = "error") { ErrorStateView(message = homeState.error, onRetry = onRetry) }
                    }
                    else -> {
                        // 1. Speed Dial 3×3 Paged Grid (matches Screenshot 2!)
                        if (speedDialPages.isNotEmpty()) {
                            item(key = "speed_dial") {
                                SpeedDialSection(
                                    pages = speedDialPages,
                                    allSongs = allSongs,
                                    currentSongId = currentSongId,
                                    onPlaySong = onPlaySong,
                                    onPlayAll = { onPlayQueue(allSongs, 0, "Speed dial") },
                                    onPlayRandom = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPlayRandom(allSongs)
                                    }
                                )
                            }
                        }

                        // 2. "SIMILAR TO" artist / feed section (matches Screenshot 2!)
                        val featuredSection = homeState.sections.firstOrNull { section ->
                            section.items.any { it.type == ShelfItemType.SONG }
                        }
                        if (featuredSection != null) {
                            val anchorArtist = recentlyPlayed.firstOrNull()
                            item(key = "similar_to") {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (anchorArtist != null) {
                                            ArtworkImage(
                                                url = anchorArtist.thumbnailUrl,
                                                contentDescription = anchorArtist.displayArtist,
                                                modifier = Modifier.size(44.dp),
                                                shape = CircleShape,
                                                isArtist = true,
                                                iconSize = 20.dp
                                            )
                                            Spacer(Modifier.width(12.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (anchorArtist != null) "SIMILAR TO" else "FOR YOU",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    letterSpacing = 0.8.sp
                                                ),
                                                color = extra.textMuted
                                            )
                                            Text(
                                                text = anchorArtist?.displayArtist ?: featuredSection.title,
                                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                                color = extra.accent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        val shelfSongs = featuredSection.items
                                            .filter { it.type == ShelfItemType.SONG }
                                            .map { it.toSong() }
                                            .take(14)
                                        itemsIndexed(shelfSongs, key = { _, it -> "sim_${it.id}" }) { idx, song ->
                                            HomeSquareSongCard(
                                                song = song,
                                                isCurrent = song.id == currentSongId,
                                                isPlaying = isPlaying,
                                                size = cardSize,
                                                onClick = { onPlayQueue(shelfSongs, idx, featuredSection.title) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Recommended albums shelf
                        if (allAlbums.isNotEmpty()) {
                            item(key = "albums_shelf") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    ExpressiveSectionHeader(
                                        eyebrow = "DISCOVER",
                                        title = "Recommended albums",
                                        onActionClick = null
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(allAlbums.take(16), key = { "alb_${it.id}" }) { album ->
                                            HomeAlbumCard(
                                                item = album,
                                                size = cardSize,
                                                onClick = { onShelfItemClick(album) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Additional live YouTube Music shelves (no extra startup API calls!)
                        items(
                            items = homeState.sections.drop(1).filter { sec -> sec.items.size >= 3 }.take(6),
                            key = { "sec_${it.title}" }
                        ) { section ->
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ExpressiveSectionHeader(
                                    eyebrow = section.subtitle?.uppercase() ?: "EXPLORE",
                                    title = section.title,
                                    onActionClick = {
                                        val songs = section.items.filter { it.type == ShelfItemType.SONG }.map { it.toSong() }
                                        if (songs.isNotEmpty()) onPlayQueue(songs, 0, section.title)
                                    }
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(section.items.take(14), key = { "si_${section.title}_${it.id}" }) { item ->
                                        if (item.type == ShelfItemType.SONG) {
                                            HomeSquareSongCard(
                                                song = item.toSong(),
                                                isCurrent = item.id == currentSongId,
                                                isPlaying = isPlaying,
                                                size = cardSize,
                                                onClick = { onShelfItemClick(item) }
                                            )
                                        } else {
                                            HomeAlbumCard(
                                                item = item,
                                                size = cardSize,
                                                onClick = { onShelfItemClick(item) }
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

        // Floating Action Stack bottom-right above Mini-Player (matches Screenshot 2!)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = bottomPadding.calculateBottomPadding() + 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(extra.tonalPill)
                    .m3Clickable(pressedScale = 0.88f) { onOpenEqualizer() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = "Equalizer",
                    tint = extra.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (allSongs.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(extra.tonalPill)
                        .m3Clickable(pressedScale = 0.90f) {
                            onPlayQueue(allSongs.shuffled(), 0, "Shuffle all")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle all",
                        tint = cs.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedDialSection(
    pages: List<List<Song>>,
    allSongs: List<Song>,
    currentSongId: String?,
    onPlaySong: (Song) -> Unit,
    onPlayAll: () -> Unit,
    onPlayRandom: () -> Unit
) {
    val extra = LocalResovynColors.current
    val pagerState = rememberPagerState(pageCount = { pages.size })

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Section header: "Speed dial" in accent + rounded pill chevron ">"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Speed dial",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                ),
                color = extra.accent
            )
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(28.dp)
                    .clip(CircleShape)
                    .background(extra.accent)
                    .m3Clickable(pressedScale = 0.88f) { onPlayAll() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Play all speed dial",
                    tint = extra.onAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 3×3 Paged Grid
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { pageIdx ->
            val pageSongs = pages[pageIdx]
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0 until 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0 until 3) {
                            val cellIdx = row * 3 + col
                            if (pageIdx == 0 && cellIdx == 8) {
                                // Signature 5-dot Dice Random Tile (bottom-right of page 1)
                                DiceRandomTile(
                                    onClick = onPlayRandom,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            } else {
                                val song = pageSongs.getOrNull(cellIdx)
                                if (song != null) {
                                    SpeedDialTile(
                                        song = song,
                                        isCurrent = song.id == currentSongId,
                                        onClick = { onPlaySong(song) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Centered Animated Expanding Pill Pager Dots
        if (pages.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pages.size) { idx ->
                    val active = pagerState.currentPage == idx
                    val dotWidth by animateDpAsState(
                        targetValue = if (active) 22.dp else 6.dp,
                        animationSpec = ResovynMotion.spatialFast(),
                        label = "pagerDotW"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (active) extra.accent else extra.textMuted.copy(alpha = 0.4f),
                        animationSpec = ResovynMotion.effectsDefault(),
                        label = "pagerDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .width(dotWidth)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedDialTile(
    song: Song,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalResovynColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(extra.surfaceElevated)
            .m3Clickable(pressedScale = 0.94f) { onClick() }
    ) {
        ArtworkImage(
            url = song.thumbnailUrl,
            contentDescription = song.title,
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(14.dp),
            iconSize = 26.dp
        )
        // Bottom gradient scrim for legible white title
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.78f)
                    )
                )
        )
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 5.dp, vertical = 3.dp)
            ) {
                EqualizerBars(color = extra.accent, isPlaying = true)
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (song.isExplicit) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.85f))
                        .padding(horizontal = 3.dp)
                ) {
                    Text(
                        text = "E",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.Black
                    )
                }
            }
            Text(
                text = song.title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp
                ),
                color = if (isCurrent) extra.accent else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DiceRandomTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalResovynColors.current
    var targetRotation by remember { mutableFloatStateOf(0f) }
    val spin by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = ResovynMotion.superBounce(),
        label = "diceSpin"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(extra.tonalPill)
            .m3Clickable(pressedScale = 0.91f) {
                targetRotation += 90f
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize(0.56f)
                .graphicsLayer { rotationZ = spin }
        ) {
            val r = size.minDimension * 0.115f
            val dotColor = extra.accent
            val low = size.minDimension * 0.16f
            val high = size.minDimension * 0.84f
            val mid = size.minDimension * 0.5f
            drawCircle(dotColor, r, Offset(low, low))
            drawCircle(dotColor, r, Offset(high, low))
            drawCircle(dotColor, r, Offset(mid, mid))
            drawCircle(dotColor, r, Offset(low, high))
            drawCircle(dotColor, r, Offset(high, high))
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
        targetValue = if (selected) extra.accent else extra.surfaceContainerHigh,
        animationSpec = ResovynMotion.effectsDefault(),
        label = "chipBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) extra.onAccent else cs.onBackground,
        animationSpec = ResovynMotion.effectsDefault(),
        label = "chipText"
    )
    val corner by animateDpAsState(
        targetValue = if (selected) 20.dp else 12.dp,
        animationSpec = ResovynMotion.spatialFast(),
        label = "chipCorner"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(corner))
            .background(bg)
            .m3Clickable(pressedScale = 0.92f) { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun ExpressiveSectionHeader(
    eyebrow: String,
    title: String,
    onActionClick: (() -> Unit)?
) {
    val extra = LocalResovynColors.current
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
                color = extra.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onActionClick != null) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(26.dp)
                    .clip(CircleShape)
                    .background(extra.accent)
                    .clickable(onClick = onActionClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Play all",
                    tint = extra.onAccent,
                    modifier = Modifier.size(18.dp)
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
                        .clip(RoundedCornerShape(14.dp))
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
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(54.dp)) {
            ArtworkImage(
                url = song.thumbnailUrl,
                contentDescription = song.title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(10.dp),
                iconSize = 20.dp
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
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
            Text(
                text = buildString {
                    append(song.displayArtist)
                    if (song.formattedDuration.isNotEmpty()) {
                        append(" · ")
                        append(song.formattedDuration)
                    }
                },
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
            .clip(RoundedCornerShape(16.dp))
            .m3Clickable(pressedScale = 0.94f) { onClick() }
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
            .clip(RoundedCornerShape(16.dp))
            .m3Clickable(pressedScale = 0.94f) { onClick() }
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
        Text(
            text = item.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = extra.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
