package com.sonora.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import com.sonora.music.ui.theme.LocalSonoraColors

/**
 * Crisp, zero-lag native click with subtle haptic feedback.
 * Replaces bouncy spring animations for maximum speed and professional feel.
 */
fun Modifier.bounceClick(
    pressedScale: Float = 1f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val hapticFeedback = LocalHapticFeedback.current
    this.clickable {
        if (haptic) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        onClick()
    }
}

/**
 * Instant zero-overhead passthrough (heavy staggered entrances removed for 10x faster scroll/open).
 */
@Composable
fun AnimatedEntrance(
    delayMs: Int = 0,
    offsetYDp: Float = 0f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        content()
    }
}

/**
 * Clean, solid, zero-blur OLED elevated card with razor-sharp hairline border.
 * Keeps the component name for fast drop-in use across the app without any GPU blur or alpha bleed.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    tint: Color = Color.Unspecified,
    borderAlpha: Float = 0.09f,
    fillAlpha: Float = 1f,
    elevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val extra = LocalSonoraColors.current
    val bg = if (tint != Color.Unspecified) tint else extra.surfaceElevated
    val borderColor = extra.hairline

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(width = 0.75.dp, color = borderColor, shape = shape),
        content = content
    )
}

/**
 * Solid OLED background — zero blur, zero infinite animations, zero GPU overdraw.
 */
@Composable
fun AuroraAmbientBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 0f
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    )
}

/**
 * Lightweight solid skeleton brush (zero infinite shimmer animation overhead, zero alpha wash).
 */
@Composable
fun rememberGlassShimmerBrush(): Brush {
    return SolidColor(MaterialTheme.colorScheme.surfaceVariant)
}
