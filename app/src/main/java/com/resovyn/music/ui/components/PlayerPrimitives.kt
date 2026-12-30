package com.resovyn.music.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
 * Features a slim rounded track, buffered progress bar, crisp fill, tap-to-seek,
 * drag-to-seek, and smooth thumb expansion on touch.
 */
@Composable
fun ResovynSeekBar(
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
        targetValue = if (isDragging) 9.5.dp else 5.5.dp,
        animationSpec = ResovynMotion.bounceSpring(),
        label = "seekThumbRadius"
    )
    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 6.dp else 3.5.dp,
        animationSpec = ResovynMotion.liquidSpring(),
        label = "seekTrackHeight"
    )
    val haloScale by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = ResovynMotion.liquidSpring(),
        label = "seekHaloScale"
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

        drawRoundRect(
            color = trackColor,
            topLeft = Offset(padX, topY),
            size = Size(usableW, tH),
            cornerRadius = corner
        )

        if (buffered > 0.005f) {
            drawRoundRect(
                color = bufferedColor,
                topLeft = Offset(padX, topY),
                size = Size(usableW * buffered, tH),
                cornerRadius = corner
            )
        }

        if (displayed > 0.002f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(padX, topY),
                size = Size(usableW * displayed, tH),
                cornerRadius = corner
            )
        }

        val thumbX = padX + usableW * displayed
        if (haloScale > 0.01f) {
            drawCircle(
                color = activeColor.copy(alpha = 0.22f * haloScale),
                radius = thumbRadius.toPx() + 8.dp.toPx() * haloScale,
                center = Offset(thumbX, centerY)
            )
            drawCircle(
                color = activeColor.copy(alpha = 0.35f * haloScale),
                radius = thumbRadius.toPx() + 13.dp.toPx() * haloScale,
                center = Offset(thumbX, centerY),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4.dp.toPx())
            )
        }
        drawCircle(
            color = thumbColor,
            radius = thumbRadius.toPx(),
            center = Offset(thumbX, centerY)
        )
    }
}

/**
 * Sleek custom slider matching ResovynSeekBar for Equalizer bands & Bass Boost.
 * Supports optional center-origin fill (for bipolar -dB .. +dB EQ bands).
 */
@Composable
fun ResovynSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    centerOrigin: Boolean = false,
    activeColor: Color = Color.White,
    trackColor: Color = Color(0xFF2C2C36),
    thumbColor: Color = Color.White,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }

    val thumbRadius by animateDpAsState(
        targetValue = if (isDragging) 9.5.dp else 6.5.dp,
        animationSpec = ResovynMotion.bounceSpring(),
        label = "sliderThumbRadius"
    )
    val haloScale by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = ResovynMotion.liquidSpring(),
        label = "sliderHaloScale"
    )

    fun toValue(x: Float, width: Float): Float {
        val f = (x / width.coerceAtLeast(1f)).coerceIn(0f, 1f)
        return valueRange.start + f * span
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange(toValue(offset.x, size.width.toFloat()))
                    onValueChangeFinished()
                }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        onValueChange(toValue(offset.x, size.width.toFloat()))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onValueChange(toValue(change.position.x, size.width.toFloat()))
                    },
                    onDragEnd = {
                        isDragging = false
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueChangeFinished()
                    },
                    onDragCancel = { isDragging = false }
                )
            }
    ) {
        val w = size.width
        val h = size.height
        val tH = 4.dp.toPx()
        val padX = 8.dp.toPx()
        val usableW = (w - padX * 2f).coerceAtLeast(1f)
        val centerY = h / 2f
        val topY = centerY - tH / 2f
        val corner = CornerRadius(tH / 2f, tH / 2f)

        drawRoundRect(
            color = trackColor,
            topLeft = Offset(padX, topY),
            size = Size(usableW, tH),
            cornerRadius = corner
        )

        if (centerOrigin) {
            val midX = padX + usableW * 0.5f
            val valX = padX + usableW * frac
            val leftX = minOf(midX, valX)
            val fillW = kotlin.math.abs(valX - midX)
            if (fillW > 1f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(leftX, topY),
                    size = Size(fillW, tH),
                    cornerRadius = corner
                )
            }
            // Subtle center tick marker
            drawCircle(
                color = activeColor.copy(alpha = 0.45f),
                radius = 2.dp.toPx(),
                center = Offset(midX, centerY)
            )
        } else if (frac > 0.002f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(padX, topY),
                size = Size(usableW * frac, tH),
                cornerRadius = corner
            )
        }

        val thumbX = padX + usableW * frac
        if (haloScale > 0.01f) {
            drawCircle(
                color = activeColor.copy(alpha = 0.22f * haloScale),
                radius = thumbRadius.toPx() + 7.dp.toPx() * haloScale,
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
