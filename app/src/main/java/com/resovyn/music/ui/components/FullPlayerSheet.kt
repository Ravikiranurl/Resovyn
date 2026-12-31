package com.resovyn.music.ui.components

import android.content.Intent
import android.view.TextureView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resovyn.music.domain.PlaybackRepeatMode
import com.resovyn.music.domain.SleepTimerOption
import com.resovyn.music.domain.findActiveLyricIndex
import com.resovyn.music.domain.formatDuration
import com.resovyn.music.playback.EqPreset
import com.resovyn.music.playback.EqSettings
import com.resovyn.music.playback.PlaybackPositionState
import com.resovyn.music.playback.PlayerUiState
import com.resovyn.music.playback.ResovynPlayerHolder
import com.resovyn.music.playback.VideoPlaybackStatus
import com.resovyn.music.ui.LyricsUiState
import com.resovyn.music.ui.theme.LocalResovynColors
import kotlinx.coroutines.flow.StateFlow

private enum class PlayerPanelTab { NONE, LYRICS, SLEEP, QUEUE }

/**
 * Material 3 Expressive Full Player matching reference Screenshots 3 & 4:
 * - Dynamic tonal dark background adapted from playing artwork (warm cocoa/peach OR cool slate/teal!)
 * - Top bar with circular collapse button + connected [Audio | Video] segmented pill toggle
 * - Square rounded artwork in Audio mode, 16:9 live video canvas + fullscreen toggle in Video mode
 * - Title/Artist + connected [Share | Like] rounded button pair
 * - Thick rounded bar seek slider with vertical pill thumb & endpoint dot (isolated positionFlow!)
 * - Hero transport row: circular Prev + wide accent Play/Pause pill with label + circular Next
 * - Bottom connected utility group: Queue, Sleep Timer, Shuffle, Lyrics, Repeat + overflow circle
 */
