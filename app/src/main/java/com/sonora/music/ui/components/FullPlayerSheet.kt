package com.sonora.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonora.music.domain.PlaybackRepeatMode
import com.sonora.music.domain.SleepTimerOption
import com.sonora.music.domain.Song
import com.sonora.music.domain.findActiveLyricIndex
import com.sonora.music.domain.formatDuration
import com.sonora.music.playback.EqPreset
import com.sonora.music.playback.EqSettings
import com.sonora.music.playback.PlayerUiState
import com.sonora.music.ui.LyricsUiState
import com.sonora.music.ui.theme.LocalSonoraColors
import kotlin.math.abs

private enum class PlayerPanelTab { NONE, LYRICS, EQ, AUDIO, QUEUE }

@Composable
fun FullPlayerOverlay(
    playerState: PlayerUiState,
    lyricsState: LyricsUiState,
    eqSettings: EqSettings,
    isLiked: Boolean,
    skipSilence: Boolean,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onMoreOptions: () -> Unit,
    onRetry: () -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onToggleSkipSilence: (Boolean) -> Unit,
    onToggleEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onEqBandChange: (Int, Float) -> Unit,
    onEqBassBoostChange: (Int) -> Unit,
    onResetEq: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = playerState.currentSong ?: return
    val extra = LocalSonoraColors.current
    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableStateOf(PlayerPanelTab.NONE) }
    var dragDownAccum by remember { mutableFloatStateOf(0f) }

    var artDragX by remember { mutableFloatStateOf(0f) }
    var swipeDirection by remember { mutableIntStateOf(1) }

    var isSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }
    val realProgress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val bufferedProgress = if (playerState.durationMs > 0L) {
        (playerState.bufferedPositionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sliderValue = if (isSeeking) seekFraction else realProgress
    val displayPosMs = if (isSeeking) (seekFraction * playerState.durationMs).toLong() else playerState.positionMs

    // 100% opaque ambient obsidian gradient (zero bleed-through from underlying screens)
    val topAmbient = extra.accent.copy(alpha = 0.30f).compositeOver(Color(0xFF0A0A10))
    val midAmbient = extra.accent.copy(alpha = 0.08f).compositeOver(Color(0xFF07070B))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to topAmbient,
                    0.46f to midAmbient,
                    1.0f to Color(0xFF040407)
                )
            )
            .pointerInput(activeTab) {
                if (activeTab == PlayerPanelTab.NONE) {
                    detectVerticalDragGestures(
                        onDragStart = { dragDownAccum = 0f },
                        onVerticalDrag = { _, delta -> if (delta > 0) dragDownAccum += delta },
                        onDragEnd = {
                            if (dragDownAccum > 120f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            }
                            dragDownAccum = 0f
                        }
                    )
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))

            // Minimal grab handle
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF3E3E4E))
            )

            Spacer(Modifier.height(12.dp))

            // Studio Top Bar with circular action buttons & source badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF181822))
                        .border(0.75.dp, Color(0xFF2B2B3A), CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Minimize", tint = Color(0xFFF5F5F7), modifier = Modifier.size(24.dp))
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        ),
                        color = Color(0xFFA0A2B4)
                    )
                    Spacer(Modifier.height(2.dp))
                    val subLabel = buildString {
                        append(playerState.queueSourceLabel)
                        playerState.activeSourceLabel?.takeIf { it.isNotBlank() }?.let {
                            append(" • ")
                            append(it)
                        }
                    }
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = if (playerState.activeSourceLabel != null) extra.accent else Color(0xFFD8D8E4),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF181822))
                        .border(0.75.dp, Color(0xFF2B2B3A), CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMoreOptions()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MoreHoriz, "More options", tint = Color(0xFFF5F5F7), modifier = Modifier.size(22.dp))
                }
            }

            // Center Stage (Artwork / Lyrics / EQ / Timer & Audio / Queue)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(120))
                    },
                    label = "playerTab"
                ) { tab ->
                    when (tab) {
                        PlayerPanelTab.NONE -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .pointerInput(song.id) {
                                            detectHorizontalDragGestures(
                                                onHorizontalDrag = { _, delta -> artDragX += delta },
                                                onDragEnd = {
                                                    when {
                                                        artDragX < -95f -> {
                                                            swipeDirection = 1
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSkipNext()
                                                        }
                                                        artDragX > 95f -> {
                                                            swipeDirection = -1
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSkipPrevious()
                                                        }
                                                    }
                                                    artDragX = 0f
                                                },
                                                onDragCancel = { artDragX = 0f }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    AnimatedContent(
                                        targetState = song,
                                        transitionSpec = {
                                            (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 2 * swipeDirection } + fadeIn(tween(180))) togetherWith
                                                (slideOutHorizontally(tween(170)) { -it / 2 * swipeDirection } + fadeOut(tween(130)))
                                        },
                                        label = "swipeCover"
                                    ) { target ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.94f)
                                                .aspectRatio(1f)
                                                .graphicsLayer {
                                                    translationX = artDragX * 0.55f
                                                    alpha = 1f - (abs(artDragX) / 560f).coerceIn(0f, 0.35f)
                                                }
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(Color(0xFF15151E))
                                                .border(1.dp, Color(0xFF2F2F3E), RoundedCornerShape(24.dp))
                                        ) {
                                            ArtworkImage(
                                                url = target.highResThumbnailUrl,
                                                contentDescription = target.title,
                                                modifier = Modifier.fillMaxSize(),
                                                shape = RoundedCornerShape(24.dp),
                                                iconSize = 72.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        PlayerPanelTab.LYRICS -> LyricsPanel(lyricsState, playerState.positionMs, onSeek)

                        PlayerPanelTab.EQ -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                item {
                                    EqualizerControlsContent(
                                        eqSettings = eqSettings,
                                        onToggleEnabled = onToggleEqEnabled,
                                        onSelectPreset = onSelectEqPreset,
                                        onBandChange = onEqBandChange,
                                        onBassBoostChange = onEqBassBoostChange,
                                        onReset = onResetEq,
                                        darkSurfaceOnly = true
                                    )
                                }
                            }
                        }

                        PlayerPanelTab.AUDIO -> AudioControlsPanel(
                            playerState.playbackSpeed,
                            playerState.sleepTimerOption,
                            playerState.sleepTimerRemainingSec,
                            skipSilence,
                            onSetSpeed,
                            onSetSleepTimer,
                            onToggleSkipSilence
                        )

                        PlayerPanelTab.QUEUE -> QueuePanel(
                            playerState.queue,
                            playerState.currentIndex,
                            playerState.isPlaying,
                            onSelectQueueIndex,
                            onMoveQueueItem,
                            onRemoveQueueItem,
                            onClearQueue
                        )
                    }
                }
            }

            // Sleek inline status / error pill (only visible when switching source or failed)
            playerState.errorMessage?.let { err ->
                val isRetrying = err.contains("Finding best stream", ignoreCase = true)
                val pillBg = if (isRetrying) {
                    extra.accent.copy(alpha = 0.16f).compositeOver(Color(0xFF14141C))
                } else {
                    Color(0xFF2B171B)
                }
                val pillBorder = if (isRetrying) extra.accent else Color(0xFF6B2D38)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(pillBg)
                        .border(0.8.dp, pillBorder, RoundedCornerShape(14.dp))
                        .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (isRetrying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = extra.accent
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = if (isRetrying) Color(0xFFF5F5F7) else Color(0xFFFFC6CC),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRetry, contentPadding = PaddingValues(horizontal = 10.dp)) {
                        Text("Retry", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(onClick = onSkipNext, contentPadding = PaddingValues(horizontal = 10.dp)) {
                        Text("Next", color = extra.accent, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Track Title, Artist & Like Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = song,
                    transitionSpec = {
                        (slideInHorizontally(tween(180)) { it / 5 * swipeDirection } + fadeIn(tween(160))) togetherWith
                            (slideOutHorizontally(tween(140)) { -it / 5 * swipeDirection } + fadeOut(tween(120)))
                    },
                    label = "playerTitle",
                    modifier = Modifier.weight(1f)
                ) { target ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = target.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                letterSpacing = (-0.4).sp
                            ),
                            color = Color(0xFFFFFFFF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = target.displayArtist,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFFA6A8BA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isLiked) extra.accent.copy(alpha = 0.22f).compositeOver(Color(0xFF15151E))
                            else Color(0xFF181822)
                        )
                        .border(0.8.dp, if (isLiked) extra.accent else Color(0xFF2B2B3A), CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleLike()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) extra.accent else Color(0xFFF5F5F7),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Sleek Custom Slim Seek Bar (replaces clunky M3 vertical-bar Slider)
            SonoraSeekBar(
                progress = sliderValue,
                bufferedProgress = bufferedProgress,
                activeColor = Color(0xFFFFFFFF),
                bufferedColor = Color(0xFF454558),
                trackColor = Color(0xFF242430),
                thumbColor = Color(0xFFFFFFFF),
                onValueChange = {
                    isSeeking = true
                    seekFraction = it
                },
                onValueChangeFinished = { frac ->
                    isSeeking = false
                    onSeek((frac * playerState.durationMs).toLong())
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatDuration(displayPosMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFFA0A2B4)
                )
                if (playerState.sleepTimerOption != SleepTimerOption.OFF) {
                    val timerText = if (playerState.sleepTimerOption == SleepTimerOption.END_OF_TRACK) {
                        "Timer • End of song"
                    } else {
                        "Timer • %d:%02d".format(playerState.sleepTimerRemainingSec / 60, playerState.sleepTimerRemainingSec % 60)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(extra.accent.copy(alpha = 0.18f).compositeOver(Color(0xFF14141C)))
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(timerText, style = MaterialTheme.typography.labelSmall, color = extra.accent)
                    }
                }
                Text(
                    text = formatDuration(playerState.durationMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFFA0A2B4)
                )
            }

            Spacer(Modifier.height(14.dp))

            // Balanced Sculptural Transport Deck
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleShuffle()
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        Icons.Rounded.Shuffle, "Shuffle",
                        tint = if (playerState.shuffleEnabled) extra.accent else Color(0xFF9C9EB0),
                        modifier = Modifier.size(23.dp)
                    )
                }
                IconButton(
                    onClick = {
                        swipeDirection = -1
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkipPrevious()
                    },
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(40.dp))
                }
                // Play / Pause sculptural disc
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFFFFF))
                        .border(3.dp, extra.accent.copy(alpha = 0.25f).compositeOver(Color(0xFF181822)), CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePlayPause()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (playerState.isBuffering && !playerState.isPlaying) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.6.dp, color = Color(0xFF0A0A0F))
                    } else {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = Color(0xFF0A0A0F),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        swipeDirection = 1
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkipNext()
                    },
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(40.dp))
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleRepeat()
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    val icon = if (playerState.repeatMode == PlaybackRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                    Icon(
                        icon, "Repeat",
                        tint = if (playerState.repeatMode != PlaybackRepeatMode.OFF) extra.accent else Color(0xFF9C9EB0),
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Modern Opaque Segmented Bottom Utility Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF14141C))
                    .border(0.8.dp, Color(0xFF282836), RoundedCornerShape(16.dp))
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PlayerTabChip(Icons.Outlined.Lyrics, "Lyrics", activeTab == PlayerPanelTab.LYRICS, Modifier.weight(1f)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTab = if (activeTab == PlayerPanelTab.LYRICS) PlayerPanelTab.NONE else PlayerPanelTab.LYRICS
                }
                PlayerTabChip(
                    Icons.Rounded.Equalizer,
                    "EQ",
                    activeTab == PlayerPanelTab.EQ,
                    Modifier.weight(1f),
                    badgeDot = eqSettings.enabled
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTab = if (activeTab == PlayerPanelTab.EQ) PlayerPanelTab.NONE else PlayerPanelTab.EQ
                }
                PlayerTabChip(
                    Icons.Outlined.Timer,
                    "Timer",
                    activeTab == PlayerPanelTab.AUDIO,
                    Modifier.weight(1f),
                    badgeDot = playerState.sleepTimerOption != SleepTimerOption.OFF || abs(playerState.playbackSpeed - 1f) > 0.05f
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTab = if (activeTab == PlayerPanelTab.AUDIO) PlayerPanelTab.NONE else PlayerPanelTab.AUDIO
                }
                PlayerTabChip(Icons.AutoMirrored.Outlined.QueueMusic, "Queue", activeTab == PlayerPanelTab.QUEUE, Modifier.weight(1f)) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTab = if (activeTab == PlayerPanelTab.QUEUE) PlayerPanelTab.NONE else PlayerPanelTab.QUEUE
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun PlayerTabChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    badgeDot: Boolean = false,
    onClick: () -> Unit
) {
    val extra = LocalSonoraColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) Color(0xFF282838) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box {
            Icon(
                icon,
                label,
                tint = if (selected) extra.accent else Color(0xFFB4B6C8),
                modifier = Modifier.size(17.dp)
            )
            if (badgeDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(extra.accent)
                )
            }
        }
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) Color.White else Color(0xFFB4B6C8),
            maxLines = 1
        )
    }
}

