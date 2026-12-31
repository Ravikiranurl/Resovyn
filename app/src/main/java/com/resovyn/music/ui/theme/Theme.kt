package com.resovyn.music.ui.theme

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.resovyn.music.domain.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Default warm peach-coral Material 3 Expressive accent (matches the reference warm dark look
 * when no album palette is active; adapts automatically to cool teal/blue/etc. from artwork).
 */
val DefaultAccent = Color(0xFFF3B7A6)

data class ResovynExtraColors(
    val accent: Color = DefaultAccent,
    val onAccent: Color = Color(0xFF2B130C),
    val surfaceElevated: Color = Color(0xFF231B19),
    val surfaceSubtle: Color = Color(0xFF1A1312),
    val surfaceContainerHigh: Color = Color(0xFF2D2320),
    val tonalPill: Color = Color(0xFF3E302C),
    val hairline: Color = Color(0xFF382C29),
    val textMuted: Color = Color(0xFFBBA9A3),
    val miniPlayerBackground: Color = Color(0xFF42322D),
    val navBarBackground: Color = Color(0xFF181211),
    val isAmoled: Boolean = false
)

val LocalResovynColors = staticCompositionLocalOf { ResovynExtraColors() }

private fun hslTint(accent: Color, saturationScale: Float, lightness: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(
        android.graphics.Color.rgb(
            (accent.red * 255).toInt(),
            (accent.green * 255).toInt(),
            (accent.blue * 255).toInt()
        ),
        hsl
    )
    hsl[1] = (hsl[1] * saturationScale).coerceIn(0.05f, 0.28f)
    hsl[2] = lightness.coerceIn(0f, 1f)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun onAccentFor(accent: Color): Color =
    if (accent.luminance() > 0.35f) hslTint(accent, 0.65f, 0.12f) else Color.White

private fun expressiveDarkColorScheme(accent: Color): ColorScheme {
    val bg = hslTint(accent, 0.42f, 0.075f)
    val surfLow = hslTint(accent, 0.40f, 0.105f)
    val surf = hslTint(accent, 0.38f, 0.125f)
    val surfHigh = hslTint(accent, 0.38f, 0.165f)
    val surfHighest = hslTint(accent, 0.40f, 0.215f)
    val onAcc = onAccentFor(accent)
    val textMain = hslTint(accent, 0.18f, 0.94f)
    val textMuted = hslTint(accent, 0.24f, 0.72f)
    val outline = hslTint(accent, 0.28f, 0.26f)
    val outlineVar = hslTint(accent, 0.30f, 0.19f)
    return darkColorScheme(
        primary = accent,
        onPrimary = onAcc,
        primaryContainer = surfHighest,
        onPrimaryContainer = textMain,
        secondary = accent,
        onSecondary = onAcc,
        secondaryContainer = hslTint(accent, 0.36f, 0.22f),
        onSecondaryContainer = accent,
        background = bg,
        onBackground = textMain,
        surface = surf,
        onSurface = textMain,
        surfaceVariant = surfHigh,
        onSurfaceVariant = textMuted,
        surfaceContainerLowest = hslTint(accent, 0.45f, 0.055f),
        surfaceContainerLow = surfLow,
        surfaceContainer = surf,
        surfaceContainerHigh = surfHigh,
        surfaceContainerHighest = surfHighest,
        outline = outline,
        outlineVariant = outlineVar,
        error = Color(0xFFFF8A80),
        onError = Color(0xFF370B08)
    )
}

private fun amoledColorScheme(accent: Color): ColorScheme {
    val surfHigh = hslTint(accent, 0.32f, 0.11f)
    val surfHighest = hslTint(accent, 0.34f, 0.16f)
    val onAcc = onAccentFor(accent)
    return darkColorScheme(
        primary = accent,
        onPrimary = onAcc,
        primaryContainer = accent.copy(alpha = 0.18f).compositeOver(Color(0xFF101012)),
        onPrimaryContainer = Color(0xFFF5F5F7),
        secondary = accent,
        onSecondary = onAcc,
        secondaryContainer = surfHighest,
        onSecondaryContainer = accent,
        background = Color(0xFF000000),
        onBackground = Color(0xFFF5F5F7),
        surface = Color(0xFF0A0A0C),
        onSurface = Color(0xFFF5F5F7),
        surfaceVariant = surfHigh,
        onSurfaceVariant = Color(0xFFA6A1A0),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF0E0E10),
        surfaceContainer = Color(0xFF141314),
        surfaceContainerHigh = surfHigh,
        surfaceContainerHighest = surfHighest,
        outline = Color(0xFF323032),
        outlineVariant = Color(0xFF232123),
        error = Color(0xFFFF6961),
        onError = Color(0xFF2D0A08)
    )
}

private fun cleanLightColorScheme(accent: Color): ColorScheme {
    val tuned = darkenForLightMode(accent)
    val bg = hslTint(accent, 0.30f, 0.97f)
    val surf = hslTint(accent, 0.25f, 0.94f)
    val surfHigh = hslTint(accent, 0.26f, 0.90f)
    val surfHighest = hslTint(accent, 0.28f, 0.85f)
    return lightColorScheme(
        primary = tuned,
        onPrimary = Color.White,
        primaryContainer = tuned.copy(alpha = 0.16f).compositeOver(Color.White),
        onPrimaryContainer = hslTint(accent, 0.50f, 0.15f),
        secondary = tuned,
        onSecondary = Color.White,
        secondaryContainer = tuned.copy(alpha = 0.14f).compositeOver(Color.White),
        onSecondaryContainer = hslTint(accent, 0.50f, 0.15f),
        background = bg,
        onBackground = Color(0xFF1B1615),
        surface = bg,
        onSurface = Color(0xFF1B1615),
        surfaceVariant = surfHigh,
        onSurfaceVariant = Color(0xFF5D5350),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = surf,
        surfaceContainer = surf,
        surfaceContainerHigh = surfHigh,
        surfaceContainerHighest = surfHighest,
        outline = Color(0xFFD0C6C3),
        outlineVariant = Color(0xFFE4DCD9),
        error = Color(0xFFD70015),
        onError = Color.White
    )
}

