package io.github.nadeemiqbal.soundscape.sample.unified.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.effects.EffectsChain
import io.github.nadeemiqbal.soundscape.effects.PureKotlinEffectsProcessor
import io.github.nadeemiqbal.soundscape.effects.ReverbPreset
import io.github.nadeemiqbal.soundscape.recorder.Recorder
import io.github.nadeemiqbal.soundscape.uicompose.LevelMeter
import io.github.nadeemiqbal.soundscape.uicompose.Waveform
import kotlinx.coroutines.flow.collectLatest

@Composable
public fun VisualizerScreen(recorder: Recorder) {
    var level by remember { mutableStateOf(0f) }
    val syntheticSamples = remember {
        FloatArray(2048) { i ->
            val t = i.toFloat() / 2048f
            (kotlin.math.sin(t * 12.5663f * 3f) * 0.7f * (1f - t)).toFloat()
        }
    }
    val chain = remember {
        EffectsChain()
            .reverb(ReverbPreset.Hall, wetDryMix = 0.4f)
            .gain(db = 3f)
    }
    val processed = remember(chain) {
        PureKotlinEffectsProcessor(sampleRate = 44_100f, chain = chain).process(syntheticSamples.copyOf())
    }

    LaunchedEffect(recorder) {
        recorder.levels.collectLatest { level = it }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Visualizer", style = MaterialTheme.typography.titleLarge)
        Text(
            "Drives the Compose-Multiplatform UI primitives directly from the library: a " +
                "`Waveform` rendered from a `FloatArray` and a `LevelMeter` collected from " +
                "the Recorder's `levels` Flow.",
            style = MaterialTheme.typography.bodySmall,
        )

        Text("Synthetic damped sine wave", style = MaterialTheme.typography.titleMedium)
        Waveform(samples = syntheticSamples, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))

        Text("After hall reverb + 3 dB gain (pure-Kotlin DSP)", style = MaterialTheme.typography.titleMedium)
        Waveform(samples = processed, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))

        Text(
            "Recorder level (live RMS, 0..1)",
            style = MaterialTheme.typography.titleMedium,
        )
        LevelMeter(level = level, modifier = Modifier.fillMaxWidth())
        Text("Press record on the Recorder tab to see this meter respond.", style = MaterialTheme.typography.bodySmall)
    }
}
