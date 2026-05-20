package io.github.nadeemiqbal.soundscape.transcription

import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.SoundscapeException
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.NSLocale
import platform.Foundation.NSURL
import platform.Foundation.timeIntervalSince1970
import platform.Speech.SFSpeechRecognitionResult
import platform.Speech.SFSpeechRecognitionTask
import platform.Speech.SFSpeechRecognizer
import platform.Speech.SFSpeechURLRecognitionRequest

@OptIn(ExperimentalForeignApi::class)
internal class AppleTranscriber : Transcriber {

    override fun transcribe(audio: AudioSource, locale: String): Flow<TranscriptChunk> = callbackFlow {
        val nsLocale = NSLocale(localeIdentifier = locale)
        val recognizer = SFSpeechRecognizer(locale = nsLocale)
            ?: run {
                close(SoundscapeException.TranscriptionUnavailable("SFSpeechRecognizer unavailable for $locale"))
                return@callbackFlow
            }
        val startMs = (NSDate().timeIntervalSince1970 * 1000).toLong()
        val url: NSURL = when (val s = audio) {
            is AudioSource.File -> NSURL.fileURLWithPath(s.path)
            is AudioSource.Url -> NSURL(string = s.url)
            else -> {
                close(SoundscapeException.TranscriptionUnavailable("AppleTranscriber requires File or Url source"))
                return@callbackFlow
            }
        }
        val req = SFSpeechURLRecognitionRequest(uRL = url)
        val task: SFSpeechRecognitionTask? = recognizer.recognitionTaskWithRequest(req) { result, error ->
            handle(result, error, startMs)
        }
        awaitClose { task?.cancel() }
    }

    private fun ProducerScope<TranscriptChunk>.handle(
        result: SFSpeechRecognitionResult?,
        error: NSError?,
        startMs: Long,
    ) {
        if (error != null) {
            close(SoundscapeException.TranscriptionUnavailable(error.localizedDescription))
            return
        }
        if (result == null) return
        val text = result.bestTranscription.formattedString
        val nowMs = (NSDate().timeIntervalSince1970 * 1000).toLong()
        val isFinal = result.final
        trySend(
            TranscriptChunk(
                text = text,
                isFinal = isFinal,
                startMs = startMs,
                endMs = nowMs,
            ),
        )
        if (isFinal) close()
    }
}

internal actual fun createPlatformTranscriber(): Transcriber = AppleTranscriber()
