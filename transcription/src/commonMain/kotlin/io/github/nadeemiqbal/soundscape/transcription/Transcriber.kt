package io.github.nadeemiqbal.soundscape.transcription

import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.SoundscapeException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

public data class TranscriptChunk(
    val text: String,
    val isFinal: Boolean,
    val startMs: Long,
    val endMs: Long,
    val confidence: Float? = null,
)

public interface Transcriber {
    public fun transcribe(audio: AudioSource, locale: String = "en-US"): Flow<TranscriptChunk>

    public companion object {
        public fun platformDefault(): Transcriber = createPlatformTranscriber()
    }
}

public class NotAvailableTranscriber(private val reason: String) : Transcriber {
    override fun transcribe(audio: AudioSource, locale: String): Flow<TranscriptChunk> = flow {
        throw SoundscapeException.TranscriptionUnavailable(reason)
    }
}

internal expect fun createPlatformTranscriber(): Transcriber
