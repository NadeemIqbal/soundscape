package io.github.nadeemiqbal.soundscape.core

public class AudioBuffer(
    public val samples: FloatArray,
    public val format: AudioFormat,
    public val frameCount: Int = samples.size / format.channels,
) {
    public val durationMs: Long
        get() = (frameCount * 1000L) / format.sampleRate

    public fun rms(): Float {
        if (samples.isEmpty()) return 0f
        var sum = 0.0
        for (s in samples) sum += (s * s).toDouble()
        val mean = sum / samples.size
        return kotlin.math.sqrt(mean).toFloat().coerceIn(0f, 1f)
    }

    public fun peak(): Float {
        var max = 0f
        for (s in samples) {
            val a = if (s < 0f) -s else s
            if (a > max) max = a
        }
        return max.coerceIn(0f, 1f)
    }

    public companion object {
        public fun silence(frames: Int, format: AudioFormat): AudioBuffer =
            AudioBuffer(FloatArray(frames * format.channels), format, frames)
    }
}
