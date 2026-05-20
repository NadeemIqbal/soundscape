package io.github.nadeemiqbal.soundscape.effects

import kotlin.math.pow

public class PureKotlinEffectsProcessor(
    private val sampleRate: Float,
    chain: EffectsChain,
) {
    private val stages: List<(FloatArray) -> FloatArray>

    init {
        stages = chain.items.map { effect -> buildStage(effect) }
    }

    private fun buildStage(effect: Effect): (FloatArray) -> FloatArray = when (effect) {
        is Effect.Equalizer -> {
            val eq = GraphicEqualizer(sampleRate, effect.bands)
            val stage: (FloatArray) -> FloatArray = { buf -> eq.process(buf) }
            stage
        }
        is Effect.Reverb -> {
            val rev = SchroederReverb(sampleRate, effect.preset)
            val mix = effect.wetDryMix
            val stage: (FloatArray) -> FloatArray = { buf ->
                val wet = rev.process(buf.copyOf())
                for (i in buf.indices) {
                    buf[i] = buf[i] * (1f - mix) + wet[i] * mix
                }
                buf
            }
            stage
        }
        is Effect.Compressor -> {
            val c = SoftKneeCompressor(sampleRate, effect.thresholdDb, effect.ratio, effect.attackMs, effect.releaseMs)
            val stage: (FloatArray) -> FloatArray = { buf -> c.process(buf) }
            stage
        }
        is Effect.Gain -> {
            val g = 10f.pow(effect.db / 20f)
            val stage: (FloatArray) -> FloatArray = { buf ->
                for (i in buf.indices) buf[i] = (buf[i] * g).coerceIn(-1f, 1f)
                buf
            }
            stage
        }
        is Effect.Fade -> {
            // Fade is time-based and applied at the buffer boundary; the player schedules
            // fade-in/out separately. Here we pass-through.
            val stage: (FloatArray) -> FloatArray = { buf -> buf }
            stage
        }
    }

    public fun process(buffer: FloatArray): FloatArray {
        var current = buffer
        for (stage in stages) current = stage(current)
        return current
    }
}
