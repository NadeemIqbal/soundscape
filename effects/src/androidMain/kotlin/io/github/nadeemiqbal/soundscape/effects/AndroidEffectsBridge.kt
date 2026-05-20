package io.github.nadeemiqbal.soundscape.effects

import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.os.Build
import kotlin.math.abs

/**
 * Applies a soundscape [EffectsChain] to an Android audio session (typically the one owned
 * by ExoPlayer). All `audiofx` effects are owned by this bridge and released when [release]
 * is called or a new chain is attached.
 *
 * `audiofx` exposes a fixed set of system effects rather than a custom DSP graph, so
 * soundscape effects map to the closest native equivalent:
 *  - [Effect.Equalizer]   -> `android.media.audiofx.Equalizer` (band count picked by device)
 *  - [Effect.Reverb]      -> `PresetReverb` mapped to the closest preset
 *  - [Effect.Compressor]  -> `DynamicsProcessing` (Android 28+)
 *  - [Effect.Gain]        -> `LoudnessEnhancer`
 *  - [Effect.Fade]        -> time-based, handled by the player wrapper
 */
public class AndroidEffectsBridge(private val audioSessionId: Int) {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var presetReverb: PresetReverb? = null
    private var dynamics: DynamicsProcessing? = null
    private var loudness: LoudnessEnhancer? = null

    /**
     * Applies [chain] to the audio session. Previous effects are released first.
     * Caller must hold the [AudioEffect.CONTENT_TYPE_*] permissions implicitly via Android's
     * default audio policy. Safe to call repeatedly from the UI thread.
     */
    public fun apply(chain: EffectsChain) {
        release()
        if (audioSessionId == AudioEffect.ERROR) return
        chain.items.forEach { effect ->
            try {
                when (effect) {
                    is Effect.Equalizer -> applyEqualizer(effect.bands)
                    is Effect.Reverb -> applyReverb(effect.preset, effect.wetDryMix)
                    is Effect.Compressor -> applyCompressor(effect)
                    is Effect.Gain -> applyGain(effect.db)
                    is Effect.Fade -> Unit // time-based, handled by player wrapper
                }
            } catch (t: Throwable) {
                // Per-effect failure shouldn't block the rest; surface to logs.
                android.util.Log.w(TAG, "Effect ${effect::class.simpleName} unavailable", t)
            }
        }
    }

    private fun applyEqualizer(bands: List<EqBand>) {
        val eq = Equalizer(EFFECT_PRIORITY, audioSessionId).also { it.enabled = true }
        equalizer = eq
        val deviceBandCount = eq.numberOfBands.toInt()
        if (deviceBandCount <= 0 || bands.isEmpty()) return
        // Map each requested band to the closest device band by center frequency.
        bands.forEach { requested ->
            val targetHz = requested.centerHz
            val deviceBand = (0 until deviceBandCount).minBy { idx ->
                val centerHz = eq.getCenterFreq(idx.toShort()) / 1000.0
                abs(centerHz - targetHz)
            }
            val millibels = (requested.gainDb * 100).toInt()
                .coerceIn(eq.bandLevelRange[0].toInt(), eq.bandLevelRange[1].toInt())
            eq.setBandLevel(deviceBand.toShort(), millibels.toShort())
        }
    }

    private fun applyReverb(preset: ReverbPreset, wetDryMix: Float) {
        val nativePreset = when (preset) {
            ReverbPreset.Room -> PresetReverb.PRESET_SMALLROOM
            ReverbPreset.Hall -> PresetReverb.PRESET_LARGEHALL
            ReverbPreset.Cathedral -> PresetReverb.PRESET_LARGEHALL
            ReverbPreset.Plate -> PresetReverb.PRESET_PLATE
            ReverbPreset.Spring -> PresetReverb.PRESET_LARGEROOM
        }
        val reverb = PresetReverb(EFFECT_PRIORITY, audioSessionId).also { it.enabled = true }
        reverb.preset = nativePreset.toShort()
        presetReverb = reverb
        // PresetReverb does not expose a wet/dry knob directly; the mix is baked into the preset.
        // The wetDryMix is kept for parity with other backends but ignored here.
        @Suppress("UNUSED_PARAMETER") wetDryMix
    }

    private fun applyCompressor(effect: Effect.Compressor) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val cfg = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            1, // channels
            false, 0, // preEq
            false, 0, // multiBand
            true, 1, // limiter (single limiter band per channel)
            false, // postEq
        ).build()
        val dp = DynamicsProcessing(EFFECT_PRIORITY, audioSessionId, cfg).also { it.enabled = true }
        val limiter = DynamicsProcessing.Limiter(true, true, 1, effect.attackMs, effect.releaseMs, effect.ratio, effect.thresholdDb, 0f)
        dp.setLimiterByChannelIndex(0, limiter)
        dynamics = dp
    }

    private fun applyGain(db: Float) {
        val millibels = (db * 100).toInt()
        val le = LoudnessEnhancer(audioSessionId).also { it.enabled = true }
        le.setTargetGain(millibels)
        loudness = le
    }

    /** Releases every native effect and clears the bridge. */
    public fun release() {
        equalizer?.release(); equalizer = null
        bassBoost?.release(); bassBoost = null
        presetReverb?.release(); presetReverb = null
        dynamics?.release(); dynamics = null
        loudness?.release(); loudness = null
    }

    private companion object {
        const val EFFECT_PRIORITY = 0
        const val TAG = "AndroidEffectsBridge"
    }
}
