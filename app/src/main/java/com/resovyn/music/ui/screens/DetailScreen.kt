package com.resovyn.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.resovyn.music.domain.DetailType
import com.resovyn.music.domain.Song
import com.resovyn.music.ui.DetailUiState
import com.resovyn.music.ui.components.ArtworkImage
import com.resovyn.music.ui.components.EmptyStateView
import com.resovyn.music.ui.components.ErrorStateView
import com.resovyn.music.ui.components.SectionHeader
import com.resovyn.music.ui.components.SongRow
import com.resovyn.music.ui.components.waterDropBounce
import com.resovyn.music.ui.theme.LocalResovynColors

@Composable
fun DetailScreen(
    detailState: DetailUiState,
    currentSongId: String?,
    isPlaying: Boolean,
    downloadedIds: Set<String>,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlayAll: (List<Song>, Int, String, Boolean) -> Unit,
    onSongMore: (Song) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onEditPlaylist: (String, String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    var confirmDeleteTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    confirmDeleteTarget?.let { (plId, plTitle) ->
        AlertDialog(
            onDismissRequest = { confirmDeleteTarget = null },
            title = { Text("Delete playlist?") },
            text = { Text("Remove \"$plTitle\" from your library? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteTarget = null
                    onDeletePlaylist(plId)
                }) {
                    Text("Delete", color = cs.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        when {
            detailState.isLoading -> {
                Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = cs.onBackground)
                    }
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = extra.accent, strokeWidth = 2.5.dp)
                }
            }
            detailState.error != null && detailState.data == null -> {
                Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = cs.onBackground)
                    }
                }
                ErrorStateView(message = detailState.error, onRetry = onRetry)
            }
            detailState.data != null -> {
                val data = detailState.data
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cs.background)
                                .padding(horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(onClick = onBack) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = cs.onBackground)
                                }
                                if (data.isUserCreated) {
                                    Row {
                                        IconButton(onClick = { onEditPlaylist(data.id, data.title, data.description.orEmpty()) }) {
                                            Icon(Icons.Rounded.Edit, "Rename playlist", tint = cs.onBackground)
                                        }
                                        IconButton(onClick = { confirmDeleteTarget = data.id to data.title }) {
                                            Icon(Icons.Rounded.DeleteOutline, "Delete playlist", tint = cs.error)
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                            ArtworkImage(
                                url = data.thumbnailUrl,
                                contentDescription = data.title,
                                modifier = Modifier.size(192.dp),
                                shape = if (data.type == DetailType.ARTIST) CircleShape else RoundedCornerShape(14.dp),
                                iconSize = 54.dp,
                                isArtist = data.type == DetailType.ARTIST
                            )

                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = data.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = cs.onBackground,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (data.subtitle.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = data.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extra.textMuted,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                            data.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.textMuted,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }

                            if (data.songs.isNotEmpty()) {
                                Spacer(Modifier.height(20.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .background(extra.accent)
                                            .waterDropBounce(pressedScale = 0.93f, rippleColor = cs.onPrimary) {
                                                onPlayAll(data.songs, 0, data.title, false)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.PlayArrow, null, tint = cs.onPrimary, modifier = Modifier.size(22.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Play", color = cs.onPrimary, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .background(extra.surfaceElevated)
                                            .waterDropBounce(pressedScale = 0.93f, rippleColor = extra.accent) {
                                                onPlayAll(data.songs, 0, data.title, true)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Shuffle, null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Shuffle", color = cs.onBackground, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                        }
                    }

                    if (data.songs.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.MusicNote,
                                title = "No songs here yet",
                                subtitle = when (data.type) {
                                    DetailType.LIKED -> "Tap the heart icon on any track to save it here."
                                    DetailType.DOWNLOADS -> "Download songs from the options menu for offline listening."
                                    else -> "Add tracks from Search or Home to get started."
                                }
                            )
                        }
                    } else {
                        itemsIndexed(data.songs, key = { idx, s -> "${s.id}_$idx" }) { idx, song ->
                            Column {
                                SongRow(
                                    song = song,
                                    indexNumber = if (data.type == DetailType.ALBUM) idx + 1 else null,
                                    isCurrent = song.id == currentSongId,
                                    isPlaying = isPlaying,
                                    isDownloaded = song.id in downloadedIds,
                                    onClick = { onPlayAll(data.songs, idx, data.title, false) },
                                    onMoreClick = { onSongMore(song) }
                                )
                                if (idx < data.songs.lastIndex) {
                                    HorizontalDivider(
                                        color = extra.hairline,
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(
                                            start = if (data.type == DetailType.ALBUM) 44.dp else 80.dp,
                                            end = 16.dp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (data.relatedAlbums.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(24.dp))
                            SectionHeader(title = "Albums & Releases")
                            Spacer(Modifier.height(12.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(data.relatedAlbums, key = { it.browseId }) { album ->
                                    Column(
                                        modifier = Modifier
                                            .width(150.dp)
                                            .clickable { onOpenAlbum(album.browseId) }
                                    ) {
                                        ArtworkImage(
                                            url = album.thumbnailUrl,
                                            contentDescription = album.title,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        Spacer(Modifier.height(7.dp))
                                        Text(
                                            album.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = cs.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        album.year?.let {
                                            Text(it, style = MaterialTheme.typography.bodySmall, color = extra.textMuted, maxLines = 1)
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
