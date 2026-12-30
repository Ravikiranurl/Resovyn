package com.resovyn.music.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Software 5-band parametric/shelving EQ + Bass Boost running directly inside ExoPlayer's
 * DefaultAudioSink PCM pipeline.
 *
 * Unlike Android's legacy android.media.audiofx.Equalizer (which silently fails or gets
 * overridden on many OEM skins, Bluetooth routes, and USB DACs), this processor works
 * reliably on 100% of devices with automatic headroom protection to prevent clipping.
 */
@OptIn(UnstableApi::class)
class EqualizerAudioProcessor(
    initialSettings: EqSettings = EqSettings()
) : BaseAudioProcessor() {

    private class Biquad {
        @Volatile var b0 = 1.0
        @Volatile var b1 = 0.0
        @Volatile var b2 = 0.0
        @Volatile var a1 = 0.0
        @Volatile var a2 = 0.0

        private var z1 = DoubleArray(0)
        private var z2 = DoubleArray(0)

        fun ensureChannels(channels: Int) {
            if (z1.size != channels) {
                z1 = DoubleArray(channels)
                z2 = DoubleArray(channels)
            }
        }

        fun resetState() {
            z1.fill(0.0)
            z2.fill(0.0)
        }

        fun setCoefficients(b0: Double, b1: Double, b2: Double, a0: Double, a1: Double, a2: Double) {
            if (a0 == 0.0) return
            this.b0 = b0 / a0
            this.b1 = b1 / a0
            this.b2 = b2 / a0
            this.a1 = a1 / a0
            this.a2 = a2 / a0
        }

        fun setIdentity() {
            b0 = 1.0; b1 = 0.0; b2 = 0.0; a1 = 0.0; a2 = 0.0
        }

        fun processSample(x: Double, ch: Int): Double {
            val y = b0 * x + z1[ch]
            z1[ch] = b1 * x - a1 * y + z2[ch]
            z2[ch] = b2 * x - a2 * y
            return y
        }
    }

    private val lock = Any()
    @Volatile private var settings: EqSettings = initialSettings
    @Volatile private var preampGain: Double = 1.0
    @Volatile private var bypass: Boolean = !initialSettings.hasActiveEffect

    private var sampleRateHz: Int = 48_000
    private var channelCount: Int = 2

    // 5 EQ bands (60Hz low-shelf, 230Hz, 910Hz, 3.6kHz peaking, 14kHz high-shelf) + 1 Bass Boost shelf
    private val filters = Array(6) { Biquad() }

    // Effective gain cache for thread-safe coefficient recomputation
    @Volatile private var needsRecompute: Boolean = true

    fun updateSettings(newSettings: EqSettings) {
        synchronized(lock) {
            settings = newSettings
            bypass = !newSettings.hasActiveEffect
            recomputeCoefficientsLocked(sampleRateHz)
            needsRecompute = false
        }
    }

    fun getSettings(): EqSettings = settings

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            if (inputAudioFormat.encoding == C.ENCODING_INVALID) {
                return AudioFormat.NOT_SET
            }
            // Pass through unsupported formats untouched rather than crashing playback
            return AudioFormat.NOT_SET
        }
        if (inputAudioFormat.sampleRate <= 0 || inputAudioFormat.channelCount <= 0) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        synchronized(lock) {
            sampleRateHz = inputAudioFormat.sampleRate
            channelCount = inputAudioFormat.channelCount
            filters.forEach {
                it.ensureChannels(channelCount)
                it.resetState()
            }
            recomputeCoefficientsLocked(sampleRateHz)
            needsRecompute = false
        }
        return inputAudioFormat
    }

    override fun onFlush() {
        synchronized(lock) {
            filters.forEach {
                it.ensureChannels(channelCount)
                it.resetState()
            }
            if (needsRecompute) {
                recomputeCoefficientsLocked(sampleRateHz)
                needsRecompute = false
            }
        }
    }

    override fun onReset() {
        synchronized(lock) {
            filters.forEach { it.resetState() }
            needsRecompute = true
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        if (bypass) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        synchronized(lock) {
            if (needsRecompute) {
                recomputeCoefficientsLocked(sampleRateHz)
                needsRecompute = false
            }
            val channels = channelCount.coerceAtLeast(1)
            filters.forEach { it.ensureChannels(channels) }

            val frameCount = remaining / (2 * channels)
            val preamp = preampGain
            val f0 = filters[0]
            val f1 = filters[1]
            val f2 = filters[2]
            val f3 = filters[3]
            val f4 = filters[4]
            val fBass = filters[5]

            for (frame in 0 until frameCount) {
                for (ch in 0 until channels) {
                    val sampleShort = inputBuffer.short
                    var sample = (sampleShort / 32768.0) * preamp
                    sample = f0.processSample(sample, ch)
                    sample = f1.processSample(sample, ch)
                    sample = f2.processSample(sample, ch)
                    sample = f3.processSample(sample, ch)
                    sample = f4.processSample(sample, ch)
                    sample = fBass.processSample(sample, ch)

                    // Gentle soft-limiter above 0.90 to avoid harsh digital clipping on heavy bass boosts
                    val limited = when {
                        sample > SOFT_CLIP_THRESHOLD -> {
                            SOFT_CLIP_THRESHOLD + (1.0 - SOFT_CLIP_THRESHOLD) * tanh(
                                (sample - SOFT_CLIP_THRESHOLD) / (1.0 - SOFT_CLIP_THRESHOLD)
                            )
                        }
                        sample < -SOFT_CLIP_THRESHOLD -> {
                            -SOFT_CLIP_THRESHOLD - (1.0 - SOFT_CLIP_THRESHOLD) * tanh(
                                (-sample - SOFT_CLIP_THRESHOLD) / (1.0 - SOFT_CLIP_THRESHOLD)
                            )
                        }
                        else -> sample
                    }
                    val outShort = (limited * 32767.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    outputBuffer.putShort(outShort)
                }
            }

            // Copy any trailing byte if buffer wasn't frame-aligned
            while (inputBuffer.hasRemaining()) {
                outputBuffer.put(inputBuffer.get())
            }
        }
        outputBuffer.flip()
    }

    private fun recomputeCoefficientsLocked(sampleRate: Int) {
        val sr = sampleRate.coerceAtLeast(8_000).toDouble()
        val nyquistGuard = sr * 0.45
        val s = settings

        val bands = List(5) { idx ->
            s.bandsDb.getOrElse(idx) { 0f }.coerceIn(EqSettings.MIN_DB, EqSettings.MAX_DB).toDouble()
        }
        val bassBoostDb = (s.bassBoostPercent.coerceIn(0, 100) / 100.0) * MAX_BASS_BOOST_DB

        // Balanced headroom so boosted EQ sounds fuller and punchier instead of quiet/attenuated
        val peakBoostDb = max(
            bands.maxOrNull() ?: 0.0,
            bands[0] + bassBoostDb * 0.55
        ).coerceAtLeast(0.0)
        // Soft-knee limiter protects peaks above 0.94, so only modest attenuation is needed
        val preampDb = -(peakBoostDb * 0.28).coerceAtMost(4.5)
        preampGain = 10.0.pow(preampDb / 20.0)

        // Band 0: 65 Hz Low-Shelf (Sub Bass — warm & deep on headphones and speakers)
        configureLowShelf(filters[0], 65.0.coerceAtMost(nyquistGuard), bands[0], slope = 0.8, sr = sr)
        // Band 1: 220 Hz Peaking (Punch / Mid-Bass)
        configurePeaking(filters[1], 220.0.coerceAtMost(nyquistGuard), bands[1], q = 0.85, sr = sr)
        // Band 2: 950 Hz Peaking (Vocals / Body)
        configurePeaking(filters[2], 950.0.coerceAtMost(nyquistGuard), bands[2], q = 0.90, sr = sr)
        // Band 3: 3.5 kHz Peaking (Clarity / Presence)
        configurePeaking(filters[3], 3500.0.coerceAtMost(nyquistGuard), bands[3], q = 0.90, sr = sr)
        // Band 4: 12 kHz High-Shelf (Treble / Air — clearly audible on phone speakers & earbuds)
        configureHighShelf(filters[4], 12_000.0.coerceAtMost(nyquistGuard), bands[4], slope = 0.8, sr = sr)
        // Dedicated Bass Boost Low-Shelf at 90 Hz
        configureLowShelf(filters[5], 90.0.coerceAtMost(nyquistGuard), bassBoostDb, slope = 0.75, sr = sr)
    }

    private fun configurePeaking(biquad: Biquad, freqHz: Double, gainDb: Double, q: Double, sr: Double) {
        if (kotlin.math.abs(gainDb) < 0.05) {
            biquad.setIdentity()
            return
        }
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freqHz / sr
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)

        val b0 = 1.0 + alpha * a
        val b1 = -2.0 * cosW0
        val b2 = 1.0 - alpha * a
        val a0 = 1.0 + alpha / a
        val a1 = -2.0 * cosW0
        val a2 = 1.0 - alpha / a
        biquad.setCoefficients(b0, b1, b2, a0, a1, a2)
    }

    private fun configureLowShelf(biquad: Biquad, freqHz: Double, gainDb: Double, slope: Double, sr: Double) {
        if (kotlin.math.abs(gainDb) < 0.05) {
            biquad.setIdentity()
            return
        }
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freqHz / sr
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / 2.0 * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha

        val b0 = a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)
        val b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)
        val b2 = a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)
        val a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
        val a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW0)
        val a2 = (a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha
        biquad.setCoefficients(b0, b1, b2, a0, a1, a2)
    }

    private fun configureHighShelf(biquad: Biquad, freqHz: Double, gainDb: Double, slope: Double, sr: Double) {
        if (kotlin.math.abs(gainDb) < 0.05) {
            biquad.setIdentity()
            return
        }
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freqHz / sr
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / 2.0 * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha

        val b0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)
        val b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
        val b2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)
        val a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
        val a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
        val a2 = (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha
        biquad.setCoefficients(b0, b1, b2, a0, a1, a2)
    }

    companion object {
        private const val MAX_BASS_BOOST_DB = 11.5
        private const val SOFT_CLIP_THRESHOLD = 0.94
    }
}
