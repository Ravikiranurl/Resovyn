package com.resovyn.music.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.resovyn.music.BuildConfig
import com.resovyn.music.data.prefs.UserSettings
import com.resovyn.music.domain.AudioQuality
import com.resovyn.music.domain.ThemeMode
import com.resovyn.music.domain.formatBytes
import com.resovyn.music.ui.components.ArtworkImage
import com.resovyn.music.ui.theme.LocalResovynColors

/**
 * Clean, calm, inset-grouped Settings screen with zero border clutter.
 */
@Composable
fun SettingsScreen(
    settings: UserSettings,
    downloadBytes: Long,
    bottomPadding: PaddingValues,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicAccentChange: (Boolean) -> Unit,
    onAudioQualityChange: (AudioQuality) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onLoudnessNormChange: (Boolean) -> Unit,
    onHighRefreshRateChange: (Boolean) -> Unit,
    onAutoplayRadioChange: (Boolean) -> Unit,
    onClearDownloads: () -> Unit,
    onClearLyricsCache: () -> Unit,
    onClearHistory: () -> Unit,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenFeedback: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var pendingClearAction by remember { mutableStateOf<String?>(null) }

    pendingClearAction?.let { action ->
        val (title, body) = when (action) {
            "history" -> "Clear listening history?" to "All recently played and play count entries will be removed."
            "downloads" -> "Clear all downloads?" to "All offline audio files will be deleted from this device."
            else -> "Clear lyrics cache?" to "Cached synced lyrics will be removed and re-fetched when needed."
        }
        AlertDialog(
            onDismissRequest = { pendingClearAction = null },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                TextButton(onClick = {
                    pendingClearAction = null
                    when (action) {
                        "history" -> onClearHistory()
                        "downloads" -> onClearDownloads()
                        else -> onClearLyricsCache()
                    }
                }) {
                    Text("Clear", color = cs.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClearAction = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(
            top = 12.dp,
            start = 16.dp,
            end = 16.dp,
            bottom = bottomPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(extra.surfaceContainerHigh)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = cs.onBackground
                        )
                    }
                }
                Text(
                    "Settings",
                    style = MaterialTheme.typography.displaySmall,
                    color = cs.onBackground
                )
            }
        }

        // Google Account
        item {
            SettingsGroup(title = "Account") {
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
                            modifier = Modifier.size(46.dp),
                            shape = CircleShape,
                            isArtist = true,
                            iconSize = 24.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.ytAccountName ?: "Google Account",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = settings.ytAccountHandle?.takeIf { it.isNotBlank() } ?: "Signed in",
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.textMuted,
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
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = extra.accent,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Google Account", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Sign in for personalized picks and library",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.textMuted
                                )
                            }
                        }
                        Button(
                            onClick = onSignInClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.onBackground,
                                contentColor = cs.background
                            ),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sign in with Google", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Appearance
        item {
            SettingsGroup(title = "Appearance") {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Palette, null, tint = extra.accent, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Theme", style = MaterialTheme.typography.titleMedium)
                    }
                    // Clean segmented control
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(cs.surfaceVariant)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            val label = when (mode) {
                                ThemeMode.AMOLED -> "AMOLED"
                                ThemeMode.DARK -> "Dark"
                                ThemeMode.LIGHT -> "Light"
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) cs.onBackground else cs.surfaceVariant)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onThemeModeChange(mode)
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) cs.background else cs.onBackground
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 49.dp))
                SettingsToggleRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Match album color",
                    subtitle = "Tint surfaces and controls from playing artwork",
                    checked = settings.dynamicAccent,
                    onCheckedChange = onDynamicAccentChange
                )
                HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 49.dp))
                SettingsToggleRow(
                    icon = Icons.Outlined.Speed,
                    title = "Force peak refresh rate",
                    subtitle = "Pin display to 120–165Hz (uses more battery)",
                    checked = settings.highRefreshRate,
                    onCheckedChange = onHighRefreshRateChange
                )
            }
        }

        // Audio & Playback
        item {
            SettingsGroup(title = "Audio & Playback") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenEqualizer)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Equalizer, null, tint = extra.accent, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Equalizer & Bass Boost", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (settings.eqSettings.enabled) {
                                "${settings.eqSettings.preset.label} · Bass ${settings.eqSettings.bassBoostPercent}%"
                            } else {
                                "Off · 5-band tone control & presets"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.textMuted
                        )
                    }
                    Text(
                        text = if (settings.eqSettings.enabled) "ON" else "OFF",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (settings.eqSettings.enabled) extra.accent else extra.textMuted
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.ChevronRight, null, tint = extra.textMuted, modifier = Modifier.size(19.dp))
                }
                HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 49.dp))
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.GraphicEq, null, tint = extra.accent, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Streaming quality", style = MaterialTheme.typography.titleMedium)
                    }
                    AudioQuality.entries.forEach { q ->
                        val selected = settings.audioQuality == q
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAudioQualityChange(q)
                                }
                                .padding(start = 49.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = q.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (selected) cs.onBackground else extra.textMuted
                            )
                            if (selected) {
                                Icon(Icons.Rounded.Check, "Selected", tint = extra.accent, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
                HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 49.dp))
                SettingsToggleRow(
                    icon = Icons.Outlined.VolumeUp,
                    title = "Loudness normalization",
                    subtitle = "Keep volume consistent across songs",
                    checked = settings.loudnessNormalization,
                    onCheckedChange = onLoudnessNormChange
                )
                HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 49.dp))
                SettingsToggleRow(
                    icon = Icons.Outlined.GraphicEq,
                    title = "Skip silence",
                    subtitle = "Shorten quiet pauses between notes",
                    checked = settings.skipSilence,
                    onCheckedChange = onSkipSilenceChange
                )
                HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 49.dp))
                SettingsToggleRow(
                    icon = Icons.Outlined.Radio,
                    title = "Autoplay radio",
                    subtitle = "Keep playing similar songs automatically",
                    checked = settings.autoplayRadio,
                    onCheckedChange = onAutoplayRadioChange
                )
            }
        }

        // Storage & Data
        item {
            SettingsGroup(title = "Storage") {
                SettingsActionRow(
                    icon = Icons.Outlined.Storage,
                    title = "Offline downloads",
                    subtitle = if (downloadBytes > 0L) {
                        "${formatBytes(downloadBytes)} used · Tap to clear all"
                    } else {
                        "No offline downloads"
                    },
                    onClick = if (downloadBytes > 0L) ({ pendingClearAction = "downloads" }) else null
                )
                HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 49.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.Lyrics,
                    title = "Clear lyrics cache",
                    subtitle = "Remove saved synced lyrics",
                    onClick = { pendingClearAction = "lyrics" }
                )
                HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 49.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.History,
                    title = "Clear listening history",
                    subtitle = "Remove recent playback entries",
                    onClick = { pendingClearAction = "history" }
                )
            }
        }

        // Support & Feedback
        item {
            SettingsGroup(title = "Feedback & About") {
                SettingsActionRow(
                    icon = Icons.Outlined.Feedback,
                    title = "Send feedback",
                    subtitle = "Report a bug, missing song, or suggest a feature",
                    onClick = onOpenFeedback
                )
                HorizontalDivider(color = extra.hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 49.dp))
                SettingsActionRow(
                    icon = Icons.Outlined.Code,
                    title = "Resovyn",
                    subtitle = "Version ${BuildConfig.VERSION_NAME} · Open Source (MIT)",
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Ravikiranurl/Resovyn"))
                            context.startActivity(intent)
                        }
                    }
                )
            }
        }
    }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    val extra = LocalResovynColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            ),
            color = extra.textMuted,
            modifier = Modifier.padding(start = 4.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(extra.surfaceElevated)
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
    val extra = LocalResovynColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = extra.accent, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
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
    val extra = LocalResovynColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = extra.accent, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
        }
        if (onClick != null) {
            Icon(Icons.Rounded.ChevronRight, null, tint = extra.textMuted, modifier = Modifier.size(19.dp))
        }
    }
}
