package io.github.nadeemiqbal.soundscape.player

import javax.sound.sampled.AudioFormat as JavaAudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.FloatControl
import javax.sound.sampled.SourceDataLine
import kotlin.math.ln
import kotlin.math.pow

/**
 * Computes the linear ramp that crossfade requires.
 *
 * @param progress 0..1 over the crossfade window.
 * @return a pair `(outgoingVolume, incomingVolume)` where both sum to 1.0 at every point.
 */
internal fun crossfadeRamp(progress: Float): Pair<Float, Float> {
    val p = progress.coerceIn(0f, 1f)
    return (1f - p) to p
}

/**
 * Applies [linearVolume] to [line]'s MASTER_GAIN control in dB. Falls back to a no-op when the
 * line does not expose the control. Used by [DesktopPlayer]'s crossfade pipeline so the two
 * overlapping `SourceDataLine` instances ramp their gains in lock-step.
 */
internal fun applyLinearVolumeToLine(line: SourceDataLine, linearVolume: Float) {
    if (!line.isControlSupported(FloatControl.Type.MASTER_GAIN)) return
    val ctrl = line.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
    val clamped = linearVolume.coerceIn(0f, 1f)
    val db = if (clamped <= 1e-4f) ctrl.minimum else (20f * (ln(clamped.toDouble()) / ln(10.0))).toFloat()
    ctrl.value = db.coerceIn(ctrl.minimum, ctrl.maximum)
}

/**
 * Opens a `SourceDataLine` for the given JavaSound format. Wrapped so tests can mock it.
 */
internal fun openLineForFormat(fmt: JavaAudioFormat): SourceDataLine =
    AudioSystem.getSourceDataLine(fmt).also {
        it.open(fmt)
        it.start()
    }
