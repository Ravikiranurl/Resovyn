package com.resovyn.music.data.innertube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Emergency fallback resolving full-length, non-snipped audio streams from SoundCloud's public API v2
 * if all YouTube InnerTube clients fail for a specific track.
 */
class SoundCloudClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val probeClient = httpClient.newBuilder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile
    private var cachedClientId: String? = null

    @Volatile
    private var clientIdFetchedAtMs: Long = 0L

    private fun ensureClientId(forceRefresh: Boolean = false): String? {
        val now = System.currentTimeMillis()
        val existing = cachedClientId
        if (!forceRefresh && !existing.isNullOrBlank() && now - clientIdFetchedAtMs < 6 * 3_600_000L) {
            return existing
        }
        return runCatching {
            val homeReq = Request.Builder()
                .url("https://soundcloud.com/")
                .header("User-Agent", DESKTOP_UA)
                .build()
            val html = httpClient.newCall(homeReq).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                resp.body?.string().orEmpty()
            }
            val jsUrls = Regex("""https://a-v2\.sndcdn\.com/assets/[^"]+\.js""")
                .findAll(html)
                .map { it.value }
                .toList()
                .takeLast(6)
                .reversed()

            for (jsUrl in jsUrls) {
                val jsBody = runCatching {
                    httpClient.newCall(
                        Request.Builder().url(jsUrl).header("User-Agent", DESKTOP_UA).build()
                    ).execute().use { r ->
                        if (r.isSuccessful) r.body?.string().orEmpty() else ""
                    }
                }.getOrDefault("")
                val match = Regex("client_id:\"([a-zA-Z0-9]{32})\"").find(jsBody)
                    ?: Regex("client_id=([a-zA-Z0-9]{32})").find(jsBody)
                if (match != null) {
                    val found = match.groupValues[1]
                    cachedClientId = found
                    clientIdFetchedAtMs = now
                    return@runCatching found
                }
            }
            null
        }.getOrNull()
    }

    suspend fun resolveStream(
        title: String,
        artist: String,
        durationMs: Long,
        excludedUrls: Set<String> = emptySet()
    ): ResolvedStream? = withContext(Dispatchers.IO) {
        val cleanTitle = cleanQueryTitle(title)
        if (cleanTitle.isBlank()) return@withContext null

        val cleanArtist = cleanArtistName(artist)
        val queries = buildList {
            if (cleanArtist.isNotBlank()) add("$cleanTitle $cleanArtist")
            add(cleanTitle)
            // Fallback to first 3 core words for verbose YouTube AMV/remix titles
            val shortWords = cleanTitle.split(" ").filter { it.length >= 2 }.take(3).joinToString(" ")
            if (shortWords.length >= 4 && shortWords != cleanTitle) add(shortWords)
        }.distinct()

        var clientId = ensureClientId() ?: return@withContext null

        for (query in queries) {
            var searchResp = searchTracks(query, clientId)
            if (searchResp.first == 401 || searchResp.first == 403) {
                clientId = ensureClientId(forceRefresh = true) ?: return@withContext null
                searchResp = searchTracks(query, clientId)
            }
            val tracks = searchResp.second
            if (tracks.isEmpty()) continue

            val targetTitleNorm = normalize(cleanTitle)
            val targetArtistNorm = normalize(cleanArtist)

            val ranked = tracks.mapNotNull { track ->
                val trTitle = track.scStr("title").orEmpty()
                val trUser = track.scObj("user")?.scStr("username").orEmpty()
                val trDur = track.scLong("duration") ?: 0L
                val transcodings = track.scObj("media")?.scArr("transcodings").orEmpty()
                if (transcodings.isEmpty()) return@mapNotNull null

                val score = scoreTrack(
                    targetTitleNorm = targetTitleNorm,
                    targetArtistNorm = targetArtistNorm,
                    targetDurMs = durationMs,
                    candTitleNorm = normalize(trTitle),
                    candArtistNorm = normalize(trUser),
                    candDurMs = trDur,
                    rawTargetTitle = cleanTitle,
                    rawCandTitle = trTitle
                )
                if (score >= 25) track to score else null
            }.sortedByDescending { it.second }

            for ((track, _) in ranked.take(4)) {
                val stream = resolveTrackTranscoding(track, clientId, excludedUrls)
                if (stream != null) return@withContext stream
            }
        }
        null
    }

    private fun searchTracks(query: String, clientId: String): Pair<Int, List<JsonObject>> {
        val url = "https://api-v2.soundcloud.com/search/tracks".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("client_id", clientId)
            .addQueryParameter("limit", "8")
            .build()
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_UA)
            .header("Accept", "application/json")
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return resp.code to emptyList()
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val col = root.scArr("collection").orEmpty().mapNotNull { it.scObj() }
                resp.code to col
            }
        }.getOrDefault(-1 to emptyList())
    }

    private fun resolveTrackTranscoding(
        track: JsonObject,
        clientId: String,
        excludedUrls: Set<String>
    ): ResolvedStream? {
        val transcodings = track.scObj("media")?.scArr("transcodings")
            .orEmpty()
            .mapNotNull { it.scObj() }
            .filter { it.scBool("snipped") != true }

        // Prefer progressive MP3 first (instant seeking, no HLS swap), then HLS AAC MP4 (universal & full length)
        val ordered = transcodings.sortedBy { t ->
            val fmt = t.scObj("format")
            val proto = fmt?.scStr("protocol").orEmpty()
            val mime = fmt?.scStr("mime_type").orEmpty()
            when {
                proto == "progressive" && mime.contains("mpeg") -> 0
                proto == "hls" && mime.contains("mp4") -> 1
                proto == "hls" -> 2
                else -> 3
            }
        }

        for (t in ordered) {
            val transUrl = t.scStr("url") ?: continue
            val fmt = t.scObj("format")
            val proto = fmt?.scStr("protocol").orEmpty()
            val mime = fmt?.scStr("mime_type").orEmpty()

            val sep = if (transUrl.contains("?")) "&" else "?"
            val resolveReq = Request.Builder()
                .url("$transUrl${sep}client_id=$clientId")
                .header("User-Agent", DESKTOP_UA)
                .build()

            val finalUrl = runCatching {
                httpClient.newCall(resolveReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val obj = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    obj.scStr("url")
                }
            }.getOrNull() ?: continue

            if (finalUrl in excludedUrls) continue

            if (proto == "hls") {
                if (verifyHlsPlaylist(finalUrl)) {
                    return ResolvedStream(
                        url = finalUrl,
                        mimeType = "application/x-mpegURL",
                        bitrate = if (mime.contains("mp4")) 160_000 else 128_000,
                        contentLength = -1L,
                        userAgent = DESKTOP_UA,
                        expiresAtMs = System.currentTimeMillis() + 900_000L,
                        sourceLabel = "SoundCloud",
                        isHls = true
                    )
                }
            } else {
                if (verifyProgressiveUrl(finalUrl)) {
                    return ResolvedStream(
                        url = finalUrl,
                        mimeType = "audio/mpeg",
                        bitrate = 128_000,
                        contentLength = -1L,
                        userAgent = DESKTOP_UA,
                        expiresAtMs = System.currentTimeMillis() + 900_000L,
                        sourceLabel = "SoundCloud MP3",
                        isHls = false
                    )
                }
            }
        }
        return null
    }

    private fun verifyHlsPlaylist(m3u8Url: String): Boolean = runCatching {
        val req = Request.Builder().url(m3u8Url).header("User-Agent", DESKTOP_UA).build()
        probeClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use false
            val body = resp.body?.string().orEmpty()
            body.contains("#EXTM3U") && body.contains("#EXTINF")
        }
    }.getOrDefault(false)

    private fun verifyProgressiveUrl(url: String): Boolean = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_UA)
            .header("Range", "bytes=0-1")
            .build()
        probeClient.newCall(req).execute().use { resp ->
            resp.code == 200 || resp.code == 206
        }
    }.getOrDefault(false)

    private fun scoreTrack(
        targetTitleNorm: String,
        targetArtistNorm: String,
        targetDurMs: Long,
        candTitleNorm: String,
        candArtistNorm: String,
        candDurMs: Long,
        rawTargetTitle: String = "",
        rawCandTitle: String = ""
    ): Int {
        var score = 0
        when {
            candTitleNorm == targetTitleNorm -> score += 60
            candTitleNorm.contains(targetTitleNorm) || targetTitleNorm.contains(candTitleNorm) -> score += 40
            else -> {
                val tw = targetTitleNorm.split(" ").filter { it.length >= 2 }.toSet()
                val cw = candTitleNorm.split(" ").filter { it.length >= 2 }.toSet()
                val overlap = tw.intersect(cw).size
                if (tw.isNotEmpty() && overlap > 0) {
                    score += (overlap * 45) / tw.size
                }
            }
        }
        if (targetArtistNorm.isNotBlank() && candArtistNorm.isNotBlank()) {
            if (candArtistNorm.contains(targetArtistNorm) || candTitleNorm.contains(targetArtistNorm)) {
                score += 20
            }
        }
        if (targetDurMs > 10_000L && candDurMs > 10_000L) {
            val diffSec = kotlin.math.abs(targetDurMs - candDurMs) / 1000L
            when {
                diffSec <= 10L -> score += 15
                diffSec <= 35L -> score += 8
                diffSec > 180L -> score -= 12
            }
        }
        // Penalize foreign-language/cover reuploads when the requested title doesn't ask for one
        val targetLower = rawTargetTitle.lowercase()
        val candLower = rawCandTitle.lowercase()
        val coverMarkers = listOf(
            "cover", "rus ", "russian", "на русском", "español", "spanish",
            "cover fr", "french", "english ver", "eng ver", "fandub", "歌ってみた"
        )
        if (coverMarkers.any { candLower.contains(it) && !targetLower.contains(it) }) {
            score -= 50
        }
        return score
    }

    internal fun cleanQueryTitle(raw: String): String = raw
        .replace(Regex("「[^」]*」?"), " ")
        .replace(Regex("『[^』]*』?"), " ")
        .replace(Regex("【[^】]*】?"), " ")
        .replace(Regex("\\([^)]*(?:Official|Lyrics?|Audio|Video|Visualizer|HD|4K|AMV|MAD|Season\\s*\\d+|MV|Full)[^)]*\\)", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("\\[[^]]*(?:Official|Lyrics?|Audio|Video|Visualizer|HD|4K|AMV|MAD|MV|Full)[^]]*]", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("\\b(?:AMV|MAD|Official|Music Video|Lyric Video|Full Video|Visualizer|4K|HD|60fps)\\b", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("[.…]+$"), "")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun cleanArtistName(raw: String): String {
        val candidate = raw.split(",", "&", "•", "·", "feat.", "ft.").firstOrNull()?.trim().orEmpty()
        val exactNoise = setOf("single", "album", "ep", "song", "video")
        val noise = listOf("amv", "edits", "clips", "channel", "unknown", "various", "official", "vevo", "records", "topics", "music")
        return if (candidate.lowercase() in exactNoise || noise.any { candidate.contains(it, ignoreCase = true) }) "" else candidate
    }

    private fun normalize(s: String): String = s
        .lowercase()
        .replace(Regex("[^a-z0-9\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    companion object {
        private const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/132.0.0.0 Safari/537.36"
    }
}

private fun JsonElement.scObj(): JsonObject? = this as? JsonObject
private fun JsonObject.scObj(key: String): JsonObject? = this[key] as? JsonObject
private fun JsonObject.scArr(key: String): JsonArray? = this[key] as? JsonArray
private fun JsonObject.scStr(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
private fun JsonObject.scLong(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull
private fun JsonObject.scBool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
