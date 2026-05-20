package io.github.nadeemiqbal.soundscape.recorder

import io.github.nadeemiqbal.soundscape.core.ContainerFormat
import io.github.nadeemiqbal.soundscape.core.RecordingState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Duration

public data class RecordingConfig(
    val format: ContainerFormat = ContainerFormat.Wav,
    val sampleRate: Int = 44_100,
    val channels: Int = 1,
    val bitrate: Int? = null,
    val outputPath: String,
) {
    public enum class Quality { Voice, Music, Studio }

    public companion object {
        public fun preset(quality: Quality, outputPath: String): RecordingConfig = when (quality) {
            Quality.Voice -> RecordingConfig(ContainerFormat.Wav, 16_000, 1, null, outputPath)
            Quality.Music -> RecordingConfig(ContainerFormat.Mp4Aac, 44_100, 2, 128_000, outputPath)
            Quality.Studio -> RecordingConfig(ContainerFormat.Wav, 48_000, 2, null, outputPath)
        }
    }
}

public data class RecordingSession(
    val id: String,
    val config: RecordingConfig,
    val startedAtMs: Long,
)

public data class RecordingResult(
    val session: RecordingSession,
    val outputPath: String,
    val duration: Duration,
    val sizeBytes: Long,
)

public interface Recorder : AutoCloseable {
    public val state: StateFlow<RecordingState>
    public val levels: Flow<Float>

    public suspend fun start(config: RecordingConfig): RecordingSession
    public suspend fun pause()
    public suspend fun resume()
    public suspend fun stop(): RecordingResult

    public companion object {
        public fun create(): Recorder = createPlatformRecorder()
    }
}

internal expect fun createPlatformRecorder(): Recorder
