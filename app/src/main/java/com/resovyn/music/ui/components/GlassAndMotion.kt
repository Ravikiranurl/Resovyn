package com.resovyn.music.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.resovyn.music.ui.theme.LocalResovynColors

/**
 * Shared motion token stubs retained for API compatibility across components.
 * Animations are intentionally stripped to keep every frame ultra-fast with zero overhead.
 */
object ResovynMotion {
    fun <T> superBounce(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessHigh)
    fun <T> bounceSpring(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessHigh)
    fun <T> liquidSpring(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessHigh)
    fun <T> gentleSpring(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessHigh)
    fun offsetSpring(): SpringSpec<IntOffset> = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessHigh)
}

/**
 * Instant, zero-overhead click handler (no per-frame Animatable, pointerInput, or Canvas draw pass).
 */
fun Modifier.waterDropBounce(
    pressedScale: Float = 1f,
    rippleColor: Color = Color.Unspecified,
    haptic: Boolean = true,
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    val hapticFeedback = LocalHapticFeedback.current
    this.clickable(
        enabled = enabled,
        role = role
    ) {
        if (haptic) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        onClick()
    }
}

/**
 * Zero-overhead no-op passthrough for maximum frame speed.
 */
fun Modifier.waterDropBurst(
    triggerKey: Any?,
    ringColor: Color = Color.Unspecified,
    popScale: Float = 1f,
    maxScale: Float = 1f
): Modifier = this

/**
 * Instant zero-lag click with optional subtle haptic feedback.
 */
fun Modifier.bounceClick(
    pressedScale: Float = 1f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier = this.waterDropBounce(
    pressedScale = pressedScale,
    haptic = haptic,
    onClick = onClick
)

/**
 * Instant zero-overhead passthrough container.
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
 * Clean, solid, zero-blur OLED elevated card.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    tint: Color = Color.Unspecified,
    borderAlpha: Float = 0f,
    fillAlpha: Float = 1f,
    elevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val extra = LocalResovynColors.current
    val bg = if (tint != Color.Unspecified) tint else extra.surfaceElevated

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg),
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
 * Lightweight solid skeleton brush (zero infinite shimmer overhead).
 */
@Composable
fun rememberGlassShimmerBrush(): Brush {
    return SolidColor(MaterialTheme.colorScheme.surfaceVariant)
}
