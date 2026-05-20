package io.github.nadeemiqbal.soundscape.recorder

import io.github.nadeemiqbal.soundscape.core.RecordingState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Duration.Companion.milliseconds

internal class WasmRecorder : Recorder {
    private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
    private val _levels = MutableSharedFlow<Float>(extraBufferCapacity = 4)
    private var session: RecordingSession? = null
    private var startMs: Long = 0

    override val state: StateFlow<RecordingState> = _state.asStateFlow()
    override val levels: Flow<Float> = _levels.asSharedFlow()

    override suspend fun start(config: RecordingConfig): RecordingSession {
        // WASM MediaRecorder integration requires a getUserMedia stream; the v0.1.0 stub stores
        // configuration and emits state transitions. A future revision wires `navigator.mediaDevices`
        // + `MediaRecorder` via @JsModule externals.
        _state.value = RecordingState.Preparing
        startMs = jsNowMs().toLong()
        val sess = RecordingSession(
            id = "rec-$startMs",
            config = config,
            startedAtMs = startMs,
        )
        session = sess
        _state.value = RecordingState.Recording
        return sess
    }

    override suspend fun pause() {
        _state.value = RecordingState.Paused
    }

    override suspend fun resume() {
        _state.value = RecordingState.Recording
    }

    override suspend fun stop(): RecordingResult {
        val sess = session ?: error("Recorder not started")
        _state.value = RecordingState.Stopped
        val dur = (jsNowMs().toLong() - startMs).milliseconds
        return RecordingResult(sess, sess.config.outputPath, dur, 0L)
    }

    override fun close() {}
}

internal actual fun createPlatformRecorder(): Recorder = WasmRecorder()

private fun jsNowMs(): Double = js("Date.now()")
