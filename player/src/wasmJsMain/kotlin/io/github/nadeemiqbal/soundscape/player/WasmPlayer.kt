package io.github.nadeemiqbal.soundscape.player

import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.PlaybackState
import io.github.nadeemiqbal.soundscape.effects.EffectsChain
import io.github.nadeemiqbal.soundscape.effects.WebEffectsBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * WASM player. Wraps an `HTMLAudioElement` via small `js(...)` snippets. Each js() call lives
 * inside a single-expression function as required by Kotlin/Wasm. The instance id namespace
 * lives on a `globalThis` registry so multiple players can coexist on a page.
 */
internal class WasmPlayer(private val config: PlayerConfig) : SoundscapePlayer {

    private val scope: CoroutineScope = MainScope()
    private val instanceId: Int = createAudioElement()
    private val queue = PlayerQueue()

    private val _state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    private val _duration = MutableStateFlow<Duration?>(null)
    private val _currentItem = MutableStateFlow<MediaItem?>(null)
    private val _volume = MutableStateFlow(1f)
    private val durationPollJob: Job = scope.launch {
        while (true) {
            val d = getAudioDuration(instanceId)
            if (d.isFinite() && d > 0.0) {
                _duration.value = d.seconds
            }
            delay(500)
        }
    }

    override val state: StateFlow<PlaybackState> = _state.asStateFlow()
    override val duration: StateFlow<Duration?> = _duration.asStateFlow()
    override val currentItem: StateFlow<MediaItem?> = _currentItem.asStateFlow()
    override val volume: StateFlow<Float> = _volume.asStateFlow()

    override val position: Flow<Duration> = flow {
        while (true) {
            emit(getCurrentTime(instanceId).seconds)
            delay(33)
        }
    }

    override fun setQueue(items: List<MediaItem>, startAt: Int) {
        queue.set(items, startAt)
        val first = queue.current ?: return
        _duration.value = first.metadata.durationMs?.milliseconds
        loadCurrent(first)
    }

    override fun play() {
        playAudio(instanceId)
        _state.value = PlaybackState.Playing
    }

    override fun pause() {
        pauseAudio(instanceId)
        _state.value = PlaybackState.Paused
    }

    override fun stop() {
        pauseAudio(instanceId)
        seekAudio(instanceId, 0.0)
        _state.value = PlaybackState.Idle
    }

    override fun seekTo(position: Duration) {
        seekAudio(instanceId, position.inWholeMilliseconds / 1000.0)
    }

    override fun skipToNext() {
        val next = queue.next() ?: return
        loadCurrent(next)
        play()
    }

    override fun skipToPrev() {
        val prev = queue.prev() ?: return
        loadCurrent(prev)
        play()
    }

    override fun setSpeed(rate: Float) {
        setPlaybackRate(instanceId, rate.coerceIn(0.25f, 4f).toDouble())
    }

    override fun setVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        setAudioVolume(instanceId, v.toDouble())
        _volume.value = v
    }

    override fun setCrossfade(duration: Duration) {}

    private var effectsBridge: WebEffectsBridge? = null

    override fun setEffectsChainHandle(handle: Any?) {
        val chain = handle as? EffectsChain
        if (chain == null || chain.items.isEmpty()) {
            effectsBridge?.release()
            effectsBridge = null
            return
        }
        val bridge = effectsBridge ?: WebEffectsBridge(instanceId).also { effectsBridge = it }
        bridge.apply(chain)
    }

    override fun close() {
        effectsBridge?.release()
        effectsBridge = null
        disposeAudio(instanceId)
        scope.cancel()
    }

    private fun loadCurrent(item: MediaItem) {
        val url = when (val s = item.source) {
            is AudioSource.Url -> s.url
            is AudioSource.File -> s.path
            else -> error("WASM player supports Url and File sources only")
        }
        _state.value = PlaybackState.Buffering
        setAudioSrc(instanceId, url)
        _currentItem.value = item
    }
}

internal actual fun createPlatformPlayer(config: PlayerConfig): SoundscapePlayer = WasmPlayer(config)

private fun createAudioElement(): Int = js(
    """{
        if (!globalThis.__soundscape_audio_registry) {
            globalThis.__soundscape_audio_registry = { next: 1, map: {} };
        }
        var reg = globalThis.__soundscape_audio_registry;
        var id = reg.next++;
        var el = new Audio();
        reg.map[id] = el;
        return id;
    }""",
)

private fun setAudioSrc(id: Int, src: String): Unit =
    js("{ var el = globalThis.__soundscape_audio_registry.map[id]; if (el) { el.src = src; el.load(); } }")

private fun playAudio(id: Int): Unit =
    js("{ var el = globalThis.__soundscape_audio_registry.map[id]; if (el) { var p = el.play(); if (p && p.catch) p.catch(function(){}); } }")

private fun pauseAudio(id: Int): Unit =
    js("{ var el = globalThis.__soundscape_audio_registry.map[id]; if (el) el.pause(); }")

private fun seekAudio(id: Int, positionSec: Double): Unit =
    js("{ var el = globalThis.__soundscape_audio_registry.map[id]; if (el) el.currentTime = positionSec; }")

private fun getCurrentTime(id: Int): Double =
    js("{ var el = globalThis.__soundscape_audio_registry.map[id]; return el ? el.currentTime : 0; }")

private fun getAudioDuration(id: Int): Double =
    js("{ var el = globalThis.__soundscape_audio_registry.map[id]; return (el && isFinite(el.duration)) ? el.duration : 0; }")

private fun setPlaybackRate(id: Int, rate: Double): Unit =
    js("{ var el = globalThis.__soundscape_audio_registry.map[id]; if (el) el.playbackRate = rate; }")

private fun setAudioVolume(id: Int, v: Double): Unit =
    js("{ var el = globalThis.__soundscape_audio_registry.map[id]; if (el) el.volume = v; }")

private fun disposeAudio(id: Int): Unit =
    js(
        """{
            var reg = globalThis.__soundscape_audio_registry;
            if (reg && reg.map[id]) {
                try { reg.map[id].pause(); } catch(e) {}
                delete reg.map[id];
            }
        }""",
    )
