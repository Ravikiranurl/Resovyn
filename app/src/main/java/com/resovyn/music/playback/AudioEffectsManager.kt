package com.resovyn.music.playback

import kotlin.math.abs

enum class EqPreset(
    val label: String,
    val description: String,
    val bandsDb: List<Float>,
    val bassPercent: Int
) {
    FLAT("Flat", "Natural studio sound with no coloration", listOf(0f, 0f, 0f, 0f, 0f), 0),
    BASS("Bass", "Deep, punchy low end for hip-hop & EDM", listOf(7.5f, 4.5f, -0.5f, 1.5f, 2.5f), 65),
    VOCAL("Vocal", "Clearer, forward voices for acoustic & podcasts", listOf(-1.5f, 0.5f, 4.5f, 4f, 1.5f), 0),
    ROCK("Rock", "Energetic lows and crisp guitars & cymbals", listOf(5f, 2.5f, -1f, 3.5f, 5.5f), 30),
    POP("Pop", "Warm bass, clear vocals & sparkling highs", listOf(2f, 2.5f, 3.5f, 2.5f, 3f), 25),
    LATE_NIGHT("Night", "Fuller bass & softer mids at low volume", listOf(4.5f, 1.5f, -2f, 1f, 2.5f), 35),
    CUSTOM("Custom", "Your personalized EQ curve", listOf(0f, 0f, 0f, 0f, 0f), 0)
}

data class EqSettings(
    val enabled: Boolean = false,
    val preset: EqPreset = EqPreset.FLAT,
    val bandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f), // 65Hz, 220Hz, 950Hz, 3.5kHz, 12kHz (-12..+12 dB)
    val bassBoostPercent: Int = 0 // 0..100
) {
    val hasActiveEffect: Boolean
        get() = enabled && (bassBoostPercent > 0 || bandsDb.any { abs(it) >= 0.05f })

    companion object {
        const val MIN_DB = -12f
        const val MAX_DB = 12f
        // Matched to EqualizerAudioProcessor biquad center frequencies
        val BAND_LABELS = listOf("65Hz", "220Hz", "950Hz", "3.5kHz", "12kHz")
        val BAND_TITLES = listOf("Sub Bass", "Bass", "Vocals", "Clarity", "Treble")
        val BAND_SUBTITLES = listOf("65 Hz", "220 Hz", "950 Hz", "3.5 kHz", "12 kHz")
    }
}

/**
 * Coordinates Resovyn's built-in DSP equalizer and loudness normalization processor attached
 * directly to ExoPlayer's audio sink. Works identically on every device & Bluetooth route.
 */
class AudioEffectsManager(
    val processor: EqualizerAudioProcessor = EqualizerAudioProcessor()
) {
    private var lastSettings: EqSettings = EqSettings()

    fun applySettings(settings: EqSettings) {
        lastSettings = settings
        processor.updateSettings(settings)
    }

    fun applyLoudnessNormalization(gainDb: Double) {
        processor.updateLoudnessGainDb(gainDb)
    }

    fun currentSettings(): EqSettings = lastSettings

    fun release() {
        processor.updateSettings(EqSettings(enabled = false))
        processor.updateLoudnessGainDb(0.0)
    }
}
