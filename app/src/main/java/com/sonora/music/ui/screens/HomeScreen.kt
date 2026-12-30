package com.sonora.music.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.sonora.music.domain.HomeShelfItem
import com.sonora.music.domain.ShelfItemType
import com.sonora.music.domain.Song
import com.sonora.music.ui.HomeUiState
import com.sonora.music.ui.components.ArtworkImage
import com.sonora.music.ui.components.EqualizerBars
import com.sonora.music.ui.components.ErrorStateView
import com.sonora.music.ui.components.LoadingShimmerCards
import com.sonora.music.ui.theme.LocalSonoraColors

private val FallbackMoods = listOf(
    "Energize" to "Energizing upbeat music",
    "Relax" to "Relaxing chill music",
    "Workout" to "Workout gym hits",
    "Focus" to "Focus study instrumental",
    "Feel good" to "Feel good happy songs",
    "Party" to "Party dance hits",
    "Sad" to "Sad emotional songs"
)

/**
 * Clean, 100% opaque YouTube Music–style Home screen with responsive support for Android phones and tablets:
 * - Signature Sonora play-disc brand header
 * - Horizontal mood & activity chip bar
 * - "Quick picks" 4-row horizontally paged song columns + "Play all" pill
 * - "Listen again" & "Recommended albums" horizontal shelves
 * - Clean adaptive "More tracks" list (2 columns on wide tablets)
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
    onSelectMood: (String?) -> Unit,
    onSearchMood: (String) -> Unit,
    onSongMore: (Song) -> Unit,
    onQuickSearchClick: () -> Unit,
    onAccountClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var selectedFallbackMood by remember { mutableStateOf<String?>(null) }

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

    val quickPickSongs = remember(allSongs) { allSongs.take(16) }
    val quickPickColumns = remember(quickPickSongs) { quickPickSongs.chunked(4) }
    val listenAgainSongs = remember(recentlyPlayed, allSongs) {
        (if (recentlyPlayed.size >= 4) recentlyPlayed else allSongs).take(12)
    }
    val moreTracks = remember(allSongs, quickPickSongs) {
        val usedIds = quickPickSongs.map { it.id }.toSet()
        val rest = allSongs.filterNot { it.id in usedIds }
        if (rest.isNotEmpty()) rest.take(24) else allSongs.take(16)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        val isWideTablet = maxWidth >= 840.dp
        val isMediumOrTablet = maxWidth >= 600.dp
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
            // YouTube Music–style Brand Header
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
                            text = "Sonora",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.7).sp
                            ),
                            color = cs.onBackground
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onQuickSearchClick()
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = cs.onBackground,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAccountClick()
                        }) {
                            if (isSignedIn && !accountAvatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = accountAvatarUrl,
                                    contentDescription = "Account",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(30.dp).clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "Account",
                                    tint = if (isSignedIn) extra.accent else extra.textMuted,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Horizontal Mood / Activity Chips (YT Music signature!)
            item(key = "mood_chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val hasRemoteMoods = homeState.moods.isNotEmpty()
                    item(key = "mood_all") {
                        val allSelected = homeState.selectedMoodParams == null && selectedFallbackMood == null
                        YtMoodChip(
                            label = "All",
                            selected = allSelected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedFallbackMood = null
                                onSelectMood(null)
                            }
                        )
                    }
                    if (hasRemoteMoods) {
                        items(homeState.moods, key = { "rm_${it.title}_${it.params}" }) { mood ->
                            val selected = homeState.selectedMoodParams == mood.params
                            YtMoodChip(
                                label = mood.title,
                                selected = selected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedFallbackMood = null
                                    onSelectMood(if (selected) null else mood.params)
                                }
                            )
                        }
                    } else {
                        items(FallbackMoods, key = { "fm_${it.first}" }) { (label, query) ->
                            val selected = selectedFallbackMood == label
                            YtMoodChip(
                                label = label,
                                selected = selected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedFallbackMood = label
                                    onSearchMood(query)
                                }
                            )
                        }
                    }
                }
            }

            when {
                homeState.isLoading && homeState.sections.isEmpty() -> {
                    item(key = "loading") { LoadingShimmerCards() }
                }
                homeState.error != null && homeState.sections.isEmpty() -> {
                    item(key = "error") { ErrorStateView(message = homeState.error, onRetry = onRetry) }
                }
                else -> {
                    // 1. YouTube Music Signature "Quick picks" (4-row paged horizontal columns)
                    if (quickPickColumns.isNotEmpty()) {
                        item(key = "quick_picks") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "START RADIO FROM A SONG",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 0.8.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = extra.textMuted
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "Quick picks",
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = cs.onBackground
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .border(0.9.dp, extra.hairline, CircleShape)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onPlayQueue(quickPickSongs, 0, "Quick picks")
                                            }
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "Play all",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = cs.onBackground
                                        )
                                    }
                                }

                                LazyRow(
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
                                                QuickPickRow(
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

                    // 2. "Listen again" Horizontal Card Carousel
                    if (listenAgainSongs.size >= 3) {
                        item(key = "listen_again") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                YtSectionHeader(
                                    eyebrow = if (recentlyPlayed.isNotEmpty()) "KEEP LISTENING" else "FOR YOU",
                                    title = if (recentlyPlayed.isNotEmpty()) "Listen again" else "Picked for you"
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(listenAgainSongs, key = { "la_${it.id}" }) { song ->
                                        YtSquareSongCard(
                                            song = song,
                                            isCurrent = song.id == currentSongId,
                                            isPlaying = isPlaying,
                                            size = cardSize,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onPlaySong(song)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. "Recommended albums" Shelf
                    if (allAlbums.isNotEmpty()) {
                        item(key = "albums_shelf") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                YtSectionHeader(
                                    eyebrow = "DISCOVER",
                                    title = "Recommended albums"
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(allAlbums.take(16), key = { "alb_${it.id}" }) { album ->
                                        YtAlbumCard(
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

                    // 4. "More tracks" (single column on phone, crisp 2-column grid on wide tablets)
                    if (moreTracks.isNotEmpty()) {
                        item(key = "more_tracks_header") {
                            YtSectionHeader(
                                eyebrow = "TRENDING & NEW",
                                title = "More tracks"
                            )
                        }
                        if (isWideTablet) {
                            val pairs = moreTracks.chunked(2)
                            items(pairs.size, key = { "mt_pair_$it" }) { pIdx ->
                                val pair = pairs[pIdx]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    pair.forEach { song ->
                                        QuickPickRow(
                                            song = song,
                                            isCurrent = song.id == currentSongId,
                                            isPlaying = isPlaying,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onPlaySong(song)
                                            },
                                            onMoreClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSongMore(song)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        } else {
                            items(moreTracks.size, key = { "mt_${moreTracks[it].id}_$it" }) { idx ->
                                val song = moreTracks[idx]
                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    QuickPickRow(
                                        song = song,
                                        isCurrent = song.id == currentSongId,
                                        isPlaying = isPlaying,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPlaySong(song)
                                        },
                                        onMoreClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSongMore(song)
                                        }
                                    )
                                    if (idx < moreTracks.lastIndex) {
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
            }
        }
    }
}

@Composable
private fun YtMoodChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val extra = LocalSonoraColors.current
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) cs.onBackground else extra.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) cs.background else cs.onBackground,
            maxLines = 1
        )
    }
}

@Composable
private fun YtSectionHeader(
    eyebrow: String,
    title: String
) {
    val extra = LocalSonoraColors.current
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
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
            color = cs.onBackground
        )
    }
}

@Composable
private fun QuickPickRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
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
private fun YtSquareSongCard(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val extra = LocalSonoraColors.current
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(size)
            .clickable(onClick = onClick)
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
                shape = RoundedCornerShape(8.dp),
                iconSize = 32.dp
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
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
private fun YtAlbumCard(
    item: HomeShelfItem,
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val extra = LocalSonoraColors.current
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(size)
            .clickable(onClick = onClick)
    ) {
        ArtworkImage(
            url = item.thumbnailUrl,
            contentDescription = item.title,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            shape = RoundedCornerShape(8.dp),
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