@Composable
private fun LyricsPanel(
    lyricsState: LyricsUiState,
    positionMs: Long,
    onSeek: (Long) -> Unit
) {
    val extra = LocalSonoraColors.current
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current

    when {
        lyricsState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = extra.accent, strokeWidth = 2.5.dp)
        }
        lyricsState.result.isInstrumental -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.GraphicEq, null, tint = extra.accent, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(10.dp))
                Text("Instrumental track", style = MaterialTheme.typography.titleLarge, color = Color(0xFFE5E5EF))
            }
        }
        lyricsState.result.hasSynced -> {
            val lines = lyricsState.result.syncedLines
            val activeIndex = findActiveLyricIndex(lines, positionMs)

            LaunchedEffect(activeIndex) {
                if (activeIndex >= 0) {
                    listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                }
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(vertical = 36.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(lines) { index, line ->
                    val isActive = index == activeIndex
                    Text(
                        text = line.text.ifBlank { "♪" },
                        style = if (isActive) {
                            MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 23.sp)
                        } else {
                            MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium)
                        },
                        color = if (isActive) Color.White else Color(0xFF6E7082),
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeek(line.timeMs)
                            }
                            .padding(vertical = 2.dp)
                    )
                }
            }
        }
        !lyricsState.result.plainLyrics.isNullOrBlank() -> {
            LazyColumn(contentPadding = PaddingValues(vertical = 20.dp), modifier = Modifier.fillMaxSize()) {
                item {
                    Text(
                        text = lyricsState.result.plainLyrics,
                        style = MaterialTheme.typography.titleLarge.copy(lineHeight = 30.sp),
                        color = Color(0xFFE4E4EE)
                    )
                }
            }
        }
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Lyrics, null, tint = Color(0xFF6E7082), modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(10.dp))
                Text("No lyrics found", style = MaterialTheme.typography.titleMedium, color = Color(0xFFC4C6D6))
                Spacer(Modifier.height(4.dp))
                Text("Lyrics appear automatically when available", style = MaterialTheme.typography.bodySmall, color = Color(0xFF8C8EA0))
            }
        }
    }
}

