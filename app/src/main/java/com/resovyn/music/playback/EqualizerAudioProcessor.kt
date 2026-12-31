package com.resovyn.music.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Lock-free software 5-band parametric/shelving EQ + Bass Boost + Loudness Normalization
 * running directly inside ExoPlayer's DefaultAudioSink PCM pipeline.
 *
 * Immutable filter coefficient snapshots are swapped via @Volatile reference so the audio
 * render thread never blocks on UI slider updates (zero glitches or lock contention).
 */
@OptIn(UnstableApi::class)
class EqualizerAudioProcessor(
    initialSettings: EqSettings = EqSettings()
) : BaseAudioProcessor() {

    private data class BiquadCoeffs(
        val b0: Double = 1.0,
        val b1: Double = 0.0,
        val b2: Double = 0.0,
        val a1: Double = 0.0,
        val a2: Double = 0.0
    ) {
        companion object {
            val IDENTITY = BiquadCoeffs()
        }
    }

    private class BiquadState {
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

        fun processSample(x: Double, ch: Int, c: BiquadCoeffs): Double {
            val y = c.b0 * x + z1[ch]
            z1[ch] = c.b1 * x - c.a1 * y + z2[ch]
            z2[ch] = c.b2 * x - c.a2 * y
            return y
        }
    }

    private class FilterSnapshot(
        val bypass: Boolean,
        val preampGain: Double,
        val eqActive: Boolean,
        val filters: Array<BiquadCoeffs>
    )

    @Volatile private var settings: EqSettings = initialSettings
    @Volatile private var loudnessGainDb: Double = 0.0
    @Volatile private var sampleRateHz: Int = 48_000
    @Volatile private var snapshot: FilterSnapshot = buildSnapshot(initialSettings, 0.0, 48_000)

    // Owned exclusively by the ExoPlayer audio thread (no locking needed in queueInput)
    private var channelCount: Int = 2
    private val filterStates = Array(6) { BiquadState() }

    fun updateSettings(newSettings: EqSettings) {
        settings = newSettings
        snapshot = buildSnapshot(newSettings, loudnessGainDb, sampleRateHz)
    }

    fun updateLoudnessGainDb(gainDb: Double) {
        val clamped = gainDb.coerceIn(-12.0, 6.0)
        loudnessGainDb = clamped
        snapshot = buildSnapshot(settings, clamped, sampleRateHz)
    }

    fun getSettings(): EqSettings = settings

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioFormat.NOT_SET
        }
        if (inputAudioFormat.sampleRate <= 0 || inputAudioFormat.channelCount <= 0) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        sampleRateHz = inputAudioFormat.sampleRate
        channelCount = inputAudioFormat.channelCount
        filterStates.forEach {
            it.ensureChannels(channelCount)
            it.resetState()
        }
        snapshot = buildSnapshot(settings, loudnessGainDb, sampleRateHz)
        return inputAudioFormat
    }

    override fun onFlush() {
        filterStates.forEach {
            it.ensureChannels(channelCount)
            it.resetState()
        }
    }

    override fun onReset() {
        filterStates.forEach { it.resetState() }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val snap = snapshot
        if (snap.bypass) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        val channels = channelCount.coerceAtLeast(1)
        val frameCount = remaining / (2 * channels)
        val preamp = snap.preampGain
        val eqActive = snap.eqActive
        val coeffs = snap.filters
        val c0 = coeffs[0]; val c1 = coeffs[1]; val c2 = coeffs[2]
        val c3 = coeffs[3]; val c4 = coeffs[4]; val c5 = coeffs[5]
        val s0 = filterStates[0]; val s1 = filterStates[1]; val s2 = filterStates[2]
        val s3 = filterStates[3]; val s4 = filterStates[4]; val s5 = filterStates[5]

        for (frame in 0 until frameCount) {
            for (ch in 0 until channels) {
                var sample = (inputBuffer.short / 32768.0) * preamp
                if (eqActive) {
                    sample = s0.processSample(sample, ch, c0)
                    sample = s1.processSample(sample, ch, c1)
                    sample = s2.processSample(sample, ch, c2)
                    sample = s3.processSample(sample, ch, c3)
                    sample = s4.processSample(sample, ch, c4)
                    sample = s5.processSample(sample, ch, c5)
                }

                // Soft-knee limiter above 0.94 to avoid harsh digital clipping on heavy boosts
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
                val outShort = (limited * 32767.0)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
                outputBuffer.putShort(outShort)
            }
        }

        while (inputBuffer.hasRemaining()) {
            outputBuffer.put(inputBuffer.get())
        }
        outputBuffer.flip()
    }

    private fun buildSnapshot(s: EqSettings, normDb: Double, sampleRate: Int): FilterSnapshot {
        val eqActive = s.hasActiveEffect
        val normActive = abs(normDb) >= 0.1
        if (!eqActive && !normActive) {
            return FilterSnapshot(
                bypass = true,
                preampGain = 1.0,
                eqActive = false,
                filters = Array(6) { BiquadCoeffs.IDENTITY }
            )
        }

        val sr = sampleRate.coerceAtLeast(8_000).toDouble()
        val nyquistGuard = sr * 0.45

        val bands = List(5) { idx ->
            s.bandsDb.getOrElse(idx) { 0f }.coerceIn(EqSettings.MIN_DB, EqSettings.MAX_DB).toDouble()
        }
        val bassBoostDb = (s.bassBoostPercent.coerceIn(0, 100) / 100.0) * MAX_BASS_BOOST_DB

        val eqPreampDb = if (eqActive) {
            val peakBoostDb = max(
                bands.maxOrNull() ?: 0.0,
                bands[0] + bassBoostDb * 0.55
            ).coerceAtLeast(0.0)
            -(peakBoostDb * 0.28).coerceAtMost(4.5)
        } else 0.0

        val totalPreampDb = eqPreampDb + normDb
        val preampGain = 10.0.pow(totalPreampDb / 20.0)

        val filters = if (eqActive) {
            arrayOf(
                lowShelfCoeffs(65.0.coerceAtMost(nyquistGuard), bands[0], slope = 0.8, sr = sr),
                peakingCoeffs(220.0.coerceAtMost(nyquistGuard), bands[1], q = 0.85, sr = sr),
                peakingCoeffs(950.0.coerceAtMost(nyquistGuard), bands[2], q = 0.90, sr = sr),
                peakingCoeffs(3500.0.coerceAtMost(nyquistGuard), bands[3], q = 0.90, sr = sr),
                highShelfCoeffs(12_000.0.coerceAtMost(nyquistGuard), bands[4], slope = 0.8, sr = sr),
                lowShelfCoeffs(90.0.coerceAtMost(nyquistGuard), bassBoostDb, slope = 0.75, sr = sr)
            )
        } else {
            Array(6) { BiquadCoeffs.IDENTITY }
        }

        return FilterSnapshot(
            bypass = false,
            preampGain = preampGain,
            eqActive = eqActive,
            filters = filters
        )
    }

    private fun peakingCoeffs(freqHz: Double, gainDb: Double, q: Double, sr: Double): BiquadCoeffs {
        if (abs(gainDb) < 0.05) return BiquadCoeffs.IDENTITY
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freqHz / sr
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a0 = 1.0 + alpha / a
        if (a0 == 0.0) return BiquadCoeffs.IDENTITY
        return BiquadCoeffs(
            b0 = (1.0 + alpha * a) / a0,
            b1 = (-2.0 * cosW0) / a0,
            b2 = (1.0 - alpha * a) / a0,
            a1 = (-2.0 * cosW0) / a0,
            a2 = (1.0 - alpha / a) / a0
        )
    }

    private fun lowShelfCoeffs(freqHz: Double, gainDb: Double, slope: Double, sr: Double): BiquadCoeffs {
        if (abs(gainDb) < 0.05) return BiquadCoeffs.IDENTITY
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freqHz / sr
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / 2.0 * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        val a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
        if (a0 == 0.0) return BiquadCoeffs.IDENTITY
        return BiquadCoeffs(
            b0 = (a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)) / a0,
            b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)) / a0,
            b2 = (a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)) / a0,
            a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW0)) / a0,
            a2 = ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0
        )
    }

    private fun highShelfCoeffs(freqHz: Double, gainDb: Double, slope: Double, sr: Double): BiquadCoeffs {
        if (abs(gainDb) < 0.05) return BiquadCoeffs.IDENTITY
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freqHz / sr
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / 2.0 * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        val a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
        if (a0 == 0.0) return BiquadCoeffs.IDENTITY
        return BiquadCoeffs(
            b0 = (a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)) / a0,
            b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)) / a0,
            b2 = (a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)) / a0,
            a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW0)) / a0,
            a2 = ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0
        )
    }

    companion object {
        private const val MAX_BASS_BOOST_DB = 11.5
        private const val SOFT_CLIP_THRESHOLD = 0.94
    }
}
