package com.resovyn.music.ui.components

import androidx.compose.animation.core.animateDpAsState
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
 * Material 3 Expressive thick bar seek slider matching the reference player screenshots:
 * - Thick rounded bar track (12dp height, expanding to 16dp on drag) with subtle buffered fill
 * - Tall vertical rounded pill thumb in bright accent color
 * - Tiny endpoint dot inside the trailing end of the track
 */
@Composable
fun ResovynSeekBar(
    progress: Float,
    bufferedProgress: Float = 0f,
    enabled: Boolean = true,
    activeColor: Color = Color.White,
    bufferedColor: Color = Color(0xFF5A4E4B),
    trackColor: Color = Color(0xFF3E3330),
    thumbColor: Color = Color.White,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress.coerceIn(0f, 1f)) }

    val animTrackH by animateDpAsState(
        targetValue = if (isDragging) 16.dp else 12.dp,
        animationSpec = ResovynMotion.spatialFast(),
        label = "seekTrackH"
    )
    val animThumbW by animateDpAsState(
        targetValue = if (isDragging) 6.dp else 4.dp,
        animationSpec = ResovynMotion.spatialFast(),
        label = "seekThumbW"
    )
    val animThumbH by animateDpAsState(
        targetValue = if (isDragging) 40.dp else 34.dp,
        animationSpec = ResovynMotion.spatialFast(),
        label = "seekThumbH"
    )

    val displayed = (if (isDragging) dragFraction else progress).coerceIn(0f, 1f)
    val buffered = bufferedProgress.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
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
        val tH = animTrackH.toPx()
        val thumbW = animThumbW.toPx()
        val thumbH = animThumbH.toPx()
        val gap = 6.dp.toPx()
        val padX = thumbW / 2f + 1.dp.toPx()
        val usableW = (w - padX * 2f).coerceAtLeast(1f)
        val centerY = h / 2f
        val topY = centerY - tH / 2f
        val corner = CornerRadius(tH / 2f, tH / 2f)
        val thumbX = padX + usableW * displayed

        // Active filled left segment (stops cleanly with small gap before vertical thumb)
        val leftEnd = (thumbX - gap).coerceAtLeast(padX)
        if (leftEnd > padX + 2f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(padX, topY),
                size = Size(leftEnd - padX, tH),
                cornerRadius = corner
            )
        }

        // Inactive right segment (starts cleanly with small gap after vertical thumb)
        val rightStart = (thumbX + gap).coerceAtMost(padX + usableW)
        val rightW = (padX + usableW - rightStart).coerceAtLeast(0f)
        if (rightW > 2f) {
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(rightStart, topY),
                size = Size(rightW, tH),
                cornerRadius = corner
            )

            // Buffered portion inside inactive segment
            val bufEnd = (padX + usableW * buffered).coerceIn(rightStart, padX + usableW)
            if (bufEnd > rightStart + 2f) {
                drawRoundRect(
                    color = bufferedColor,
                    topLeft = Offset(rightStart, topY),
                    size = Size(bufEnd - rightStart, tH),
                    cornerRadius = corner
                )
            }

            // Small endpoint dot inside right end (signature M3 Expressive touch)
            if (rightW > tH + 4.dp.toPx()) {
                drawCircle(
                    color = activeColor,
                    radius = 2.2.dp.toPx(),
                    center = Offset(padX + usableW - tH * 0.5f, centerY)
                )
            }
        }

        // Vertical rounded pill thumb
        drawRoundRect(
            color = thumbColor,
            topLeft = Offset(thumbX - thumbW / 2f, centerY - thumbH / 2f),
            size = Size(thumbW, thumbH),
            cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f)
        )
    }
}

/**
 * Sleek custom slider for Equalizer bands & Bass Boost.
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
        animationSpec = ResovynMotion.spatialFast(),
        label = "eqThumbRadius"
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
        drawCircle(
            color = thumbColor,
            radius = thumbRadius.toPx(),
            center = Offset(thumbX, centerY)
        )
    }
}
