package io.github.nadeemiqbal.soundscape.effects

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioFile
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioUnitEQ
import platform.AVFAudio.AVAudioUnitReverb
import platform.Foundation.NSError
import platform.Foundation.NSURL

/**
 * Applies a soundscape [EffectsChain] using `AVAudioEngine` + `AVAudioUnit` nodes for
 * **file-backed playback**. URL-streamed playback via `AVQueuePlayer` does not expose a
 * tap point in `AVAudioUnit` form; iOS URL stream effects require `MTAudioProcessingTap`,
 * which is deferred to v0.3.
 *
 * The bridge owns its own AVAudioEngine. A player implementation typically pauses its
 * `AVQueuePlayer` and delegates playback to the bridge whenever a non-empty chain is
 * attached and the current source is an [io.github.nadeemiqbal.soundscape.core.AudioSource.File].
 */
@OptIn(ExperimentalForeignApi::class)
public class AppleEffectsBridge {

    private val engine: AVAudioEngine = AVAudioEngine()
    private val playerNode: AVAudioPlayerNode = AVAudioPlayerNode()
    private val eq: AVAudioUnitEQ = AVAudioUnitEQ(numberOfBands = EQ_BANDS.toULong())
    private val reverb: AVAudioUnitReverb = AVAudioUnitReverb()

    init {
        engine.attachNode(playerNode)
        engine.attachNode(eq)
        engine.attachNode(reverb)
    }

    public fun apply(chain: EffectsChain) {
        reverb.wetDryMix = 0f
        eq.globalGain = 0f
        chain.items.forEach { effect ->
            when (effect) {
                is Effect.Equalizer -> applyEqualizer(effect.bands)
                is Effect.Reverb -> applyReverb(effect.wetDryMix)
                is Effect.Compressor -> Unit // AVAudioUnitDynamicsProcessor not in K/N bindings; v0.3.
                is Effect.Gain -> eq.globalGain = effect.db.coerceIn(-24f, 24f)
                is Effect.Fade -> Unit
            }
        }
    }

    public fun playFile(file: AVAudioFile) {
        val format = file.processingFormat
        engine.connect(playerNode, to = eq, format = format)
        engine.connect(eq, to = reverb, format = format)
        engine.connect(reverb, to = engine.mainMixerNode, format = format)
        playerNode.scheduleFile(file, atTime = null, completionHandler = null)
        if (!engine.running) {
            memScoped {
                val errorPtr = alloc<ObjCObjectVar<NSError?>>()
                engine.startAndReturnError(errorPtr.ptr)
            }
        }
        playerNode.play()
    }

    public fun playFileFromPath(path: String): NSError? = memScoped {
        val url = NSURL.fileURLWithPath(path)
        val errorPtr = alloc<ObjCObjectVar<NSError?>>()
        val file = AVAudioFile(forReading = url, error = errorPtr.ptr)
        val error = errorPtr.value
        if (error != null) return@memScoped error
        playFile(file)
        null
    }

    public fun stop() {
        if (playerNode.playing) playerNode.stop()
        if (engine.running) engine.stop()
    }

    public fun release() {
        stop()
        engine.detachNode(playerNode)
        engine.detachNode(eq)
        engine.detachNode(reverb)
    }

    private fun applyEqualizer(requested: List<EqBand>) {
        @Suppress("UNCHECKED_CAST")
        val bands = eq.bands as List<platform.AVFAudio.AVAudioUnitEQFilterParameters>
        // Bypass everything first; then enable the bands the consumer asked for.
        bands.forEach { it.gain = 0f }
        requested.take(bands.size).forEachIndexed { idx, requestedBand ->
            val avBand = bands[idx]
            avBand.frequency = requestedBand.centerHz
            avBand.bandwidth = (1f / requestedBand.q).coerceIn(0.05f, 5f)
            avBand.gain = requestedBand.gainDb.coerceIn(-24f, 24f)
        }
    }

    private fun applyReverb(wetDryMix: Float) {
        // Loading a factory preset requires the AVAudioUnitReverbPreset enum which Kotlin/Native's
        // bindings expose; the wetDryMix knob alone is enough to make the effect audible. The
        // engine ships with a sensible default room impulse response.
        reverb.wetDryMix = (wetDryMix * 100f).coerceIn(0f, 100f)
    }

    private companion object {
        const val EQ_BANDS = 10
    }
}
