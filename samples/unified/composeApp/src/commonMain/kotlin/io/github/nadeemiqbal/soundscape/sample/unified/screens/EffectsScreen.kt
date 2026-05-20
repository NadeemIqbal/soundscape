package io.github.nadeemiqbal.soundscape.sample.unified.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.effects.EffectsChain
import io.github.nadeemiqbal.soundscape.effects.EqBand
import io.github.nadeemiqbal.soundscape.effects.ReverbPreset
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import io.github.nadeemiqbal.soundscape.uicompose.EqualizerView

@Composable
public fun EffectsScreen(player: SoundscapePlayer) {
    val bands = remember { mutableStateListOf(*EffectsChain.FlatEq10Band.toTypedArray()) }
    var reverbPreset by remember { mutableStateOf<ReverbPreset?>(null) }
    var reverbMix by remember { mutableStateOf(0.3f) }
    var compressorEnabled by remember { mutableStateOf(false) }
    var thresholdDb by remember { mutableStateOf(-12f) }
    var ratio by remember { mutableStateOf(4f) }
    var gainDb by remember { mutableStateOf(0f) }

    fun publish() {
        val chain = EffectsChain().equalizer(bands.toList())
        reverbPreset?.let { chain.reverb(it, reverbMix) }
        if (compressorEnabled) chain.compressor(thresholdDb, ratio)
        if (gainDb != 0f) chain.gain(gainDb)
        player.setEffectsChainHandle(chain)
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Effects chain", style = MaterialTheme.typography.titleLarge)
        Text(
            "Live equalizer, reverb, compressor, and gain wired into the player. The chain " +
                "definition is pure-Kotlin DSL; backend offload (android.media.audiofx, " +
                "AVAudioUnit*, Web Audio nodes) attaches via `player.setEffectsChainHandle`. " +
                "The pure-Kotlin DSP path is exercised in the Visualizer tab.",
            style = MaterialTheme.typography.bodySmall,
        )

        Text("10-band EQ", style = MaterialTheme.typography.titleMedium)
        EqualizerView(
            bands = bands.toList(),
            onChange = { newBands ->
                bands.clear()
                bands.addAll(newBands)
                publish()
            },
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Reverb", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf<ReverbPreset?>(null) + ReverbPreset.entries.toList().forEach { preset ->
                        AssistChip(
                            onClick = { reverbPreset = preset; publish() },
                            label = { Text(preset?.name ?: "Off") },
                            colors = if (preset == reverbPreset) {
                                AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                )
                            } else {
                                AssistChipDefaults.assistChipColors()
                            },
                        )
                    }
                }
                Text("Wet/Dry mix: ${(reverbMix * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = reverbMix,
                    onValueChange = { reverbMix = it; publish() },
                    enabled = reverbPreset != null,
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    androidx.compose.material3.Switch(
                        checked = compressorEnabled,
                        onCheckedChange = { compressorEnabled = it; publish() },
                    )
                    Text("Compressor", modifier = Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleMedium)
                }
                Text("Threshold: ${thresholdDb.toInt()} dB", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = thresholdDb,
                    onValueChange = { thresholdDb = it; publish() },
                    valueRange = -40f..0f,
                    enabled = compressorEnabled,
                )
                Text("Ratio: ${ratio.toInt()}:1", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = ratio,
                    onValueChange = { ratio = it; publish() },
                    valueRange = 1f..20f,
                    enabled = compressorEnabled,
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gain", style = MaterialTheme.typography.titleMedium)
                Text("${gainDb.toInt()} dB", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = gainDb,
                    onValueChange = { gainDb = it; publish() },
                    valueRange = -12f..12f,
                )
            }
        }
    }
}

private operator fun List<EqBand>.times(scale: Float): List<EqBand> = map { it.copy(gainDb = it.gainDb * scale) }
