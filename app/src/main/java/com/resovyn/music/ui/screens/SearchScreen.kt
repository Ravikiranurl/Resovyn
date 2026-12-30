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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.resovyn.music.domain.DetailType
import com.resovyn.music.domain.SearchFilter
import com.resovyn.music.domain.Song
import com.resovyn.music.ui.SearchUiState
import com.resovyn.music.ui.components.ArtworkImage
import com.resovyn.music.ui.components.EmptyStateView
import com.resovyn.music.ui.components.ErrorStateView
import com.resovyn.music.ui.components.ResovynMotion
import com.resovyn.music.ui.components.SectionHeader
import com.resovyn.music.ui.components.SongRow
import com.resovyn.music.ui.components.waterDropBounce
import com.resovyn.music.ui.theme.LocalResovynColors
import kotlinx.coroutines.delay

private data class BrowseCategory(
    val title: String,
    val query: String,
    val icon: ImageVector,
    val color: Color
)

private val Categories = listOf(
    BrowseCategory("Bollywood", "Bollywood trending hits", Icons.Rounded.LocalFireDepartment, Color(0xFFC0394D)),
    BrowseCategory("Hip-Hop", "Hip hop rap hits", Icons.Rounded.Bolt, Color(0xFFB35D28)),
    BrowseCategory("Anime & AMV", "Anime opening OST", Icons.Rounded.AutoAwesome, Color(0xFF5D4696)),
    BrowseCategory("Phonk", "Phonk drift bass", Icons.Rounded.Headphones, Color(0xFF2F4A6D)),
    BrowseCategory("Lo-Fi", "Lofi chill beats", Icons.Rounded.MusicNote, Color(0xFF24696E)),
    BrowseCategory("Workout", "Workout gym hits", Icons.Rounded.FitnessCenter, Color(0xFF2B6F4B)),
    BrowseCategory("Pop Hits", "Top pop hits", Icons.Rounded.LibraryMusic, Color(0xFF8E3B6E)),
    BrowseCategory("Classics", "Retro evergreen classics", Icons.Rounded.Radio, Color(0xFF6B5B2E))
)

