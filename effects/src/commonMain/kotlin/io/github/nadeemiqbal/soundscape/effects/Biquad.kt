package io.github.nadeemiqbal.soundscape.effects

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

public class Biquad(
    private val sampleRate: Float,
    private val band: EqBand,
) {
    private var a0 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var b1 = 0f
    private var b2 = 0f
    private var x1 = 0f
    private var x2 = 0f
    private var y1 = 0f
    private var y2 = 0f

    init {
        computeCoefficients()
    }

    private fun computeCoefficients() {
        val a = 10f.pow(band.gainDb / 40f)
        val w0 = 2f * PI.toFloat() * band.centerHz / sampleRate
        val alpha = sin(w0) / (2f * band.q)
        val cosW0 = cos(w0)

        val b0n = 1f + alpha * a
        val b1n = -2f * cosW0
        val b2n = 1f - alpha * a
        val a0n = 1f + alpha / a
        val a1n = -2f * cosW0
        val a2n = 1f - alpha / a

        a0 = b0n / a0n
        a1 = b1n / a0n
        a2 = b2n / a0n
        b1 = a1n / a0n
        b2 = a2n / a0n
    }

    public fun process(sample: Float): Float {
        val out = a0 * sample + a1 * x1 + a2 * x2 - b1 * y1 - b2 * y2
        x2 = x1; x1 = sample
        y2 = y1; y1 = out
        return out
    }

    public fun process(buffer: FloatArray): FloatArray {
        for (i in buffer.indices) buffer[i] = process(buffer[i])
        return buffer
    }

    public fun reset() {
        x1 = 0f; x2 = 0f; y1 = 0f; y2 = 0f
    }
}

public class GraphicEqualizer(
    private val sampleRate: Float,
    bands: List<EqBand>,
) {
    private val filters: List<Biquad> = bands.map { Biquad(sampleRate, it) }

    public fun process(buffer: FloatArray): FloatArray {
        for (f in filters) f.process(buffer)
        return buffer
    }

    public fun reset() { filters.forEach { it.reset() } }
}
