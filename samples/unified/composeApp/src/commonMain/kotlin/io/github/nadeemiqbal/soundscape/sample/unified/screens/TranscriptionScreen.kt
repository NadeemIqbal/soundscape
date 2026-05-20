package io.github.nadeemiqbal.soundscape.sample.unified.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.RecordingState
import io.github.nadeemiqbal.soundscape.recorder.Recorder
import io.github.nadeemiqbal.soundscape.recorder.RecordingConfig
import io.github.nadeemiqbal.soundscape.sample.unified.sampleCacheDir
import io.github.nadeemiqbal.soundscape.transcription.TranscriptChunk
import io.github.nadeemiqbal.soundscape.transcription.Transcriber
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
public fun TranscriptionScreen(recorder: Recorder) {
    val state by recorder.state.collectAsState()
    val scope = rememberCoroutineScope()
    val chunks = remember { mutableStateListOf<TranscriptChunk>() }
    var transcribeJob by remember { mutableStateOf<Job?>(null) }
    var lastError by remember { mutableStateOf<String?>(null) }

    val cacheDir = sampleCacheDir()
    val outputPath = "$cacheDir/soundscape-transcribe.wav"

    if (cacheDir.isEmpty()) {
        UnavailableMessage(
            title = "Transcription on WASM",
            body = "WASM transcription uses the Web Speech API directly without a file " +
                "recording step. This tab requires the file-based recorder pipeline which " +
                "isn't wired on WASM in v0.1.0.",
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Transcription", style = MaterialTheme.typography.titleLarge)
        Text(
            "Pluggable `Transcriber` SPI with native actuals: `SFSpeechRecognizer` on " +
                "iOS/macOS, `SpeechRecognizer` on Android, Web Speech API on WASM. The Desktop " +
                "target returns `NotAvailable` until the `soundscape-transcription-whisper` " +
                "(whisper.cpp) adapter ships.",
            style = MaterialTheme.typography.bodySmall,
        )

        Button(
            onClick = {
                scope.launch {
                    chunks.clear()
                    lastError = null
                    try {
                        recorder.start(
                            RecordingConfig.preset(RecordingConfig.Quality.Voice, outputPath),
                        )
                    } catch (t: Throwable) {
                        lastError = "Recorder start failed: ${t.message}"
                    }
                }
            },
            enabled = state !is RecordingState.Recording,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Start recording (mic)") }

        Button(
            onClick = {
                scope.launch {
                    try {
                        recorder.stop()
                    } catch (_: Throwable) {}
                    val transcriber = Transcriber.platformDefault()
                    transcribeJob?.cancel()
                    transcribeJob = scope.launch {
                        try {
                            transcriber.transcribe(AudioSource.File(outputPath)).collect { chunk ->
                                chunks.add(chunk)
                            }
                        } catch (t: Throwable) {
                            lastError = "Transcribe failed: ${t.message}"
                        }
                    }
                }
            },
            enabled = state is RecordingState.Recording,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Stop and transcribe") }

        lastError?.let { msg ->
            Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        Text("Transcript", style = MaterialTheme.typography.titleMedium)
        if (chunks.isEmpty()) {
            Text(
                "No transcript yet. Record a few seconds of speech, then stop. Final chunks " +
                    "are appended below as the platform STT returns them.",
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            chunks.forEach { chunk ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(chunk.text, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${if (chunk.isFinal) "final" else "partial"} - " +
                                "confidence ${chunk.confidence ?: "n/a"}",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}
