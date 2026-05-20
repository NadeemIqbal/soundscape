package io.github.nadeemiqbal.soundscape.sample.unified.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.core.RecordingState
import io.github.nadeemiqbal.soundscape.recorder.Recorder
import io.github.nadeemiqbal.soundscape.recorder.RecordingConfig
import io.github.nadeemiqbal.soundscape.recorder.RecordingResult
import io.github.nadeemiqbal.soundscape.sample.unified.sampleCacheDir
import io.github.nadeemiqbal.soundscape.uicompose.LevelMeter
import io.github.nadeemiqbal.soundscape.uicompose.RecorderButton
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
public fun RecorderScreen(recorder: Recorder) {
    val state by recorder.state.collectAsState()
    val scope = rememberCoroutineScope()
    var level by remember { mutableStateOf(0f) }
    var lastResult by remember { mutableStateOf<RecordingResult?>(null) }
    val cacheDir = sampleCacheDir()
    val outputPath = "$cacheDir/soundscape-sample.wav"

    if (cacheDir.isEmpty()) {
        UnavailableMessage(
            title = "Recorder on WASM",
            body = "WASM recording requires getUserMedia + MediaRecorder wiring. " +
                "The v0.1.0 backend is a structural stub; full support arrives in v0.1.x.",
        )
        return
    }

    androidx.compose.runtime.LaunchedEffect(recorder) {
        recorder.levels.collectLatest { level = it }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Recording", style = MaterialTheme.typography.titleLarge)
        Text(
            "Captures 16-bit PCM/WAV from the system microphone with live RMS level metering. " +
                "Recording writes to a temp file under $cacheDir.",
            style = MaterialTheme.typography.bodySmall,
        )

        val statusLabel = when (state) {
            RecordingState.Idle -> "Idle"
            RecordingState.Preparing -> "Preparing…"
            RecordingState.Recording -> "Recording"
            RecordingState.Paused -> "Paused"
            RecordingState.Stopped -> "Stopped"
            is RecordingState.Error -> "Error: ${(state as RecordingState.Error).cause.message}"
        }
        Text(statusLabel, style = MaterialTheme.typography.labelMedium)

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            RecorderButton(
                recorder = recorder,
                config = RecordingConfig.preset(RecordingConfig.Quality.Voice, outputPath),
            )
        }

        Text("Live RMS", style = MaterialTheme.typography.labelMedium)
        LevelMeter(level = level, modifier = Modifier.fillMaxWidth())

        if (state is RecordingState.Stopped || lastResult != null) {
            Button(
                onClick = {
                    scope.launch {
                        try {
                            lastResult = recorder.stop()
                        } catch (_: Throwable) {}
                    }
                },
            ) { Text("Refresh result info") }
            lastResult?.let { result ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Last recording", style = MaterialTheme.typography.titleSmall)
                        Text("Path: ${result.outputPath}", style = MaterialTheme.typography.bodySmall)
                        Text("Duration: ${result.duration}", style = MaterialTheme.typography.bodySmall)
                        Text("Size: ${result.sizeBytes} bytes", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
internal fun UnavailableMessage(title: String, body: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}
