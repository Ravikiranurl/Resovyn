package com.resovyn.music.data.innertube

import android.util.Base64
import com.resovyn.music.domain.AudioQuality
import com.resovyn.music.domain.HomeSection
import com.resovyn.music.domain.HomeShelfItem
import com.resovyn.music.domain.ShelfItemType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

class JioSaavnClient(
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

    /**
     * Exact lookup by JioSaavn song ID (used for `saavn_<id>` tracks from Trending & Search).
     * Guarantees we play the exact track the user tapped rather than fuzzy-searching by subtitle.
     */
    suspend fun resolveStreamById(
        saavnId: String,
        quality: AudioQuality,
        excludedUrls: Set<String> = emptySet()
    ): ResolvedStream? = withContext(Dispatchers.IO) {
        val cleanId = saavnId.removePrefix("saavn_").trim()
        if (cleanId.isBlank()) return@withContext null

        val url = "https://www.jiosaavn.com/api.php".toHttpUrl().newBuilder()
            .addQueryParameter("__call", "song.getDetails")
            .addQueryParameter("cc", "in")
            .addQueryParameter("_marker", "0")
            .addQueryParameter("_format", "json")
            .addQueryParameter("pids", cleanId)
            .build()

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_UA)
            .header("Referer", SAAVN_REFERER)
            .build()

        val bodyText = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext null
            resp.body?.string().orEmpty()
        }
        val root = runCatching { json.parseToJsonElement(bodyText).jsonObject }.getOrNull()
            ?: return@withContext null

        val songObj = root.saavnObj(cleanId)
            ?: root.saavnArr("songs")?.firstOrNull()?.saavnObj()
            ?: return@withContext null

        buildVerifiedSaavnStream(songObj, quality, excludedUrls)
    }

    /**
     * Resolves a direct, full-length, seekable AAC/MP4 stream URL (96/160/320 kbps)
     * from JioSaavn's public API matching [title] and [artist].
     * Retries with title-only query if artist search misses, and verifies URL reachability
     * across bitrate tiers (320 -> 160 -> 96 -> original) to prevent HTTP 404 failures.
     */
    suspend fun resolveStream(
        title: String,
        artist: String,
        durationMs: Long,
        quality: AudioQuality,
        excludedUrls: Set<String> = emptySet()
    ): ResolvedStream? = withContext(Dispatchers.IO) {
        val cleanTitle = cleanQueryText(htmlUnescape(title))
        val cleanArtist = htmlUnescape(artist)
            .split(",", "&", "•", "·", "feat.", "ft.", "Feat.", " - ", " x ", " X ")
            .firstOrNull()
            ?.trim()
            .orEmpty()
            .takeUnless { it.equals("Unknown Artist", true) || it.equals("Various Artists", true) }
            .orEmpty()
        if (cleanTitle.isBlank()) return@withContext null

        val queries = buildList {
            if (cleanArtist.isNotBlank()) add("$cleanTitle $cleanArtist")
            add(cleanTitle)
        }.distinct()

        val targetTitleNorm = normalizeForMatch(cleanTitle)
        val targetArtistNorm = normalizeForMatch(cleanArtist)

        for (query in queries) {
            val candidates = searchCandidates(query)
            if (candidates.isEmpty()) continue

            val ranked = candidates.mapNotNull { obj ->
                val more = obj.saavnObj("more_info")
                val encUrl = more?.saavnStr("encrypted_media_url") ?: obj.saavnStr("encrypted_media_url")
                if (encUrl.isNullOrBlank()) return@mapNotNull null

                val candTitle = htmlUnescape(obj.saavnStr("title") ?: obj.saavnStr("song").orEmpty())
                val candSubtitle = htmlUnescape(obj.saavnStr("subtitle").orEmpty())
                val candArtist = htmlUnescape(
                    more?.saavnObj("artistMap")?.saavnArr("primary_artists")
                        ?.mapNotNull { it.saavnObj()?.saavnStr("name") }
                        ?.joinToString(", ")
                        .orEmpty()
                        .ifBlank { obj.saavnStr("primary_artists").orEmpty() }
                        .ifBlank { candSubtitle }
                )
                val candDurSec = (more?.saavnStr("duration") ?: obj.saavnStr("duration"))?.toLongOrNull() ?: 0L

                val score = computeMatchScore(
                    targetTitleNorm = targetTitleNorm,
                    targetArtistNorm = targetArtistNorm,
                    targetDurSec = durationMs / 1000L,
                    candTitleNorm = normalizeForMatch(candTitle),
                    candArtistNorm = normalizeForMatch("$candArtist $candSubtitle"),
                    candDurSec = candDurSec
                )
                if (score >= 35) obj to score else null
            }.sortedByDescending { it.second }

            for ((songObj, _) in ranked.take(3)) {
                val stream = buildVerifiedSaavnStream(songObj, quality, excludedUrls)
                if (stream != null) return@withContext stream
            }
        }
        null
    }

    private fun searchCandidates(query: String): List<JsonObject> {
        val url = "https://www.jiosaavn.com/api.php".toHttpUrl().newBuilder()
            .addQueryParameter("__call", "search.getResults")
            .addQueryParameter("q", query)
            .addQueryParameter("_format", "json")
            .addQueryParameter("_marker", "0")
            .addQueryParameter("api_version", "4")
            .addQueryParameter("ctx", "web6dot0")
            .addQueryParameter("n", "8")
            .addQueryParameter("p", "1")
            .build()

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_UA)
            .header("Referer", SAAVN_REFERER)
            .build()

        val bodyText = runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                resp.body?.string().orEmpty()
            }
        }.getOrNull() ?: return emptyList()

        val root = runCatching { json.parseToJsonElement(bodyText).jsonObject }.getOrNull()
            ?: return emptyList()
        return root.saavnArr("results").orEmpty().mapNotNull { it.saavnObj() }
    }

    private fun buildVerifiedSaavnStream(
        songObj: JsonObject,
        quality: AudioQuality,
        excludedUrls: Set<String>
    ): ResolvedStream? {
        val more = songObj.saavnObj("more_info")
        val encUrl = more?.saavnStr("encrypted_media_url") ?: songObj.saavnStr("encrypted_media_url")
            ?: return null
        if (encUrl.isBlank()) return null

        val decrypted = runCatching { decryptMediaUrl(encUrl) }.getOrNull() ?: return null
        val supports320 = (more?.saavnStr("320kbps") ?: songObj.saavnStr("320kbps"))?.equals("true", true) != false

        val candidateQualities = buildCandidateUrls(decrypted, quality, supports320)
            .filterNot { it.first in excludedUrls }

        for ((candidateUrl, bitrate) in candidateQualities) {
            if (verifyPlayableUrl(candidateUrl, DESKTOP_UA, mapOf("Referer" to SAAVN_REFERER))) {
                return ResolvedStream(
                    url = candidateUrl,
                    mimeType = "audio/mp4",
                    bitrate = bitrate,
                    contentLength = -1L,
                    userAgent = DESKTOP_UA,
                    expiresAtMs = System.currentTimeMillis() + 3_600_000L,
                    headers = mapOf("Referer" to SAAVN_REFERER),
                    sourceLabel = "AAC ${bitrate / 1000} kbps"
                )
            }
        }
        return null
    }

    /**
     * Fetches Audius open-network audio stream as a full-song fallback.
     * Matches title (and boosts artist overlap) and verifies the stream responds 200/206.
     */
    suspend fun resolveAudiusFallback(
        title: String,
        artist: String,
        excludedUrls: Set<String> = emptySet()
    ): ResolvedStream? = withContext(Dispatchers.IO) {
        val cleanTitle = cleanQueryText(htmlUnescape(title))
        val cleanArtist = htmlUnescape(artist).split(",", "&", "•", "·").firstOrNull()?.trim().orEmpty()
        if (cleanTitle.isBlank()) return@withContext null

        val q = "$cleanTitle $cleanArtist".trim()
        val url = "https://api.audius.co/v1/tracks/search".toHttpUrl().newBuilder()
            .addQueryParameter("query", q)
            .addQueryParameter("app_name", "resovyn")
            .addQueryParameter("limit", "6")
            .build()
        val req = Request.Builder().url(url).header("User-Agent", DESKTOP_UA).build()
        val body = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext null
            resp.body?.string().orEmpty()
        }
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: return@withContext null
        val data = root.saavnArr("data").orEmpty()
        val targetTitleNorm = normalizeForMatch(cleanTitle)
        val targetArtistNorm = normalizeForMatch(cleanArtist)

        val scored = data.mapNotNull { el ->
            val track = el.saavnObj() ?: return@mapNotNull null
            val id = track.saavnStr("id") ?: return@mapNotNull null
            val candTitle = normalizeForMatch(track.saavnStr("title").orEmpty())
            val candArtist = normalizeForMatch(track.saavnObj("user")?.saavnStr("name").orEmpty())
            val score = computeMatchScore(targetTitleNorm, targetArtistNorm, 0L, candTitle, candArtist, 0L)
            if (score >= 45) id to score else null
        }.sortedByDescending { it.second }

        for ((id, _) in scored.take(3)) {
            val streamUrl = "https://api.audius.co/v1/tracks/$id/stream?app_name=resovyn"
            if (streamUrl in excludedUrls) continue
            if (verifyPlayableUrl(streamUrl, DESKTOP_UA)) {
                return@withContext ResolvedStream(
                    url = streamUrl,
                    mimeType = "audio/mpeg",
                    bitrate = 320_000,
                    contentLength = -1L,
                    userAgent = DESKTOP_UA,
                    expiresAtMs = System.currentTimeMillis() + 1_800_000L,
                    sourceLabel = "Audius HQ"
                )
            }
        }
        null
    }

    /**
     * Lightweight Range probe to reject dead 403/404/HTML error responses before ExoPlayer plays them.
     */
    fun verifyPlayableUrl(
        url: String,
        userAgent: String,
        extraHeaders: Map<String, String> = emptyMap()
    ): Boolean = runCatching {
        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", userAgent)
            .header("Range", "bytes=0-1")
            .apply { extraHeaders.forEach { (k, v) -> header(k, v) } }
            .build()
        probeClient.newCall(req).execute().use { resp ->
            val ct = resp.header("Content-Type").orEmpty()
            (resp.code == 200 || resp.code == 206) && !ct.contains("text/html", ignoreCase = true)
        }
    }.getOrDefault(false)

    /**
     * Fast direct catalog search returning playable full-length tracks (used to enrich/fallback search).
     */
    suspend fun searchSongs(query: String, limit: Int = 15): List<com.resovyn.music.domain.Song> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()
            val url = "https://www.jiosaavn.com/api.php".toHttpUrl().newBuilder()
                .addQueryParameter("__call", "search.getResults")
                .addQueryParameter("q", query.trim())
                .addQueryParameter("_format", "json")
                .addQueryParameter("_marker", "0")
                .addQueryParameter("api_version", "4")
                .addQueryParameter("ctx", "web6dot0")
                .addQueryParameter("n", limit.toString())
                .addQueryParameter("p", "1")
                .build()
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_UA)
                .header("Referer", SAAVN_REFERER)
                .build()
            val body = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                resp.body?.string().orEmpty()
            }
            val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
                ?: return@withContext emptyList()
            val out = mutableListOf<com.resovyn.music.domain.Song>()
            for (el in root.saavnArr("results").orEmpty()) {
                val obj = el.saavnObj() ?: continue
                val id = obj.saavnStr("id") ?: continue
                val title = htmlUnescape(obj.saavnStr("title").orEmpty())
                if (title.isBlank()) continue
                val more = obj.saavnObj("more_info")
                val artist = extractCleanArtist(more, obj)
                val album = more?.saavnStr("album")?.let(::htmlUnescape)
                val durMs = (more?.saavnStr("duration")?.toLongOrNull() ?: 0L) * 1000L
                val img = upgradeSaavnArt(obj.saavnStr("image"))
                out.add(
                    com.resovyn.music.domain.Song(
                        id = "saavn_$id",
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = durMs,
                        thumbnailUrl = img
                    )
                )
            }
            out
        }

    /**
     * Fetches rich supplementary trending songs from JioSaavn Launch Data
     * with clean artist names (not raw subtitle strings) so playback and display are accurate.
     */
    suspend fun fetchTrendingShelf(): List<HomeSection> = withContext(Dispatchers.IO) {
        val url = "https://www.jiosaavn.com/api.php?__call=webapi.getLaunchData&api_version=4&_format=json&_marker=0&ctx=web6dot0"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_UA)
            .header("Referer", SAAVN_REFERER)
            .build()
        val body = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext emptyList()
            resp.body?.string().orEmpty()
        }
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: return@withContext emptyList()

        val sections = mutableListOf<HomeSection>()
        val trendingSongs = mutableListOf<HomeShelfItem>()
        for (el in root.saavnArr("new_trending").orEmpty()) {
            val o = el.saavnObj() ?: continue
            val type = o.saavnStr("type") ?: continue
            if (type != "song") continue
            val id = o.saavnStr("id") ?: continue
            val title = htmlUnescape(o.saavnStr("title").orEmpty())
            if (title.isBlank()) continue
            val more = o.saavnObj("more_info")
            val artist = extractCleanArtist(more, o)
            val img = upgradeSaavnArt(o.saavnStr("image"))
            val durMs = (more?.saavnStr("duration")?.toLongOrNull() ?: 0L) * 1000L
            trendingSongs.add(
                HomeShelfItem(
                    id = "saavn_$id",
                    title = title,
                    subtitle = artist,
                    thumbnailUrl = img,
                    type = ShelfItemType.SONG,
                    durationMs = durMs
                )
            )
        }
        if (trendingSongs.isNotEmpty()) {
            sections.add(HomeSection(title = "Top Trending", subtitle = "Instant high-quality streams", items = trendingSongs))
        }
        sections
    }

    private fun extractCleanArtist(more: JsonObject?, obj: JsonObject): String {
        val primary = more?.saavnObj("artistMap")?.saavnArr("primary_artists")
            ?.mapNotNull { it.saavnObj()?.saavnStr("name")?.trim()?.takeIf { n -> n.isNotBlank() } }
            ?.distinct()
            ?.joinToString(", ")
            .orEmpty()
        if (primary.isNotBlank()) return htmlUnescape(primary)
        val rawSub = htmlUnescape(obj.saavnStr("subtitle").orEmpty())
        return rawSub.split(" - ").firstOrNull()?.trim().orEmpty().ifBlank { "Unknown Artist" }
    }

    private fun decryptMediaUrl(encryptedBase64: String): String {
        val keySpec = SecretKeySpec("38346591".toByteArray(Charsets.UTF_8), "DES")
        val cipher = Cipher.getInstance("DES/ECB/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, keySpec)
        val decoded = Base64.decode(encryptedBase64.trim(), Base64.DEFAULT)
        val decrypted = cipher.doFinal(decoded)
        return String(decrypted, Charsets.UTF_8).replaceFirst("^http://".toRegex(), "https://")
    }

    private fun buildCandidateUrls(
        decryptedUrl: String,
        quality: AudioQuality,
        supports320: Boolean
    ): List<Pair<String, Int>> {
        val tiers = when (quality) {
            AudioQuality.LOW -> listOf(96, 160)
            AudioQuality.MEDIUM -> listOf(160, 96, 320)
            AudioQuality.HIGH -> if (supports320) listOf(320, 160, 96) else listOf(160, 96, 320)
        }
        val mapped = tiers.map { kbps ->
            val target = "_$kbps.mp4"
            val url = decryptedUrl
                .replace(Regex("_(96|160|320)\\.mp4"), target)
                .replace(Regex("_(96|160|320)\\.m4a"), target)
            url to (kbps * 1000)
        }
        return (mapped + (decryptedUrl to 128_000)).distinctBy { it.first }
    }

    private fun computeMatchScore(
        targetTitleNorm: String,
        targetArtistNorm: String,
        targetDurSec: Long,
        candTitleNorm: String,
        candArtistNorm: String,
        candDurSec: Long
    ): Int {
        var score = 0
        when {
            candTitleNorm == targetTitleNorm -> score += 60
            candTitleNorm.startsWith(targetTitleNorm) || targetTitleNorm.startsWith(candTitleNorm) -> score += 45
            candTitleNorm.contains(targetTitleNorm) || targetTitleNorm.contains(candTitleNorm) -> score += 35
            else -> {
                val targetWords = targetTitleNorm.split(" ").filter { it.length >= 3 }.toSet()
                val candWords = candTitleNorm.split(" ").filter { it.length >= 3 }.toSet()
                val overlap = targetWords.intersect(candWords).size
                if (targetWords.isNotEmpty() && overlap > 0) {
                    score += (overlap * 30) / targetWords.size
                }
            }
        }
        if (targetArtistNorm.isNotBlank() && candArtistNorm.isNotBlank()) {
            when {
                candArtistNorm.contains(targetArtistNorm) -> score += 30
                else -> {
                    val aw = targetArtistNorm.split(" ").filter { it.length >= 3 }
                    if (aw.any { candArtistNorm.contains(it) }) score += 18
                }
            }
        }
        if (targetDurSec > 0L && candDurSec > 0L) {
            val diff = kotlin.math.abs(targetDurSec - candDurSec)
            when {
                diff <= 5L -> score += 15
                diff <= 15L -> score += 8
                diff > 60L -> score -= 15
            }
        }
        return score
    }

    private fun cleanQueryText(raw: String): String = raw
        .replace(Regex("\\s*\\((?:Official|Lyrics?|Audio|Video|Visualizer|HD|4K|Music Video|Lyric Video|Full Video|From\\s)[^)]*\\)", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s*\\[(?:Official|Lyrics?|Audio|Video|Visualizer|HD|4K|Music Video|From\\s)[^]]*]", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s*\\(feat\\.[^)]*\\)", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s*ft\\..*$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s*\\|.*$"), "")
        .trim()

    private fun normalizeForMatch(s: String): String = s
        .lowercase()
        .replace(Regex("[^a-z0-9\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun upgradeSaavnArt(url: String?): String? = url
        ?.replaceFirst("^http://".toRegex(), "https://")
        ?.replace("-150x150.", "-500x500.")
        ?.replace("-50x50.", "-500x500.")

    private fun htmlUnescape(raw: String): String = raw
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")

    companion object {
        private const val SAAVN_REFERER = "https://www.jiosaavn.com/"
        private const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/132.0.0.0 Safari/537.36"
    }
}

private fun JsonElement.saavnObj(): JsonObject? = this as? JsonObject
private fun JsonObject.saavnObj(key: String): JsonObject? = this[key] as? JsonObject
private fun JsonObject.saavnArr(key: String): JsonArray? = this[key] as? JsonArray
private fun JsonObject.saavnStr(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
