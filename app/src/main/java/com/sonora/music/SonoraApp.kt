package com.sonora.music

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.sonora.music.data.MusicRepository
import com.sonora.music.data.db.SonoraDatabase
import com.sonora.music.data.download.OfflineDownloadManager
import com.sonora.music.data.innertube.InnerTubeClient
import com.sonora.music.data.local.LocalMusicRepository
import com.sonora.music.data.lyrics.LyricsClient
import com.sonora.music.data.prefs.AppPreferences
import com.sonora.music.playback.MusicPlayerController
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.util.concurrent.TimeUnit

class SonoraApp : Application(), SingletonImageLoader.Factory {
    lateinit var database: SonoraDatabase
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

        database = SonoraDatabase.getInstance(this)
        val innerTube = InnerTubeClient(sharedHttpClient)
        val lyricsClient = LyricsClient(database.lyricsDao())
        val localMusicRepo = LocalMusicRepository(this)
        val downloadManager = OfflineDownloadManager(
            context = this,
            innerTubeClient = innerTube,
            downloadDao = database.downloadDao(),
            songDao = database.songDao(),
            sharedHttpClient = sharedHttpClient
        )
        val prefs = AppPreferences(this)

        repository = MusicRepository(
            db = database,
            innerTube = innerTube,
            lyricsClient = lyricsClient,
            localMusicRepo = localMusicRepo,
            downloadManager = downloadManager,
            prefs = prefs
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
            .crossfade(100)
            .build()
    }
}
