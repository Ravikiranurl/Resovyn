package com.sonora.music.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonora.music.BuildConfig
import com.sonora.music.data.prefs.UserSettings
import com.sonora.music.domain.AudioQuality
import com.sonora.music.domain.ThemeMode
import com.sonora.music.domain.formatBytes
import com.sonora.music.ui.components.ArtworkImage
import com.sonora.music.ui.theme.LocalSonoraColors

@Composable
fun SettingsScreen(
    settings: UserSettings,
    downloadBytes: Long,
    bottomPadding: PaddingValues,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicAccentChange: (Boolean) -> Unit,
    onAudioQualityChange: (AudioQuality) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onAutoplayRadioChange: (Boolean) -> Unit,
    onClearLyricsCache: () -> Unit,
    onClearHistory: () -> Unit,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onOpenEqualizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extra = LocalSonoraColors.current
    val haptic = LocalHapticFeedback.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = 10.dp,
            start = 16.dp,
            end = 16.dp,
            bottom = bottomPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Settings",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "Theme, audio engine, equalizer & account",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.textMuted
                )
            }
        }

        // YouTube Music / Google Account Section
        item {
            SettingsGroupCard(title = "YouTube Music Account") {
                if (settings.isSignedIn) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkImage(
                            url = settings.ytAccountAvatarUrl,
                            contentDescription = settings.ytAccountName ?: "Account",
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            isArtist = true,
                            iconSize = 26.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.ytAccountName ?: "YouTube Music",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = settings.ytAccountHandle?.takeIf { it.isNotBlank() } ?: "Connected via Google",
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onSignOutClick,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sign out", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(extra.accent.copy(alpha = 0.16f).compositeOver(extra.surfaceElevated)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = extra.accent,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Sign in with Google",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    "Optional — personalize your feed & sync YouTube Music.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.textMuted
                                )
                            }
                        }
                        Button(
                            onClick = onSignInClick,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = extra.accent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Sign in to YouTube Music",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Appearance Section with Visual Mini Theme Previews
        item {
            SettingsGroupCard(title = "Appearance") {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Outlined.Palette)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "Theme",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                "Solid opaque surfaces in every mode",
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.textMuted
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            ThemePreviewCard(
                                mode = mode,
                                selected = selected,
                                accent = extra.accent,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onThemeModeChange(mode)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                HorizontalDivider(color = extra.hairline, thickness = 0.7.dp)
                SettingsToggleRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Dynamic album accent",
                    subtitle = "Tint controls and gradients from playing artwork",
                    checked = settings.dynamicAccent,
                    onCheckedChange = onDynamicAccentChange
                )
            }
        }

        // Playback & Audio Section
        item {
            SettingsGroupCard(title = "Playback & Audio") {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Outlined.GraphicEq)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Streaming quality",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    AudioQuality.entries.forEach { q ->
                        val selected = settings.audioQuality == q
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) extra.accent.copy(alpha = 0.16f).compositeOver(extra.surfaceElevated)
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .border(
                                    0.9.dp,
                                    if (selected) extra.accent else extra.hairline,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAudioQualityChange(q)
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = q.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (selected) extra.accent else MaterialTheme.colorScheme.onBackground
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Active",
                                    tint = extra.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = extra.hairline, thickness = 0.7.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenEqualizer)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBadge(icon = Icons.Rounded.Equalizer)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Equalizer & Bass Boost",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = if (settings.eqSettings.enabled) {
                                "${settings.eqSettings.preset.label} preset • Bass ${settings.eqSettings.bassBoostPercent}%"
                            } else {
                                "5-band DSP tone control, presets & bass boost"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.textMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (settings.eqSettings.enabled) extra.accent.copy(alpha = 0.18f).compositeOver(extra.surfaceElevated)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(
                                0.6.dp,
                                if (settings.eqSettings.enabled) extra.accent.copy(alpha = 0.45f) else extra.hairline,
                                CircleShape
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (settings.eqSettings.enabled) "ON" else "OFF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (settings.eqSettings.enabled) extra.accent else extra.textMuted
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.ChevronRight, null, tint = extra.textMuted, modifier = Modifier.size(20.dp))
                }
                HorizontalDivider(color = extra.hairline, thickness = 0.7.dp)
                SettingsToggleRow(
                    icon = Icons.Outlined.GraphicEq,
                    title = "Skip silence",
                    subtitle = "Automatically shorten quiet pauses between notes",
                    checked = settings.skipSilence,
                    onCheckedChange = onSkipSilenceChange
                )
                HorizontalDivider(color = extra.hairline, thickness = 0.7.dp)
                SettingsToggleRow(
                    icon = Icons.Outlined.Radio,
                    title = "Autoplay radio",
                    subtitle = "Queue similar tracks when a single song ends",
                    checked = settings.autoplayRadio,
                    onCheckedChange = onAutoplayRadioChange
                )
            }
        }

        // Storage & Privacy
        item {
            SettingsGroupCard(title = "Storage & Data") {
                SettingsActionRow(
                    icon = Icons.Outlined.Storage,
                    title = "Offline downloads",
                    subtitle = "${formatBytes(downloadBytes)} used on device",
                    onClick = null
                )
                HorizontalDivider(color = extra.hairline, thickness = 0.7.dp)
                SettingsActionRow(
                    icon = Icons.Outlined.Lyrics,
                    title = "Clear lyrics cache",
                    subtitle = "Remove saved synced lyrics from local database",
                    onClick = onClearLyricsCache
                )
                HorizontalDivider(color = extra.hairline, thickness = 0.7.dp)
                SettingsActionRow(
                    icon = Icons.Outlined.History,
                    title = "Clear listening history",
                    subtitle = "Remove your recent playback entries",
                    onClick = onClearHistory
                )
            }
        }

        // About
        item {
            SettingsGroupCard(title = "About") {
                SettingsActionRow(
                    icon = Icons.Outlined.Code,
                    title = "Sonora Music",
                    subtitle = "Version ${BuildConfig.VERSION_NAME} • Open Source (MIT)",
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Ravikiranurl/Sonora"))
                            context.startActivity(intent)
                        }
                    }
                )
            }
        }
    }
}

