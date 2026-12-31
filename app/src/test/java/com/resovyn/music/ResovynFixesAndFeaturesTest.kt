package com.resovyn.music

import com.resovyn.music.data.innertube.InnerTubeClient
import com.resovyn.music.data.lyrics.LrcLibResponse
import com.resovyn.music.data.lyrics.LyricsClient
import com.resovyn.music.playback.EqSettings
import com.resovyn.music.playback.MusicPlayerController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ResovynFixesAndFeaturesTest {

    @Test
    fun `extractVideoIdFromUrl supports music youtube, watch, youtu_be, and shorts`() {
        assertEquals(
            "dQw4w9WgXcQ",
            InnerTubeClient.extractVideoIdFromUrl("https://music.youtube.com/watch?v=dQw4w9WgXcQ&si=abc")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            InnerTubeClient.extractVideoIdFromUrl("Check this out: https://youtu.be/dQw4w9WgXcQ?t=10")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            InnerTubeClient.extractVideoIdFromUrl("https://www.youtube.com/watch?list=PL123&v=dQw4w9WgXcQ")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            InnerTubeClient.extractVideoIdFromUrl("https://youtube.com/shorts/dQw4w9WgXcQ")
        )
        assertNull(InnerTubeClient.extractVideoIdFromUrl("https://example.com/no-video"))
    }

    @Test
    fun `windowQueueAroundIndex keeps active song when queue exceeds 50`() {
        val queue = (0 until 80).toList()
        val (window, adjustedIdx) = MusicPlayerController.windowQueueAroundIndex(queue, currentIndex = 65, maxSize = 50)
        assertEquals(50, window.size)
        assertEquals(65, window[adjustedIdx])
    }

    @Test
    fun `windowQueueAroundIndex clamps near end of large queue`() {
        val queue = (0 until 80).toList()
        val (window, adjustedIdx) = MusicPlayerController.windowQueueAroundIndex(queue, currentIndex = 79, maxSize = 50)
        assertEquals(50, window.size)
        assertEquals(79, window[adjustedIdx])
        assertEquals(49, adjustedIdx)
    }

    @Test
    fun `windowQueueAroundIndex preserves small queues unchanged`() {
        val queue = (0 until 12).toList()
        val (window, adjustedIdx) = MusicPlayerController.windowQueueAroundIndex(queue, currentIndex = 5, maxSize = 50)
        assertEquals(queue, window)
        assertEquals(5, adjustedIdx)
    }

    @Test
    fun `cleanTrackTitle strips common YouTube Music suffixes`() {
        assertEquals("Blinding Lights", LyricsClient.cleanTrackTitle("Blinding Lights (Official Video)"))
        assertEquals("Kesariya", LyricsClient.cleanTrackTitle("Kesariya (From \"Brahmastra\") | Arijit Singh"))
        assertEquals("Night Changes", LyricsClient.cleanTrackTitle("Night Changes (Slowed + Reverb)"))
        assertEquals("Numb", LyricsClient.cleanTrackTitle("Numb - Official Remastered 4K"))
    }

    @Test
    fun `pickBestCandidate prefers exact duration and synced lyrics over wrong cover`() {
        val wrongCover = LrcLibResponse(
            trackName = "Power",
            artistName = "Random Cover Band",
            duration = 120.0,
            plainLyrics = "cover lyrics"
        )
        val exactMatch = LrcLibResponse(
            trackName = "POWER",
            artistName = "IllRiz",
            duration = 139.0,
            syncedLyrics = "[00:01.00] No excuses",
            plainLyrics = "No excuses"
        )
        val picked = LyricsClient.pickBestCandidate(
            candidates = listOf(wrongCover, exactMatch),
            targetTitle = "POWER",
            targetArtist = "IllRiz",
            targetDurationMs = 140_000L
        )
        assertNotNull(picked)
        assertEquals("IllRiz", picked?.artistName)
    }

    @Test
    fun `EqSettings band labels match actual DSP center frequencies`() {
        assertEquals(listOf("65Hz", "220Hz", "950Hz", "3.5kHz", "12kHz"), EqSettings.BAND_LABELS)
        assertEquals(listOf("65 Hz", "220 Hz", "950 Hz", "3.5 kHz", "12 kHz"), EqSettings.BAND_SUBTITLES)
    }
}
