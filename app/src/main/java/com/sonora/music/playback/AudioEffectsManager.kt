package com.sonora.music.playback

import kotlin.math.abs

enum class EqPreset(
    val label: String,
    val description: String,
    val bandsDb: List<Float>,
    val bassPercent: Int
) {
    FLAT("Flat", "Natural studio sound with no coloration", listOf(0f, 0f, 0f, 0f, 0f), 0),
    BASS("Bass", "Deep, punchy low end for hip-hop & EDM", listOf(6f, 4f, 0f, 1f, 2f), 55),
    VOCAL("Vocal", "Clearer, forward voices for acoustic & podcasts", listOf(-2f, 1f, 4f, 3f, 0f), 0),
    ROCK("Rock", "Energetic lows and crisp guitars & cymbals", listOf(4f, 2f, -1f, 3f, 5f), 25),
    POP("Pop", "Smooth warmth and balanced vocal lift", listOf(-1f, 2f, 4f, 2f, -1f), 15),
    LATE_NIGHT("Night", "Fuller bass & softer mids at low volume", listOf(3f, 1f, -2f, 1f, 2f), 30),
    CUSTOM("Custom", "Your personalized EQ curve", listOf(0f, 0f, 0f, 0f, 0f), 0)
}

data class EqSettings(
    val enabled: Boolean = false,
    val preset: EqPreset = EqPreset.FLAT,
    val bandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f), // 60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz (-12..+12 dB)
    val bassBoostPercent: Int = 0 // 0..100
) {
    val hasActiveEffect: Boolean
        get() = enabled && (bassBoostPercent > 0 || bandsDb.any { abs(it) >= 0.05f })

    companion object {
        const val MIN_DB = -12f
        const val MAX_DB = 12f
        val BAND_LABELS = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
        val BAND_TITLES = listOf("Sub Bass", "Bass", "Vocals", "Clarity", "Treble")
        val BAND_SUBTITLES = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
    }
}

/**
 * Coordinates Sonora's built-in DSP equalizer processor attached directly to ExoPlayer's audio sink.
 * Always active regardless of phone brand, Bluetooth headset, or system EQ restrictions.
 */
class AudioEffectsManager(
    val processor: EqualizerAudioProcessor = EqualizerAudioProcessor()
) {
    private var lastSettings: EqSettings = EqSettings()

    fun applySettings(settings: EqSettings) {
        lastSettings = settings
        processor.updateSettings(settings)
    }

    fun currentSettings(): EqSettings = lastSettings

    fun release() {
        processor.updateSettings(EqSettings(enabled = false))
    }
}
