package io.github.nadeemiqbal.soundscape.effects

import kotlin.time.Duration

public data class EqBand(
    val centerHz: Float,
    val gainDb: Float,
    val q: Float = 1f,
)

public enum class ReverbPreset {
    Room, Hall, Cathedral, Plate, Spring,
}

public sealed interface Effect {
    public data class Equalizer(val bands: List<EqBand>) : Effect
    public data class Reverb(val preset: ReverbPreset, val wetDryMix: Float = 0.3f) : Effect
    public data class Compressor(val thresholdDb: Float, val ratio: Float, val attackMs: Float = 5f, val releaseMs: Float = 50f) : Effect
    public data class Gain(val db: Float) : Effect
    public data class Fade(val `in`: Duration = Duration.ZERO, val out: Duration = Duration.ZERO) : Effect
}

public class EffectsChain {
    private val effects: MutableList<Effect> = mutableListOf()

    public val items: List<Effect> get() = effects.toList()

    public fun equalizer(bands: List<EqBand>): EffectsChain = apply { effects += Effect.Equalizer(bands) }

    public fun reverb(preset: ReverbPreset, wetDryMix: Float = 0.3f): EffectsChain =
        apply { effects += Effect.Reverb(preset, wetDryMix.coerceIn(0f, 1f)) }

    public fun gain(db: Float): EffectsChain = apply { effects += Effect.Gain(db) }

    public fun fade(`in`: Duration = Duration.ZERO, out: Duration = Duration.ZERO): EffectsChain =
        apply { effects += Effect.Fade(`in`, out) }

    public fun compressor(
        thresholdDb: Float,
        ratio: Float,
        attackMs: Float = 5f,
        releaseMs: Float = 50f,
    ): EffectsChain = apply { effects += Effect.Compressor(thresholdDb, ratio, attackMs, releaseMs) }

    public fun clear(): EffectsChain = apply { effects.clear() }

    public companion object {
        public val FlatEq10Band: List<EqBand> = listOf(
            31f, 62f, 125f, 250f, 500f, 1_000f, 2_000f, 4_000f, 8_000f, 16_000f,
        ).map { EqBand(it, 0f) }
    }
}
