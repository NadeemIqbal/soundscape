package io.github.nadeemiqbal.soundscape.transcription

internal actual fun createPlatformTranscriber(): Transcriber = NotAvailableTranscriber(
    "Desktop transcription requires the soundscape-transcription-whisper add-on (whisper.cpp). " +
        "Add it as a dependency to enable on-device STT on the Desktop JVM target.",
)
