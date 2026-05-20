package io.github.nadeemiqbal.soundscape.recorder

import io.github.nadeemiqbal.soundscape.core.RecordingState
import io.github.nadeemiqbal.soundscape.core.SoundscapeException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Duration.Companion.milliseconds

/**
 * WASM recorder backed by `navigator.mediaDevices.getUserMedia({ audio: true })` plus
 * `MediaRecorder`. The captured audio lives in a `Blob` and is exposed via an
 * `URL.createObjectURL(blob)` URL that the player can consume as an [AudioSource.Url].
 *
 * `RecordingConfig.outputPath` is ignored on WASM (no real filesystem) - the resulting
 * `RecordingResult.outputPath` carries the blob URL.
 */
internal class WasmRecorder : Recorder {
    private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
    private val _levels = MutableSharedFlow<Float>(extraBufferCapacity = 4)
    private var session: RecordingSession? = null
    private var startMs: Long = 0
    private val sessionId = jsNowMs().toLong()

    override val state: StateFlow<RecordingState> = _state.asStateFlow()
    override val levels: Flow<Float> = _levels.asSharedFlow()

    override suspend fun start(config: RecordingConfig): RecordingSession {
        if (jsBrowserHasMediaRecorder() == 0) {
            _state.value = RecordingState.Error(
                SoundscapeException.PlatformError(
                    "WASM recording requires `navigator.mediaDevices.getUserMedia` + " +
                        "`MediaRecorder`; this browser does not expose them.",
                ),
            )
            error("WASM recording unavailable in this browser")
        }
        _state.value = RecordingState.Preparing
        jsResetState()
        jsStartRecording()

        // Poll until JS reports `recording` or an error. getUserMedia prompts the user the
        // first time; the dialog can take seconds.
        var waited = 0L
        val maxWait = 20_000L
        while (waited < maxWait) {
            val s = jsCurrentState()
            if (s == "recording") break
            if (s.startsWith("error:")) {
                val msg = s.removePrefix("error:")
                _state.value = RecordingState.Error(SoundscapeException.PlatformError("MediaRecorder failed: $msg"))
                error("MediaRecorder failed: $msg")
            }
            delay(200)
            waited += 200
        }
        if (jsCurrentState() != "recording") {
            _state.value = RecordingState.Error(SoundscapeException.PlatformError("MediaRecorder did not start within ${maxWait}ms"))
            error("MediaRecorder did not start within ${maxWait}ms")
        }

        startMs = jsNowMs().toLong()
        val sess = RecordingSession(id = "rec-$startMs", config = config, startedAtMs = startMs)
        session = sess
        _state.value = RecordingState.Recording
        return sess
    }

    override suspend fun pause() {
        jsPauseRecording()
        _state.value = RecordingState.Paused
    }

    override suspend fun resume() {
        jsResumeRecording()
        _state.value = RecordingState.Recording
    }

    override suspend fun stop(): RecordingResult {
        val sess = session ?: error("Recorder not started")
        jsStopRecording()
        // Wait for the onstop callback to assemble the final blob and produce the URL.
        var waited = 0L
        val maxWait = 5_000L
        while (waited < maxWait && jsCurrentState() != "stopped") {
            delay(50)
            waited += 50
        }
        val blobUrl = jsBlobUrl()
        if (blobUrl.isEmpty()) {
            _state.value = RecordingState.Error(SoundscapeException.PlatformError("MediaRecorder did not finalize"))
            error("MediaRecorder did not finalize")
        }
        _state.value = RecordingState.Stopped
        val durationMs = jsNowMs().toLong() - startMs
        return RecordingResult(
            session = sess,
            outputPath = blobUrl,
            duration = durationMs.milliseconds,
            sizeBytes = jsBlobSize().toLong(),
        )
    }

    override fun close() {
        jsReleaseRecorder()
    }
}

internal actual fun createPlatformRecorder(): Recorder = WasmRecorder()