@Composable
fun SearchScreen(
    searchState: SearchUiState,
    recentSearches: List<String>,
    currentSongId: String?,
    isPlaying: Boolean,
    downloadedIds: Set<String>,
    bottomPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onFilterSelect: (SearchFilter) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onSongMore: (Song) -> Unit,
    onOpenDetail: (String, DetailType) -> Unit,
    focusKeyboardTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }

    // Double-tapping the bottom Search icon increments focusKeyboardTrigger -> focus + open keyboard
    LaunchedEffect(focusKeyboardTrigger) {
        if (focusKeyboardTrigger > 0) {
            delay(120L)
            runCatching {
                focusRequester.requestFocus()
                keyboard?.show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Search",
            style = MaterialTheme.typography.displaySmall,
            color = cs.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(12.dp))

        // Floating circular capsule search bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(50.dp)
                .clip(CircleShape)
                .background(extra.surfaceElevated)
                .border(0.9.dp, extra.hairline.copy(alpha = 0.8f), CircleShape)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, null, tint = extra.accent, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchState.query.isEmpty()) {
                    Text(
                        text = "Songs, artists, albums, or AMVs",
                        style = MaterialTheme.typography.bodyLarge,
                        color = extra.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchState.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onBackground),
                    cursorBrush = SolidColor(extra.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            onSearch(searchState.query)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
            if (searchState.query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(cs.background.copy(alpha = 0.45f))
                        .waterDropBounce(pressedScale = 0.82f, rippleColor = extra.accent) {
                            onQueryChange("")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, "Clear", tint = extra.textMuted, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Liquid Capsule Filter Pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchFilter.entries) { filter ->
                val selected = searchState.activeFilter == filter
                val pillBg by animateColorAsState(
                    targetValue = if (selected) cs.onBackground else extra.surfaceElevated,
                    animationSpec = ResovynMotion.gentleSpring(),
                    label = "searchFilterBg"
                )
                val pillFg by animateColorAsState(
                    targetValue = if (selected) cs.background else cs.onBackground,
                    animationSpec = ResovynMotion.gentleSpring(),
                    label = "searchFilterFg"
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(0.7.dp, if (selected) Color.Transparent else extra.hairline.copy(alpha = 0.6f), CircleShape)
                        .waterDropBounce(pressedScale = 0.90f, rippleColor = extra.accent) {
                            onFilterSelect(filter)
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = pillFg
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 6.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp
            )
        ) {
            if (!searchState.hasSearched && searchState.suggestions.isNotEmpty()) {
                items(searchState.suggestions) { suggestion ->
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    keyboard?.hide()
                                    onSearch(suggestion)
                                }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = extra.textMuted, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onBackground,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                Icons.Rounded.NorthWest,
                                null,
                                tint = extra.textMuted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onQueryChange(suggestion) }
                            )
                        }
                        HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 47.dp))
                    }
                }
            } else if (!searchState.hasSearched && searchState.query.isBlank() && searchState.activeFilter != SearchFilter.LOCAL) {
                if (recentSearches.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Recent",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onBackground
                            )
                            TextButton(onClick = onClearRecents) {
                                Text("Clear", color = extra.accent)
                            }
                        }
                    }
                    items(recentSearches.take(5)) { term ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    keyboard?.hide()
                                    onSearch(term)
                                }
                                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.History, null, tint = extra.textMuted, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                term,
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onBackground,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(onClick = { onRemoveRecent(term) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Close, "Remove", tint = extra.textMuted, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }

                item {
                    SectionHeader(
                        title = "Browse",
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )
                }
                item {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        val cols = when {
                            maxWidth >= 900.dp -> 4
                            maxWidth >= 600.dp -> 3
                            else -> 2
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Categories.chunked(cols).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { cat ->
                                        CategoryTile(
                                            category = cat,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                keyboard?.hide()
                                                onQueryChange(cat.query)
                                                onSearch(cat.query)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            } else if (searchState.isSearching) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = extra.accent, strokeWidth = 2.5.dp)
                    }
                }
            } else if (searchState.error != null) {
                item {
                    ErrorStateView(
                        message = searchState.error,
                        onRetry = { onSearch(searchState.query) }
                    )
                }
            } else if (searchState.results.isEmpty) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Search,
                        title = "No results found",
                        subtitle = if (searchState.activeFilter == SearchFilter.LOCAL) {
                            "No matching audio files on your device."
                        } else {
                            "Try a different keyword or filter."
                        }
                    )
                }
            } else {
                val res = searchState.results

                if (res.songs.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Songs", modifier = Modifier.padding(vertical = 8.dp))
                    }
                    items(res.songs, key = { "song_${it.id}" }) { song ->
                        SongRow(
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isPlaying = isPlaying,
                            isDownloaded = song.id in downloadedIds,
                            onClick = { onPlaySong(song) },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }

                if (res.artists.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Artists", modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                    }
                    items(res.artists, key = { "artist_${it.browseId}" }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDetail(artist.browseId, DetailType.ARTIST) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(
                                url = artist.thumbnailUrl,
                                contentDescription = artist.name,
                                modifier = Modifier.size(50.dp),
                                shape = CircleShape,
                                isArtist = true
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                artist.subscribers?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = extra.textMuted, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                if (res.albums.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Albums", modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                    }
                    items(res.albums, key = { "album_${it.browseId}" }) { album ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDetail(album.browseId, DetailType.ALBUM) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(
                                url = album.thumbnailUrl,
                                contentDescription = album.title,
                                modifier = Modifier.size(50.dp),
                                shape = RoundedCornerShape(8.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOfNotNull(album.artist.takeIf { it.isNotBlank() }, album.year).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (res.playlists.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Playlists", modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                    }
                    items(res.playlists, key = { "pl_${it.id}" }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDetail(pl.id, DetailType.PLAYLIST) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(
                                url = pl.thumbnailUrl,
                                contentDescription = pl.title,
                                modifier = Modifier.size(50.dp),
                                shape = RoundedCornerShape(8.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (pl.subtitle.isNotBlank()) {
                                    Text(pl.subtitle, style = MaterialTheme.typography.bodySmall, color = extra.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
private fun CategoryTile(
    category: BrowseCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(category.color)
            .waterDropBounce(pressedScale = 0.93f, rippleColor = Color.White, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = category.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
