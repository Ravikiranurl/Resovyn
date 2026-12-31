package com.resovyn.music.data.download

import android.content.Context
import com.resovyn.music.data.db.DownloadDao
import com.resovyn.music.data.db.DownloadEntity
import com.resovyn.music.data.db.SongDao
import com.resovyn.music.data.db.SongEntity
import com.resovyn.music.data.innertube.InnerTubeClient
import com.resovyn.music.domain.AudioQuality
import com.resovyn.music.domain.DownloadInfo
import com.resovyn.music.domain.DownloadState
import com.resovyn.music.domain.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class OfflineDownloadManager(
    private val context: Context,
    private val innerTubeClient: InnerTubeClient,
    private val downloadDao: DownloadDao,
    private val songDao: SongDao,
    sharedHttpClient: OkHttpClient = OkHttpClient()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = sharedHttpClient.newBuilder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }

    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val _activeDownloads = MutableStateFlow<Map<String, DownloadInfo>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, DownloadInfo>> = _activeDownloads.asStateFlow()

    val downloadedIds: Flow<List<String>> = downloadDao.observeDownloadedIds()
    val totalBytes: Flow<Long> = downloadDao.observeTotalDownloadBytes()

    suspend fun getLocalFilePath(songId: String): String? {
        val entry = downloadDao.getBySongId(songId) ?: return null
        val file = File(entry.filePath)
        return if (file.exists() && file.length() > 0L) file.absolutePath else null
    }

    fun startDownload(song: Song, quality: AudioQuality = AudioQuality.HIGH) {
        if (song.isLocal) return
        val existing = _activeDownloads.value[song.id]
        if (existing?.state == DownloadState.DOWNLOADING || existing?.state == DownloadState.QUEUED) return

        _activeDownloads.update {
            it + (song.id to DownloadInfo(song.id, DownloadState.DOWNLOADING, 0.02f))
        }

        val job = scope.launch {
            try {
                songDao.upsertPreservingState(SongEntity.fromDomain(song))
                val resolved = innerTubeClient.resolveAudioStream(
                    videoId = song.id,
                    quality = quality,
                    forceRefresh = true,
                    title = song.title,
                    artist = song.displayArtist,
                    durationMs = song.durationMs
                )

                val outFile: File = if (resolved.isHls) {
                    downloadHlsStream(song.id, resolved.url, resolved.userAgent, resolved.headers)
                } else {
                    val ext = when {
                        resolved.mimeType.contains("webm") -> "webm"
                        resolved.mimeType.contains("mpeg") -> "mp3"
                        else -> "m4a"
                    }
                    downloadProgressiveStream(
                        songId = song.id,
                        url = resolved.url,
                        userAgent = resolved.userAgent,
                        headers = resolved.headers,
                        expectedLength = resolved.contentLength,
                        ext = ext
                    )
                }

                downloadDao.insert(
                    DownloadEntity(
                        songId = song.id,
                        filePath = outFile.absolutePath,
                        sizeBytes = outFile.length()
                    )
                )
                _activeDownloads.update {
                    it + (song.id to DownloadInfo(song.id, DownloadState.COMPLETED, 1f, outFile.absolutePath, outFile.length()))
                }
            } catch (_: CancellationException) {
                File(downloadsDir, "${song.id}.tmp").delete()
                _activeDownloads.update { it - song.id }
            } catch (_: Throwable) {
                File(downloadsDir, "${song.id}.tmp").delete()
                _activeDownloads.update {
                    it + (song.id to DownloadInfo(song.id, DownloadState.FAILED, 0f))
                }
            } finally {
                activeJobs.remove(song.id)
            }
        }
        activeJobs[song.id] = job
    }

    fun cancelDownload(songId: String) {
        activeJobs.remove(songId)?.cancel()
        File(downloadsDir, "$songId.tmp").delete()
        _activeDownloads.update { it - songId }
    }

    private suspend fun downloadProgressiveStream(
        songId: String,
        url: String,
        userAgent: String,
        headers: Map<String, String>,
        expectedLength: Long,
        ext: String
    ): File = coroutineScope {
        val outFile = File(downloadsDir, "$songId.$ext")
        val tmpFile = File(downloadsDir, "$songId.tmp")

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .apply { headers.forEach { (k, v) -> header(k, v) } }
            .build()

        httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Download failed (${resp.code})")
            val body = resp.body ?: throw IllegalStateException("Empty stream body")
            val total = body.contentLength().takeIf { it > 0L } ?: expectedLength
            var copied = 0L
            var lastEmit = 0f

            body.byteStream().use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(32 * 1024)
                    while (isActive) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        copied += read
                        if (total > 0L) {
                            val progress = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            if (progress - lastEmit >= 0.04f || progress >= 1f) {
                                lastEmit = progress
                                _activeDownloads.update {
                                    it + (songId to DownloadInfo(songId, DownloadState.DOWNLOADING, progress))
                                }
                            }
                        }
                    }
                }
            }
        }
        if (!isActive) throw CancellationException("Cancelled")
        if (outFile.exists()) outFile.delete()
        if (!tmpFile.renameTo(outFile)) throw IllegalStateException("Failed to save download")
        outFile
    }

    /**
     * Downloads HLS audio playlists (including variant master playlists) concurrently (up to 4
     * segments at a time) into a single playable offline file.
     */
    private suspend fun downloadHlsStream(
        songId: String,
        playlistUrl: String,
        userAgent: String,
        headers: Map<String, String>
    ): File = coroutineScope {
        val resolvedPlaylistUrl = resolveMediaPlaylistUrl(playlistUrl, userAgent, headers)
        val baseHttpUrl = resolvedPlaylistUrl.toHttpUrlOrNull()
        val m3u8 = fetchText(resolvedPlaylistUrl, userAgent, headers)

        val lines = m3u8.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val mapLine = lines.firstOrNull { it.startsWith("#EXT-X-MAP:") }
        val initUri = mapLine?.let { Regex("URI=\"([^\"]+)\"").find(it)?.groupValues?.get(1) }
        val segmentUris = lines.filter { !it.startsWith("#") }
        if (segmentUris.isEmpty()) throw IllegalStateException("Empty HLS playlist")

        fun resolve(uri: String): String =
            if (uri.startsWith("http://") || uri.startsWith("https://")) uri
            else baseHttpUrl?.resolve(uri)?.toString() ?: uri

        val ext = if (initUri != null) "m4a" else "ts"
        val outFile = File(downloadsDir, "$songId.$ext")
        val tmpFile = File(downloadsDir, "$songId.tmp")

        val allParts = buildList {
            if (initUri != null) add(resolve(initUri))
            segmentUris.forEach { add(resolve(it)) }
        }

        val sem = Semaphore(4)
        val done = AtomicInteger(0)
        val partBytes = allParts.mapIndexed { idx, partUrl ->
            async(Dispatchers.IO) {
                sem.withPermit {
                    val partReq = Request.Builder()
                        .url(partUrl)
                        .header("User-Agent", userAgent)
                        .apply { headers.forEach { (k, v) -> header(k, v) } }
                        .build()
                    val bytes = httpClient.newCall(partReq).execute().use { partResp ->
                        if (!partResp.isSuccessful) throw IllegalStateException("Segment error (${partResp.code})")
                        partResp.body?.bytes() ?: ByteArray(0)
                    }
                    val progress = (done.incrementAndGet().toFloat() / allParts.size.toFloat()).coerceIn(0f, 1f)
                    _activeDownloads.update {
                        it + (songId to DownloadInfo(songId, DownloadState.DOWNLOADING, progress))
                    }
                    idx to bytes
                }
            }
        }.awaitAll().sortedBy { it.first }

        FileOutputStream(tmpFile).use { output ->
            for ((_, bytes) in partBytes) {
                output.write(bytes)
            }
        }

        if (outFile.exists()) outFile.delete()
        if (!tmpFile.renameTo(outFile)) throw IllegalStateException("Failed to finalize HLS download")
        outFile
    }

    private fun resolveMediaPlaylistUrl(
        playlistUrl: String,
        userAgent: String,
        headers: Map<String, String>
    ): String {
        val text = fetchText(playlistUrl, userAgent, headers)
        if (!text.contains("#EXT-X-STREAM-INF")) return playlistUrl
        val base = playlistUrl.toHttpUrlOrNull()
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        var bestBandwidth = -1
        var bestUri: String? = null
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXT-X-STREAM-INF")) {
                val bw = Regex("BANDWIDTH=(\\d+)").find(line)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                val next = lines.getOrNull(i + 1)
                if (next != null && !next.startsWith("#") && bw >= bestBandwidth) {
                    bestBandwidth = bw
                    bestUri = if (next.startsWith("http://") || next.startsWith("https://")) next
                    else base?.resolve(next)?.toString() ?: next
                }
            }
            i++
        }
        return bestUri ?: playlistUrl
    }

    private fun fetchText(url: String, userAgent: String, headers: Map<String, String>): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .apply { headers.forEach { (k, v) -> header(k, v) } }
            .build()
        return httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HLS playlist error (${resp.code})")
            resp.body?.string().orEmpty()
        }
    }

    suspend fun removeDownload(songId: String) {
        cancelDownload(songId)
        downloadDao.getBySongId(songId)?.let { entity ->
            File(entity.filePath).delete()
        }
        downloadDao.deleteBySongId(songId)
        _activeDownloads.update { it - songId }
    }

    suspend fun clearAllDownloads() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        downloadsDir.listFiles()?.forEach { it.delete() }
        downloadDao.clearAll()
        _activeDownloads.value = emptyMap()
    }
}
