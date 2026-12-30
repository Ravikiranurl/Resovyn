package com.resovyn.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.resovyn.music.domain.PlaybackRepeatMode
import com.resovyn.music.domain.SleepTimerOption
import com.resovyn.music.domain.Song
import com.resovyn.music.domain.findActiveLyricIndex
import com.resovyn.music.domain.formatDuration
import com.resovyn.music.playback.EqPreset
import com.resovyn.music.playback.EqSettings
import com.resovyn.music.playback.PlayerUiState
import com.resovyn.music.ui.LyricsUiState
import com.resovyn.music.ui.theme.LocalResovynColors
import kotlin.math.abs

private enum class PlayerPanelTab { NONE, LYRICS, EQ, AUDIO, QUEUE }

/**
 * Timeless, uncluttered, theme-aware Full Player (works seamlessly in AMOLED, Dark, and Light Mode).
 * 100% opaque canvas with generous artwork, clean typography, custom ResovynSeekBar, and simple controls.
 */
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
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableStateOf(PlayerPanelTab.NONE) }
    val scope = rememberCoroutineScope()
    val dismissY = remember { Animatable(0f) }
    val artDragX = remember { Animatable(0f) }
    var swipeDirection by remember { mutableIntStateOf(1) }

    // Apple Music style pause/play artwork scale + subtle living breathing aura when playing
    val artPlayScale by animateFloatAsState(
        targetValue = if (playerState.isPlaying) 1f else 0.87f,
        animationSpec = ResovynMotion.superBounce(),
        label = "artPlayScale"
    )
    val breatheTransition = rememberInfiniteTransition(label = "artBreathe")
    val auraPulse by breatheTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
        label = "auraPulse"
    )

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

    // Subtle, 100% opaque theme-matched wash (zero bleed-through, crisp in Light/Dark/AMOLED)
    val baseBg = cs.background
    val topWash = extra.accent.copy(alpha = 0.08f).compositeOver(baseBg)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val dy = dismissY.value
                translationY = dy * 0.65f
                val dismissScale = 1f - (dy / 1600f).coerceIn(0f, 0.08f)
                scaleX = dismissScale
                scaleY = dismissScale
                val corner = (dy / 12f).coerceIn(0f, 36f).dp.toPx()
                shape = RoundedCornerShape(corner)
                clip = dy > 2f
            }
            .background(
                Brush.verticalGradient(
                    0.0f to topWash,
                    0.50f to baseBg,
                    1.0f to baseBg
                )
            )
            .pointerInput(activeTab) {
                if (activeTab == PlayerPanelTab.NONE) {
                    val vTracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = { vTracker.resetTracking() },
                        onVerticalDrag = { change, delta ->
                            vTracker.addPosition(change.uptimeMillis, change.position)
                            val next = (dismissY.value + delta).coerceAtLeast(0f)
                            scope.launch { dismissY.snapTo(next) }
                        },
                        onDragEnd = {
                            val vy = vTracker.calculateVelocity().y
                            if (dismissY.value > 110f || vy > 700f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            }
                            scope.launch { dismissY.animateTo(0f, ResovynMotion.superBounce()) }
                        },
                        onDragCancel = {
                            scope.launch { dismissY.animateTo(0f, ResovynMotion.superBounce()) }
                        }
                    )
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTabletWide = maxWidth >= 700.dp
        val contentPadH = if (isTabletWide) 48.dp else 24.dp
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = if (isTabletWide) 1040.dp else 640.dp)
                .fillMaxWidth()
                .padding(horizontal = contentPadH),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))

            // Subtle drag handle
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(extra.hairline)
            )

            Spacer(Modifier.height(8.dp))

            // Clean Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(extra.surfaceElevated.copy(alpha = 0.7f))
                        .waterDropBounce(pressedScale = 0.84f, rippleColor = extra.accent) {
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        "Minimize",
                        tint = cs.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "PLAYING FROM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        ),
                        color = extra.textMuted
                    )
                    val sourceLine = buildString {
                        append(playerState.queueSourceLabel)
                        playerState.activeSourceLabel?.takeIf { it.isNotBlank() }?.let {
                            append(" · ")
                            append(it)
                        }
                    }
                    Text(
                        text = sourceLine,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(extra.surfaceElevated.copy(alpha = 0.7f))
                        .waterDropBounce(pressedScale = 0.84f, rippleColor = extra.accent) {
                            onMoreOptions()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.MoreHoriz,
                        "More options",
                        tint = cs.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Center Stage: Artwork or Active Panel (side-by-side dual pane on tablets!)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isTabletWide && activeTab != PlayerPanelTab.NONE) 32.dp else 0.dp)
            ) {
                if (isTabletWide || activeTab == PlayerPanelTab.NONE) {
                    Box(
                        modifier = Modifier
                            .weight(if (isTabletWide && activeTab != PlayerPanelTab.NONE) 0.44f else 1f)
                            .fillMaxHeight()
                            .pointerInput(song.id) {
                                val vTracker = VelocityTracker()
                                detectHorizontalDragGestures(
                                    onDragStart = { vTracker.resetTracking() },
                                    onHorizontalDrag = { change, delta ->
                                        change.consume()
                                        vTracker.addPosition(change.uptimeMillis, change.position)
                                        scope.launch { artDragX.snapTo(artDragX.value + delta) }
                                    },
                                    onDragEnd = {
                                        val vx = vTracker.calculateVelocity().x
                                        val dx = artDragX.value
                                        when {
                                            dx < -80f || vx < -550f -> {
                                                swipeDirection = 1
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSkipNext()
                                            }
                                            dx > 80f || vx > 550f -> {
                                                swipeDirection = -1
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSkipPrevious()
                                            }
                                        }
                                        scope.launch { artDragX.animateTo(0f, ResovynMotion.superBounce()) }
                                    },
                                    onDragCancel = {
                                        scope.launch { artDragX.animateTo(0f, ResovynMotion.superBounce()) }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // Subtle living liquid aura ring pulsing gently behind playing artwork
                        if (playerState.isPlaying) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = if (isTabletWide) 400.dp else 360.dp)
                                    .fillMaxWidth(0.90f)
                                    .aspectRatio(1f)
                                    .graphicsLayer {
                                        val s = auraPulse * artPlayScale
                                        scaleX = s
                                        scaleY = s
                                        alpha = 0.22f * (1.12f - auraPulse).coerceIn(0f, 1f) * 6f
                                    }
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(extra.accent)
                            )
                        }

                        AnimatedContent(
                            targetState = song,
                            transitionSpec = {
                                (slideInHorizontally(ResovynMotion.offsetSpring()) { it / 2 * swipeDirection } +
                                    scaleIn(ResovynMotion.liquidSpring(), initialScale = 0.86f) +
                                    fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally(ResovynMotion.offsetSpring()) { -it / 2 * swipeDirection } +
                                        scaleOut(ResovynMotion.gentleSpring(), targetScale = 0.86f) +
                                        fadeOut(tween(130)))
                            },
                            label = "swipeCover"
                        ) { target ->
                            ArtworkImage(
                                url = target.highResThumbnailUrl,
                                contentDescription = target.title,
                                modifier = Modifier
                                    .widthIn(max = if (isTabletWide) 420.dp else 380.dp)
                                    .fillMaxWidth(0.96f)
                                    .aspectRatio(1f)
                                    .graphicsLayer {
                                        val dx = artDragX.value
                                        translationX = dx * 0.65f
                                        translationY = abs(dx) * 0.08f
                                        rotationZ = (dx * 0.025f).coerceIn(-9f, 9f)
                                        val dragScale = 1f - (abs(dx) / 1400f).coerceIn(0f, 0.08f)
                                        scaleX = artPlayScale * dragScale
                                        scaleY = artPlayScale * dragScale
                                        alpha = 1f - (abs(dx) / 620f).coerceIn(0f, 0.35f)
                                    },
                                shape = RoundedCornerShape(20.dp),
                                iconSize = 72.dp
                            )
                        }
                    }
                }

                if (activeTab != PlayerPanelTab.NONE) {
                    Box(
                        modifier = Modifier
                            .weight(if (isTabletWide) 0.56f else 1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                (scaleIn(ResovynMotion.liquidSpring(), initialScale = 0.94f) + fadeIn(tween(180))) togetherWith
                                    (scaleOut(ResovynMotion.gentleSpring(), targetScale = 0.96f) + fadeOut(tween(120)))
                            },
                            label = "playerTab"
                        ) { tab ->
                            when (tab) {
                                PlayerPanelTab.NONE -> Unit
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
                                                darkSurfaceOnly = false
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
                }
            }

            // Inline Status / Error Bar (only shown while resolving or on error)
            playerState.errorMessage?.let { err ->
                val isRetrying = err.contains("Finding best stream", ignoreCase = true) ||
                    err.contains("Switching audio source", ignoreCase = true)
                val pillBg = if (isRetrying) {
                    extra.surfaceElevated
                } else {
                    cs.error.copy(alpha = 0.14f).compositeOver(baseBg)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(pillBg)
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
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
                        color = if (isRetrying) cs.onBackground else cs.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRetry, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text("Retry", color = cs.onBackground, style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(onClick = onSkipNext, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text("Next", color = extra.accent, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Title, Artist & Like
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
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = target.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                letterSpacing = (-0.4).sp
                            ),
                            color = cs.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = target.displayArtist,
                            style = MaterialTheme.typography.bodyLarge,
                            color = extra.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .waterDropBounce(pressedScale = 0.82f, rippleColor = extra.accent, haptic = false) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleLike()
                        }
                        .waterDropBurst(triggerKey = isLiked, ringColor = extra.accent, popScale = 1.28f, maxScale = 1.85f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) extra.accent else extra.textMuted,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Sleek Custom Seek Bar
            ResovynSeekBar(
                progress = sliderValue,
                bufferedProgress = bufferedProgress,
                activeColor = cs.onBackground,
                bufferedColor = extra.hairline.copy(alpha = 0.9f).compositeOver(cs.surfaceVariant),
                trackColor = cs.surfaceVariant,
                thumbColor = cs.onBackground,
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
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.textMuted
                )
                if (playerState.sleepTimerOption != SleepTimerOption.OFF) {
                    val timerText = if (playerState.sleepTimerOption == SleepTimerOption.END_OF_TRACK) {
                        "Timer · End of song"
                    } else {
                        "Timer · %d:%02d".format(playerState.sleepTimerRemainingSec / 60, playerState.sleepTimerRemainingSec % 60)
                    }
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = extra.accent
                    )
                }
                Text(
                    text = formatDuration(playerState.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.textMuted
                )
            }

            Spacer(Modifier.height(16.dp))

            // Iconic Balanced Transport Row (165Hz elastic bounce + water-drop ripples)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .waterDropBounce(pressedScale = 0.84f, rippleColor = extra.accent) {
                            onToggleShuffle()
                        }
                        .waterDropBurst(triggerKey = playerState.shuffleEnabled, ringColor = extra.accent, popScale = 1.2f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Shuffle, "Shuffle",
                        tint = if (playerState.shuffleEnabled) extra.accent else extra.textMuted,
                        modifier = Modifier.size(23.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .waterDropBounce(pressedScale = 0.84f, rippleColor = cs.onBackground) {
                            swipeDirection = -1
                            onSkipPrevious()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = cs.onBackground, modifier = Modifier.size(42.dp))
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .waterDropBurst(
                            triggerKey = playerState.isPlaying,
                            ringColor = extra.accent,
                            popScale = 1.12f,
                            maxScale = 1.55f
                        )
                        .clip(CircleShape)
                        .background(cs.onBackground)
                        .waterDropBounce(pressedScale = 0.86f, rippleColor = extra.accent) {
                            onTogglePlayPause()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (playerState.isBuffering && !playerState.isPlaying) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.6.dp, color = cs.background)
                    } else {
                        AnimatedContent(
                            targetState = playerState.isPlaying,
                            transitionSpec = {
                                (scaleIn(ResovynMotion.bounceSpring(), initialScale = 0.55f) + fadeIn(tween(110))) togetherWith
                                    (scaleOut(tween(80), targetScale = 0.55f) + fadeOut(tween(80)))
                            },
                            label = "mainPlayIconMorph"
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = cs.background,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .waterDropBounce(pressedScale = 0.84f, rippleColor = cs.onBackground) {
                            swipeDirection = 1
                            onSkipNext()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = cs.onBackground, modifier = Modifier.size(42.dp))
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .waterDropBounce(pressedScale = 0.84f, rippleColor = extra.accent) {
                            onCycleRepeat()
                        }
                        .waterDropBurst(triggerKey = playerState.repeatMode, ringColor = extra.accent, popScale = 1.2f),
                    contentAlignment = Alignment.Center
                ) {
                    val icon = if (playerState.repeatMode == PlaybackRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                    Icon(
                        icon, "Repeat",
                        tint = if (playerState.repeatMode != PlaybackRepeatMode.OFF) extra.accent else extra.textMuted,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Clean, Unboxed 4-Action Utility Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerActionButton(
                    icon = Icons.Outlined.Lyrics,
                    label = "Lyrics",
                    selected = activeTab == PlayerPanelTab.LYRICS
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTab = if (activeTab == PlayerPanelTab.LYRICS) PlayerPanelTab.NONE else PlayerPanelTab.LYRICS
                }
                PlayerActionButton(
                    icon = Icons.Rounded.Equalizer,
                    label = "EQ",
                    selected = activeTab == PlayerPanelTab.EQ,
                    badgeDot = eqSettings.enabled
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTab = if (activeTab == PlayerPanelTab.EQ) PlayerPanelTab.NONE else PlayerPanelTab.EQ
                }
                PlayerActionButton(
                    icon = Icons.Outlined.Timer,
                    label = "Timer",
                    selected = activeTab == PlayerPanelTab.AUDIO,
                    badgeDot = playerState.sleepTimerOption != SleepTimerOption.OFF || abs(playerState.playbackSpeed - 1f) > 0.05f
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTab = if (activeTab == PlayerPanelTab.AUDIO) PlayerPanelTab.NONE else PlayerPanelTab.AUDIO
                }
                PlayerActionButton(
                    icon = Icons.AutoMirrored.Outlined.QueueMusic,
                    label = "Queue",
                    selected = activeTab == PlayerPanelTab.QUEUE
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTab = if (activeTab == PlayerPanelTab.QUEUE) PlayerPanelTab.NONE else PlayerPanelTab.QUEUE
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun PlayerActionButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeDot: Boolean = false,
    onClick: () -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val tint = if (selected) extra.accent else extra.textMuted

    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.14f else 1f,
        animationSpec = ResovynMotion.bounceSpring(),
        label = "playerActionScale"
    )

    Column(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) extra.accent.copy(alpha = 0.16f) else extra.surfaceElevated.copy(alpha = 0.45f))
            .waterDropBounce(pressedScale = 0.88f, rippleColor = extra.accent, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            }
        ) {
            Icon(icon, label, tint = tint, modifier = Modifier.size(21.dp))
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) cs.onBackground else extra.textMuted
        )
    }
}

@Composable
private fun LyricsPanel(
    lyricsState: LyricsUiState,
    positionMs: Long,
    onSeek: (Long) -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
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
                Text("Instrumental track", style = MaterialTheme.typography.titleLarge, color = cs.onBackground)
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
                        color = if (isActive) cs.onBackground else extra.textMuted.copy(alpha = 0.55f),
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
                        color = cs.onBackground
                    )
                }
            }
        }
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Lyrics, null, tint = extra.textMuted, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(10.dp))
                Text("No lyrics found", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                Spacer(Modifier.height(4.dp))
                Text("Lyrics appear automatically when available", style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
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
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Up Next", style = MaterialTheme.typography.titleLarge, color = cs.onBackground)
                Text("${queue.size} ${if (queue.size == 1) "track" else "tracks"}", style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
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
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(queue, key = { idx, s -> "${s.id}_$idx" }) { index, song ->
                val isCurrent = index == currentIndex
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCurrent) extra.surfaceElevated else Color.Transparent)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            }
                            .padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(44.dp)) {
                            ArtworkImage(song.thumbnailUrl, song.title, Modifier.fillMaxSize(), RoundedCornerShape(8.dp), 18.dp)
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.55f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EqualizerBars(color = extra.accent, isPlaying = isPlaying)
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                song.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) extra.accent else cs.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                song.displayArtist,
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isCurrent) {
                            if (index > 0) {
                                IconButton(onClick = { onMove(index, index - 1) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = extra.textMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (index < queue.lastIndex) {
                                IconButton(onClick = { onMove(index, index + 1) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = extra.textMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                            IconButton(onClick = { onRemove(index) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Close, "Remove", tint = extra.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    if (!isCurrent && index < queue.lastIndex) {
                        HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 64.dp))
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
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(extra.surfaceElevated)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Speed, null, tint = extra.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Playback Speed", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                    Spacer(Modifier.weight(1f))
                    Text("${currentSpeed}x", style = MaterialTheme.typography.labelLarge, color = extra.textMuted)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    speeds.forEach { sp ->
                        val selected = abs(currentSpeed - sp) < 0.05f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) cs.onBackground else cs.surfaceVariant)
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
                                color = if (selected) cs.background else cs.onBackground,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(extra.surfaceElevated)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Timer, null, tint = extra.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sleep Timer", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                }
                SleepTimerOption.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { opt ->
                            val selected = sleepTimerOption == opt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) extra.accent else cs.surfaceVariant)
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
                                    color = if (selected) cs.onPrimary else cs.onBackground
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(extra.surfaceElevated)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Skip Silence", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                    Text("Shorten quiet pauses between notes", style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = skipSilence,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleSkipSilence(it)
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = extra.accent)
                )
            }
        }
    }
}
