package com.resovyn.music.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.resovyn.music.ui.theme.LocalResovynColors
import kotlinx.coroutines.delay

/**
 * Google Material 3 & Material 3 Expressive motion system.
 * Uses official M3 cubic-bezier easing curves and expressive spatial/effects spring physics,
 * running strictly on GPU render properties (scale, translation, alpha) for smooth 60/120Hz frames.
 */
object ResovynMotion {
    // Official Google Material 3 Easing Curves
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val StandardDecelerate = CubicBezierEasing(0.0f, 0.0f, 0.0f, 1.0f)

    // Material 3 Expressive Motion Durations (ms)
    const val DurationShort = 150
    const val DurationMedium = 300
    const val DurationLong = 450

    // Material 3 Expressive Spatial Springs (position, size, scale, shape morphs)
    fun <T> spatialFast(): SpringSpec<T> =
        spring(dampingRatio = 0.78f, stiffness = 700f)

    fun <T> spatialDefault(): SpringSpec<T> =
        spring(dampingRatio = 0.76f, stiffness = 380f)

    fun <T> spatialSlow(): SpringSpec<T> =
        spring(dampingRatio = 0.82f, stiffness = 200f)

    // Material 3 Expressive Effects Springs (color, opacity — critically damped, zero overshoot)
    fun <T> effectsFast(): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 3200f)

    fun <T> effectsDefault(): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1200f)

    // Backward-compatible semantic aliases
    fun <T> superBounce(): SpringSpec<T> =
        spring(dampingRatio = 0.58f, stiffness = 500f)

    fun <T> bounceSpring(): SpringSpec<T> =
        spring(dampingRatio = 0.68f, stiffness = 460f)

    fun <T> liquidSpring(): SpringSpec<T> = spatialDefault()

    fun <T> gentleSpring(): SpringSpec<T> = spatialSlow()

    fun offsetSpring(): SpringSpec<IntOffset> =
        spring(dampingRatio = 0.82f, stiffness = 380f)

    /**
     * Material 3 Fade Through pattern for peer destinations (tabs, player panels, content swaps).
     */
    fun fadeThrough(): ContentTransform =
        (fadeIn(tween(durationMillis = 220, delayMillis = 60, easing = EmphasizedDecelerate)) +
            scaleIn(
                initialScale = 0.94f,
                animationSpec = tween(durationMillis = 240, delayMillis = 60, easing = EmphasizedDecelerate)
            )).togetherWith(
            fadeOut(tween(durationMillis = 90, easing = EmphasizedAccelerate)) +
                scaleOut(
                    targetScale = 0.98f,
                    animationSpec = tween(durationMillis = 90, easing = EmphasizedAccelerate)
                )
        )

    /**
     * Material 3 Shared Axis Y pattern for hierarchical screens (Settings, Statistics, Detail).
     */
    fun sharedAxisY(forward: Boolean = true): ContentTransform {
        val dir = if (forward) 1 else -1
        return (fadeIn(tween(durationMillis = 260, delayMillis = 40, easing = EmphasizedDecelerate)) +
            slideInVertically(
                animationSpec = tween(durationMillis = 320, easing = EmphasizedDecelerate),
                initialOffsetY = { (it * 0.08f * dir).toInt() }
            )).togetherWith(
            fadeOut(tween(durationMillis = 120, easing = EmphasizedAccelerate)) +
                slideOutVertically(
                    animationSpec = tween(durationMillis = 180, easing = EmphasizedAccelerate),
                    targetOffsetY = { (-it * 0.04f * dir).toInt() }
                )
        )
    }

    /**
     * Subtle horizontal slide + fade for track title/artist changes.
     */
    fun trackTextTransition(): ContentTransform =
        (fadeIn(tween(durationMillis = 220, easing = EmphasizedDecelerate)) +
            slideInVertically(
                animationSpec = tween(durationMillis = 240, easing = EmphasizedDecelerate),
                initialOffsetY = { it / 2 }
            )).togetherWith(
            fadeOut(tween(durationMillis = 120, easing = EmphasizedAccelerate)) +
                slideOutVertically(
                    animationSpec = tween(durationMillis = 140, easing = EmphasizedAccelerate),
                    targetOffsetY = { -it / 2 }
                )
        )
}

/**
 * Tactile Material 3 Expressive spring press scale + ripple + optional haptic feedback.
 */
fun Modifier.m3Clickable(
    pressedScale: Float = 0.95f,
    haptic: Boolean = true,
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    val hapticFeedback = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = ResovynMotion.spatialFast(),
        label = "m3PressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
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
 * Backward-compatible tactile spring press click handler.
 */
fun Modifier.waterDropBounce(
    pressedScale: Float = 0.95f,
    rippleColor: Color = Color.Unspecified,
    haptic: Boolean = true,
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit
): Modifier = this.m3Clickable(
    pressedScale = if (pressedScale >= 1f) 0.95f else pressedScale,
    haptic = haptic,
    enabled = enabled,
    role = role,
    onClick = onClick
)

/**
 * One-shot expressive pop animation when [triggerKey] changes (e.g. Like button tap).
 */
fun Modifier.waterDropBurst(
    triggerKey: Any?,
    ringColor: Color = Color.Unspecified,
    popScale: Float = 1.18f,
    maxScale: Float = 1.18f
): Modifier = composed {
    val scale = remember { Animatable(1f) }
    val initial = remember { mutableListOf(triggerKey) }
    LaunchedEffect(triggerKey) {
        if (initial.firstOrNull() == triggerKey && scale.value == 1f) {
            initial.clear()
            return@LaunchedEffect
        }
        initial.clear()
        scale.snapTo(1f)
        scale.animateTo(popScale, animationSpec = tween(durationMillis = 90, easing = ResovynMotion.StandardEasing))
        scale.animateTo(1f, animationSpec = ResovynMotion.superBounce())
    }
    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * Tactile spring bounce click handler.
 */
fun Modifier.bounceClick(
    pressedScale: Float = 0.95f,
    haptic: Boolean = true,
    onClick: () -> Unit
): Modifier = this.m3Clickable(
    pressedScale = if (pressedScale >= 1f) 0.95f else pressedScale,
    haptic = haptic,
    onClick = onClick
)

/**
 * Subtle staggered Material 3 Expressive entrance animation (fade + gentle slide-up).
 */
@Composable
fun AnimatedEntrance(
    delayMs: Int = 0,
    offsetYDp: Float = 16f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val visible = remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMs > 0) delay(delayMs.toLong())
        visible.value = true
    }
    AnimatedVisibility(
        visible = visible.value,
        modifier = modifier,
        enter = fadeIn(tween(durationMillis = 280, easing = ResovynMotion.EmphasizedDecelerate)) +
            slideInVertically(
                animationSpec = tween(durationMillis = 340, easing = ResovynMotion.EmphasizedDecelerate),
                initialOffsetY = { offsetYDp.toInt() * 2 }
            ),
        exit = fadeOut(tween(durationMillis = 120))
    ) {
        Box { content() }
    }
}

/**
 * Clean tonal surface container card.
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
 * Solid OLED / tonal background (zero blur overdraw).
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
 * Lightweight skeleton brush.
 */
@Composable
fun rememberGlassShimmerBrush(): Brush {
    return SolidColor(MaterialTheme.colorScheme.surfaceVariant)
}