@Composable
fun FullPlayerOverlay(
    playerState: PlayerUiState,
    positionFlow: StateFlow<PlaybackPositionState>,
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
    onSetVideoMode: (Boolean) -> Unit,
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
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf(PlayerPanelTab.NONE) }
    var isVideoFullscreen by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .pointerInput(activeTab) {
                if (activeTab == PlayerPanelTab.NONE) {
                    var dragDown = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragDown = 0f },
                        onVerticalDrag = { _, delta -> if (delta > 0f) dragDown += delta },
                        onDragEnd = {
                            if (dragDown > 120f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            }
                            dragDown = 0f
                        },
                        onDragCancel = { dragDown = 0f }
                    )
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTabletWide = maxWidth >= 700.dp
        val contentPadH = if (isTabletWide) 48.dp else 20.dp

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = if (isTabletWide) 960.dp else 600.dp)
                .fillMaxWidth()
                .padding(horizontal = contentPadH),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))

            // Top Bar: Collapse button + Connected [Audio | Video] Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(extra.surfaceContainerHigh)
                        .m3Clickable(pressedScale = 0.88f) { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize",
                        tint = cs.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    // Connected M3 Expressive segmented toggle with animated color & spring press
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val audioSelected = !playerState.isVideoMode
                        val audioBg by animateColorAsState(
                            targetValue = if (audioSelected) extra.accent else extra.surfaceContainerHigh,
                            animationSpec = ResovynMotion.effectsDefault(),
                            label = "audioToggleBg"
                        )
                        val audioTint by animateColorAsState(
                            targetValue = if (audioSelected) extra.onAccent else cs.onBackground,
                            animationSpec = ResovynMotion.effectsDefault(),
                            label = "audioToggleTint"
                        )
                        val videoBg by animateColorAsState(
                            targetValue = if (!audioSelected) extra.accent else extra.surfaceContainerHigh,
                            animationSpec = ResovynMotion.effectsDefault(),
                            label = "videoToggleBg"
                        )
                        val videoTint by animateColorAsState(
                            targetValue = if (!audioSelected) extra.onAccent else cs.onBackground,
                            animationSpec = ResovynMotion.effectsDefault(),
                            label = "videoToggleTint"
                        )
                        Box(
                            modifier = Modifier
                                .width(54.dp)
                                .height(38.dp)
                                .clip(RoundedCornerShape(topStart = 19.dp, bottomStart = 19.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                                .background(audioBg)
                                .m3Clickable(pressedScale = 0.90f) { onSetVideoMode(false) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Headphones,
                                contentDescription = "Audio mode",
                                tint = audioTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(54.dp)
                                .height(38.dp)
                                .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 19.dp, bottomEnd = 19.dp))
                                .background(videoBg)
                                .m3Clickable(pressedScale = 0.90f) { onSetVideoMode(true) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SmartDisplay,
                                contentDescription = "Video mode",
                                tint = videoTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Symmetrical spacer to keep toggle perfectly centered
                Spacer(Modifier.size(40.dp))
            }

            // Center Stage: Animated fade-through between Artwork / Video / Lyrics / Sleep / Queue
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                val stageKey = if (activeTab == PlayerPanelTab.NONE) {
                    if (playerState.isVideoMode && !song.isLocal) "VIDEO" else "AUDIO"
                } else {
                    activeTab.name
                }
                AnimatedContent(
                    targetState = stageKey,
                    transitionSpec = { ResovynMotion.fadeThrough() },
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                    label = "playerStage"
                ) { stage ->
                    when (stage) {
                        "VIDEO" -> {
                            VideoStageCard(
                                thumbnailUrl = song.highResThumbnailUrl,
                                title = song.title,
                                isPlaying = playerState.isPlaying,
                                isFullscreen = isVideoFullscreen,
                                onTogglePlayPause = onTogglePlayPause,
                                onToggleFullscreen = { isVideoFullscreen = !isVideoFullscreen }
                            )
                        }
                        "AUDIO" -> {
                            val artworkScale by animateFloatAsState(
                                targetValue = if (playerState.isPlaying) 1f else 0.92f,
                                animationSpec = ResovynMotion.spatialDefault(),
                                label = "artworkBreathingScale"
                            )
                            AnimatedContent(
                                targetState = song.id to song.highResThumbnailUrl,
                                transitionSpec = {
                                    (fadeIn(tween(260, easing = ResovynMotion.EmphasizedDecelerate)) +
                                        scaleIn(initialScale = 0.92f, animationSpec = ResovynMotion.spatialDefault()))
                                        .togetherWith(
                                            fadeOut(tween(140, easing = ResovynMotion.EmphasizedAccelerate)) +
                                                scaleOut(targetScale = 0.94f, animationSpec = tween(140))
                                        )
                                },
                                label = "playerArtwork"
                            ) { (_, artUrl) ->
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ArtworkImage(
                                        url = artUrl,
                                        contentDescription = song.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .graphicsLayer {
                                                scaleX = artworkScale
                                                scaleY = artworkScale
                                            },
                                        shape = RoundedCornerShape(22.dp),
                                        iconSize = 64.dp
                                    )
                                }
                            }
                        }
                        PlayerPanelTab.LYRICS.name -> {
                            LyricsPanelView(
                                lyricsState = lyricsState,
                                positionFlow = positionFlow,
                                onSeek = onSeek
                            )
                        }
                        PlayerPanelTab.QUEUE.name -> {
                            QueuePanelView(
                                playerState = playerState,
                                onSelectQueueIndex = onSelectQueueIndex,
                                onMoveQueueItem = onMoveQueueItem,
                                onRemoveQueueItem = onRemoveQueueItem,
                                onClearQueue = onClearQueue
                            )
                        }
                        PlayerPanelTab.SLEEP.name -> {
                            SleepAndAudioPanel(
                                playerState = playerState,
                                skipSilence = skipSilence,
                                onSetSpeed = onSetSpeed,
                                onSetSleepTimer = onSetSleepTimer,
                                onToggleSkipSilence = onToggleSkipSilence
                            )
                        }
                    }
                }
            }

            // Title / Artist + Connected [Share | Like] Pill Group
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedContent(
                    targetState = Triple(song.id, song.title, song.displayArtist),
                    transitionSpec = { ResovynMotion.trackTextTransition() },
                    modifier = Modifier.weight(1f),
                    label = "fullPlayerTrackText"
                ) { (_, title, artist) ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp
                            ),
                            color = cs.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = artist,
                            style = MaterialTheme.typography.bodyLarge,
                            color = extra.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Connected pill buttons: Share + Like with pop burst
                val likeBg by animateColorAsState(
                    targetValue = if (isLiked) extra.accent else extra.surfaceContainerHigh,
                    animationSpec = ResovynMotion.effectsDefault(),
                    label = "likeBg"
                )
                val likeTint by animateColorAsState(
                    targetValue = if (isLiked) extra.onAccent else cs.onBackground,
                    animationSpec = ResovynMotion.effectsDefault(),
                    label = "likeTint"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 44.dp)
                            .clip(RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                            .background(extra.surfaceContainerHigh)
                            .m3Clickable(pressedScale = 0.88f) {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Listen to \"${song.title}\" by ${song.displayArtist} — https://music.youtube.com/watch?v=${song.id}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share song"))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share",
                            tint = cs.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 44.dp)
                            .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 22.dp, bottomEnd = 22.dp))
                            .background(likeBg)
                            .waterDropBurst(triggerKey = isLiked, popScale = 1.2f)
                            .m3Clickable(pressedScale = 0.88f) { onToggleLike() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike" else "Like",
                            tint = likeTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (playerState.errorMessage != null) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = playerState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.error,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(onClick = onRetry) {
                        Text("Retry", color = extra.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Isolated Seek Bar Section (updates every 500ms without recomposing parent!)
            ExpressiveSeekSection(
                positionFlow = positionFlow,
                onSeek = onSeek
            )

            Spacer(Modifier.height(18.dp))

            // Hero Transport Row: Circular Prev | Morphing Accent "Play / Pause" Pill | Circular Next
            val playPillCorner by animateDpAsState(
                targetValue = if (playerState.isPlaying) 18.dp else 34.dp,
                animationSpec = ResovynMotion.spatialDefault(),
                label = "playPillCorner"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(extra.surfaceContainerHigh)
                        .m3Clickable(pressedScale = 0.88f) { onSkipPrevious() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = cs.onBackground,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(68.dp)
                        .clip(RoundedCornerShape(playPillCorner))
                        .background(extra.accent)
                        .m3Clickable(pressedScale = 0.94f) { onTogglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = (playerState.isBuffering && !playerState.isPlaying) to playerState.isPlaying,
                        transitionSpec = {
                            (fadeIn(tween(180, easing = ResovynMotion.EmphasizedDecelerate)) +
                                scaleIn(initialScale = 0.86f, animationSpec = ResovynMotion.spatialFast()))
                                .togetherWith(
                                    fadeOut(tween(100, easing = ResovynMotion.EmphasizedAccelerate)) +
                                        scaleOut(targetScale = 0.86f, animationSpec = tween(100))
                                )
                        },
                        label = "playPauseContent"
                    ) { (loading, playing) ->
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 2.6.dp,
                                color = extra.onAccent
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playing) "Pause" else "Play",
                                    tint = extra.onAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = if (playing) "Pause" else "Play",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = extra.onAccent
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(extra.surfaceContainerHigh)
                        .m3Clickable(pressedScale = 0.88f) { onSkipNext() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = cs.onBackground,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Bottom Connected Utility Bar + Overflow Circle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UtilityBarButton(
                        icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        contentDescription = "Queue",
                        active = activeTab == PlayerPanelTab.QUEUE,
                        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                        onClick = { activeTab = if (activeTab == PlayerPanelTab.QUEUE) PlayerPanelTab.NONE else PlayerPanelTab.QUEUE },
                        modifier = Modifier.weight(1f)
                    )
                    UtilityBarButton(
                        icon = Icons.Outlined.Nightlight,
                        contentDescription = "Sleep timer & speed",
                        active = activeTab == PlayerPanelTab.SLEEP || playerState.sleepTimerOption != SleepTimerOption.OFF,
                        shape = RoundedCornerShape(6.dp),
                        onClick = { activeTab = if (activeTab == PlayerPanelTab.SLEEP) PlayerPanelTab.NONE else PlayerPanelTab.SLEEP },
                        modifier = Modifier.weight(1f)
                    )
                    UtilityBarButton(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        active = playerState.shuffleEnabled,
                        shape = RoundedCornerShape(6.dp),
                        onClick = onToggleShuffle,
                        modifier = Modifier.weight(1f)
                    )
                    UtilityBarButton(
                        icon = Icons.Outlined.Lyrics,
                        contentDescription = "Lyrics",
                        active = activeTab == PlayerPanelTab.LYRICS,
                        shape = RoundedCornerShape(6.dp),
                        onClick = { activeTab = if (activeTab == PlayerPanelTab.LYRICS) PlayerPanelTab.NONE else PlayerPanelTab.LYRICS },
                        modifier = Modifier.weight(1f)
                    )
                    UtilityBarButton(
                        icon = if (playerState.repeatMode == PlaybackRepeatMode.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        },
                        contentDescription = "Repeat",
                        active = playerState.repeatMode != PlaybackRepeatMode.OFF,
                        shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp),
                        onClick = onCycleRepeat,
                        modifier = Modifier.weight(1f)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(extra.surfaceContainerHigh)
                        .m3Clickable(pressedScale = 0.88f) { onMoreOptions() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More options",
                        tint = cs.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveSeekSection(
    positionFlow: StateFlow<PlaybackPositionState>,
    onSeek: (Long) -> Unit
) {
    val pos by positionFlow.collectAsStateWithLifecycle()
    val extra = LocalResovynColors.current
    var isSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }

    val realProgress = if (pos.durationMs > 0L) {
        (pos.positionMs.toFloat() / pos.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val smoothProgress by animateFloatAsState(
        targetValue = realProgress,
        animationSpec = tween(durationMillis = 380, easing = ResovynMotion.StandardDecelerate),
        label = "seekSmoothProgress"
    )
    val bufferedProgress = if (pos.durationMs > 0L) {
        (pos.bufferedPositionMs.toFloat() / pos.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sliderValue = if (isSeeking) seekFraction else smoothProgress
    val displayPosMs = if (isSeeking) (seekFraction * pos.durationMs).toLong() else pos.positionMs

    Column(modifier = Modifier.fillMaxWidth()) {
        ResovynSeekBar(
            progress = sliderValue,
            bufferedProgress = bufferedProgress,
            enabled = pos.durationMs > 0L,
            activeColor = extra.accent,
            bufferedColor = extra.tonalPill,
            trackColor = extra.surfaceContainerHigh,
            thumbColor = extra.accent,
            onValueChange = { frac ->
                isSeeking = true
                seekFraction = frac
            },
            onValueChangeFinished = { frac ->
                isSeeking = false
                if (pos.durationMs > 0L) {
                    onSeek((frac * pos.durationMs).toLong())
                }
            }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(displayPosMs),
                style = MaterialTheme.typography.labelMedium,
                color = extra.textMuted
            )
            Text(
                text = formatDuration(pos.durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = extra.textMuted
            )
        }
    }
}

@Composable
private fun UtilityBarButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (active) extra.accent else extra.surfaceContainerHigh,
        animationSpec = ResovynMotion.effectsDefault(),
        label = "utilityBg"
    )
    val tint by animateColorAsState(
        targetValue = if (active) extra.onAccent else cs.onBackground,
        animationSpec = ResovynMotion.effectsDefault(),
        label = "utilityTint"
    )
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(bg)
            .m3Clickable(pressedScale = 0.89f) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun VideoStageCard(
    thumbnailUrl: String?,
    title: String,
    isPlaying: Boolean,
    isFullscreen: Boolean,
    onTogglePlayPause: () -> Unit,
    onToggleFullscreen: () -> Unit
) {
    val player by ResovynPlayerHolder.player.collectAsStateWithLifecycle()
    val videoStatus by ResovynPlayerHolder.videoStatus.collectAsStateWithLifecycle()
    val hasRenderedFrame by ResovynPlayerHolder.hasRenderedVideoFrame.collectAsStateWithLifecycle()
    val videoAspectRatio by ResovynPlayerHolder.videoAspectRatio.collectAsStateWithLifecycle()
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val safeAspect = videoAspectRatio.coerceIn(0.6f, 2.4f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(safeAspect)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black)
    ) {
        ArtworkImage(
            url = thumbnailUrl,
            contentDescription = title,
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(14.dp),
            iconSize = 48.dp
        )

        if (!isFullscreen) {
            VideoTextureSurface(
                player = player,
                visible = hasRenderedFrame,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (videoStatus == VideoPlaybackStatus.LOADING && !hasRenderedFrame) {
            VideoStatusPill(
                text = "Loading video…",
                showSpinner = true,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            )
        } else if (videoStatus == VideoPlaybackStatus.UNAVAILABLE) {
            VideoStatusPill(
                text = "Video unavailable · playing audio",
                showSpinner = false,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            )
        }

        if (hasRenderedFrame) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(extra.surfaceContainerHigh.copy(alpha = 0.85f))
                    .clickable(onClick = onToggleFullscreen),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = "Fullscreen video",
                    tint = cs.onBackground,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (isFullscreen) {
        Dialog(
            onDismissRequest = onToggleFullscreen,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            var showControls by remember { mutableStateOf(true) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { showControls = !showControls },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(safeAspect),
                    contentAlignment = Alignment.Center
                ) {
                    ArtworkImage(
                        url = thumbnailUrl,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(0.dp),
                        iconSize = 56.dp
                    )
                    VideoTextureSurface(
                        player = player,
                        visible = hasRenderedFrame,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(tween(180, easing = ResovynMotion.EmphasizedDecelerate)) +
                        scaleIn(initialScale = 0.88f, animationSpec = ResovynMotion.spatialFast()),
                    exit = fadeOut(tween(140, easing = ResovynMotion.EmphasizedAccelerate)) +
                        scaleOut(targetScale = 0.92f, animationSpec = tween(140))
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .m3Clickable(pressedScale = 0.88f) { onTogglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .navigationBarsPadding()
                                .padding(20.dp)
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .m3Clickable(pressedScale = 0.88f) { onToggleFullscreen() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = "Exit fullscreen",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoTextureSurface(
    player: androidx.media3.common.Player?,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    var textureRef by remember { mutableStateOf<TextureView?>(null) }

    DisposableEffect(player, textureRef) {
        val p = player
        val tv = textureRef
        if (p != null && tv != null) {
            p.setVideoTextureView(tv)
        }
        onDispose {
            if (p != null && tv != null) {
                p.clearVideoTextureView(tv)
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).also { textureRef = it }
        },
        update = { tv ->
            if (textureRef !== tv) textureRef = tv
        },
        modifier = modifier.alpha(if (visible) 1f else 0f)
    )
}

@Composable
private fun VideoStatusPill(
    text: String,
    showSpinner: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.68f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showSpinner) {
            CircularProgressIndicator(
                modifier = Modifier.size(13.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun LyricsPanelView(
    lyricsState: LyricsUiState,
    positionFlow: StateFlow<PlaybackPositionState>,
    onSeek: (Long) -> Unit
) {
    val pos by positionFlow.collectAsStateWithLifecycle()
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val result = lyricsState.result
    val listState = rememberLazyListState()

    val activeIdx = remember(result.syncedLines, pos.positionMs) {
        findActiveLyricIndex(result.syncedLines, pos.positionMs)
    }

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(extra.surfaceElevated)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            lyricsState.isLoading -> CircularProgressIndicator(color = extra.accent)
            result.isInstrumental -> Text(
                text = "Instrumental track",
                style = MaterialTheme.typography.titleMedium,
                color = extra.textMuted
            )
            result.hasSynced -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 24.dp)
                ) {
                    itemsIndexed(result.syncedLines) { idx, line ->
                        val isCurrent = idx == activeIdx
                        Text(
                            text = line.text.ifBlank { "♪" },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = if (isCurrent) 22.sp else 17.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isCurrent) extra.accent else extra.textMuted.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSeek(line.timeMs) }
                        )
                    }
                    item {
                        Text(
                            text = "Lyrics via ${result.source}",
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.textMuted.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                        )
                    }
                }
            }
            !result.plainLyrics.isNullOrBlank() -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        Text(
                            text = result.plainLyrics,
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                            color = cs.onBackground
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Lyrics via ${result.source}",
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.textMuted
                        )
                    }
                }
            }
            else -> Text(
                text = "No lyrics found for this song",
                style = MaterialTheme.typography.titleMedium,
                color = extra.textMuted
            )
        }
    }
}

@Composable
private fun QueuePanelView(
    playerState: PlayerUiState,
    onSelectQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onClearQueue: () -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(extra.surfaceElevated)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Up next (${playerState.queue.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onBackground
            )
            TextButton(onClick = onClearQueue) {
                Icon(Icons.Rounded.DeleteSweep, null, tint = extra.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear", color = extra.accent)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(playerState.queue, key = { idx, s -> "${s.id}_$idx" }) { idx, item ->
                val isCurrent = idx == playerState.currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isCurrent) extra.tonalPill else Color.Transparent)
                        .clickable { onSelectQueueIndex(idx) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkImage(
                        url = item.thumbnailUrl,
                        contentDescription = item.title,
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(8.dp),
                        iconSize = 18.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isCurrent) extra.accent else cs.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.displayArtist,
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!isCurrent) {
                        if (idx > 0) {
                            IconButton(onClick = { onMoveQueueItem(idx, idx - 1) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.ArrowUpward, "Move up", tint = extra.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (idx < playerState.queue.lastIndex) {
                            IconButton(onClick = { onMoveQueueItem(idx, idx + 1) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.ArrowDownward, "Move down", tint = extra.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(onClick = { onRemoveQueueItem(idx) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, "Remove", tint = extra.textMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepAndAudioPanel(
    playerState: PlayerUiState,
    skipSilence: Boolean,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onToggleSkipSilence: (Boolean) -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(extra.surfaceElevated)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sleep timer", style = MaterialTheme.typography.titleMedium, color = extra.accent)
            if (playerState.sleepTimerRemainingSec > 0) {
                Text(
                    "Pausing in ${formatDuration(playerState.sleepTimerRemainingSec * 1000L)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.textMuted
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SleepTimerOption.entries.take(4).forEach { opt ->
                    val selected = playerState.sleepTimerOption == opt
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) extra.accent else extra.surfaceContainerHigh)
                            .clickable { onSetSleepTimer(opt) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (opt == SleepTimerOption.OFF) "Off" else opt.durationMinutes?.let { "${it}m" } ?: opt.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) extra.onAccent else cs.onBackground
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Playback speed", style = MaterialTheme.typography.titleMedium, color = extra.accent)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                speeds.forEach { spd ->
                    val selected = kotlin.math.abs(playerState.playbackSpeed - spd) < 0.01f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) extra.accent else extra.surfaceContainerHigh)
                            .clickable { onSetSpeed(spd) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${spd}x",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) extra.onAccent else cs.onBackground
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(extra.surfaceContainerHigh)
                .clickable { onToggleSkipSilence(!skipSilence) }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Skip silence", style = MaterialTheme.typography.titleSmall, color = cs.onBackground)
                Text("Shorten quiet pauses automatically", style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
            }
            Switch(
                checked = skipSilence,
                onCheckedChange = onToggleSkipSilence,
                colors = SwitchDefaults.colors(checkedTrackColor = extra.accent)
            )
        }
    }
}
