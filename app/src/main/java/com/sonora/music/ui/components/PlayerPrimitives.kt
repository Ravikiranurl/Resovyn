package com.sonora.music.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

/**
 * Sleek custom music seek bar replacing Material3's bulky vertical-bar Slider thumb.
 * Features a slim rounded track, buffered progress bar, crisp glowing fill,
 * tap-to-seek, drag-to-seek, and smooth thumb expansion on touch.
 */
@Composable
fun SonoraSeekBar(
    progress: Float,
    bufferedProgress: Float = 0f,
    enabled: Boolean = true,
    activeColor: Color = Color.White,
    bufferedColor: Color = Color(0xFF4A4A58),
    trackColor: Color = Color(0xFF282834),
    thumbColor: Color = Color.White,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress.coerceIn(0f, 1f)) }

    val thumbRadius by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 5.5.dp,
        animationSpec = tween(durationMillis = 120),
        label = "seekThumbRadius"
    )
    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 5.dp else 3.5.dp,
        animationSpec = tween(durationMillis = 120),
        label = "seekTrackHeight"
    )

    val displayed = (if (isDragging) dragFraction else progress).coerceIn(0f, 1f)
    val buffered = bufferedProgress.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange(frac)
                    onValueChangeFinished(frac)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        dragFraction = frac
                        onValueChange(frac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        dragFraction = frac
                        onValueChange(frac)
                    },
                    onDragEnd = {
                        isDragging = false
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueChangeFinished(dragFraction)
                    },
                    onDragCancel = {
                        isDragging = false
                    }
                )
            }
    ) {
        val w = size.width
        val h = size.height
        val tH = trackHeight.toPx()
        val padX = thumbRadius.toPx().coerceAtLeast(6.dp.toPx())
        val usableW = (w - padX * 2f).coerceAtLeast(1f)
        val centerY = h / 2f
        val topY = centerY - tH / 2f
        val corner = CornerRadius(tH / 2f, tH / 2f)

        // Base inactive track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(padX, topY),
            size = Size(usableW, tH),
            cornerRadius = corner
        )

        // Buffered progress track
        if (buffered > 0.005f) {
            drawRoundRect(
                color = bufferedColor,
                topLeft = Offset(padX, topY),
                size = Size(usableW * buffered, tH),
                cornerRadius = corner
            )
        }

        // Active played fill
        if (displayed > 0.002f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(padX, topY),
                size = Size(usableW * displayed, tH),
                cornerRadius = corner
            )
        }

        // Crisp circular thumb
        val thumbX = padX + usableW * displayed
        if (isDragging) {
            drawCircle(
                color = activeColor.copy(alpha = 0.24f),
                radius = thumbRadius.toPx() + 5.dp.toPx(),
                center = Offset(thumbX, centerY)
            )
        }
        drawCircle(
            color = thumbColor,
            radius = thumbRadius.toPx(),
            center = Offset(thumbX, centerY)
        )
    }
}
