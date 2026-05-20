package io.github.nadeemiqbal.soundscape.effects

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertTrue

class EffectsTest {
    private val sr = 44_100f

    @Test
    fun gainHalvesAmplitude() {
        val chain = EffectsChain().gain(db = -6.02f)
        val proc = PureKotlinEffectsProcessor(sr, chain)
        val signal = FloatArray(1024) { 1f }
        val processed = proc.process(signal.copyOf())
        // -6.02 dB = factor 0.5
        assertTrue(abs(processed[100] - 0.5f) < 0.01f)
    }

    @Test
    fun compressorReducesPeaksAboveThreshold() {
        val chain = EffectsChain().compressor(thresholdDb = -10f, ratio = 4f)
        val proc = PureKotlinEffectsProcessor(sr, chain)
        val loud = FloatArray(4_096) { 0.9f * sin(2f * PI.toFloat() * 440f * it / sr) }
        val out = proc.process(loud.copyOf())
        val peakIn = loud.maxOf { abs(it) }
        val peakOut = out.maxOf { abs(it) }
        assertTrue(peakOut < peakIn, "Compressor must reduce peak amplitude")
    }

    @Test
    fun biquadFlatBandPreservesSignal() {
        val band = EqBand(centerHz = 1_000f, gainDb = 0f, q = 1f)
        val bq = Biquad(sr, band)
        val signal = FloatArray(2_048) { 0.5f * sin(2f * PI.toFloat() * 1_000f * it / sr) }
        val processed = bq.process(signal.copyOf())
        // 0 dB band should preserve overall amplitude within a small tolerance
        val rmsIn = rms(signal)
        val rmsOut = rms(processed)
        assertTrue(abs(rmsIn - rmsOut) / rmsIn < 0.05f, "0 dB EQ should pass through (got rmsIn=$rmsIn, rmsOut=$rmsOut)")
    }

    @Test
    fun reverbAddsDecayTail() {
        val rev = SchroederReverb(sr, ReverbPreset.Hall)
        val impulse = FloatArray(8_192).also { it[0] = 1f }
        val tail = rev.process(impulse)
        val energyTail = (1000 until tail.size).sumOf { (tail[it] * tail[it]).toDouble() }
        assertTrue(energyTail > 1e-6, "Reverb tail must carry energy beyond the impulse")
    }

    private fun rms(arr: FloatArray): Float {
        var sum = 0.0
        for (s in arr) sum += s * s
        return kotlin.math.sqrt(sum / arr.size).toFloat()
    }
}
