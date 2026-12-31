package com.resovyn.music

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import com.resovyn.music.playback.EqPreset
import com.resovyn.music.playback.EqSettings
import com.resovyn.music.playback.EqualizerAudioProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

class EqualizerAudioProcessorTest {

    private fun processStereoSine(
        processor: EqualizerAudioProcessor,
        freqHz: Double,
        sampleRate: Int = 48_000,
        amplitude: Double = 0.35,
        frames: Int = 4_800
    ): ShortArray {
        val format = AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT)
        val outFmt = processor.configure(format)
        assertEquals(format, outFmt)
        processor.flush()

        val input = ByteBuffer.allocateDirect(frames * 2 * 2).order(ByteOrder.nativeOrder())
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * freqHz * i / sampleRate) * amplitude * 32767.0).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            input.putShort(s)
            input.putShort(s)
        }
        input.flip()

        processor.queueInput(input)
        val out = processor.output
        val result = ShortArray(out.remaining() / 2)
        for (i in result.indices) {
            result[i] = out.short
        }
        return result
    }

    private fun rmsSteadyState(samples: ShortArray, skipFrames: Int = 1_200): Double {
        val start = skipFrames * 2
        var sumSq = 0.0
        var count = 0
        for (i in start until samples.size) {
            val v = samples[i] / 32768.0
            sumSq += v * v
            count++
        }
        return if (count > 0) sqrt(sumSq / count) else 0.0
    }

    @Test
    fun disabledEq_passesAudioThroughUnchanged() {
        val processor = EqualizerAudioProcessor(
            EqSettings(enabled = false, preset = EqPreset.BASS, bandsDb = EqPreset.BASS.bandsDb, bassBoostPercent = 80)
        )
        val format = AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)
        processor.configure(format)
        processor.flush()

        val original = shortArrayOf(1200, -1200, 5000, -5000, 12345, -23456)
        val buf = ByteBuffer.allocateDirect(original.size * 2).order(ByteOrder.nativeOrder())
        original.forEach { buf.putShort(it) }
        buf.flip()

        processor.queueInput(buf)
        val out = processor.output
        val actual = ShortArray(original.size) { out.short }
        assertTrue(original.contentEquals(actual))
    }

    @Test
    fun bassPreset_boostsLowFrequencyRelativeToMid() {
        val flatProc = EqualizerAudioProcessor(EqSettings(enabled = false))
        val bassProc = EqualizerAudioProcessor(
            EqSettings(enabled = true, preset = EqPreset.BASS, bandsDb = EqPreset.BASS.bandsDb, bassBoostPercent = 60)
        )

        val flatLow = rmsSteadyState(processStereoSine(flatProc, 60.0))
        val bassLow = rmsSteadyState(processStereoSine(bassProc, 60.0))
        val flatMid = rmsSteadyState(processStereoSine(flatProc, 1000.0))
        val bassMid = rmsSteadyState(processStereoSine(bassProc, 1000.0))

        val lowRatio = bassLow / flatLow
        val midRatio = bassMid / flatMid
        assertTrue("Expected low/mid boost ratio > 1.5, got low=$lowRatio mid=$midRatio", lowRatio / midRatio > 1.5)
    }

    @Test
    fun vocalPreset_boostsMidRangeRelativeToBass() {
        val flatProc = EqualizerAudioProcessor(EqSettings(enabled = false))
        val vocalProc = EqualizerAudioProcessor(
            EqSettings(enabled = true, preset = EqPreset.VOCAL, bandsDb = EqPreset.VOCAL.bandsDb, bassBoostPercent = 0)
        )

        val flatLow = rmsSteadyState(processStereoSine(flatProc, 60.0))
        val vocalLow = rmsSteadyState(processStereoSine(vocalProc, 60.0))
        val flatMid = rmsSteadyState(processStereoSine(flatProc, 910.0))
        val vocalMid = rmsSteadyState(processStereoSine(vocalProc, 910.0))

        assertTrue("Expected vocal mid gain > low gain", (vocalMid / flatMid) > (vocalLow / flatLow) * 1.3)
    }

    @Test
    fun extremeBoost_neverOverflowsOrProducesSilence() {
        val proc = EqualizerAudioProcessor(
            EqSettings(
                enabled = true,
                preset = EqPreset.CUSTOM,
                bandsDb = listOf(12f, 12f, 12f, 12f, 12f),
                bassBoostPercent = 100
            )
        )
        val out = processStereoSine(proc, 80.0, sampleRate = 44_100, amplitude = 0.95)
        val rms = rmsSteadyState(out)
        assertTrue("Output should stay strong and non-zero (rms=$rms)", rms > 0.2 && rms <= 1.0)
    }

    @Test
    fun loudnessNormalization_attenuatesSignalWhenNegativeDbApplied() {
        val rawProc = EqualizerAudioProcessor(EqSettings(enabled = false))
        val normProc = EqualizerAudioProcessor(EqSettings(enabled = false))
        normProc.updateLoudnessGainDb(-6.0)

        val rawRms = rmsSteadyState(processStereoSine(rawProc, 1000.0, amplitude = 0.5))
        val normRms = rmsSteadyState(processStereoSine(normProc, 1000.0, amplitude = 0.5))

        val ratio = normRms / rawRms
        assertTrue("Expected ~0.5x amplitude at -6 dB, got $ratio", ratio in 0.45..0.55)
    }
}
