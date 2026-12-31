package com.resovyn.music.ui.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Material 3 Expressive scalloped/cookie circle shape (used for the profile avatar and
 * mini-player album art to match the reference design).
 */
class ScallopShape(
    private val lobes: Int = 10,
    private val depthFraction: Float = 0.085f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = min(cx, cy) * (1f - depthFraction * 0.55f)
        val amp = min(cx, cy) * depthFraction
        val path = Path()
        val steps = lobes * 12
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = baseRadius + amp * cos(lobes * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

val ScallopBadgeShape: Shape = ScallopShape(lobes = 10, depthFraction = 0.08f)
val SoftScallopArtShape: Shape = ScallopShape(lobes = 12, depthFraction = 0.055f)
