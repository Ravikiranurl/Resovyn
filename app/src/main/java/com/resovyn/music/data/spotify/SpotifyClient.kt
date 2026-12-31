package com.resovyn.music.data.spotify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class SpotifyEntityType(val pathSegment: String, val label: String) {
    PLAYLIST("playlist", "Playlist"),
    ALBUM("album", "Album"),
    TRACK("track", "Track")
}

data class SpotifyRef(
    val type: SpotifyEntityType,
    val id: String
) {
    val canonicalUrl: String
        get() = "https://open.spotify.com/${type.pathSegment}/$id"
}

data class SpotifyTrack(
    val title: String,
    val artist: String,
    val durationMs: Long = 0L,
    val thumbnailUrl: String? = null
)

data class SpotifyListResult(
    val ref: SpotifyRef,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String? = null,
    val tracks: List<SpotifyTrack> = emptyList()
)

/**
 * Public Spotify list importer (no Spotify API key required).
 * Parses playlists, albums, and tracks from Spotify's public embed page (`__NEXT_DATA__`),
 * resolving short links (`spotify.link` / `spoti.fi`) automatically and falling back to oEmbed.
 * Every imported track is matched to its exact original YouTube Music song for playback.
 */
class SpotifyClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun fetchList(rawUrlOrUri: String): SpotifyListResult = withContext(Dispatchers.IO) {
        val resolvedInput = resolveShortLinkIfNeeded(rawUrlOrUri.trim())
        val ref = parseSpotifyRef(resolvedInput)
            ?: throw IllegalArgumentException("Paste a valid Spotify playlist, album, or track link.")

        val embedResult = runCatching { fetchFromEmbed(ref) }.getOrNull()
        if (embedResult != null && (embedResult.tracks.isNotEmpty() || embedResult.title.isNotBlank())) {
            return@withContext embedResult
        }

        val oembed = runCatching { fetchOEmbedFallback(ref) }.getOrNull()
        if (oembed != null) {
            return@withContext oembed
        }

