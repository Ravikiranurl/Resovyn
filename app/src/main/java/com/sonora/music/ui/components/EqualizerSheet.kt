package com.sonora.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonora.music.playback.EqPreset
import com.sonora.music.playback.EqSettings
import com.sonora.music.ui.theme.LocalSonoraColors
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Intuitive, high-contrast Equalizer UI with:
 * - Live frequency response curve preview
 * - Plain-English band labels (Sub Bass, Bass, Vocals, Clarity, Treble) + Hz reference
 * - Tap any band label to zero it back to 0 dB
 * - Clear ON/OFF state, preset description, and opaque layered surfaces (zero ugly transparency)
 */
@Composable
fun EqualizerControlsContent(
    eqSettings: EqSettings,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (index: Int, valueDb: Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    darkSurfaceOnly: Boolean = false
) {
    val extra = LocalSonoraColors.current
    val haptic = LocalHapticFeedback.current
    val presets = EqPreset.entries.filter { it != EqPreset.CUSTOM }

    // Solid opaque colors so text and sliders stay razor-sharp in every theme (and inside FullPlayerOverlay)
    val cardBg = if (darkSurfaceOnly) Color(0xFF15151C) else MaterialTheme.colorScheme.surfaceContainerHigh
    val cardBorder = if (darkSurfaceOnly) Color(0xFF282834) else extra.hairline
    val primaryText = if (darkSurfaceOnly) Color(0xFFF5F5F7) else MaterialTheme.colorScheme.onBackground
    val secondaryText = if (darkSurfaceOnly) Color(0xFFA0A2B2) else extra.textMuted
    val pillBg = if (darkSurfaceOnly) Color(0xFF1E1E28) else MaterialTheme.colorScheme.surfaceContainerHighest
    val activePillBg = if (darkSurfaceOnly) Color(0xFFF5F5F7) else MaterialTheme.colorScheme.onBackground
    val activePillText = if (darkSurfaceOnly) Color(0xFF0B0B0F) else MaterialTheme.colorScheme.background
    val trackInactive = if (darkSurfaceOnly) Color(0xFF2D2D3A) else MaterialTheme.colorScheme.outlineVariant
    val statusBadgeBg = if (eqSettings.enabled) {
        extra.accent.copy(alpha = 0.2f).compositeOver(cardBg)
    } else {
        pillBg
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header row: icon + title + live status + reset + master ON/OFF switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(statusBadgeBg)
                    .border(0.8.dp, if (eqSettings.enabled) extra.accent else cardBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = null,
                    tint = if (eqSettings.enabled) extra.accent else secondaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Equalizer",
                        style = MaterialTheme.typography.titleLarge,
                        color = primaryText
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(statusBadgeBg)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (eqSettings.enabled) "ON" else "OFF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (eqSettings.enabled) extra.accent else secondaryText
                        )
                    }
                }
                Text(
                    text = if (eqSettings.enabled) {
                        eqSettings.preset.label + " • Built-in DSP active"
                    } else {
                        "Turn on or tap a preset below"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryText
                )
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onReset()
                },
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(pillBg)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Reset EQ to flat",
                    tint = secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = eqSettings.enabled,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleEnabled(it)
                },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = extra.accent,
                    checkedThumbColor = if (darkSurfaceOnly) Color(0xFF0A0A0E) else MaterialTheme.colorScheme.onPrimary,
                    uncheckedTrackColor = trackInactive,
                    uncheckedThumbColor = secondaryText,
                    uncheckedBorderColor = cardBorder
                )
            )
        }

        // Visual Frequency Response Curve Card
        EqCurvePreviewCard(
            eqSettings = eqSettings,
            cardBg = cardBg,
            borderColor = cardBorder,
            accent = extra.accent,
            mutedColor = secondaryText,
            gridColor = trackInactive
        )

        // Preset selector pills + helpful 1-line description
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    val selected = eqSettings.enabled && eqSettings.preset == preset
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) activePillBg else pillBg)
                            .border(
                                width = 0.8.dp,
                                color = if (selected) activePillBg else cardBorder,
                                shape = CircleShape
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPreset(preset)
                            }
                            .padding(horizontal = 15.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) activePillText else primaryText
                        )
                    }
                }
                if (eqSettings.enabled && eqSettings.preset == EqPreset.CUSTOM) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(extra.accent.copy(alpha = 0.2f).compositeOver(cardBg))
                            .border(0.8.dp, extra.accent, CircleShape)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Custom",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            fontWeight = FontWeight.Bold,
                            color = extra.accent
                        )
                    }
                }
            }
            Text(
                text = if (eqSettings.enabled) {
                    eqSettings.preset.description
                } else {
                    "Pick any preset to turn EQ on instantly, or toggle the switch above."
                },
                style = MaterialTheme.typography.bodySmall,
                color = secondaryText,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        // 5-Band EQ sliders with plain-English names & Hz subtitles
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(cardBg)
                .border(0.8.dp, cardBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tone Bands",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = primaryText
                )
                Text(
                    text = "Tap a name to reset to 0 dB",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText
                )
            }

            EqSettings.BAND_TITLES.forEachIndexed { idx, friendlyTitle ->
                val freqLabel = EqSettings.BAND_SUBTITLES[idx]
                val valueDb = eqSettings.bandsDb.getOrElse(idx) { 0f }
                val rounded = valueDb.roundToInt()
                val isModified = abs(rounded) > 0

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = eqSettings.enabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onBandChange(idx, 0f)
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = friendlyTitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (eqSettings.enabled) primaryText else secondaryText,
                            maxLines = 1
                        )
                        Text(
                            text = freqLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryText,
                            maxLines = 1
                        )
                    }
                    Slider(
                        value = valueDb,
                        onValueChange = { onBandChange(idx, it) },
                        onValueChangeFinished = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        valueRange = EqSettings.MIN_DB..EqSettings.MAX_DB,
                        enabled = eqSettings.enabled,
                        colors = SliderDefaults.colors(
                            thumbColor = if (eqSettings.enabled) primaryText else secondaryText,
                            activeTrackColor = if (eqSettings.enabled) extra.accent else trackInactive,
                            inactiveTrackColor = trackInactive,
                            disabledThumbColor = secondaryText,
                            disabledActiveTrackColor = trackInactive,
                            disabledInactiveTrackColor = trackInactive
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = when {
                            rounded > 0 -> "+$rounded dB"
                            rounded < 0 -> "$rounded dB"
                            else -> "0 dB"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isModified && eqSettings.enabled) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = when {
                            !eqSettings.enabled -> secondaryText
                            isModified -> extra.accent
                            else -> secondaryText
                        },
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(50.dp)
                    )
                }
            }
        }

        // Bass Boost Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(cardBg)
                .border(0.8.dp, cardBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (eqSettings.enabled && eqSettings.bassBoostPercent > 0) extra.accent else secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Bass Boost",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (eqSettings.enabled) primaryText else secondaryText
                        )
                        Text(
                            text = "Extra low-end punch with auto distortion guard",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryText
                        )
                    }
                }
                Text(
                    text = "${eqSettings.bassBoostPercent}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (eqSettings.enabled && eqSettings.bassBoostPercent > 0) extra.accent else secondaryText
                )
            }
            Slider(
                value = eqSettings.bassBoostPercent.toFloat(),
                onValueChange = { onBassBoostChange(it.roundToInt()) },
                onValueChangeFinished = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                valueRange = 0f..100f,
                enabled = eqSettings.enabled,
                colors = SliderDefaults.colors(
                    thumbColor = if (eqSettings.enabled) primaryText else secondaryText,
                    activeTrackColor = if (eqSettings.enabled) extra.accent else trackInactive,
                    inactiveTrackColor = trackInactive,
                    disabledThumbColor = secondaryText,
                    disabledActiveTrackColor = trackInactive,
                    disabledInactiveTrackColor = trackInactive
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EqCurvePreviewCard(
    eqSettings: EqSettings,
    cardBg: Color,
    borderColor: Color,
    accent: Color,
    mutedColor: Color,
    gridColor: Color
) {
    val lineColor = if (eqSettings.enabled) accent else mutedColor
    val effectiveBands = List(5) { idx ->
        val raw = eqSettings.bandsDb.getOrElse(idx) { 0f }.coerceIn(EqSettings.MIN_DB, EqSettings.MAX_DB)
        if (!eqSettings.enabled) 0f
        else if (idx == 0) (raw + eqSettings.bassBoostPercent * 0.04f).coerceIn(EqSettings.MIN_DB, EqSettings.MAX_DB)
        else raw
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(0.8.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("+12 dB", style = MaterialTheme.typography.labelSmall, color = mutedColor)
            Text("Sound Curve", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = mutedColor)
            Text(if (eqSettings.enabled) "Live" else "Bypass", style = MaterialTheme.typography.labelSmall, color = if (eqSettings.enabled) accent else mutedColor)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            val w = size.width
            val h = size.height
            val padY = 8.dp.toPx()
            val usableH = h - padY * 2
            val midY = h / 2f

            // Dashed 0 dB center guide line
            drawLine(
                color = gridColor,
                start = Offset(0f, midY),
                end = Offset(w, midY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
            // Faint top/bottom guide lines
            drawLine(color = gridColor.copy(alpha = 0.55f), start = Offset(0f, padY), end = Offset(w, padY), strokeWidth = 0.75.dp.toPx())
            drawLine(color = gridColor.copy(alpha = 0.55f), start = Offset(0f, h - padY), end = Offset(w, h - padY), strokeWidth = 0.75.dp.toPx())

            val points = effectiveBands.mapIndexed { i, db ->
                val x = if (effectiveBands.size > 1) (w * i / (effectiveBands.size - 1)) else w / 2f
                val normalized = (db - EqSettings.MIN_DB) / (EqSettings.MAX_DB - EqSettings.MIN_DB)
                val y = padY + (1f - normalized) * usableH
                Offset(x, y)
            }

            val curvePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val ctrlX = (p0.x + p1.x) / 2f
                    cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(curvePath)
                lineTo(points.last().x, midY)
                lineTo(points.first().x, midY)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    0f to lineColor.copy(alpha = 0.24f),
                    1f to lineColor.copy(alpha = 0.02f),
                    startY = 0f,
                    endY = h
                )
            )
            drawPath(
                path = curvePath,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            points.forEach { pt ->
                drawCircle(color = cardBg, radius = 5.dp.toPx(), center = pt)
                drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = pt)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            EqSettings.BAND_TITLES.forEach { title ->
                Text(title, style = MaterialTheme.typography.labelSmall, color = mutedColor)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    eqSettings: EqSettings,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (index: Int, valueDb: Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onReset: () -> Unit
) {
    val extra = LocalSonoraColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        scrimColor = Color.Black.copy(alpha = 0.68f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(extra.hairline)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            EqualizerControlsContent(
                eqSettings = eqSettings,
                onToggleEnabled = onToggleEnabled,
                onSelectPreset = onSelectPreset,
                onBandChange = onBandChange,
                onBassBoostChange = onBassBoostChange,
                onReset = onReset,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 32.dp)
            )
        }
    }
}
