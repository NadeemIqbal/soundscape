package io.github.nadeemiqbal.soundscape.effects

public class SchroederReverb(
    sampleRate: Float,
    preset: ReverbPreset,
) {
    private data class CombDelay(val delaySamples: Int, val feedback: Float) {
        val buffer: FloatArray = FloatArray(delaySamples)
        var index: Int = 0
        fun process(input: Float): Float {
            val out = buffer[index]
            buffer[index] = input + out * feedback
            index = (index + 1) % buffer.size
            return out
        }
    }

    private data class AllPass(val delaySamples: Int, val gain: Float) {
        val buffer: FloatArray = FloatArray(delaySamples)
        var index: Int = 0
        fun process(input: Float): Float {
            val delayed = buffer[index]
            val out = -gain * input + delayed
            buffer[index] = input + delayed * gain
            index = (index + 1) % buffer.size
            return out
        }
    }

    private val combs: List<CombDelay>
    private val allPasses: List<AllPass>
    private val wet: Float

    init {
        val (combMs, feedbacks, allPassMs, wetDry) = when (preset) {
            ReverbPreset.Room -> ReverbParams(listOf(29f, 37f, 41f, 43f), 0.65f, listOf(5f, 1.7f), 0.20f)
            ReverbPreset.Hall -> ReverbParams(listOf(43f, 53f, 61f, 67f), 0.85f, listOf(5f, 1.7f), 0.35f)
            ReverbPreset.Cathedral -> ReverbParams(listOf(67f, 79f, 89f, 97f), 0.92f, listOf(5f, 1.7f), 0.45f)
            ReverbPreset.Plate -> ReverbParams(listOf(31f, 41f, 53f, 59f), 0.78f, listOf(5f, 1.7f), 0.30f)
            ReverbPreset.Spring -> ReverbParams(listOf(23f, 29f, 31f, 37f), 0.70f, listOf(5f, 1.7f), 0.25f)
        }
        combs = combMs.map { CombDelay((it / 1000f * sampleRate).toInt().coerceAtLeast(1), feedbacks) }
        allPasses = allPassMs.map { AllPass((it / 1000f * sampleRate).toInt().coerceAtLeast(1), 0.5f) }
        wet = wetDry
    }

    public fun process(buffer: FloatArray): FloatArray {
        for (i in buffer.indices) {
            val input = buffer[i]
            var sum = 0f
            for (c in combs) sum += c.process(input)
            sum /= combs.size
            for (ap in allPasses) sum = ap.process(sum)
            buffer[i] = (input * (1f - wet) + sum * wet).coerceIn(-1f, 1f)
        }
        return buffer
    }
}

private data class ReverbParams(
    val combMs: List<Float>,
    val combFeedback: Float,
    val allPassMs: List<Float>,
    val wetDry: Float,
)
