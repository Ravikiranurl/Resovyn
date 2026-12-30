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

/** Iconic, crisp studio coral accent — clean and unmistakable like a flagship music player. */
val DefaultAccent = Color(0xFFFA2D48)

data class ResovynExtraColors(
    val accent: Color = DefaultAccent,
    val surfaceElevated: Color = Color(0xFF121214),
    val surfaceSubtle: Color = Color(0xFF0A0A0C),
    val hairline: Color = Color(0xFF232327),
    val textMuted: Color = Color(0xFF9898A0),
    val miniPlayerBackground: Color = Color(0xFF141416),
    val navBarBackground: Color = Color(0xFF08080A),
    val isAmoled: Boolean = true
)

val LocalResovynColors = staticCompositionLocalOf { ResovynExtraColors() }

private fun amoledColorScheme(accent: Color): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = if (accent.luminance() > 0.55f) Color(0xFF0A0A0C) else Color(0xFFFFFFFF),
    primaryContainer = accent.copy(alpha = 0.16f).compositeOver(Color(0xFF121214)),
    onPrimaryContainer = Color(0xFFF5F5F7),
    secondary = Color(0xFFF5F5F7),
    onSecondary = Color(0xFF0A0A0C),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF0A0A0C),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF1C1C1F),
    onSurfaceVariant = Color(0xFF9898A0),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0E0E10),
    surfaceContainer = Color(0xFF141416),
    surfaceContainerHigh = Color(0xFF1C1C1F),
    surfaceContainerHighest = Color(0xFF26262A),
    outline = Color(0xFF323238),
    outlineVariant = Color(0xFF232327),
    error = Color(0xFFFF453A),
    onError = Color(0xFFFFFFFF)
)

private fun charcoalColorScheme(accent: Color): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = if (accent.luminance() > 0.55f) Color(0xFF0F0F12) else Color(0xFFFFFFFF),
    primaryContainer = accent.copy(alpha = 0.16f).compositeOver(Color(0xFF1B1B1F)),
    onPrimaryContainer = Color(0xFFF5F5F7),
    secondary = Color(0xFFF5F5F7),
    onSecondary = Color(0xFF111113),
    background = Color(0xFF111113),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF18181B),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF222226),
    onSurfaceVariant = Color(0xFF9E9EA6),
    surfaceContainerLowest = Color(0xFF0C0C0E),
    surfaceContainerLow = Color(0xFF161619),
    surfaceContainer = Color(0xFF1B1B1F),
    surfaceContainerHigh = Color(0xFF222226),
    surfaceContainerHighest = Color(0xFF2C2C31),
    outline = Color(0xFF3A3A40),
    outlineVariant = Color(0xFF2A2A2F),
    error = Color(0xFFFF453A),
    onError = Color(0xFFFFFFFF)
)

private fun cleanLightColorScheme(accent: Color): ColorScheme {
    val tuned = darkenForLightMode(accent)
    return lightColorScheme(
        primary = tuned,
        onPrimary = Color.White,
        primaryContainer = tuned.copy(alpha = 0.12f).compositeOver(Color(0xFFFFFFFF)),
        onPrimaryContainer = Color(0xFF111114),
        secondary = Color(0xFF111114),
        onSecondary = Color.White,
        background = Color(0xFFFFFFFF),
        onBackground = Color(0xFF111114),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF111114),
        surfaceVariant = Color(0xFFF2F2F5),
        onSurfaceVariant = Color(0xFF63636B),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF7F7F9),
        surfaceContainer = Color(0xFFF2F2F5),
        surfaceContainerHigh = Color(0xFFECECF0),
        surfaceContainerHighest = Color(0xFFE4E4E9),
        outline = Color(0xFFD1D1D6),
        outlineVariant = Color(0xFFE5E5EA),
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
    hsl[2] = hsl[2].coerceAtMost(0.46f)
    return Color(ColorUtils.HSLToColor(hsl))
}

val ResovynTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.7).sp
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
        fontWeight = FontWeight.SemiBold,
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
        letterSpacing = 0.1.sp
    )
)

val ResovynShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ResovynTheme(
    themeMode: ThemeMode = ThemeMode.AMOLED,
    dynamicAccentColor: Color = DefaultAccent,
    useDynamicAccent: Boolean = true,
    content: @Composable () -> Unit
) {
    val targetAccent = if (useDynamicAccent) dynamicAccentColor else DefaultAccent
    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 450),
        label = "accentColor"
    )

    val colorScheme = when (themeMode) {
        ThemeMode.AMOLED -> amoledColorScheme(animatedAccent)
        ThemeMode.DARK -> charcoalColorScheme(animatedAccent)
        ThemeMode.LIGHT -> cleanLightColorScheme(animatedAccent)
    }

    val extraColors = when (themeMode) {
        ThemeMode.AMOLED -> ResovynExtraColors(
            accent = animatedAccent,
            surfaceElevated = Color(0xFF121214),
            surfaceSubtle = Color(0xFF0A0A0C),
            hairline = Color(0xFF232327),
            textMuted = Color(0xFF9898A0),
            miniPlayerBackground = Color(0xFF141416),
            navBarBackground = Color(0xFF08080A),
            isAmoled = true
        )
        ThemeMode.DARK -> ResovynExtraColors(
            accent = animatedAccent,
            surfaceElevated = Color(0xFF1B1B1F),
            surfaceSubtle = Color(0xFF161619),
            hairline = Color(0xFF2A2A2F),
            textMuted = Color(0xFF9E9EA6),
            miniPlayerBackground = Color(0xFF1B1B1F),
            navBarBackground = Color(0xFF141417),
            isAmoled = false
        )
        ThemeMode.LIGHT -> ResovynExtraColors(
            accent = darkenForLightMode(animatedAccent),
            surfaceElevated = Color(0xFFF4F4F6),
            surfaceSubtle = Color(0xFFF8F8FA),
            hairline = Color(0xFFE5E5EA),
            textMuted = Color(0xFF63636B),
            miniPlayerBackground = Color(0xFFF6F6F8),
            navBarBackground = Color(0xFFFFFFFF),
            isAmoled = false
        )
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
                        palette.getDominantColor(0xFFFA2D48.toInt())
                    )
                )
            )
            // Keep extracted accents balanced and refined on dark & light surfaces
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(rawColor, hsl)
            hsl[1] = hsl[1].coerceIn(0.32f, 0.78f)
            hsl[2] = hsl[2].coerceIn(0.50f, 0.70f)
            Color(ColorUtils.HSLToColor(hsl))
        }.getOrDefault(DefaultAccent)
    }
}
