package com.resovyn.music.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.resovyn.music.BuildConfig
import com.resovyn.music.ui.theme.LocalResovynColors

private val FeedbackCategories = listOf(
    "Bug report",
    "Song not playing",
    "Feature idea",
    "Design / UI",
    "Other"
)

/**
 * Clean, 100% opaque in-app Feedback sheet supporting both phones and tablets.
 * Lets users pick a category, write a note, optionally attach device info,
 * and either open a pre-filled GitHub Issue or copy the report to clipboard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackBottomSheet(
    onDismiss: () -> Unit,
    onFeedbackCopied: () -> Unit
) {
    val context = LocalContext.current
    val extra = LocalResovynColors.current
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val config = LocalConfiguration.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCategory by remember { mutableStateOf(FeedbackCategories.first()) }
    var message by remember { mutableStateOf("") }
    var includeDeviceInfo by remember { mutableStateOf(true) }

    val deviceType = if (config.smallestScreenWidthDp >= 600) "Tablet" else "Phone"

    fun buildBody(): String = buildString {
        appendLine("**Category:** $selectedCategory")
        appendLine()
        appendLine(message.trim().ifBlank { "(Describe what happened or what you'd like to see)" })
        if (includeDeviceInfo) {
            appendLine()
            appendLine("---")
            appendLine("**App:** Resovyn v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("**Device:** ${Build.MANUFACTURER} ${Build.MODEL} ($deviceType, ${config.screenWidthDp}x${config.screenHeightDp}dp)")
            appendLine("**Android:** ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        contentColor = cs.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(extra.surfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Feedback, null, tint = extra.accent, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Send Feedback",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onBackground
                    )
                    Text(
                        text = "Report bugs, missing songs, or share ideas",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.textMuted
                    )
                }
            }

            // Category chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FeedbackCategories.forEach { cat ->
                    val selected = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) cs.onBackground else extra.surfaceElevated)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedCategory = cat
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) cs.background else cs.onBackground
                        )
                    }
                }
            }

            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Tell us what's on your mind") },
                placeholder = { Text("Example: Song name that didn't play, UI suggestion, or crash steps...") },
                minLines = 4,
                maxLines = 8,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(extra.surfaceElevated)
                    .clickable { includeDeviceInfo = !includeDeviceInfo }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Include device info",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onBackground
                    )
                    Text(
                        text = "Resovyn v${BuildConfig.VERSION_NAME} · $deviceType · Android ${Build.VERSION.RELEASE}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.textMuted
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = includeDeviceInfo,
                    onCheckedChange = { includeDeviceInfo = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = extra.accent)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Resovyn Feedback", buildBody()))
                        onFeedbackCopied()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val title = "[$selectedCategory] " + (message.trim().lineSequence().firstOrNull()?.take(60) ?: "Feedback")
                        val issueUrl = Uri.parse("https://github.com/Ravikiranurl/Resovyn/issues/new")
                            .buildUpon()
                            .appendQueryParameter("title", title)
                            .appendQueryParameter("body", buildBody())
                            .build()
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, issueUrl))
                        }
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extra.accent,
                        contentColor = cs.onPrimary
                    ),
                    modifier = Modifier.weight(1.4f).height(46.dp)
                ) {
                    Icon(Icons.Rounded.Send, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send Feedback", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