        throw IllegalStateException("Couldn't read that Spotify list. Make sure it's public and try again.")
    }

    private fun resolveShortLinkIfNeeded(input: String): String {
        if (!input.contains("spotify.link", ignoreCase = true) && !input.contains("spoti.fi", ignoreCase = true)) {
            return input
        }
        val urlMatch = Regex("https?://\\S+").find(input)?.value ?: return input
        return runCatching {
            val req = Request.Builder()
                .url(urlMatch)
                .header("User-Agent", DESKTOP_UA)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                resp.request.url.toString()
            }
        }.getOrDefault(input)
    }

    private fun fetchFromEmbed(ref: SpotifyRef): SpotifyListResult? {
        val url = "https://open.spotify.com/embed/${ref.type.pathSegment}/${ref.id}"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_UA)
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()
        val html = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string().orEmpty()
        }
        return parseEmbedHtml(ref, html)
    }

    internal fun parseEmbedHtml(ref: SpotifyRef, html: String): SpotifyListResult? {
        val scriptJson = NEXT_DATA_REGEX.find(html)?.groupValues?.getOrNull(1)?.trim() ?: return null
        val root = runCatching { json.parseToJsonElement(scriptJson).jsonObject }.getOrNull() ?: return null
        val entity = root.obj("props")
            ?.obj("pageProps")
            ?.obj("state")
            ?.obj("data")
            ?.obj("entity")
            ?: return null

        val name = entity.str("name") ?: entity.str("title") ?: "Spotify ${ref.type.label}"
        val subtitle = entity.str("subtitle")
            ?: entity.arr("authors")?.mapNotNull { it.obj()?.str("name") }?.joinToString(", ")
            ?: entity.arr("artists")?.mapNotNull { it.obj()?.str("name") }?.joinToString(", ")
            ?: "Spotify"
        val coverUrl = extractCoverUrl(entity)

        val tracks = if (ref.type == SpotifyEntityType.TRACK) {
            val dur = entity.long("duration") ?: 0L
            listOf(
                SpotifyTrack(
                    title = name,
                    artist = subtitle,
                    durationMs = dur,
                    thumbnailUrl = coverUrl
                )
            )
        } else {
            entity.arr("trackList").orEmpty().mapNotNull { el ->
                val t = el.obj() ?: return@mapNotNull null
                val title = t.str("title")?.trim().orEmpty()
                if (title.isBlank()) return@mapNotNull null
                val artist = t.str("subtitle")?.trim().orEmpty()
                val duration = t.long("duration") ?: 0L
                SpotifyTrack(
                    title = title,
                    artist = artist,
                    durationMs = duration,
                    thumbnailUrl = coverUrl
                )
            }
        }

        return SpotifyListResult(
            ref = ref,
            title = name,
            subtitle = if (ref.type == SpotifyEntityType.TRACK) subtitle else "$subtitle · ${tracks.size} songs",
            thumbnailUrl = coverUrl,
            tracks = tracks
        )
    }

    private fun extractCoverUrl(entity: JsonObject): String? {
        val visualImages = entity.obj("visualIdentity")?.arr("image").orEmpty()
            .mapNotNull { it.obj() }
            .maxByOrNull { (it.int("maxWidth") ?: 0) * (it.int("maxHeight") ?: 0) }
            ?.str("url")
        if (!visualImages.isNullOrBlank()) return visualImages

        val coverSources = entity.obj("coverArt")?.arr("sources").orEmpty()
            .mapNotNull { it.obj() }
            .maxByOrNull { (it.int("width") ?: 0) * (it.int("height") ?: 0) }
            ?.str("url")
        if (!coverSources.isNullOrBlank()) return coverSources

        return entity.arr("images").orEmpty()
            .mapNotNull { it.obj() }
            .maxByOrNull { (it.int("width") ?: 0) * (it.int("height") ?: 0) }
            ?.str("url")
    }

    private fun fetchOEmbedFallback(ref: SpotifyRef): SpotifyListResult? {
        val encoded = URLEncoder.encode(ref.canonicalUrl, "UTF-8")
        val req = Request.Builder()
            .url("https://open.spotify.com/oembed?url=$encoded")
            .header("User-Agent", DESKTOP_UA)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val obj = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
            val title = obj.str("title").orEmpty()
            if (title.isBlank()) return null
            val thumb = obj.str("thumbnail_url")
            val tracks = if (ref.type == SpotifyEntityType.TRACK) {
                listOf(SpotifyTrack(title = title, artist = "", thumbnailUrl = thumb))
            } else emptyList()
            return SpotifyListResult(
                ref = ref,
                title = title,
                subtitle = "Spotify ${ref.type.label}",
                thumbnailUrl = thumb,
                tracks = tracks
            )
        }
    }

    companion object {
        private const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/132.0.0.0 Safari/537.36"

        private val NEXT_DATA_REGEX = Regex(
            "<script[^>]*id=[\"']__NEXT_DATA__[\"'][^>]*>(.*?)</script>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )

        private val SPOTIFY_URL_REGEX = Regex(
            "open\\.spotify\\.com/(?:intl-[a-z]{2}/)?(playlist|album|track)/([A-Za-z0-9]{22})"
        )

        private val SPOTIFY_URI_REGEX = Regex(
            "spotify:(playlist|album|track):([A-Za-z0-9]{22})"
        )

        fun containsSpotifyLink(input: String?): Boolean {
            if (input.isNullOrBlank()) return false
            return input.contains("open.spotify.com/", ignoreCase = true) ||
                input.contains("spotify.link/", ignoreCase = true) ||
                input.contains("spoti.fi/", ignoreCase = true) ||
                input.contains("spotify:playlist:", ignoreCase = true) ||
                input.contains("spotify:album:", ignoreCase = true) ||
                input.contains("spotify:track:", ignoreCase = true)
        }

        fun parseSpotifyRef(input: String?): SpotifyRef? {
            if (input.isNullOrBlank()) return null
            val match = SPOTIFY_URL_REGEX.find(input) ?: SPOTIFY_URI_REGEX.find(input) ?: return null
            val typeStr = match.groupValues[1].lowercase()
            val id = match.groupValues[2]
            val type = SpotifyEntityType.entries.firstOrNull { it.pathSegment == typeStr } ?: return null
            return SpotifyRef(type = type, id = id)
        }
    }
}

private fun JsonElement.obj(): JsonObject? = this as? JsonObject
private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
private fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull
private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull
private val JsonElement.jsonObject: JsonObject get() = this as JsonObject
