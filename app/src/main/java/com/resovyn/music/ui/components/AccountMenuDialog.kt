package com.resovyn.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.resovyn.music.BuildConfig
import com.resovyn.music.data.prefs.UserSettings
import com.resovyn.music.ui.theme.LocalResovynColors

/**
 * Material 3 Expressive Account & Quick-Menu modal matching the reference layout:
 * - Scalloped avatar card with account handle & sign-in/out button
 * - Compact Equalizer status pill row
 * - Grouped tonal cards for Statistics, Equalizer / Audio DSP, Settings, and Feedback
 * - Subtle version & MIT footer
 */
@Composable
fun AccountMenuDialog(
    settings: UserSettings,
    onDismiss: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFeedback: () -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(cs.surfaceContainerLow)
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Account Card (tight bottom radius for expressive grouped look)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                    .background(extra.surfaceContainerHigh)
                    .clickable {
                        onDismiss()
                        if (!settings.isSignedIn) onSignIn()
                    }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(ScallopBadgeShape)
                        .background(extra.accent.copy(alpha = 0.22f))
                        .border(2.5.dp, extra.accent, ScallopBadgeShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (settings.isSignedIn && !settings.ytAccountAvatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = settings.ytAccountAvatarUrl,
                            contentDescription = "Account avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(ScallopBadgeShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = extra.accent,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (settings.isSignedIn) {
                            settings.ytAccountName ?: "Google Account"
                        } else {
                            "Resovyn Guest"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (settings.isSignedIn) {
                            settings.ytAccountHandle?.takeIf { it.isNotBlank() } ?: "YouTube Music connected"
                        } else {
                            "Tap to sign in with Google"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        onDismiss()
                        if (settings.isSignedIn) onSignOut() else onSignIn()
                    }
                ) {
                    Icon(
                        imageVector = if (settings.isSignedIn) {
                            Icons.AutoMirrored.Rounded.Logout
                        } else {
                            Icons.AutoMirrored.Rounded.Login
                        },
                        contentDescription = if (settings.isSignedIn) "Sign out" else "Sign in",
                        tint = extra.accent
                    )
                }
            }

            // Compact tonal info row (quick Equalizer status)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                    .background(extra.surfaceContainerHigh)
                    .clickable {
                        onDismiss()
                        onOpenEqualizer()
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = extra.textMuted,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (settings.eqSettings.enabled) {
                        "EQ active · ${settings.eqSettings.preset.label} (Bass ${settings.eqSettings.bassBoostPercent}%)"
                    } else {
                        "Tap to open 5-band Equalizer & Bass"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = extra.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(2.dp))

            // Standalone pill row: Statistics
            ExpressiveMenuRow(
                icon = Icons.Rounded.ShowChart,
                label = "Statistics",
                shape = RoundedCornerShape(20.dp),
                onClick = {
                    onDismiss()
                    onOpenStatistics()
                }
            )

            // Grouped tonal stack: Equalizer / Audio, Feedback, Settings
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ExpressiveMenuRow(
                    icon = Icons.Outlined.Equalizer,
                    label = "Audio & Equalizer",
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
                    onClick = {
                        onDismiss()
                        onOpenEqualizer()
                    }
                )
                ExpressiveMenuRow(
                    icon = Icons.Outlined.Feedback,
                    label = "Feedback",
                    shape = RoundedCornerShape(6.dp),
                    onClick = {
                        onDismiss()
                        onOpenFeedback()
                    }
                )
                ExpressiveMenuRow(
                    icon = Icons.Outlined.Settings,
                    label = "Settings",
                    shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
                    onClick = {
                        onDismiss()
                        onOpenSettings()
                    }
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Resovyn (${BuildConfig.VERSION_NAME})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = extra.accent
            )
            Text(
                text = "MIT License · Open Source",
                style = MaterialTheme.typography.bodySmall,
                color = extra.textMuted
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun ExpressiveMenuRow(
    icon: ImageVector,
    label: String,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(extra.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = extra.accent,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onBackground
        )
    }
}
