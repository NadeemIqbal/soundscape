package io.github.nadeemiqbal.soundscape.recorder

import io.github.nadeemiqbal.soundscape.core.ContainerFormat
import io.github.nadeemiqbal.soundscape.core.RecordingState
import io.github.nadeemiqbal.soundscape.core.SoundscapeException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.TargetDataLine
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds

internal class DesktopRecorder : Recorder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
    private val _levels = MutableSharedFlow<Float>(extraBufferCapacity = 4)
    private var line: TargetDataLine? = null
    private var captureJob: Job? = null
    private var session: RecordingSession? = null
    @Volatile private var paused = false
    private var bytesWritten: Long = 0
    private var startMs: Long = 0

    override val state: StateFlow<RecordingState> = _state.asStateFlow()
    override val levels: Flow<Float> = _levels.asSharedFlow()

    override suspend fun start(config: RecordingConfig): RecordingSession {
        if (config.format != ContainerFormat.Wav) {
            throw SoundscapeException.UnsupportedFormat(config.format, "DesktopRecorder (PCM/WAV only without FFmpeg)")
        }
        _state.value = RecordingState.Preparing
        val fmt = AudioFormat(config.sampleRate.toFloat(), 16, config.channels, true, false)
        val info = DataLine.Info(TargetDataLine::class.java, fmt)
        val tdl = AudioSystem.getLine(info) as TargetDataLine
        tdl.open(fmt)
        tdl.start()
        line = tdl

        val outFile = File(config.outputPath)
        outFile.parentFile?.mkdirs()
        val out = DataOutputStream(FileOutputStream(outFile))
        writeWavHeader(out, config.sampleRate, config.channels, dataSize = 0)
        bytesWritten = 0
        startMs = System.currentTimeMillis()

        val sess = RecordingSession(
            id = "rec-$startMs",
            config = config,
            startedAtMs = startMs,
        )
        session = sess
        _state.value = RecordingState.Recording
        paused = false

        captureJob = scope.launch {
            val buf = ByteArray(8_192)
            try {
                while (_state.value is RecordingState.Recording || _state.value is RecordingState.Paused) {
                    if (paused) continue
                    val read = tdl.read(buf, 0, buf.size)
                    if (read <= 0) continue
                    out.write(buf, 0, read)
                    bytesWritten += read
                    _levels.tryEmit(rmsPcm16(buf, read))
                }
            } finally {
                try { tdl.stop() } catch (_: Throwable) {}
                tdl.close()
                out.flush(); out.close()
                patchWavHeader(outFile, bytesWritten)
            }
        }
        return sess
    }

    override suspend fun pause() {
        paused = true
        _state.value = RecordingState.Paused
    }

    override suspend fun resume() {
        paused = false
        _state.value = RecordingState.Recording
    }

    override suspend fun stop(): RecordingResult {
        val sess = session ?: error("Recorder not started")
        _state.value = RecordingState.Stopped
        captureJob?.join()
        val durMs = System.currentTimeMillis() - startMs
        return RecordingResult(
            session = sess,
            outputPath = sess.config.outputPath,
            duration = durMs.milliseconds,
            sizeBytes = bytesWritten + 44,
        )
    }

    override fun close() {
        line?.close()
        scope.cancel()
    }

    private fun rmsPcm16(bytes: ByteArray, len: Int): Float {
        if (len < 2) return 0f
        var sum = 0.0
        var i = 0
        while (i + 1 < len) {
            val s = (bytes[i].toInt() and 0xFF) or (bytes[i + 1].toInt() shl 8)
            val v = s.toShort().toInt() / 32768.0
            sum += v * v
            i += 2
        }
        return sqrt(sum / (len / 2)).toFloat().coerceIn(0f, 1f)
    }

    private fun writeWavHeader(out: DataOutputStream, sampleRate: Int, channels: Int, dataSize: Int) {
        val byteRate = sampleRate * channels * 2
        out.writeBytes("RIFF"); writeIntLE(out, 36 + dataSize); out.writeBytes("WAVE")
        out.writeBytes("fmt "); writeIntLE(out, 16); writeShortLE(out, 1); writeShortLE(out, channels)
        writeIntLE(out, sampleRate); writeIntLE(out, byteRate); writeShortLE(out, channels * 2); writeShortLE(out, 16)
        out.writeBytes("data"); writeIntLE(out, dataSize)
    }

    private fun patchWavHeader(file: File, dataSize: Long) {
        RandomAccessFile(file, "rw").use { f ->
            f.seek(4); writeIntLE(f, (36 + dataSize).toInt())
            f.seek(40); writeIntLE(f, dataSize.toInt())
        }
    }

    private fun writeIntLE(out: DataOutputStream, v: Int) {
        out.write(v and 0xFF); out.write((v ushr 8) and 0xFF); out.write((v ushr 16) and 0xFF); out.write((v ushr 24) and 0xFF)
    }
    private fun writeShortLE(out: DataOutputStream, v: Int) {
        out.write(v and 0xFF); out.write((v ushr 8) and 0xFF)
    }
    private fun writeIntLE(f: RandomAccessFile, v: Int) {
        f.write(v and 0xFF); f.write((v ushr 8) and 0xFF); f.write((v ushr 16) and 0xFF); f.write((v ushr 24) and 0xFF)
    }
}

internal actual fun createPlatformRecorder(): Recorder = DesktopRecorder()
