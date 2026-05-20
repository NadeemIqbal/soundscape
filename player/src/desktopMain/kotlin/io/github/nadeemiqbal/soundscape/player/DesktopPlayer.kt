package io.github.nadeemiqbal.soundscape.player

import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.PlaybackState
import io.github.nadeemiqbal.soundscape.core.SoundscapeException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.BufferedInputStream
import java.io.File
import java.net.URL
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import javax.sound.sampled.AudioFormat as JavaAudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.FloatControl
import javax.sound.sampled.SourceDataLine
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

internal class DesktopPlayer(private val config: PlayerConfig) : SoundscapePlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = PlayerQueue()

    private val _state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    private val _duration = MutableStateFlow<Duration?>(null)
    private val _currentItem = MutableStateFlow<MediaItem?>(null)
    private val _volume = MutableStateFlow(1f)
    private val _positionMs = MutableStateFlow(0L)

    /**
     * Each call to [startStreaming] gets a fresh [PlaybackSession]. The session owns its own
     * `line` and `decoded` stream and watches a single shared [generation] counter; if the
     * counter advances past its own id, the session aborts before writing more audio. This
     * prevents the "two tracks overlapping" race that happens when [stopPlayback] is called
     * concurrently with [startStreaming] (the previous coroutine kept writing to its line
     * while a new one was reading from a new stream).
     */
    private val generation = AtomicLong(0)
    private val activeSession = AtomicReference<PlaybackSession?>(null)
    @Volatile private var paused: Boolean = false
    private var speed: Float = 1f

    override val state: StateFlow<PlaybackState> = _state.asStateFlow()
    override val duration: StateFlow<Duration?> = _duration.asStateFlow()
    override val currentItem: StateFlow<MediaItem?> = _currentItem.asStateFlow()
    override val volume: StateFlow<Float> = _volume.asStateFlow()

    override val position: Flow<Duration> = flow {
        while (true) {
            emit(_positionMs.value.milliseconds)
            delay(33)
        }
    }

    override fun setQueue(items: List<MediaItem>, startAt: Int) {
        stopPlayback()
        queue.set(items, startAt)
        _currentItem.value = queue.current
        _duration.value = queue.current?.metadata?.durationMs?.milliseconds
        _state.value = if (queue.current != null) PlaybackState.Ready else PlaybackState.Idle
    }

    override fun play() {
        if (_state.value is PlaybackState.Paused && activeSession.get() != null) {
            paused = false
            _state.value = PlaybackState.Playing
            return
        }
        val item = queue.current ?: return
        startStreaming(item)
    }

    override fun pause() {
        paused = true
        _state.value = PlaybackState.Paused
    }

    override fun stop() {
        stopPlayback()
    }

    override fun seekTo(position: Duration) {
        // JavaSound has no native seek; restart stream and skip frames.
        val item = queue.current ?: return
        startStreaming(item, skipMs = position.inWholeMilliseconds)
    }

    override fun skipToNext() {
        val next = queue.next() ?: return
        _currentItem.value = next
        _duration.value = next.metadata.durationMs?.milliseconds
        startStreaming(next)
    }

    override fun skipToPrev() {
        val prev = queue.prev() ?: return
        _currentItem.value = prev
        _duration.value = prev.metadata.durationMs?.milliseconds
        startStreaming(prev)
    }

    override fun setSpeed(rate: Float) {
        speed = rate.coerceIn(0.25f, 4f)
        // JavaSound does not change pitch live; users wanting time-stretch should opt for the
        // FFmpeg backend in a future revision.
    }

    override fun setVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        _volume.value = v
        activeSession.get()?.line?.let { l -> applyVolume(l, v) }
    }

    private fun applyVolume(l: SourceDataLine, v: Float) {
        if (l.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            val ctrl = l.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
            val db = if (v == 0f) ctrl.minimum else (20f * kotlin.math.log10(v.toDouble())).toFloat()
            ctrl.value = db.coerceIn(ctrl.minimum, ctrl.maximum)
        }
    }

    override fun setCrossfade(duration: Duration) {
        // Implemented in a future revision via overlapping SourceDataLines.
    }

    override fun setEffectsChainHandle(handle: Any?) {
        // Effects insertion handled in :effects by intercepting the FloatArray pipeline.
    }

    override fun close() {
        stopPlayback()
        scope.cancel()
    }

    private fun startStreaming(item: MediaItem, skipMs: Long = 0L) {
        val sessionId = generation.incrementAndGet()
        // Synchronously tear down whatever is currently playing so its line stops emitting
        // audio before we open a new line. Without this you get overlapping output.
        teardown(activeSession.getAndSet(null))
        paused = false
        _state.value = PlaybackState.Buffering
        val job = scope.launch {
            try {
                if (sessionId != generation.get()) return@launch
                val raw = openStream(item)
                val decoded = AudioSystem.getAudioInputStream(targetFormat(raw.format), raw)
                if (sessionId != generation.get()) {
                    runCatching { decoded.close() }
                    runCatching { raw.close() }
                    return@launch
                }
                val fmt = decoded.format
                val line = AudioSystem.getSourceDataLine(fmt).also { l ->
                    l.open(fmt)
                    applyVolume(l, _volume.value)
                    l.start()
                }
                val session = PlaybackSession(sessionId, line, decoded, raw)
                if (!activeSession.compareAndSet(null, session)) {
                    // Another startStreaming raced ahead; abandon this one.
                    session.close()
                    return@launch
                }
                _state.value = PlaybackState.Playing
                val bufferSize = 4_096
                val buffer = ByteArray(bufferSize)
                val bytesPerMs = (fmt.frameSize * fmt.frameRate / 1000).toLong().coerceAtLeast(1)
                if (skipMs > 0) skipBytes(decoded, skipMs * bytesPerMs)
                _positionMs.value = skipMs
                while (sessionId == generation.get()) {
                    if (paused) {
                        delay(20)
                        continue
                    }
                    val read = decoded.read(buffer, 0, bufferSize)
                    if (read <= 0) break
                    line.write(buffer, 0, read)
                    _positionMs.value += (read / bytesPerMs)
                }
                if (sessionId == generation.get()) {
                    line.drain()
                }
                session.close()
                activeSession.compareAndSet(session, null)
                if (sessionId == generation.get()) {
                    _state.value = PlaybackState.Ended
                    if (queue.hasNext) skipToNext()
                }
            } catch (t: Throwable) {
                _state.value = PlaybackState.Error(
                    SoundscapeException.PlatformError(t.message ?: "Playback failed", t),
                )
            }
        }
        activeSession.get()?.let { it.job = job }
    }

    private fun stopPlayback() {
        generation.incrementAndGet()
        teardown(activeSession.getAndSet(null))
        paused = false
        _positionMs.value = 0
        _state.value = PlaybackState.Idle
    }

    private fun teardown(session: PlaybackSession?) {
        if (session == null) return
        session.close()
        // Wait briefly for the playback coroutine to exit so the line is no longer being
        // written to before the caller opens a new line. Without this you can still get a
        // very short overlap when switching tracks rapidly.
        runCatching { runBlocking { session.job?.join() } }
    }

    private fun openStream(item: MediaItem): AudioInputStream {
        val stream = when (val s = item.source) {
            is AudioSource.File -> BufferedInputStream(File(s.path).inputStream())
            is AudioSource.Url -> BufferedInputStream(URL(s.url).openStream())
            else -> throw SoundscapeException.UnsupportedFormat(
                io.github.nadeemiqbal.soundscape.core.ContainerFormat.Wav, "Desktop",
            )
        }
        return AudioSystem.getAudioInputStream(stream)
    }

    private fun targetFormat(src: JavaAudioFormat): JavaAudioFormat = JavaAudioFormat(
        JavaAudioFormat.Encoding.PCM_SIGNED,
        src.sampleRate.takeIf { it > 0 } ?: 44_100f,
        16,
        src.channels.takeIf { it > 0 } ?: 2,
        (src.channels.takeIf { it > 0 } ?: 2) * 2,
        src.sampleRate.takeIf { it > 0 } ?: 44_100f,
        false,
    )

    private fun skipBytes(stream: AudioInputStream, bytes: Long) {
        var remaining = bytes
        val buf = ByteArray(8_192)
        while (remaining > 0) {
            val toRead = minOf(buf.size.toLong(), remaining).toInt()
            val read = stream.read(buf, 0, toRead)
            if (read <= 0) break
            remaining -= read
        }
    }

    private class PlaybackSession(
        val id: Long,
        val line: SourceDataLine,
        val decoded: AudioInputStream,
        val raw: AudioInputStream,
    ) {
        @Volatile var job: Job? = null

        fun close() {
            runCatching { line.stop() }
            runCatching { line.flush() }
            runCatching { line.close() }
            runCatching { decoded.close() }
            runCatching { raw.close() }
            job?.cancel()
        }
    }
}

internal actual fun createPlatformPlayer(config: PlayerConfig): SoundscapePlayer =
    DesktopPlayer(config)
