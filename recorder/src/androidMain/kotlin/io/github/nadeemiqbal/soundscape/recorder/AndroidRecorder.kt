package io.github.nadeemiqbal.soundscape.recorder

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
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
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds

internal class AndroidRecorder : Recorder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
    private val _levels = MutableSharedFlow<Float>(extraBufferCapacity = 4)

    private var session: RecordingSession? = null
    private var audioRecord: AudioRecord? = null
    private var captureJob: Job? = null
    @Volatile private var paused: Boolean = false
    private var bytesWritten: Long = 0L
    private var startWallMs: Long = 0L

    override val state: StateFlow<RecordingState> = _state.asStateFlow()
    override val levels: Flow<Float> = _levels.asSharedFlow()

    @Suppress("MissingPermission")
    override suspend fun start(config: RecordingConfig): RecordingSession {
        if (_state.value is RecordingState.Recording) error("Recorder already running")
        if (config.format != ContainerFormat.Wav) {
            throw SoundscapeException.UnsupportedFormat(config.format, "AndroidRecorder PCM path")
        }
        _state.value = RecordingState.Preparing

        val channelConfig = if (config.channels == 2) AudioFormat.CHANNEL_IN_STEREO else AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuffer = AudioRecord.getMinBufferSize(config.sampleRate, channelConfig, encoding)
        val bufferSize = (minBuffer.coerceAtLeast(4_096)) * 2

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            config.sampleRate,
            channelConfig,
            encoding,
            bufferSize,
        )
        val ar = audioRecord ?: error("AudioRecord init failed")
        if (ar.state != AudioRecord.STATE_INITIALIZED) {
            throw SoundscapeException.DeviceBusy("AudioRecord could not initialize")
        }

        bytesWritten = 0L
        startWallMs = System.currentTimeMillis()
        val sess = RecordingSession(
            id = "rec-$startWallMs",
            config = config,
            startedAtMs = startWallMs,
        )
        session = sess

        val outFile = File(config.outputPath)
        outFile.parentFile?.mkdirs()
        val out = DataOutputStream(FileOutputStream(outFile))
        writeWavHeader(out, config.sampleRate, config.channels, dataSize = 0)

        ar.startRecording()
        _state.value = RecordingState.Recording
        paused = false

        captureJob = scope.launch {
            val buf = ByteArray(bufferSize)
            try {
                while (_state.value is RecordingState.Recording || _state.value is RecordingState.Paused) {
                    if (paused) continue
                    val read = ar.read(buf, 0, buf.size)
                    if (read <= 0) continue
                    out.write(buf, 0, read)
                    bytesWritten += read
                    _levels.tryEmit(rmsOfPcm16(buf, read))
                }
            } finally {
                try { ar.stop() } catch (_: Throwable) {}
                ar.release()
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
        val durMs = System.currentTimeMillis() - startWallMs
        return RecordingResult(
            session = sess,
            outputPath = sess.config.outputPath,
            duration = durMs.milliseconds,
            sizeBytes = bytesWritten + 44,
        )
    }

    override fun close() {
        scope.cancel()
        audioRecord?.release()
    }

    private fun rmsOfPcm16(bytes: ByteArray, len: Int): Float {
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
        out.writeBytes("RIFF"); out.writeIntLE(36 + dataSize); out.writeBytes("WAVE")
        out.writeBytes("fmt "); out.writeIntLE(16); out.writeShortLE(1); out.writeShortLE(channels)
        out.writeIntLE(sampleRate); out.writeIntLE(byteRate); out.writeShortLE(channels * 2); out.writeShortLE(16)
        out.writeBytes("data"); out.writeIntLE(dataSize)
    }

    private fun patchWavHeader(file: File, dataSize: Long) {
        RandomAccessFile(file, "rw").use { f ->
            f.seek(4); f.writeIntLE((36 + dataSize).toInt())
            f.seek(40); f.writeIntLE(dataSize.toInt())
        }
    }

    private fun DataOutputStream.writeIntLE(v: Int) {
        write(v and 0xFF); write((v ushr 8) and 0xFF); write((v ushr 16) and 0xFF); write((v ushr 24) and 0xFF)
    }
    private fun DataOutputStream.writeShortLE(v: Int) {
        write(v and 0xFF); write((v ushr 8) and 0xFF)
    }
    private fun RandomAccessFile.writeIntLE(v: Int) {
        write(v and 0xFF); write((v ushr 8) and 0xFF); write((v ushr 16) and 0xFF); write((v ushr 24) and 0xFF)
    }
}

internal actual fun createPlatformRecorder(): Recorder = AndroidRecorder()
