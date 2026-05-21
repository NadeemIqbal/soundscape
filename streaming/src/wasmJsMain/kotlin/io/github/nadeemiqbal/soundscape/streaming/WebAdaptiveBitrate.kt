package io.github.nadeemiqbal.soundscape.streaming

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Adaptive bitrate controller for Web playback through hls.js. The controller stores the
 * desired max bitrate and emits a JS hook to the hls.js instance the consumer wires.
 *
 * Setup contract: consumer must register the global `window.soundscapeHlsInstance` after
 * constructing hls.js so this controller can call `level` / `currentLevel` / `levels` on it.
 * Without that registration, calls become no-ops and the OS browser ABR runs unchanged.
 *
 * UNTESTED: written against hls.js v1.5 docs; verify on a real hls.js stream before
 * relying on it in production.
 */
public class WebAdaptiveBitrateController : AdaptiveBitrateController {
    private val _tracks = MutableStateFlow<List<AdaptiveTrack>>(emptyList())
    private val _switches = MutableSharedFlow<AdaptiveTrackSwitch>(extraBufferCapacity = 16)

    override val tracks: Flow<List<AdaptiveTrack>> = _tracks.asStateFlow()
    override val switches: Flow<AdaptiveTrackSwitch> = _switches.asSharedFlow()

    override fun setMaxBitrateBps(bps: Long?) {
        jsSetMaxBitrate(bps?.toDouble() ?: -1.0)
    }

    override fun selectVariant(trackId: String?) {
        jsSetCurrentLevel(trackId?.toIntOrNull() ?: -1)
    }

    override fun close() {
        jsSetCurrentLevel(-1) // hls.js -1 = auto
        jsSetMaxBitrate(-1.0)
    }
}

private fun jsSetMaxBitrate(bps: Double): Unit =
    js(
        """{
            var hls = globalThis.soundscapeHlsInstance;
            if (!hls || !hls.levels) return;
            if (bps < 0) { hls.autoLevelCapping = -1; return; }
            var bestLevel = -1;
            for (var i = 0; i < hls.levels.length; i++) {
                if (hls.levels[i].bitrate <= bps) bestLevel = i;
            }
            hls.autoLevelCapping = bestLevel;
        }""",
    )

private fun jsSetCurrentLevel(level: Int): Unit =
    js("{ var hls = globalThis.soundscapeHlsInstance; if (hls) hls.currentLevel = level; }")
