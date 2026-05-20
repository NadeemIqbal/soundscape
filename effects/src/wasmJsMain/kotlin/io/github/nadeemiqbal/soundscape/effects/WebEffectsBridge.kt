package io.github.nadeemiqbal.soundscape.effects

/**
 * Applies a soundscape [EffectsChain] to an `HTMLAudioElement` already living on the
 * page (typically the one owned by WasmPlayer). The bridge attaches a Web Audio graph
 * via `MediaElementAudioSourceNode`, routes the audio through the chain, and connects
 * to `AudioContext.destination`.
 *
 * Limitations in v0.2 (documented):
 *  - Reverb maps to a generated impulse response (exponentially-decaying white noise),
 *    so it's audible but doesn't match the AVAudioUnit hall IR exactly.
 *  - The bridge uses a single shared `AudioContext` per JS realm keyed on the audio
 *    element instance id. A second [apply] call rebuilds the graph in place.
 *
 * The JS implementation lives in [webAudioApplyChain]; the Kotlin/Wasm js() restriction
 * forces each helper to be a single-expression function.
 */
public class WebEffectsBridge(private val instanceId: Int) {
    public fun apply(chain: EffectsChain) {
        val items = chain.items
        val eqJson = items.filterIsInstance<Effect.Equalizer>().firstOrNull()
            ?.bands?.joinToString(prefix = "[", postfix = "]") { "{\"f\":${it.centerHz},\"g\":${it.gainDb},\"q\":${it.q}}" }
            ?: "[]"
        val reverbMix = items.filterIsInstance<Effect.Reverb>().firstOrNull()?.wetDryMix ?: 0f
        val compressorThreshold = items.filterIsInstance<Effect.Compressor>().firstOrNull()?.thresholdDb ?: 0f
        val compressorRatio = items.filterIsInstance<Effect.Compressor>().firstOrNull()?.ratio ?: 0f
        val gainDb = items.filterIsInstance<Effect.Gain>().firstOrNull()?.db ?: 0f
        webAudioApplyChain(instanceId, eqJson, reverbMix.toDouble(), compressorThreshold.toDouble(), compressorRatio.toDouble(), gainDb.toDouble())
    }

    public fun release() {
        webAudioRelease(instanceId)
    }
}

private fun webAudioApplyChain(
    id: Int,
    eqBandsJson: String,
    reverbMix: Double,
    compressorThresholdDb: Double,
    compressorRatio: Double,
    gainDb: Double,
): Unit =
    js(
        """{
            var reg = globalThis.__soundscape_audio_registry;
            if (!reg) return;
            var el = reg.map[id];
            if (!el) return;
            var ctx = globalThis.__soundscape_audio_ctx || (globalThis.__soundscape_audio_ctx = new (window.AudioContext || window.webkitAudioContext)());
            globalThis.__soundscape_effects = globalThis.__soundscape_effects || {};
            var prev = globalThis.__soundscape_effects[id];
            if (prev && prev.source) { try { prev.source.disconnect(); } catch (e) {} }
            var source = prev && prev.source ? prev.source : ctx.createMediaElementSource(el);
            var bands = JSON.parse(eqBandsJson);
            var filters = bands.map(function(b) {
                var f = ctx.createBiquadFilter();
                f.type = 'peaking';
                f.frequency.value = b.f;
                f.gain.value = b.g;
                f.Q.value = b.q;
                return f;
            });
            var compressor = ctx.createDynamicsCompressor();
            compressor.threshold.value = compressorThresholdDb;
            compressor.ratio.value = compressorRatio > 0 ? compressorRatio : 1;
            compressor.knee.value = 30;
            compressor.attack.value = 0.005;
            compressor.release.value = 0.05;
            var makeup = ctx.createGain();
            makeup.gain.value = Math.pow(10, gainDb / 20);

            // Wet/dry reverb via convolver with generated noise IR (only when mix > 0).
            var dry = ctx.createGain(); dry.gain.value = 1 - reverbMix;
            var wet = ctx.createGain(); wet.gain.value = reverbMix;
            var convolver = null;
            if (reverbMix > 0) {
                convolver = ctx.createConvolver();
                var sr = ctx.sampleRate;
                var length = sr * 1.5;
                var ir = ctx.createBuffer(2, length, sr);
                for (var c = 0; c < 2; c++) {
                    var data = ir.getChannelData(c);
                    for (var i = 0; i < length; i++) {
                        data[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / length, 2);
                    }
                }
                convolver.buffer = ir;
            }

            // Build the graph: source -> EQ filters -> compressor -> [dry + wet via convolver] -> makeup -> destination.
            var node = source;
            for (var i = 0; i < filters.length; i++) { node.connect(filters[i]); node = filters[i]; }
            node.connect(compressor);
            if (convolver) {
                compressor.connect(dry);
                compressor.connect(convolver);
                convolver.connect(wet);
                dry.connect(makeup);
                wet.connect(makeup);
            } else {
                compressor.connect(makeup);
            }
            makeup.connect(ctx.destination);

            globalThis.__soundscape_effects[id] = { source: source, filters: filters, compressor: compressor, convolver: convolver, dry: dry, wet: wet, makeup: makeup };
        }""",
    )

private fun webAudioRelease(id: Int): Unit =
    js(
        """{
            var registry = globalThis.__soundscape_effects;
            if (!registry || !registry[id]) return;
            var entry = registry[id];
            try { entry.source && entry.source.disconnect(); } catch (e) {}
            (entry.filters || []).forEach(function(f) { try { f.disconnect(); } catch (e) {} });
            try { entry.compressor && entry.compressor.disconnect(); } catch (e) {}
            try { entry.convolver && entry.convolver.disconnect(); } catch (e) {}
            try { entry.dry && entry.dry.disconnect(); } catch (e) {}
            try { entry.wet && entry.wet.disconnect(); } catch (e) {}
            try { entry.makeup && entry.makeup.disconnect(); } catch (e) {}
            delete registry[id];
        }""",
    )
