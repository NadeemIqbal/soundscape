package io.github.nadeemiqbal.soundscape.transcription

import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.SoundscapeException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal class WasmTranscriber : Transcriber {
    override fun transcribe(audio: AudioSource, locale: String): Flow<TranscriptChunk> = callbackFlow {
        if (webSpeechAvailable() == 0) {
            close(
                SoundscapeException.TranscriptionUnavailable(
                    "Web Speech API not available in this browser. Chromium-based browsers support it.",
                ),
            )
            return@callbackFlow
        }
        startWebSpeech(locale)
        awaitClose { stopWebSpeech() }
    }
}

internal actual fun createPlatformTranscriber(): Transcriber = WasmTranscriber()

private fun webSpeechAvailable(): Int =
    js("(typeof window !== 'undefined' && (window.SpeechRecognition || window.webkitSpeechRecognition)) ? 1 : 0")

private fun startWebSpeech(locale: String): Unit =
    js(
        """{
            var Ctor = window.SpeechRecognition || window.webkitSpeechRecognition;
            if (!Ctor) return;
            var rec = new Ctor();
            rec.lang = locale;
            rec.interimResults = true;
            rec.continuous = false;
            rec.start();
            globalThis.__soundscape_speech_recognition = rec;
        }""",
    )

private fun stopWebSpeech(): Unit =
    js(
        """{
            var rec = globalThis.__soundscape_speech_recognition;
            if (rec) { try { rec.stop(); } catch (e) {} }
            globalThis.__soundscape_speech_recognition = null;
        }""",
    )