private fun jsNowMs(): Double = js("Date.now()")

private fun jsBrowserHasMediaRecorder(): Int =
    js("(typeof navigator !== 'undefined' && navigator.mediaDevices && typeof MediaRecorder !== 'undefined') ? 1 : 0")

private fun jsResetState(): Unit =
    js(
        """{
            globalThis.__soundscape_wasm_rec_state = 'idle';
            globalThis.__soundscape_wasm_rec_blob_url = '';
            globalThis.__soundscape_wasm_rec_blob_size = 0;
        }""",
    )

private fun jsStartRecording(): Unit =
    js(
        """{
            globalThis.__soundscape_wasm_rec_chunks = [];
            navigator.mediaDevices.getUserMedia({ audio: true })
                .then(function(stream) {
                    var mimeType = (typeof MediaRecorder.isTypeSupported === 'function' && MediaRecorder.isTypeSupported('audio/webm;codecs=opus'))
                        ? 'audio/webm;codecs=opus'
                        : 'audio/webm';
                    var rec = new MediaRecorder(stream, { mimeType: mimeType });
                    rec.ondataavailable = function(e) {
                        if (e.data && e.data.size > 0) globalThis.__soundscape_wasm_rec_chunks.push(e.data);
                    };
                    rec.onstop = function() {
                        var blob = new Blob(globalThis.__soundscape_wasm_rec_chunks, { type: mimeType });
                        globalThis.__soundscape_wasm_rec_blob_url = URL.createObjectURL(blob);
                        globalThis.__soundscape_wasm_rec_blob_size = blob.size;
                        globalThis.__soundscape_wasm_rec_state = 'stopped';
                        stream.getTracks().forEach(function(t) { t.stop(); });
                    };
                    rec.onerror = function(e) {
                        globalThis.__soundscape_wasm_rec_state = 'error:' + (e.error ? e.error.name : 'unknown');
                    };
                    globalThis.__soundscape_wasm_recorder = rec;
                    rec.start(250);
                    globalThis.__soundscape_wasm_rec_state = 'recording';
                })
                .catch(function(err) {
                    globalThis.__soundscape_wasm_rec_state = 'error:' + (err && err.message ? err.message : 'permission-denied');
                });
        }""",
    )

private fun jsPauseRecording(): Unit =
    js(
        """{
            var rec = globalThis.__soundscape_wasm_recorder;
            if (rec && rec.state === 'recording') { rec.pause(); }
        }""",
    )

private fun jsResumeRecording(): Unit =
    js(
        """{
            var rec = globalThis.__soundscape_wasm_recorder;
            if (rec && rec.state === 'paused') { rec.resume(); }
        }""",
    )

private fun jsStopRecording(): Unit =
    js(
        """{
            var rec = globalThis.__soundscape_wasm_recorder;
            if (rec && (rec.state === 'recording' || rec.state === 'paused')) { rec.stop(); }
        }""",
    )

private fun jsCurrentState(): String =
    js("(globalThis.__soundscape_wasm_rec_state || 'idle')")

private fun jsBlobUrl(): String =
    js("(globalThis.__soundscape_wasm_rec_blob_url || '')")

private fun jsBlobSize(): Int =
    js("(globalThis.__soundscape_wasm_rec_blob_size || 0)")

private fun jsReleaseRecorder(): Unit =
    js(
        """{
            var url = globalThis.__soundscape_wasm_rec_blob_url;
            if (url) { try { URL.revokeObjectURL(url); } catch(e) {} }
            globalThis.__soundscape_wasm_rec_blob_url = '';
            globalThis.__soundscape_wasm_rec_blob_size = 0;
            globalThis.__soundscape_wasm_recorder = null;
            globalThis.__soundscape_wasm_rec_chunks = [];
            globalThis.__soundscape_wasm_rec_state = 'idle';
        }""",
    )