private data class ThemePreviewSpec(
    val label: String,
    val bg: Color,
    val card: Color,
    val bar: Color
)

@Composable
private fun ThemePreviewCard(
    mode: ThemeMode,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalSonoraColors.current
    val spec = when (mode) {
        ThemeMode.AMOLED -> ThemePreviewSpec("AMOLED", Color(0xFF000000), Color(0xFF14141A), Color(0xFF2E2E3A))
        ThemeMode.DARK -> ThemePreviewSpec("Dark", Color(0xFF0F1014), Color(0xFF1E2028), Color(0xFF393D4E))
        ThemeMode.LIGHT -> ThemePreviewSpec("Light", Color(0xFFFAFAFC), Color(0xFFFFFFFF), Color(0xFFD6D6E2))
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) accent.copy(alpha = 0.14f).compositeOver(extra.surfaceElevated)
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .border(
                width = if (selected) 1.5.dp else 0.75.dp,
                color = if (selected) accent else extra.hairline,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Miniature app mockup
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(spec.bg)
                .border(0.6.dp, spec.bar, RoundedCornerShape(8.dp))
                .padding(6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent))
                Box(modifier = Modifier.height(4.dp).width(24.dp).clip(CircleShape).background(spec.bar))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(spec.card)
            )
        }
        Text(
            text = spec.label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) accent else MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun IconBadge(icon: ImageVector) {
    val extra = LocalSonoraColors.current
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(extra.accent.copy(alpha = 0.14f).compositeOver(extra.surfaceElevated))
            .border(0.5.dp, extra.accent.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = extra.accent, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    val extra = LocalSonoraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp
            ),
            color = extra.textMuted,
            modifier = Modifier.padding(start = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(extra.surfaceElevated)
                .border(0.8.dp, extra.hairline, RoundedCornerShape(18.dp))
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val extra = LocalSonoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = extra.accent)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?
) {
    val extra = LocalSonoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
        }
        if (onClick != null) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Rounded.ChevronRight, null, tint = extra.textMuted, modifier = Modifier.size(18.dp))
        }
    }
}
