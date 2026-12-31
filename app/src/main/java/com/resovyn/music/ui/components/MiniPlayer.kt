package com.resovyn.music.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resovyn.music.playback.PlaybackPositionState
import com.resovyn.music.playback.PlayerUiState
import com.resovyn.music.ui.theme.LocalResovynColors
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Material 3 Expressive Floating Tonal Mini-Player with Google Material Motion:
 * - Physical horizontal swipe-to-skip spring resistance
 * - Cross-slide track title/artist transitions & artwork crossfade
 * - Morphing Play/Pause icon & tactile spring press feedback
 * - Smoothly interpolated progress bar driven by isolated playbackPosition StateFlow
 */
@Composable
fun FloatingMiniPlayer(
    playerState: PlayerUiState,
    positionFlow: StateFlow<PlaybackPositionState>,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = playerState.currentSong ?: return
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dragOffsetX = remember { Animatable(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .graphicsLayer {
                translationX = dragOffsetX.value
            }
            .clip(RoundedCornerShape(30.dp))
            .background(extra.miniPlayerBackground)
            .pointerInput(song.id) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, delta ->
                        val next = (dragOffsetX.value + delta * 0.55f).coerceIn(-96f, 96f)
                        scope.launch { dragOffsetX.snapTo(next) }
                    },
                    onDragEnd = {
                        val end = dragOffsetX.value
                        when {
                            end < -42f -> {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSkipNext()
                            }
                            end > 42f -> {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSkipPrevious()
                            }
                        }
                        scope.launch {
                            dragOffsetX.animateTo(0f, animationSpec = ResovynMotion.spatialDefault())
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragOffsetX.animateTo(0f, animationSpec = ResovynMotion.spatialDefault())
                        }
                    }
                )
            }
            .m3Clickable(pressedScale = 0.985f) { onExpand() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(
                targetState = song.thumbnailUrl to song.id,
                transitionSpec = {
                    (fadeIn(tween(240, easing = ResovynMotion.EmphasizedDecelerate)) +
                        scaleIn(initialScale = 0.88f, animationSpec = ResovynMotion.spatialFast()))
                        .togetherWith(
                            fadeOut(tween(120, easing = ResovynMotion.EmphasizedAccelerate)) +
                                scaleOut(targetScale = 0.92f, animationSpec = tween(120))
                        )
                },
                label = "miniArtwork"
            ) { (url, _) ->
                ArtworkImage(
                    url = url,
                    contentDescription = song.title,
                    modifier = Modifier.size(46.dp),
                    shape = SoftScallopArtShape,
                    iconSize = 20.dp
                )
            }
            Spacer(Modifier.width(12.dp))
            AnimatedContent(
                targetState = Triple(song.id, song.title, when {
                    playerState.errorMessage != null -> playerState.errorMessage
                    playerState.isBuffering && !playerState.isPlaying -> "Loading..."
                    else -> song.displayArtist
                }),
                transitionSpec = { ResovynMotion.trackTextTransition() },
                modifier = Modifier.weight(1f),
                label = "miniTrackText"
            ) { (_, title, subtitle) ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (playerState.errorMessage != null) cs.error else extra.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .m3Clickable(pressedScale = 0.86f) { onSkipPrevious() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = cs.onBackground.copy(alpha = 0.85f),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(extra.accent)
                        .m3Clickable(pressedScale = 0.88f) { onTogglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = (playerState.isBuffering && !playerState.isPlaying) to playerState.isPlaying,
                        transitionSpec = {
                            (fadeIn(tween(150, easing = ResovynMotion.EmphasizedDecelerate)) +
                                scaleIn(initialScale = 0.72f, animationSpec = ResovynMotion.spatialFast()))
                                .togetherWith(
                                    fadeOut(tween(90, easing = ResovynMotion.EmphasizedAccelerate)) +
                                        scaleOut(targetScale = 0.72f, animationSpec = tween(90))
                                )
                        },
                        label = "miniPlayIcon"
                    ) { (loading, playing) ->
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = extra.onAccent
                            )
                        } else {
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = extra.onAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .m3Clickable(pressedScale = 0.86f) { onSkipNext() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = cs.onBackground.copy(alpha = 0.85f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        MiniPlayerProgressBar(positionFlow = positionFlow)
    }
}

@Composable
private fun MiniPlayerProgressBar(positionFlow: StateFlow<PlaybackPositionState>) {
    val pos by positionFlow.collectAsStateWithLifecycle()
    val extra = LocalResovynColors.current
    val targetProgress = if (pos.durationMs > 0L) {
        (pos.positionMs.toFloat() / pos.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 420, easing = LinearOutSlowInEasing),
        label = "miniProgress"
    )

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
                .fillMaxWidth(animatedProgress)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(extra.accent)
        )
    }
}