@Composable
private fun QueuePanel(
    queue: List<Song>,
    currentIndex: Int,
    isPlaying: Boolean,
    onSelect: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit
) {
    val extra = LocalSonoraColors.current
    val haptic = LocalHapticFeedback.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Up Next", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text("${queue.size} ${if (queue.size == 1) "track" else "tracks"} in queue", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9EA0B2))
            }
            if (queue.size > 1) {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClear()
                    }
                ) {
                    Icon(Icons.Rounded.DeleteSweep, null, tint = extra.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear", color = extra.accent)
                }
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            itemsIndexed(queue, key = { idx, s -> "${s.id}_$idx" }) { index, song ->
                val isCurrent = index == currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isCurrent) extra.accent.copy(alpha = 0.2f).compositeOver(Color(0xFF14141C))
                            else Color(0xFF101016)
                        )
                        .border(
                            0.6.dp,
                            if (isCurrent) extra.accent else Color(0xFF1E1E28),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(index)
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(44.dp)) {
                        ArtworkImage(song.thumbnailUrl, song.title, Modifier.fillMaxSize(), RoundedCornerShape(9.dp), 18.dp)
                        if (isCurrent) {
                            Box(
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(9.dp)).background(Color.Black.copy(alpha = 0.58f)),
                                contentAlignment = Alignment.Center
                            ) {
                                EqualizerBars(color = extra.accent, isPlaying = isPlaying)
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(song.title, style = MaterialTheme.typography.titleMedium, color = if (isCurrent) extra.accent else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.displayArtist, style = MaterialTheme.typography.bodySmall, color = Color(0xFF9EA0B2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!isCurrent) {
                        if (index > 0) {
                            IconButton(onClick = { onMove(index, index - 1) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.ArrowUpward, "Move up", tint = Color(0xFF9EA0B2), modifier = Modifier.size(16.dp))
                            }
                        }
                        if (index < queue.lastIndex) {
                            IconButton(onClick = { onMove(index, index + 1) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.ArrowDownward, "Move down", tint = Color(0xFF9EA0B2), modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(onClick = { onRemove(index) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Close, "Remove", tint = Color(0xFF9EA0B2), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioControlsPanel(
    currentSpeed: Float,
    sleepTimerOption: SleepTimerOption,
    sleepTimerRemainingSec: Int,
    skipSilence: Boolean,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onToggleSkipSilence: (Boolean) -> Unit
) {
    val extra = LocalSonoraColors.current
    val haptic = LocalHapticFeedback.current
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        // Playback Speed Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF15151C))
                    .border(0.8.dp, Color(0xFF282834), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Speed, null, tint = extra.accent, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Playback Speed", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("Current: ${currentSpeed}x", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9EA0B2))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    speeds.forEach { sp ->
                        val selected = abs(currentSpeed - sp) < 0.05f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (selected) Color.White else Color(0xFF20202C))
                                .border(0.75.dp, if (selected) Color.White else Color(0xFF303040), CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetSpeed(sp)
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${sp}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color(0xFF0A0A0F) else Color.White,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Sleep Timer Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF15151C))
                    .border(0.8.dp, Color(0xFF282834), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Timer, null, tint = extra.accent, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Sleep Timer", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("Automatically pause music so you can drift off", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9EA0B2))
                    }
                }
                SleepTimerOption.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { opt ->
                            val selected = sleepTimerOption == opt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        if (selected) extra.accent.copy(alpha = 0.22f).compositeOver(Color(0xFF1A1A24))
                                        else Color(0xFF20202C)
                                    )
                                    .border(0.8.dp, if (selected) extra.accent else Color(0xFF303040), RoundedCornerShape(11.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSetSleepTimer(opt)
                                    }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (selected && opt.durationMinutes != null && opt.durationMinutes > 0 && sleepTimerRemainingSec > 0) {
                                        "%d:%02d left".format(sleepTimerRemainingSec / 60, sleepTimerRemainingSec % 60)
                                    } else opt.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) extra.accent else Color.White
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Skip Silence Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF15151C))
                    .border(0.8.dp, Color(0xFF282834), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Skip Silence", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("Trim quiet pauses between notes and tracks", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9EA0B2))
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = skipSilence,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleSkipSilence(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = extra.accent,
                        checkedThumbColor = Color(0xFF0A0A0E),
                        uncheckedTrackColor = Color(0xFF2C2C3A),
                        uncheckedThumbColor = Color(0xFF9EA0B2)
                    )
                )
            }
        }
    }
}
