package com.resovyn.music

import com.resovyn.music.data.innertube.SoundCloudClient
import org.junit.Assert.assertEquals
import org.junit.Test

class SoundCloudClientTest {

    private val client = SoundCloudClient()

    @Test
    fun cleanQueryTitle_stripsAmvBracketsAndSeason() {
        val raw = "Overlord IV ( Overlord Season 4 ) 「AMV」..."
        assertEquals("Overlord IV", client.cleanQueryTitle(raw))
    }

    @Test
    fun cleanQueryTitle_stripsTruncatedCornerBracket() {
        val raw = "Overlord IV ( Overlord Season 4 ) 「…"
        assertEquals("Overlord IV", client.cleanQueryTitle(raw))
    }

    @Test
    fun cleanQueryTitle_stripsJapaneseAndOfficialTags() {
        assertEquals(
            "HOLLOW HUNGER",
            client.cleanQueryTitle("HOLLOW HUNGER 『Overlord IV OP』 (Official Music Video) [4K]")
        )
        assertEquals(
            "Blinding Lights",
            client.cleanQueryTitle("Blinding Lights 【Official Audio】 HD")
        )
    }

    @Test
    fun cleanQueryTitle_preservesNormalSongTitle() {
        assertEquals("Kesariya", client.cleanQueryTitle("Kesariya"))
        assertEquals("Starboy", client.cleanQueryTitle("Starboy (Official Video)"))
    }
}
