package com.resovyn.music

import com.resovyn.music.data.innertube.InnerTubeClient
import com.resovyn.music.data.spotify.SpotifyClient
import com.resovyn.music.data.spotify.SpotifyEntityType
import com.resovyn.music.data.spotify.SpotifyRef
import com.resovyn.music.domain.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyAndOriginalMatchTest {

    @Test
    fun `parseSpotifyRef supports playlist, album, track, intl prefix, and spotify uri`() {
        assertEquals(
            SpotifyRef(SpotifyEntityType.PLAYLIST, "37i9dQZF1DXcBWIGoYBM5M"),
            SpotifyClient.parseSpotifyRef("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M?si=12345")
        )
        assertEquals(
            SpotifyRef(SpotifyEntityType.ALBUM, "4aawyAB9vmqN3uQ7FjRGTy"),
            SpotifyClient.parseSpotifyRef("https://open.spotify.com/intl-en/album/4aawyAB9vmqN3uQ7FjRGTy")
        )
        assertEquals(
            SpotifyRef(SpotifyEntityType.TRACK, "0VjIjW4GlUZAMYd2vXMi3b"),
            SpotifyClient.parseSpotifyRef("spotify:track:0VjIjW4GlUZAMYd2vXMi3b")
        )
        assertNull(SpotifyClient.parseSpotifyRef("https://music.youtube.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun `containsSpotifyLink detects short links and standard urls`() {
        assertTrue(SpotifyClient.containsSpotifyLink("https://spotify.link/abc123"))
        assertTrue(SpotifyClient.containsSpotifyLink("Check out https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M"))
        assertFalse(SpotifyClient.containsSpotifyLink("https://youtu.be/dQw4w9WgXcQ"))
    }

    @Test
    fun `parseEmbedHtml extracts playlist title, cover, and track list from __NEXT_DATA__`() {
        val sampleHtml = """
            <html><body>
            <script id="__NEXT_DATA__" type="application/json">
            {"props":{"pageProps":{"state":{"data":{"entity":{
              "name":"Workout Mix",
              "subtitle":"Spotify",
              "coverArt":{"sources":[{"url":"https://i.scdn.co/image/cover","width":640,"height":640}]},
              "trackList":[
                {"title":"POWER","subtitle":"IllRiz","duration":139000},
                {"title":"No Excuses","subtitle":"IllRiz","duration":156000}
              ]
            }}}}}}
            </script>
            </body></html>
        """.trimIndent()
        val ref = SpotifyRef(SpotifyEntityType.PLAYLIST, "37i9dQZF1DXcBWIGoYBM5M")
        val result = SpotifyClient().parseEmbedHtml(ref, sampleHtml)
        assertNotNull(result)
        assertEquals("Workout Mix", result?.title)
        assertEquals("https://i.scdn.co/image/cover", result?.thumbnailUrl)
        assertEquals(2, result?.tracks?.size)
        assertEquals("POWER", result?.tracks?.first()?.title)
        assertEquals(139000L, result?.tracks?.first()?.durationMs)
    }

    @Test
    fun `pickBestOriginalMatch rejects dubbed and remix variants in favor of original track`() {
        val dubbed = Song(
            id = "dub1",
            title = "Kesariya (Hindi Version Remix)",
            artist = "Random DJ",
            durationMs = 240_000L
        )
        val original = Song(
            id = "orig1",
            title = "Kesariya",
            artist = "Arijit Singh",
            durationMs = 268_000L
        )
        val picked = InnerTubeClient.pickBestOriginalMatch(
            candidates = listOf(dubbed, original),
            targetTitle = "Kesariya",
            targetArtist = "Arijit Singh",
            targetDurationMs = 268_000L
        )
        assertEquals("orig1", picked?.id)
    }
}
