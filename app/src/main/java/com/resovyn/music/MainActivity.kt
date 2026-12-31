package com.resovyn.music

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.resovyn.music.domain.ThemeMode
import com.resovyn.music.ui.ResovynMainScreen
import com.resovyn.music.ui.ResovynViewModel
import com.resovyn.music.ui.theme.ResovynTheme

class MainActivity : ComponentActivity() {
    private var pendingDeepLinkText: String? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        pendingDeepLinkText = extractIncomingLink(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val vm: ResovynViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val accent by vm.accentColor.collectAsStateWithLifecycle()
            val isPlaying by vm.isCurrentlyPlaying.collectAsStateWithLifecycle()

            // Handle incoming YouTube / YouTube Music links & share intents
            LaunchedEffect(Unit) {
                pendingDeepLinkText?.let { text ->
                    pendingDeepLinkText = null
                    vm.handleIncomingLink(text)
                }
            }

            // Contextual notification permission: only ask once the user starts playing
            LaunchedEffect(isPlaying) {
                if (isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            // Opt-in peak refresh rate toggle (saves battery on LTPO displays when disabled)
            LaunchedEffect(settings.highRefreshRate) {
                applyRefreshRatePreference(settings.highRefreshRate)
            }

            LaunchedEffect(settings.themeMode) {
                if (settings.themeMode == ThemeMode.LIGHT) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                }
            }

            ResovynTheme(
                themeMode = settings.themeMode,
                dynamicAccentColor = accent,
                useDynamicAccent = settings.dynamicAccent
            ) {
                ResovynMainScreen(viewModel = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val link = extractIncomingLink(intent) ?: return
        // Forward to existing ViewModel via Activity recreation-safe singleton lookup
        (application as? ResovynApp)?.let { app ->
            val videoId = com.resovyn.music.data.innertube.InnerTubeClient.extractVideoIdFromUrl(link)
            if (!videoId.isNullOrBlank()) {
                app.playerController.playSong(
                    com.resovyn.music.domain.Song(
                        id = videoId,
                        title = "YouTube Track",
                        artist = "Loading..."
                    ),
                    sourceLabel = "Shared Link"
                )
            }
        }
    }

    private fun extractIncomingLink(intent: Intent?): String? {
        return when (intent?.action) {
            Intent.ACTION_VIEW -> intent.dataString
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        }
    }

    @Suppress("DEPRECATION")
    private fun applyRefreshRatePreference(forcePeak: Boolean) {
        runCatching {
            val lp = window.attributes
            if (!forcePeak) {
                lp.preferredDisplayModeId = 0
                lp.preferredRefreshRate = 0f
                window.attributes = lp
                return
            }
            val activeDisplay: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display ?: windowManager.defaultDisplay
            } else {
                windowManager.defaultDisplay
            }
            val currentMode = activeDisplay.mode
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: activeDisplay.supportedModes.maxByOrNull { it.refreshRate }
                ?: return

            lp.preferredDisplayModeId = bestMode.modeId
            lp.preferredRefreshRate = bestMode.refreshRate
            window.attributes = lp
        }
    }
}
