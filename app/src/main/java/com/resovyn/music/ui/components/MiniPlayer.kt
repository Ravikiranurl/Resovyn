package com.resovyn.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.resovyn.music.playback.PlayerUiState
import com.resovyn.music.ui.theme.LocalResovynColors
import kotlinx.coroutines.launch

/**
 * Clean, full-width docked Mini Player with a subtle 2.dp progress line along its top edge.
 * Swipe left/right to skip tracks, tap anywhere to expand the full player.
 */
@Composable
fun FloatingMiniPlayer(
    playerState: PlayerUiState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = playerState.currentSong
    val extra = LocalResovynColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dragX = remember { Animatable(0f) }
    val discAngle = remember { Animatable(0f) }
    var lastSwipeDir by remember { mutableIntStateOf(1) }

    // Gentle vinyl spin while actively playing (GPU graphicsLayer only)
    LaunchedEffect(playerState.isPlaying, song?.id) {
        while (playerState.isPlaying && song != null) {
            val target = discAngle.value + 360f
            discAngle.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 14_000, easing = LinearEasing)
            )
            if (discAngle.value >= 3600f) discAngle.snapTo(discAngle.value % 360f)
        }
    }

    AnimatedVisibility(
        visible = song != null,
        enter = slideInVertically(ResovynMotion.liquidSpring()) { it } + fadeIn(tween(180)),
        exit = slideOutVertically(ResovynMotion.gentleSpring()) { it } + fadeOut(tween(130)),
        modifier = modifier
    ) {
        if (song != null) {
            val rawProgress = if (playerState.durationMs > 0L) {
                (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val progress by animateFloatAsState(
                targetValue = rawProgress,
                animationSpec = ResovynMotion.gentleSpring(),
                label = "miniProgress"
            )

            // Floating circular capsule Mini-Player with zero-lag Animatable swipe & inset pill progress
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .graphicsLayer {
                        val dx = dragX.value
                        translationX = dx * 0.45f
                        rotationZ = (dx * 0.012f).coerceIn(-4f, 4f)
                    }
                    .clip(CircleShape)
                    .background(extra.miniPlayerBackground.copy(alpha = 0.96f))
                    .border(0.9.dp, extra.hairline.copy(alpha = 0.85f), CircleShape)
                    .pointerInput(song.id) {
                        val tracker = VelocityTracker()
                        detectHorizontalDragGestures(
                            onDragStart = { tracker.resetTracking() },
                            onHorizontalDrag = { change, delta ->
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                scope.launch { dragX.snapTo(dragX.value + delta) }
                            },
                            onDragEnd = {
                                val vx = tracker.calculateVelocity().x
                                val dx = dragX.value
                                when {
                                    dx < -65f || vx < -550f -> {
                                        lastSwipeDir = 1
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSkipNext()
                                    }
                                    dx > 65f || vx > 550f -> {
                                        lastSwipeDir = -1
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSkipPrevious()
                                    }
                                }
                                scope.launch { dragX.animateTo(0f, ResovynMotion.superBounce()) }
                            },
                            onDragCancel = {
                                scope.launch { dragX.animateTo(0f, ResovynMotion.superBounce()) }
                            }
                        )
                    }
                    .waterDropBounce(pressedScale = 0.96f, rippleColor = extra.accent) {
                        onExpand()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 7.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedContent(
                        targetState = song,
                        transitionSpec = {
                            (slideInHorizontally(ResovynMotion.offsetSpring()) { it / 2 * lastSwipeDir } +
                                scaleIn(ResovynMotion.liquidSpring(), initialScale = 0.92f) +
                                fadeIn(tween(150))) togetherWith
                                (slideOutHorizontally(ResovynMotion.offsetSpring()) { -it / 2 * lastSwipeDir } + fadeOut(tween(110)))
                        },
                        label = "miniTrackSlide",
                        modifier = Modifier.weight(1f)
                    ) { target ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ArtworkImage(
                                url = target.thumbnailUrl,
                                contentDescription = target.title,
                                modifier = Modifier
                                    .size(44.dp)
                                    .graphicsLayer { rotationZ = discAngle.value },
                                shape = CircleShape,
                                iconSize = 18.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = target.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        playerState.errorMessage != null -> playerState.errorMessage
                                        playerState.isBuffering && !playerState.isPlaying -> "Loading..."
                                        else -> target.displayArtist
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (playerState.errorMessage != null) MaterialTheme.colorScheme.error else extra.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(extra.surfaceElevated.copy(alpha = 0.75f))
                            .waterDropBounce(pressedScale = 0.84f, rippleColor = extra.accent) {
                                onTogglePlayPause()
                            }
                            .waterDropBurst(triggerKey = playerState.isPlaying, ringColor = extra.accent, popScale = 1.15f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (playerState.isBuffering && !playerState.isPlaying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        } else {
                            AnimatedContent(
                                targetState = playerState.isPlaying,
                                transitionSpec = {
                                    (scaleIn(ResovynMotion.bounceSpring(), initialScale = 0.6f) + fadeIn(tween(100))) togetherWith
                                        (scaleOut(tween(80), targetScale = 0.6f) + fadeOut(tween(80)))
                                },
                                label = "miniPlayIcon"
                            ) { playing ->
                                Icon(
                                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playing) "Pause" else "Play",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .waterDropBounce(pressedScale = 0.84f, rippleColor = extra.accent) {
                                lastSwipeDir = 1
                                onSkipNext()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Slim inset pill progress line tucked cleanly inside the bottom of the capsule
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 3.dp)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(extra.hairline.copy(alpha = 0.6f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(extra.accent)
                    )
                }
            }
        }
    }
}
