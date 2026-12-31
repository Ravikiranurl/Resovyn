package com.resovyn.music.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.resovyn.music.data.db.ArtistPlayStat
import com.resovyn.music.domain.Song
import com.resovyn.music.ui.components.ArtworkImage
import com.resovyn.music.ui.components.ScallopBadgeShape
import com.resovyn.music.ui.theme.LocalResovynColors

/**
 * Clean listening statistics screen backed by Room play history queries.
 */
@Composable
fun StatisticsScreen(
    totalPlays: Int,
    likedCount: Int,
    mostPlayedSongs: List<Pair<Song, Int>>,
    topArtists: List<ArtistPlayStat>,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onPlaySong: (List<Song>, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val allMostPlayed = mostPlayedSongs.map { it.first }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                top = 8.dp,
                start = 16.dp,
                end = 16.dp,
                bottom = bottomPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(extra.surfaceContainerHigh)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = cs.onBackground
                        )
                    }
                    Text(
                        text = "Statistics",
                        style = MaterialTheme.typography.displaySmall,
                        color = cs.onBackground
                    )
                }
            }

            // Summary metric cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatSummaryCard(
                        value = totalPlays.toString(),
                        label = "Total plays",
                        accent = true,
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryCard(
                        value = likedCount.toString(),
                        label = "Liked songs",
                        accent = false,
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryCard(
                        value = topArtists.size.toString(),
                        label = "Artists",
                        accent = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (topArtists.isNotEmpty()) {
                item {
                    Text(
                        text = "Top artists",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = extra.accent
                    )
                }
                itemsIndexed(topArtists.take(8), key = { _, a -> "artist_${a.artist}" }) { idx, stat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(extra.surfaceContainerHigh)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = extra.accent,
                            modifier = Modifier.width(26.dp)
                        )
                        ArtworkImage(
                            url = stat.thumbnailUrl,
                            contentDescription = stat.artist,
                            modifier = Modifier.size(46.dp),
                            shape = ScallopBadgeShape,
                            isArtist = true,
                            iconSize = 22.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stat.artist,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${stat.trackCount} track${if (stat.trackCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.textMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(extra.tonalPill)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${stat.playCount} plays",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = extra.accent
                            )
                        }
                    }
                }
            }

            if (mostPlayedSongs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Most played",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = extra.accent
                        )
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(extra.accent)
                                .clickable { onPlaySong(allMostPlayed, 0) }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = extra.onAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Play",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = extra.onAccent
                            )
                        }
                    }
                }
                itemsIndexed(mostPlayedSongs, key = { _, pair -> "mp_${pair.first.id}" }) { idx, (song, plays) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(extra.surfaceElevated)
                            .clickable { onPlaySong(allMostPlayed, idx) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = extra.textMuted,
                            modifier = Modifier.width(26.dp)
                        )
                        ArtworkImage(
                            url = song.thumbnailUrl,
                            contentDescription = song.title,
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            iconSize = 20.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onBackground,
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
                        Text(
                            text = "${plays}×",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = extra.accent
                        )
                    }
                }
            } else {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(extra.surfaceContainerHigh)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No listening history yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Play a few tracks and your top songs & artists will show up here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.textMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatSummaryCard(
    value: String,
    label: String,
    accent: Boolean,
    modifier: Modifier = Modifier
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(if (accent) extra.accent else extra.surfaceContainerHigh)
            .padding(horizontal = 14.dp, vertical = 16.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = if (accent) extra.onAccent else cs.onBackground
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (accent) extra.onAccent.copy(alpha = 0.8f) else extra.textMuted
        )
    }
}
