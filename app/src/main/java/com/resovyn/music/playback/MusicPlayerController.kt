package com.resovyn.music.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.resovyn.music.data.MusicRepository
import com.resovyn.music.domain.AudioQuality
import com.resovyn.music.domain.PlaybackRepeatMode
import com.resovyn.music.domain.SleepTimerOption
import com.resovyn.music.domain.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
private data class PersistedQueueState(
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = 0,
    val sourceLabel: String = "Up Next",
    val positionMs: Long = 0L
)

data class PlayerUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val queueSourceLabel: String = "Up Next",
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: PlaybackRepeatMode = PlaybackRepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null,
    val activeSourceLabel: String? = null,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepTimerRemainingSec: Int = 0
)

class MusicPlayerController(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaController: MediaController? = null
    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var radioJob: Job? = null
    private var prefetchJob: Job? = null
    private var saveQueueJob: Job? = null
    private var pauseAfterTrack: Boolean = false
    private var lastRecordedSongId: String? = null
    private var pendingAction: (() -> Unit)? = null
    private var autoRetryCount: Int = 0
    private var lastErrorSongId: String? = null

    private val queueJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val queueFile: File
        get() = File(context.filesDir, "last_queue.json")

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val songLookup = LinkedHashMap<String, Song>()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                autoRetryCount = 0
                lastErrorSongId = null
                _state.update { it.copy(errorMessage = null) }
                startPositionPolling()
                prefetchNextInQueue()
                saveQueueAsync()
                _state.value.currentSong?.let { song ->
                    if (lastRecordedSongId != song.id) {
                        lastRecordedSongId = song.id
                        scope.launch { repository.recordPlay(song) }
                    }
                }
            } else {
                stopPositionPolling()
                saveQueueAsync()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = resolveDuration(it.currentSong)
                )
            }
            if (playbackState == Player.STATE_ENDED && pauseAfterTrack) {
                cancelSleepTimer()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val prevId = _state.value.currentSong?.id
            if (pauseAfterTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                mediaController?.pause()
                cancelSleepTimer()
            }
            if (mediaItem?.mediaId != prevId) {
                autoRetryCount = 0
                lastErrorSongId = null
            }
            syncFromController()
            _state.value.currentSong?.let { song ->
                if (song.id != prevId) {
                    _state.update {
                        it.copy(
                            errorMessage = null,
                            positionMs = 0L,
                            activeSourceLabel = if (song.isLocal) "On Device" else null
                        )
                    }
                }
                if (lastRecordedSongId != song.id) {
                    lastRecordedSongId = song.id
                    scope.launch { repository.recordPlay(song) }
                }
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode.toDomain()) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val combinedMsg = error.cause?.message.orEmpty() + " " + error.message.orEmpty()
            if (combinedMsg.contains(ResovynPlaybackService.HLS_REDIRECT_MARKER)) {
                // Silent instant swap to SoundCloud HLS MediaSource in ResovynPlaybackService
                _state.update { it.copy(isBuffering = true, errorMessage = null) }
                return
            }
            val songId = _state.value.currentSong?.id
            if (songId != null && songId != lastErrorSongId) {
                lastErrorSongId = songId
                autoRetryCount = 0
            }
            if (songId != null && autoRetryCount < MAX_AUTO_RETRIES) {
                autoRetryCount++
                _state.update {
                    it.copy(
                        isBuffering = true,
                        isPlaying = false,
                        errorMessage = "Finding best stream ($autoRetryCount/$MAX_AUTO_RETRIES)..."
                    )
                }
                scope.launch {
                    delay(350L)
                    if (_state.value.currentSong?.id == songId) {
                        invalidateAndRetryCurrent(songId)
                    }
                }
            } else {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "Couldn't play this track. Tap Retry or Next."
                    )
                }
            }
        }
    }

    init {
        connect()
        scope.launch {
            PlaybackSourceBus.sourceLabel.collect { pair ->
                if (pair != null && pair.first == _state.value.currentSong?.id) {
                    _state.update { it.copy(activeSourceLabel = pair.second) }
                }
            }
        }
    }

    fun connect() {
        val token = SessionToken(context, ComponentName(context, ResovynPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    syncFromController()
                    if (controller.mediaItemCount == 0 && pendingAction == null) {
                        restoreQueueIfEmpty(controller)
                    }
                    scope.launch {
                        val settings = repository.settings.first()
                        applySkipSilence(settings.skipSilence)
                        applyAudioQuality(settings.audioQuality)
                        applyEqSettings(settings.eqSettings)
                    }
                    pendingAction?.let { action ->
                        pendingAction = null
                        action()
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun playSong(song: Song, sourceLabel: String = "Quick Picks", loadRadio: Boolean = true) {
        val controller = mediaController
        if (controller == null) {
            pendingAction = { playSong(song, sourceLabel, loadRadio) }
            connect()
            return
        }
        songLookup[song.id] = song
        val item = song.toMediaItem()
        _state.update {
            it.copy(
                currentSong = song,
                queue = listOf(song),
                queueSourceLabel = sourceLabel,
                currentIndex = 0,
                positionMs = 0L,
                durationMs = song.durationMs,
                errorMessage = null,
                isBuffering = true
            )
        }
        controller.setMediaItem(item)
        controller.prepare()
        controller.play()

        if (loadRadio && !song.isLocal && !song.id.startsWith("saavn_")) {
            radioJob?.cancel()
            radioJob = scope.launch {
                val settings = repository.settings.first()
                if (!settings.autoplayRadio) return@launch
                runCatching { repository.fetchRadio(song.id) }
                    .getOrNull()
                    ?.filter { it.id != song.id }
                    ?.take(25)
                    ?.let { radioSongs ->
                        if (radioSongs.isNotEmpty() && _state.value.currentSong?.id == song.id) {
                            radioSongs.forEach { songLookup[it.id] = it }
                            val items = radioSongs.map { it.toMediaItem() }
                            controller.addMediaItems(items)
                            _state.update { st -> st.copy(queue = st.queue + radioSongs) }
                        }
                    }
            }
        }
    }

    fun playQueue(
        songs: List<Song>,
        startIndex: Int = 0,
        sourceLabel: String = "Playlist",
        shuffle: Boolean = false
    ) {
        if (songs.isEmpty()) return
        val controller = mediaController
        if (controller == null) {
            pendingAction = { playQueue(songs, startIndex, sourceLabel, shuffle) }
            connect()
            return
        }
        radioJob?.cancel()
        val safeList = if (shuffle) songs.shuffled() else songs
        val safeIdx = if (shuffle) 0 else startIndex.coerceIn(0, safeList.lastIndex)
        safeList.forEach { songLookup[it.id] = it }
        val items = safeList.map { it.toMediaItem() }

        _state.update {
            it.copy(
                currentSong = safeList[safeIdx],
                queue = safeList,
                queueSourceLabel = sourceLabel,
                currentIndex = safeIdx,
                positionMs = 0L,
                durationMs = safeList[safeIdx].durationMs,
                errorMessage = null,
                isBuffering = true
            )
        }
        controller.setMediaItems(items, safeIdx, 0L)
        controller.prepare()
        controller.play()
    }

    fun addToQueueNext(song: Song) {
        val controller = mediaController ?: return
        songLookup[song.id] = song
        if (controller.mediaItemCount == 0) {
            playSong(song, sourceLabel = "Queue", loadRadio = false)
            return
        }
        val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(controller.mediaItemCount)
        controller.addMediaItem(insertIndex, song.toMediaItem())
        _state.update { st ->
            val mutable = st.queue.toMutableList()
            mutable.add(insertIndex.coerceIn(0, mutable.size), song)
            st.copy(queue = mutable)
        }
    }

    fun addToQueueEnd(song: Song) {
        val controller = mediaController ?: return
        songLookup[song.id] = song
        if (controller.mediaItemCount == 0) {
            playSong(song, sourceLabel = "Queue", loadRadio = false)
            return
        }
        controller.addMediaItem(song.toMediaItem())
        _state.update { it.copy(queue = it.queue + song) }
    }

    fun skipToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.prepare()
            controller.play()
            syncFromController()
        }
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount && index != controller.currentMediaItemIndex) {
            controller.removeMediaItem(index)
            syncFromController()
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        if (fromIndex == toIndex) return
        if (fromIndex !in 0 until controller.mediaItemCount || toIndex !in 0 until controller.mediaItemCount) return
        controller.moveMediaItem(fromIndex, toIndex)
        syncFromController()
    }

    fun clearQueue() {
        val controller = mediaController ?: return
        val currentIdx = controller.currentMediaItemIndex
        if (currentIdx < 0 || controller.mediaItemCount <= 1) return
        if (currentIdx < controller.mediaItemCount - 1) {
            controller.removeMediaItems(currentIdx + 1, controller.mediaItemCount)
        }
        if (currentIdx > 0) {
            controller.removeMediaItems(0, currentIdx)
        }
        syncFromController()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun retryCurrent() {
        val songId = _state.value.currentSong?.id
        autoRetryCount = 0
        lastErrorSongId = songId
        _state.update { it.copy(errorMessage = null, isBuffering = true) }
        invalidateAndRetryCurrent(songId)
    }

    private fun invalidateAndRetryCurrent(songId: String?) {
        val controller = mediaController ?: return
        val args = Bundle().apply {
            if (!songId.isNullOrBlank()) putString(ResovynPlaybackService.ARG_VIDEO_ID, songId)
        }
        controller.sendCustomCommand(
            SessionCommand(ResovynPlaybackService.CMD_INVALIDATE_AND_RETRY, Bundle.EMPTY),
            args
        )
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val target = positionMs.coerceAtLeast(0L)
        controller.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekToDefaultPosition(0)
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L || !controller.hasPreviousMediaItem()) {
            controller.seekTo(0L)
        } else {
            controller.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        mediaController?.setPlaybackSpeed(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun applySkipSilence(enabled: Boolean) {
        val controller = mediaController ?: return
        val args = Bundle().apply { putBoolean(ResovynPlaybackService.ARG_ENABLED, enabled) }
        controller.sendCustomCommand(SessionCommand(ResovynPlaybackService.CMD_SET_SKIP_SILENCE, Bundle.EMPTY), args)
    }

    fun applyAudioQuality(quality: AudioQuality) {
        val controller = mediaController ?: return
        val args = Bundle().apply { putString(ResovynPlaybackService.ARG_QUALITY, quality.name) }
        controller.sendCustomCommand(SessionCommand(ResovynPlaybackService.CMD_SET_QUALITY, Bundle.EMPTY), args)
    }

    fun applyEqSettings(eq: EqSettings) {
        PlaybackEffectsBus.emit(eq)
        val controller = mediaController ?: return
        val args = Bundle().apply {
            putBoolean(ResovynPlaybackService.ARG_EQ_ENABLED, eq.enabled)
            putString(ResovynPlaybackService.ARG_EQ_PRESET, eq.preset.name)
            putFloatArray(ResovynPlaybackService.ARG_EQ_BANDS, eq.bandsDb.toFloatArray())
            putInt(ResovynPlaybackService.ARG_EQ_BASS, eq.bassBoostPercent)
        }
        controller.sendCustomCommand(SessionCommand(ResovynPlaybackService.CMD_SET_EQ, Bundle.EMPTY), args)
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        pauseAfterTrack = false
        when (option) {
            SleepTimerOption.OFF -> {
                _state.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = 0) }
            }
            SleepTimerOption.END_OF_TRACK -> {
                pauseAfterTrack = true
                _state.update { it.copy(sleepTimerOption = option, sleepTimerRemainingSec = 0) }
            }
            else -> {
                val totalSeconds = (option.durationMinutes ?: 0) * 60
                _state.update { it.copy(sleepTimerOption = option, sleepTimerRemainingSec = totalSeconds) }
                sleepTimerJob = scope.launch {
                    var remaining = totalSeconds
                    while (remaining > 0) {
                        delay(1000L)
                        remaining--
                        _state.update { it.copy(sleepTimerRemainingSec = remaining) }
                    }
                    mediaController?.pause()
                    _state.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = 0) }
                }
            }
        }
    }

    private fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        pauseAfterTrack = false
        _state.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = 0) }
    }

    private fun syncFromController() {
        val controller = mediaController ?: return
        val queue = (0 until controller.mediaItemCount).mapNotNull { idx ->
            val item = controller.getMediaItemAt(idx)
            songLookup[item.mediaId] ?: item.toFallbackSong()
        }
        val currentIdx = controller.currentMediaItemIndex
        val current = queue.getOrNull(currentIdx)
        _state.update {
            it.copy(
                queue = queue,
                currentIndex = currentIdx,
                currentSong = current,
                isPlaying = controller.isPlaying,
                durationMs = resolveDuration(current),
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                bufferedPositionMs = controller.bufferedPosition.coerceAtLeast(0L),
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode.toDomain()
            )
        }
    }

    private fun resolveDuration(song: Song?): Long {
        val controllerDur = mediaController?.duration ?: 0L
        return if (controllerDur > 0L) controllerDur else song?.durationMs ?: 0L
    }

    private fun startPositionPolling() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (true) {
                val controller = mediaController
                if (controller != null) {
                    _state.update {
                        it.copy(
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                            bufferedPositionMs = controller.bufferedPosition.coerceAtLeast(0L),
                            durationMs = resolveDuration(it.currentSong)
                        )
                    }
                }
                delay(500L)
            }
        }
    }

    private fun stopPositionPolling() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun prefetchNextInQueue() {
        val st = _state.value
        val nextIdx = st.currentIndex + 1
        val nextSong = st.queue.getOrNull(nextIdx) ?: return
        if (nextSong.isLocal) return
        prefetchJob?.cancel()
        prefetchJob = scope.launch(Dispatchers.IO) {
            val quality = runCatching { repository.settings.first().audioQuality }.getOrDefault(AudioQuality.HIGH)
            repository.innerTube.prefetchStream(
                videoId = nextSong.id,
                quality = quality,
                title = nextSong.title,
                artist = nextSong.displayArtist,
                durationMs = nextSong.durationMs
            )
        }
    }

    private fun saveQueueAsync() {
        val st = _state.value
        if (st.queue.isEmpty() || st.currentIndex < 0) return
        val snapshot = PersistedQueueState(
            queue = st.queue.take(50),
            currentIndex = st.currentIndex.coerceIn(0, (st.queue.size.coerceAtMost(50) - 1).coerceAtLeast(0)),
            sourceLabel = st.queueSourceLabel,
            positionMs = (mediaController?.currentPosition ?: st.positionMs).coerceAtLeast(0L)
        )
        saveQueueJob?.cancel()
        saveQueueJob = scope.launch(Dispatchers.IO) {
            delay(300L)
            runCatching {
                queueFile.writeText(queueJson.encodeToString(snapshot))
            }
        }
    }

    private fun restoreQueueIfEmpty(controller: MediaController) {
        scope.launch(Dispatchers.IO) {
            val restored = runCatching {
                if (!queueFile.exists()) return@launch
                queueJson.decodeFromString<PersistedQueueState>(queueFile.readText())
            }.getOrNull() ?: return@launch
            if (restored.queue.isEmpty()) return@launch
            val safeIdx = restored.currentIndex.coerceIn(0, restored.queue.lastIndex)
            val currentSong = restored.queue[safeIdx]
            scope.launch(Dispatchers.Main.immediate) {
                if (controller.mediaItemCount > 0 || _state.value.currentSong != null) return@launch
                restored.queue.forEach { songLookup[it.id] = it }
                val items = restored.queue.map { it.toMediaItem() }
                controller.setMediaItems(items, safeIdx, restored.positionMs)
                // Show immediately in the mini-player paused without wasting network until user taps Play
                _state.update {
                    it.copy(
                        currentSong = currentSong,
                        queue = restored.queue,
                        queueSourceLabel = restored.sourceLabel,
                        currentIndex = safeIdx,
                        positionMs = restored.positionMs,
                        durationMs = currentSong.durationMs,
                        isPlaying = false,
                        isBuffering = false
                    )
                }
            }
        }
    }

    private fun Song.toMediaItem(): MediaItem {
        val uri = if (isLocal && !localUri.isNullOrBlank()) {
            Uri.parse(localUri)
        } else {
            ResovynPlaybackService.buildStreamUri(
                videoId = id,
                title = title,
                artist = displayArtist,
                durationMs = durationMs
            )
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(displayArtist)
            .setAlbumTitle(album)
            .setArtworkUri(highResThumbnailUrl?.let(Uri::parse))
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun MediaItem.toFallbackSong(): Song {
        val meta = mediaMetadata
        return Song(
            id = mediaId,
            title = meta.title?.toString().orEmpty(),
            artist = meta.artist?.toString().orEmpty(),
            album = meta.albumTitle?.toString(),
            thumbnailUrl = meta.artworkUri?.toString()
        )
    }

    private fun Int.toDomain(): PlaybackRepeatMode = when (this) {
        Player.REPEAT_MODE_ALL -> PlaybackRepeatMode.ALL
        Player.REPEAT_MODE_ONE -> PlaybackRepeatMode.ONE
        else -> PlaybackRepeatMode.OFF
    }

    fun release() {
        stopPositionPolling()
        sleepTimerJob?.cancel()
        radioJob?.cancel()
        prefetchJob?.cancel()
        saveQueueJob?.cancel()
        mediaController?.release()
        mediaController = null
    }

    companion object {
        private const val MAX_AUTO_RETRIES = 2
    }
}
