package io.github.nadeemiqbal.soundscape.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AudioBufferTest {
    private val mono44k = AudioFormat(ContainerFormat.Wav, 44_100, 1)

    @Test
    fun silenceHasZeroRms() {
        val buf = AudioBuffer.silence(frames = 4_410, format = mono44k)
        assertEquals(0f, buf.rms())
        assertEquals(0f, buf.peak())
        assertEquals(100, buf.durationMs)
    }

    @Test
    fun fullScaleSineHasExpectedRms() {
        val frames = 44_100
        val samples = FloatArray(frames) { i ->
            kotlin.math.sin(2.0 * kotlin.math.PI * 440.0 * i / 44_100.0).toFloat()
        }
        val buf = AudioBuffer(samples, mono44k, frames)
        // Pure sine wave RMS = 1/sqrt(2) ≈ 0.7071
        assertTrue(abs(buf.rms() - 0.7071f) < 0.01f)
        assertTrue(buf.peak() > 0.99f && buf.peak() <= 1f)
    }
}
