package com.sonora.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.sonora.music.domain.DetailType
import com.sonora.music.domain.SearchFilter
import com.sonora.music.domain.Song
import com.sonora.music.ui.SearchUiState
import com.sonora.music.ui.components.ArtworkImage
import com.sonora.music.ui.components.EmptyStateView
import com.sonora.music.ui.components.ErrorStateView
import com.sonora.music.ui.components.SectionHeader
import com.sonora.music.ui.components.SongRow
import com.sonora.music.ui.theme.LocalSonoraColors

private data class GenreCardSpec(
    val title: String,
    val subtitle: String,
    val query: String,
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color
)

private val BrowseGenres = listOf(
    GenreCardSpec("Bollywood", "Trending Hindi hits", "Bollywood trending hits", Icons.Rounded.LocalFireDepartment, Color(0xFFB43B4C), Color(0xFF4A1826)),
    GenreCardSpec("Hip-Hop", "Rap & street beats", "Hip hop rap hits", Icons.Rounded.Bolt, Color(0xFF9C4E1F), Color(0xFF3E1F10)),
    GenreCardSpec("Anime / AMV", "Openings & OSTs", "Anime opening OST", Icons.Rounded.AutoAwesome, Color(0xFF6B3AA8), Color(0xFF281542)),
    GenreCardSpec("Phonk", "Bass & drift", "Phonk drift bass", Icons.Rounded.Headphones, Color(0xFF2C3E6E), Color(0xFF131B30)),
    GenreCardSpec("Lo-Fi Chill", "Focus & late night", "Lofi chill beats", Icons.Rounded.MusicNote, Color(0xFF1E5E63), Color(0xFF0E292B)),
    GenreCardSpec("Workout", "High-energy pump", "Workout gym hits", Icons.Rounded.FitnessCenter, Color(0xFF266644), Color(0xFF102A1D)),
    GenreCardSpec("Pop Hits", "Global chart toppers", "Top pop hits", Icons.Rounded.LibraryMusic, Color(0xFF8C3573), Color(0xFF381630)),
    GenreCardSpec("Retro Classics", "Timeless evergreens", "Retro evergreen classics", Icons.Rounded.Radio, Color(0xFF6E5B23), Color(0xFF2C2410))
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
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    val keyboard = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Spacer(Modifier.height(10.dp))
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = "Search",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Find songs, anime OSTs, remixes & local tracks",
                style = MaterialTheme.typography.bodySmall,
                color = extra.textMuted
            )
        }
        Spacer(Modifier.height(14.dp))

        // Opaque Pill Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(extra.surfaceElevated)
                .border(0.8.dp, extra.hairline, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, null, tint = extra.accent, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchState.query.isEmpty()) {
                    Text(
                        text = "Songs, artists, albums, AMVs...",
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
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                    cursorBrush = SolidColor(extra.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            onSearch(searchState.query)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchState.query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.Rounded.Close, "Clear", tint = extra.textMuted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchFilter.entries) { filter ->
                val selected = searchState.activeFilter == filter
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) extra.accent else extra.surfaceElevated)
                        .border(0.75.dp, if (selected) extra.accent else extra.hairline, CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFilterSelect(filter)
                        }
                        .padding(horizontal = 15.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 6.dp,
                bottom = bottomPadding.calculateBottomPadding() + 26.dp
            )
        ) {
            // Instant Suggestions
            if (!searchState.hasSearched && searchState.suggestions.isNotEmpty()) {
                items(searchState.suggestions) { suggestion ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                keyboard?.hide()
                                onSearch(suggestion)
                            }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = extra.textMuted, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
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
                }
            } else if (!searchState.hasSearched && searchState.query.isBlank() && searchState.activeFilter != SearchFilter.LOCAL) {
                // Recent Searches (compact, above genre grid)
                if (recentSearches.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Recent searches",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = extra.textMuted
                            )
                            TextButton(onClick = onClearRecents) {
                                Text("Clear all", color = extra.accent)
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
                                .padding(horizontal = 18.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.History, null, tint = extra.textMuted, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                term,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(onClick = { onRemoveRecent(term) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, "Remove", tint = extra.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    item { Spacer(Modifier.height(10.dp)) }
                }

                // Opaque 2-column Browse by Mood & Genre Grid
                item {
                    SectionHeader(
                        title = "Browse Moods & Genres",
                        subtitle = "Tap any tile to start discovering",
                        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                    )
                }
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BrowseGenres.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { genre ->
                                    GenreBrowseCard(
                                        spec = genre,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            keyboard?.hide()
                                            onQueryChange(genre.query)
                                            onSearch(genre.query)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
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
                                modifier = Modifier.size(52.dp),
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
                                modifier = Modifier.size(52.dp),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOfNotNull(album.artist.takeIf { it.isNotBlank() }, album.year).joinToString(" • "),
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
                                modifier = Modifier.size(52.dp),
                                shape = RoundedCornerShape(10.dp)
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
private fun GenreBrowseCard(
    spec: GenreCardSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(spec.startColor, spec.endColor)))
            .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(
            imageVector = spec.icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.20f),
            modifier = Modifier
                .size(54.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 8.dp, y = 10.dp)
        )
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = spec.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.80f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
