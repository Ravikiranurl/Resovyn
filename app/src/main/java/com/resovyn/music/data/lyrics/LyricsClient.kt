package com.resovyn.music.data.lyrics

import com.resovyn.music.BuildConfig
import com.resovyn.music.data.db.LyricsCacheEntity
import com.resovyn.music.data.db.LyricsDao
import com.resovyn.music.data.innertube.InnerTubeClient
import com.resovyn.music.domain.LyricsResult
import com.resovyn.music.domain.Song
import com.resovyn.music.domain.parseLrcLyrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@Serializable
internal data class LrcLibResponse(
    val id: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val duration: Double? = null,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
    @SerialName("instrumental") val isInstrumental: Boolean = false
)

class LyricsClient(
    private val lyricsDao: LyricsDao,
    private val innerTubeClient: InnerTubeClient? = null,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val userAgent = "Resovyn/${BuildConfig.VERSION_NAME} (https://github.com/Ravikiranurl/Resovyn)"

    suspend fun getLyrics(song: Song): LyricsResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        lyricsDao.getBySongId(song.id)?.let { cached ->
            if (cached.source == SOURCE_NONE) {
                // Negative cache valid for 24 hours so missing tracks don't spam LRCLIB
                if (now - cached.cachedAt < NEGATIVE_CACHE_TTL_MS) {
                    return@withContext LyricsResult(source = SOURCE_NONE)
                }
            } else {
                return@withContext LyricsResult(
                    syncedLines = cached.syncedLrc?.let(::parseLrcLyrics).orEmpty(),
                    plainLyrics = cached.plainLyrics,
                    isInstrumental = cached.isInstrumental,
                    source = cached.source
                )
            }
        }

        val cleanTitle = cleanTrackTitle(song.title)
        val cleanArtist = cleanArtistName(song.artist)

        val exact = runCatching {
            val urlBuilder = "https://lrclib.net/api/get".toHttpUrl().newBuilder()
                .addQueryParameter("track_name", cleanTitle)
                .addQueryParameter("artist_name", cleanArtist)
            if (!song.album.isNullOrBlank()) {
                urlBuilder.addQueryParameter("album_name", song.album)
            }
            if (song.durationMs > 0L) {
                urlBuilder.addQueryParameter("duration", (song.durationMs / 1000L).toString())
            }
            fetchObject(urlBuilder.build().toString())
        }.getOrNull()

        val picked = exact ?: runCatching {
            val searchUrl = "https://lrclib.net/api/search".toHttpUrl().newBuilder()
                .addQueryParameter("q", "$cleanTitle $cleanArtist".trim())
                .build()
                .toString()
            val candidates = fetchSearchList(searchUrl)
            pickBestCandidate(candidates, cleanTitle, cleanArtist, song.durationMs)
        }.getOrNull()

        if (picked != null && (!picked.syncedLyrics.isNullOrBlank() || !picked.plainLyrics.isNullOrBlank() || picked.isInstrumental)) {
            lyricsDao.insert(
                LyricsCacheEntity(
                    songId = song.id,
                    syncedLrc = picked.syncedLyrics,
                    plainLyrics = picked.plainLyrics,
                    isInstrumental = picked.isInstrumental,
                    source = "LRCLIB",
                    cachedAt = now
                )
            )
            return@withContext LyricsResult(
                syncedLines = picked.syncedLyrics?.let(::parseLrcLyrics).orEmpty(),
                plainLyrics = picked.plainLyrics,
                isInstrumental = picked.isInstrumental,
                source = "LRCLIB"
            )
        }

        // Fallback: YouTube Music native lyrics (great for Bollywood, anime & regional tracks)
        if (!song.isLocal && innerTubeClient != null) {
            val ytLyrics = runCatching { innerTubeClient.fetchYouTubeLyrics(song.id) }.getOrNull()
            if (!ytLyrics.isNullOrBlank()) {
                lyricsDao.insert(
                    LyricsCacheEntity(
                        songId = song.id,
                        syncedLrc = null,
                        plainLyrics = ytLyrics,
                        isInstrumental = false,
                        source = "YouTube Music",
                        cachedAt = now
                    )
                )
                return@withContext LyricsResult(
                    plainLyrics = ytLyrics,
                    source = "YouTube Music"
                )
            }
        }

        // Negative cache miss for 24h
        lyricsDao.insert(
            LyricsCacheEntity(
                songId = song.id,
                source = SOURCE_NONE,
                cachedAt = now
            )
        )
        LyricsResult(source = SOURCE_NONE)
    }

    private fun fetchObject(url: String): LrcLibResponse? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()
        httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string().orEmpty()
            return json.decodeFromString<LrcLibResponse>(body)
        }
    }

    private fun fetchSearchList(url: String): List<LrcLibResponse> {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()
        httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string().orEmpty()
            return json.decodeFromString<List<LrcLibResponse>>(body)
        }
    }

    companion object {
        private const val SOURCE_NONE = "NONE"
        private const val NEGATIVE_CACHE_TTL_MS = 24L * 60L * 60L * 1000L

        internal fun cleanTrackTitle(raw: String): String {
            return raw
                .replace(Regex("\\s*\\((?:Official|Lyrics?|Audio|Video|Visualizer|HD|4K|Remaster(?:ed)?|Slowed|Reverb|From\\s+[^)]*|Music\\s+Video|Full\\s+Song|Theme)[^)]*\\)", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s*\\[(?:Official|Lyrics?|Audio|Video|Visualizer|HD|4K|Remaster(?:ed)?|Slowed|Reverb|Music\\s+Video)[^]]*]", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s*\\((?:feat|ft)\\.[^)]*\\)", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s*-\\s*(?:Official\\s+)?(?:Music\\s+)?(?:Video|Audio|Lyric\\s+Video|Remastered).*$", RegexOption.IGNORE_CASE), "")
                .substringBefore(" | ")
                .trim()
        }

        internal fun cleanArtistName(raw: String): String {
            return raw
                .substringBefore(",")
                .substringBefore("&")
                .substringBefore(" x ")
                .substringBefore(" feat.")
                .substringBefore(" ft.")
                .replace(" - Topic", "", ignoreCase = true)
                .trim()
        }

        internal fun pickBestCandidate(
            candidates: List<LrcLibResponse>,
            targetTitle: String,
            targetArtist: String,
            targetDurationMs: Long
        ): LrcLibResponse? {
            val usable = candidates.filter {
                !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() || it.isInstrumental
            }
            if (usable.isEmpty()) return null
            val tTitle = targetTitle.lowercase().trim()
            val tArtist = targetArtist.lowercase().trim()
            val targetSec = targetDurationMs / 1000.0

            return usable.maxByOrNull { c ->
                var score = 0.0
                val cTitle = c.trackName.orEmpty().lowercase().trim()
                val cArtist = c.artistName.orEmpty().lowercase().trim()

                if (cTitle == tTitle) score += 50.0
                else if (cTitle.contains(tTitle) || tTitle.contains(cTitle)) score += 28.0

                if (tArtist.isNotEmpty()) {
                    if (cArtist == tArtist) score += 35.0
                    else if (cArtist.contains(tArtist) || tArtist.contains(cArtist)) score += 20.0
                }

                if (targetSec > 0.0 && c.duration != null && c.duration > 0.0) {
                    val diff = abs(c.duration - targetSec)
                    score += when {
                        diff <= 2.0 -> 30.0
                        diff <= 5.0 -> 20.0
                        diff <= 10.0 -> 8.0
                        diff > 25.0 -> -35.0
                        else -> -10.0
                    }
                }

                if (!c.syncedLyrics.isNullOrBlank()) score += 12.0
                score
            }
        }
    }
}
