package io.github.nadeemiqbal.soundscape.recorder

import io.github.nadeemiqbal.soundscape.core.ContainerFormat
import io.github.nadeemiqbal.soundscape.core.RecordingState
import io.github.nadeemiqbal.soundscape.core.SoundscapeException
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.AVFAudio.AVAudioRecorder
import platform.AVFAudio.AVEncoderBitRateKey
import platform.AVFAudio.AVFormatIDKey
import platform.AVFAudio.AVNumberOfChannelsKey
import platform.AVFAudio.AVSampleRateKey
import platform.CoreAudioTypes.kAudioFormatLinearPCM
import platform.CoreAudioTypes.kAudioFormatMPEG4AAC
import platform.Foundation.NSDate
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.timeIntervalSince1970
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class AppleRecorder : Recorder {

    private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
    private val _levels = MutableSharedFlow<Float>(extraBufferCapacity = 4)

    private var recorder: AVAudioRecorder? = null
    private var session: RecordingSession? = null
    private var startMs: Long = 0

    override val state: StateFlow<RecordingState> = _state.asStateFlow()
    override val levels: Flow<Float> = _levels.asSharedFlow()

    override suspend fun start(config: RecordingConfig): RecordingSession {
        _state.value = RecordingState.Preparing
        val url = NSURL.fileURLWithPath(config.outputPath)

        val formatId: Int = when (config.format) {
            ContainerFormat.Wav -> kAudioFormatLinearPCM.toInt()
            ContainerFormat.Mp4Aac -> kAudioFormatMPEG4AAC.toInt()
            else -> kAudioFormatLinearPCM.toInt()
        }

        val settings: Map<Any?, Any> = mapOf(
            AVFormatIDKey to NSNumber(int = formatId),
            AVSampleRateKey to NSNumber(double = config.sampleRate.toDouble()),
            AVNumberOfChannelsKey to NSNumber(int = config.channels),
            AVEncoderBitRateKey to NSNumber(int = config.bitrate ?: 128_000),
        )

        val rec = try {
            AVAudioRecorder(uRL = url, settings = settings, error = null)
        } catch (t: Throwable) {
            throw SoundscapeException.PlatformError("AVAudioRecorder init failed", t)
        }
        rec.meteringEnabled = true
        rec.prepareToRecord()
        rec.record()
        recorder = rec

        startMs = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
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
        recorder?.pause()
        _state.value = RecordingState.Paused
    }

    override suspend fun resume() {
        recorder?.record()
        _state.value = RecordingState.Recording
    }

    override suspend fun stop(): RecordingResult {
        val sess = session ?: error("Recorder not started")
        recorder?.stop()
        val nowMs = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
        val durMs = nowMs - startMs
        _state.value = RecordingState.Stopped
        return RecordingResult(
            session = sess,
            outputPath = sess.config.outputPath,
            duration = durMs.milliseconds,
            sizeBytes = 0L,
        )
    }

    override fun close() {
        recorder?.stop()
        recorder = null
    }
}

internal actual fun createPlatformRecorder(): Recorder = AppleRecorder()
