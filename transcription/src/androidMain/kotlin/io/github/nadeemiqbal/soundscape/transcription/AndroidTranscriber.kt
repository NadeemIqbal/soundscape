package io.github.nadeemiqbal.soundscape.transcription

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import io.github.nadeemiqbal.soundscape.core.AndroidContextHolder
import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.SoundscapeException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Locale

internal class AndroidTranscriber(private val context: Context) : Transcriber {

    override fun transcribe(audio: AudioSource, locale: String): Flow<TranscriptChunk> = callbackFlow {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            close(SoundscapeException.TranscriptionUnavailable("SpeechRecognizer not available on this device"))
            return@callbackFlow
        }
        val startMs = System.currentTimeMillis()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.forLanguageTag(locale).toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                close(SoundscapeException.TranscriptionUnavailable("SpeechRecognizer error code $error"))
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                matches?.firstOrNull()?.let { text ->
                    trySend(
                        TranscriptChunk(
                            text = text,
                            isFinal = false,
                            startMs = startMs,
                            endMs = System.currentTimeMillis(),
                        ),
                    )
                }
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                matches?.firstOrNull()?.let { text ->
                    trySend(
                        TranscriptChunk(
                            text = text,
                            isFinal = true,
                            startMs = startMs,
                            endMs = System.currentTimeMillis(),
                        ),
                    )
                }
                close()
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer.startListening(intent)
        awaitClose {
            recognizer.stopListening()
            recognizer.destroy()
        }
    }
}

internal actual fun createPlatformTranscriber(): Transcriber {
    val app = AndroidContextHolder.application
    return if (app != null) AndroidTranscriber(app)
    else NotAvailableTranscriber("AndroidContextHolder.application is not set")
}
