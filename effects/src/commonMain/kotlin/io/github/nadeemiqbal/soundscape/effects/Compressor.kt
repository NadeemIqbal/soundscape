package io.github.nadeemiqbal.soundscape.effects

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow

public class SoftKneeCompressor(
    private val sampleRate: Float,
    private val thresholdDb: Float,
    private val ratio: Float,
    attackMs: Float = 5f,
    releaseMs: Float = 50f,
    private val makeupGainDb: Float = 0f,
) {
    private val attackCoef = exp(-1f / (sampleRate * attackMs / 1000f))
    private val releaseCoef = exp(-1f / (sampleRate * releaseMs / 1000f))
    private var envelope = 0f

    public fun process(buffer: FloatArray): FloatArray {
        val thresholdLin = 10f.pow(thresholdDb / 20f)
        val makeupLin = 10f.pow(makeupGainDb / 20f)
        for (i in buffer.indices) {
            val input = buffer[i]
            val abs = abs(input)
            envelope = if (abs > envelope) {
                attackCoef * envelope + (1f - attackCoef) * abs
            } else {
                releaseCoef * envelope + (1f - releaseCoef) * abs
            }
            val gainReduction = if (envelope > thresholdLin) {
                val overDb = 20f * log10(envelope / thresholdLin)
                val compressedOverDb = overDb / ratio
                val reductionDb = overDb - compressedOverDb
                10f.pow(-reductionDb / 20f)
            } else {
                1f
            }
            buffer[i] = (input * gainReduction * makeupLin).coerceIn(-1f, 1f)
        }
        return buffer
    }

    public fun reset() { envelope = 0f }

    private fun log10(v: Float): Float = (ln(v.toDouble()) / ln(10.0)).toFloat()
}
