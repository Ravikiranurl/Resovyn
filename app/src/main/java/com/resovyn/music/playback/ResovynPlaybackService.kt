package com.resovyn.music.playback

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.resovyn.music.MainActivity
import com.resovyn.music.ResovynApp
import com.resovyn.music.domain.AudioQuality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

object PlaybackSourceBus {
    private val _sourceLabel = MutableStateFlow<Pair<String, String>?>(null)
    val sourceLabel: StateFlow<Pair<String, String>?> = _sourceLabel.asStateFlow()

    fun emit(songId: String, label: String) {
        _sourceLabel.value = songId to label
    }
}

object PlaybackEffectsBus {
    private val _eqSettings = MutableStateFlow<EqSettings?>(null)
    val eqSettings: StateFlow<EqSettings?> = _eqSettings.asStateFlow()

    fun emit(settings: EqSettings) {
        _eqSettings.value = settings
    }
}

@OptIn(UnstableApi::class)
class ResovynPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val audioEffects = AudioEffectsManager()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var currentQuality: AudioQuality = AudioQuality.HIGH
    private val lastResolvedUrl = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val lastResolvedSource = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val forceRefreshNext = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val pendingHlsSwap = java.util.concurrent.ConcurrentHashMap<String, String>()

    override fun onCreate() {
        super.onCreate()
        val app = application as ResovynApp

        val okHttp = app.sharedHttpClient.newBuilder()
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        val httpFactory = OkHttpDataSource.Factory(okHttp)
        val baseDataSourceFactory = DefaultDataSource.Factory(this, httpFactory)

        val resolvingFactory = ResolvingDataSource.Factory(baseDataSourceFactory) { dataSpec: DataSpec ->
            val uri = dataSpec.uri
            if (uri.scheme == RESOVYN_SCHEME && uri.host == RESOVYN_HOST) {
                val videoId = uri.lastPathSegment
                    ?: throw IOException("Missing videoId in resovyn URI")

                // Prefer completed offline download for instant offline playback
                val localPath = runBlocking {
                    app.repository.downloadManager.getLocalFilePath(videoId)
                }
                if (localPath != null) {
                    lastResolvedSource[videoId] = "Offline"
                    PlaybackSourceBus.emit(videoId, "Offline")
                    return@Factory dataSpec.withUri(Uri.fromFile(File(localPath)))
                }

                // Otherwise resolve live stream URL via verified multi-tier resolver
                val title = uri.getQueryParameter("title").orEmpty()
                val artist = uri.getQueryParameter("artist").orEmpty()
                val durMs = uri.getQueryParameter("dur")?.toLongOrNull() ?: 0L
                val forceRefresh = forceRefreshNext.remove(videoId)
                val resolved = runBlocking {
                    app.repository.innerTube.resolveAudioStream(
                        videoId = videoId,
                        quality = currentQuality,
                        forceRefresh = forceRefresh,
                        title = title,
                        artist = artist,
                        durationMs = durMs
                    )
                }
                lastResolvedUrl[videoId] = resolved.url
                lastResolvedSource[videoId] = resolved.sourceLabel
                PlaybackSourceBus.emit(videoId, resolved.sourceLabel)

                // If stream is HLS (.m3u8, e.g., SoundCloud), signal instant MediaItem swap so HlsMediaSource is used
                if (resolved.isHls) {
                    pendingHlsSwap[videoId] = resolved.url
                    throw IOException("$HLS_REDIRECT_MARKER:$videoId")
                }

                val headers = buildMap {
                    put("User-Agent", resolved.userAgent)
                    putAll(resolved.headers)
                }
                dataSpec.buildUpon()
                    .setUri(Uri.parse(resolved.url))
                    .setHttpRequestHeaders(headers)
                    .build()
            } else {
                dataSpec
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        // Tuned LoadControl for near-instant playback startup (~350ms initial buffer)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 45_000,
                /* bufferForPlaybackMs = */ 350,
                /* bufferForPlaybackAfterRebufferMs = */ 900
            )
            .build()

        // Inject Resovyn's built-in DSP equalizer directly into ExoPlayer's AudioSink PCM chain
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(false)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(audioEffects.processor))
                    .build()
            }
        }

        player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(resolvingFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val msg = error.cause?.message.orEmpty() + " " + error.message.orEmpty()
                val idx = player.currentMediaItemIndex
                val currentItem = player.currentMediaItem ?: return
                val videoId = currentItem.mediaId
                val hlsUrl = pendingHlsSwap.remove(videoId)
                if (hlsUrl != null && idx >= 0 && msg.contains(HLS_REDIRECT_MARKER)) {
                    serviceScope.launch {
                        val hlsItem = MediaItem.Builder()
                            .setMediaId(currentItem.mediaId)
                            .setUri(Uri.parse(hlsUrl))
                            .setMimeType(MimeTypes.APPLICATION_M3U8)
                            .setMediaMetadata(currentItem.mediaMetadata)
                            .build()
                        player.replaceMediaItem(idx, hlsItem)
                        player.prepare()
                        player.play()
                    }
                    return
                }
                val httpStatus = (error.cause as? HttpDataSource.InvalidResponseCodeException)?.responseCode
                val isYouTube = lastResolvedSource[videoId] == "YouTube"
                if (isYouTube && (httpStatus == 403 || httpStatus == 401 || httpStatus == 410 ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)
                ) {
                    app.repository.innerTube.markYouTubePlaybackFailed(videoId)
                }
            }
        })

        // Preload persisted audio settings and observe live EQ updates directly (zero IPC drops!)
        serviceScope.launch {
            runCatching {
                val saved = app.repository.settings.first()
                currentQuality = saved.audioQuality
                player.skipSilenceEnabled = saved.skipSilence
                if (PlaybackEffectsBus.eqSettings.value == null) {
                    PlaybackEffectsBus.emit(saved.eqSettings)
                }
            }
        }
        serviceScope.launch {
            PlaybackEffectsBus.eqSettings.collect { eq ->
                if (eq != null) {
                    audioEffects.applySettings(eq)
                }
            }
        }

        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(SessionCommand(CMD_SET_SKIP_SILENCE, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_QUALITY, Bundle.EMPTY))
                        .add(SessionCommand(CMD_INVALIDATE_AND_RETRY, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_EQ, Bundle.EMPTY))
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(commands)
                        .build()
                }

                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    when (customCommand.customAction) {
                        CMD_SET_SKIP_SILENCE -> {
                            val enabled = args.getBoolean(ARG_ENABLED, false)
                            player.skipSilenceEnabled = enabled
                        }
                        CMD_SET_QUALITY -> {
                            val qName = args.getString(ARG_QUALITY)
                            currentQuality = AudioQuality.entries.firstOrNull { it.name == qName }
                                ?: AudioQuality.HIGH
                        }
                        CMD_INVALIDATE_AND_RETRY -> {
                            val videoId = args.getString(ARG_VIDEO_ID)
                                ?: player.currentMediaItem?.mediaId
                            if (!videoId.isNullOrBlank()) {
                                val badUrl = lastResolvedUrl.remove(videoId)
                                val badSource = lastResolvedSource.remove(videoId)
                                if (badSource == "YouTube") {
                                    app.repository.innerTube.markYouTubePlaybackFailed(videoId)
                                }
                                app.repository.innerTube.invalidateStreamCache(videoId, badUrl)
                                forceRefreshNext.add(videoId)
                            }
                            player.prepare()
                            player.play()
                        }
                        CMD_SET_EQ -> {
                            val enabled = args.getBoolean(ARG_EQ_ENABLED, false)
                            val presetName = args.getString(ARG_EQ_PRESET)
                            val preset = EqPreset.entries.firstOrNull { it.name == presetName } ?: EqPreset.FLAT
                            val bands = args.getFloatArray(ARG_EQ_BANDS)?.toList()?.takeIf { it.size == 5 }
                                ?: preset.bandsDb
                            val bass = args.getInt(ARG_EQ_BASS, 0).coerceIn(0, 100)
                            val updated = EqSettings(
                                enabled = enabled,
                                preset = preset,
                                bandsDb = bands,
                                bassBoostPercent = bass
                            )
                            PlaybackEffectsBus.emit(updated)
                            audioEffects.applySettings(updated)
                        }
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val session = mediaSession
        if (session == null || !session.player.playWhenReady || session.player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        audioEffects.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        const val RESOVYN_SCHEME = "resovyn"
        const val RESOVYN_HOST = "stream"
        const val HLS_REDIRECT_MARKER = "RESOVYN_HLS_REDIRECT"
        const val CMD_SET_SKIP_SILENCE = "com.resovyn.music.SET_SKIP_SILENCE"
        const val CMD_SET_QUALITY = "com.resovyn.music.SET_QUALITY"
        const val CMD_SET_EQ = "com.resovyn.music.SET_EQ"
        const val CMD_INVALIDATE_AND_RETRY = "com.resovyn.music.INVALIDATE_AND_RETRY"
        const val ARG_ENABLED = "enabled"
        const val ARG_QUALITY = "quality"
        const val ARG_VIDEO_ID = "video_id"
        const val ARG_EQ_ENABLED = "eq_enabled"
        const val ARG_EQ_PRESET = "eq_preset"
        const val ARG_EQ_BANDS = "eq_bands"
        const val ARG_EQ_BASS = "eq_bass"

        fun buildStreamUri(
            videoId: String,
            title: String = "",
            artist: String = "",
            durationMs: Long = 0L
        ): Uri = Uri.Builder()
            .scheme(RESOVYN_SCHEME)
            .authority(RESOVYN_HOST)
            .appendPath(videoId)
            .appendQueryParameter("title", title)
            .appendQueryParameter("artist", artist)
            .appendQueryParameter("dur", durationMs.toString())
            .build()
    }
}
