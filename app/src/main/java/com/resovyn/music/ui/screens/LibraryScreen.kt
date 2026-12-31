package com.resovyn.music.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.resovyn.music.data.db.PlaylistWithCount
import com.resovyn.music.domain.Song
import com.resovyn.music.ui.components.ArtworkImage
import com.resovyn.music.ui.components.EmptyStateView
import com.resovyn.music.ui.components.SectionHeader
import com.resovyn.music.ui.components.SongRow
import com.resovyn.music.ui.components.m3Clickable
import com.resovyn.music.ui.components.waterDropBounce
import com.resovyn.music.ui.theme.LocalResovynColors

private enum class LibraryTab(val label: String) {
    OVERVIEW("Library"),
    PLAYLISTS("Playlists"),
    LOCAL("On Device"),
    HISTORY("History")
}

/**
 * Effortless Library with YouTube Music & Spotify Lists support.
 */
@Composable
fun LibraryScreen(
    likedCount: Int,
    downloadCount: Int,
    playlists: List<PlaylistWithCount>,
    localSongs: List<Song>,
    recentlyPlayed: List<Song>,
    currentSongId: String?,
    isPlaying: Boolean,
    downloadedIds: Set<String>,
    isImportingSpotify: Boolean,
    bottomPadding: PaddingValues,
    onCreatePlaylist: () -> Unit,
    onImportSpotify: () -> Unit,
    onOpenLiked: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onScanLocal: () -> Unit,
    onPlaySong: (Song, List<Song>, String) -> Unit,
    onSongMore: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableStateOf(LibraryTab.OVERVIEW) }

    val spotifyPlaylists = remember(playlists) { playlists.filter { it.id.startsWith("spotify_") } }

    BackHandler(enabled = activeTab != LibraryTab.OVERVIEW) {
        activeTab = LibraryTab.OVERVIEW
    }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) onScanLocal()
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) onScanLocal()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        )
    ) {
        // Header (shows Back arrow when drilled into a sub-tab)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (activeTab == LibraryTab.OVERVIEW) 16.dp else 6.dp,
                        end = 12.dp,
                        bottom = 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activeTab != LibraryTab.OVERVIEW) {
                        IconButton(onClick = { activeTab = LibraryTab.OVERVIEW }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = cs.onBackground)
                        }
                    }
                    Text(
                        text = activeTab.label,
                        style = MaterialTheme.typography.displaySmall,
                        color = cs.onBackground
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(extra.surfaceContainerHigh)
                            .clickable(enabled = !isImportingSpotify, onClick = onImportSpotify)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isImportingSpotify) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = extra.accent
                            )
                        } else {
                            Icon(Icons.Rounded.CloudDownload, null, tint = extra.accent, modifier = Modifier.size(17.dp))
                        }
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Spotify",
                            color = cs.onBackground,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(extra.accent.copy(alpha = 0.16f))
                            .waterDropBounce(pressedScale = 0.90f, rippleColor = extra.accent) {
                                onCreatePlaylist()
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = extra.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New", color = extra.accent, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }
        }

        when (activeTab) {
            LibraryTab.OVERVIEW -> {
                // Classic ultra-clear menu list
                item {
                    LibraryMenuRow(
                        icon = Icons.Rounded.Favorite,
                        iconTint = extra.accent,
                        title = "Liked Songs",
                        countText = likedCount.toString(),
                        onClick = onOpenLiked
                    )
                    HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 60.dp))
                    LibraryMenuRow(
                        icon = Icons.Rounded.CloudDownload,
                        iconTint = extra.accent,
                        title = "Spotify Lists",
                        countText = if (spotifyPlaylists.isEmpty()) "Import" else spotifyPlaylists.size.toString(),
                        onClick = onImportSpotify
                    )
                    HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 60.dp))
                    LibraryMenuRow(
                        icon = Icons.Rounded.DownloadDone,
                        iconTint = extra.accent,
                        title = "Downloads",
                        countText = downloadCount.toString(),
                        onClick = onOpenDownloads
                    )
                    HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 60.dp))
                    LibraryMenuRow(
                        icon = Icons.Rounded.FolderOpen,
                        iconTint = extra.accent,
                        title = "On Device",
                        countText = if (hasAudioPermission) localSongs.size.toString() else "Allow",
                        onClick = { activeTab = LibraryTab.LOCAL }
                    )
                    HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 60.dp))
                    LibraryMenuRow(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        iconTint = extra.accent,
                        title = "Playlists",
                        countText = playlists.size.toString(),
                        onClick = { activeTab = LibraryTab.PLAYLISTS }
                    )
                    HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 60.dp))
                    LibraryMenuRow(
                        icon = Icons.Rounded.History,
                        iconTint = extra.accent,
                        title = "Listening History",
                        countText = recentlyPlayed.size.toString(),
                        onClick = { activeTab = LibraryTab.HISTORY }
                    )
                }

                // Your Playlists Preview (includes imported Spotify lists)
                if (playlists.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Your Playlists & Spotify Lists",
                            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
                        )
                    }
                    items(playlists, key = { it.id }) { pl ->
                        PlaylistListRow(playlist = pl, onClick = { onOpenPlaylist(pl.id) })
                    }
                }

                // Recently Played Preview
                if (recentlyPlayed.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Recently Played",
                            modifier = Modifier.padding(top = 24.dp, bottom = 6.dp)
                        )
                    }
                    items(recentlyPlayed.take(6), key = { "lib_recent_${it.id}" }) { song ->
                        SongRow(
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isPlaying = isPlaying,
                            isDownloaded = song.id in downloadedIds,
                            onClick = { onPlaySong(song, recentlyPlayed, "Recently Played") },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }
            }

            LibraryTab.PLAYLISTS -> {
                if (playlists.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            title = "No playlists yet",
                            subtitle = "Create a playlist to save and group your favorite tracks.",
                            actionLabel = "New playlist",
                            onAction = onCreatePlaylist
                        )
                    }
                } else {
                    items(playlists, key = { it.id }) { pl ->
                        PlaylistListRow(playlist = pl, onClick = { onOpenPlaylist(pl.id) })
                    }
                }
            }

            LibraryTab.LOCAL -> {
                if (!hasAudioPermission) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.FolderOpen,
                            title = "Play local music",
                            subtitle = "Allow audio permission to see MP3, FLAC, and M4A files saved on your phone.",
                            actionLabel = "Grant permission",
                            onAction = { permissionLauncher.launch(audioPermission) }
                        )
                    }
                } else if (localSongs.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.LibraryMusic,
                            title = "No local tracks found",
                            subtitle = "Songs stored on your device will appear here.",
                            actionLabel = "Rescan",
                            onAction = onScanLocal
                        )
                    }
                } else {
                    items(localSongs, key = { it.id }) { song ->
                        SongRow(
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isPlaying = isPlaying,
                            onClick = { onPlaySong(song, localSongs, "On Device") },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }
            }

            LibraryTab.HISTORY -> {
                if (recentlyPlayed.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.History,
                            title = "No history yet",
                            subtitle = "Tracks you play will show up here automatically."
                        )
                    }
                } else {
                    items(recentlyPlayed, key = { "hist_${it.id}" }) { song ->
                        SongRow(
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isPlaying = isPlaying,
                            isDownloaded = song.id in downloadedIds,
                            onClick = { onPlaySong(song, recentlyPlayed, "History") },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun LibraryMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    countText: String,
    onClick: () -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .m3Clickable(pressedScale = 0.98f) { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = cs.onBackground,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = countText,
            style = MaterialTheme.typography.bodyMedium,
            color = extra.textMuted
        )
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.ChevronRight, null, tint = extra.textMuted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PlaylistListRow(
    playlist: PlaylistWithCount,
    onClick: () -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .m3Clickable(pressedScale = 0.98f) { onClick() }
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkImage(
                url = playlist.thumbnailUrl,
                contentDescription = playlist.name,
                modifier = Modifier.size(50.dp),
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (playlist.id.startsWith("spotify_")) append("Spotify · ")
                        append("${playlist.songCount} ${if (playlist.songCount == 1) "song" else "songs"}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (playlist.id.startsWith("spotify_")) extra.accent else extra.textMuted
                )
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = extra.textMuted, modifier = Modifier.size(20.dp))
        }
        HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 78.dp))
    }
}