private fun darkenForLightMode(color: Color): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(
        android.graphics.Color.rgb(
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt()
        ),
        hsl
    )
    hsl[2] = hsl[2].coerceAtMost(0.42f)
    hsl[1] = hsl[1].coerceAtLeast(0.42f)
    return Color(ColorUtils.HSLToColor(hsl))
}

val ResovynTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

val ResovynShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ResovynTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    dynamicAccentColor: Color = DefaultAccent,
    useDynamicAccent: Boolean = true,
    content: @Composable () -> Unit
) {
    val targetAccent = if (useDynamicAccent) dynamicAccentColor else DefaultAccent
    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(
            durationMillis = 480,
            easing = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
        ),
        label = "accentColor"
    )

    val colorScheme = when (themeMode) {
        ThemeMode.AMOLED -> amoledColorScheme(animatedAccent)
        ThemeMode.DARK -> expressiveDarkColorScheme(animatedAccent)
        ThemeMode.LIGHT -> cleanLightColorScheme(animatedAccent)
    }

    val extraColors = when (themeMode) {
        ThemeMode.AMOLED -> ResovynExtraColors(
            accent = animatedAccent,
            onAccent = onAccentFor(animatedAccent),
            surfaceElevated = hslTint(animatedAccent, 0.26f, 0.09f),
            surfaceSubtle = Color(0xFF0A0A0C),
            surfaceContainerHigh = hslTint(animatedAccent, 0.30f, 0.13f),
            tonalPill = hslTint(animatedAccent, 0.32f, 0.18f),
            hairline = Color(0xFF262324),
            textMuted = Color(0xFFA8A09E),
            miniPlayerBackground = hslTint(animatedAccent, 0.35f, 0.18f),
            navBarBackground = Color(0xFF0A0A0C),
            isAmoled = true
        )
        ThemeMode.DARK -> ResovynExtraColors(
            accent = animatedAccent,
            onAccent = onAccentFor(animatedAccent),
            surfaceElevated = hslTint(animatedAccent, 0.38f, 0.125f),
            surfaceSubtle = hslTint(animatedAccent, 0.40f, 0.095f),
            surfaceContainerHigh = hslTint(animatedAccent, 0.38f, 0.165f),
            tonalPill = hslTint(animatedAccent, 0.38f, 0.22f),
            hairline = hslTint(animatedAccent, 0.28f, 0.22f),
            textMuted = hslTint(animatedAccent, 0.22f, 0.72f),
            miniPlayerBackground = hslTint(animatedAccent, 0.34f, 0.24f),
            navBarBackground = hslTint(animatedAccent, 0.40f, 0.085f),
            isAmoled = false
        )
        ThemeMode.LIGHT -> {
            val tuned = darkenForLightMode(animatedAccent)
            ResovynExtraColors(
                accent = tuned,
                onAccent = Color.White,
                surfaceElevated = hslTint(animatedAccent, 0.25f, 0.93f),
                surfaceSubtle = hslTint(animatedAccent, 0.25f, 0.96f),
                surfaceContainerHigh = hslTint(animatedAccent, 0.26f, 0.89f),
                tonalPill = hslTint(animatedAccent, 0.28f, 0.84f),
                hairline = Color(0xFFDDD4D1),
                textMuted = Color(0xFF635855),
                miniPlayerBackground = hslTint(animatedAccent, 0.32f, 0.86f),
                navBarBackground = hslTint(animatedAccent, 0.22f, 0.96f),
                isAmoled = false
            )
        }
    }

    CompositionLocalProvider(LocalResovynColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ResovynTypography,
            shapes = ResovynShapes,
            content = content
        )
    }
}

suspend fun extractAccentColor(context: Context, imageUrl: String?): Color {
    if (imageUrl.isNullOrBlank()) return DefaultAccent
    return withContext(Dispatchers.IO) {
        runCatching {
            val loader = SingletonImageLoader.get(context)
            val request = ImageRequest.Builder(context)
                .data(imageUrl)
                .size(128)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            val bitmap: Bitmap = (result as? SuccessResult)?.image?.toBitmap() ?: return@withContext DefaultAccent
            val palette = Palette.from(bitmap).maximumColorCount(16).generate()
            val rawColor = palette.getVibrantColor(
                palette.getLightVibrantColor(
                    palette.getMutedColor(
                        palette.getDominantColor(DefaultAccent.hashCode())
                    )
                )
            )
            // Pastel expressive lightness so accents feel warm/airy on dark tonal surfaces
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(rawColor, hsl)
            hsl[1] = hsl[1].coerceIn(0.38f, 0.72f)
            hsl[2] = hsl[2].coerceIn(0.72f, 0.82f)
            Color(ColorUtils.HSLToColor(hsl))
        }.getOrDefault(DefaultAccent)
    }
}
