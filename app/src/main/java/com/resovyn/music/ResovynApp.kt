package com.resovyn.music

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.resovyn.music.data.MusicRepository
import com.resovyn.music.data.db.ResovynDatabase
import com.resovyn.music.data.download.OfflineDownloadManager
import com.resovyn.music.data.innertube.InnerTubeClient
import com.resovyn.music.data.local.LocalMusicRepository
import com.resovyn.music.data.lyrics.LyricsClient
import com.resovyn.music.data.prefs.AppPreferences
import com.resovyn.music.data.spotify.SpotifyClient
import com.resovyn.music.playback.MusicPlayerController
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.util.concurrent.TimeUnit

class ResovynApp : Application(), SingletonImageLoader.Factory {
    lateinit var database: ResovynDatabase
        private set
    lateinit var repository: MusicRepository
        private set
    lateinit var playerController: MusicPlayerController
        private set
    lateinit var sharedHttpClient: OkHttpClient
        private set

    override fun onCreate() {
        super.onCreate()
        // Single pooled HTTP/2 client shared across API resolution, playback, and offline downloads
        val dispatcher = Dispatcher().apply {
            maxRequests = 32
            maxRequestsPerHost = 10
        }
        sharedHttpClient = OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectionPool(ConnectionPool(10, 3, TimeUnit.MINUTES))
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .retryOnConnectionFailure(true)
            .build()

        database = ResovynDatabase.getInstance(this)
        val innerTube = InnerTubeClient(sharedHttpClient)
        val lyricsClient = LyricsClient(database.lyricsDao(), innerTube, sharedHttpClient)
        val localMusicRepo = LocalMusicRepository(this)
        val downloadManager = OfflineDownloadManager(
            context = this,
            innerTubeClient = innerTube,
            downloadDao = database.downloadDao(),
            songDao = database.songDao(),
            sharedHttpClient = sharedHttpClient
        )
        val prefs = AppPreferences(this)
        val spotifyClient = SpotifyClient(sharedHttpClient)

        repository = MusicRepository(
            db = database,
            innerTube = innerTube,
            lyricsClient = lyricsClient,
            localMusicRepo = localMusicRepo,
            downloadManager = downloadManager,
            prefs = prefs,
            spotifyClient = spotifyClient
        )
        playerController = MusicPlayerController(this, repository)
    }

    /**
     * Global Coil 3 cache (25% RAM + 120 MB disk) so album artwork loads instantaneously on scroll.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(120L * 1024L * 1024L)
                    .build()
            }
            .crossfade(false)
            .build()
    }
}
