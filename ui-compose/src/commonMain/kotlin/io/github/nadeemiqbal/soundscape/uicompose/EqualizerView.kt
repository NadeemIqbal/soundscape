package io.github.nadeemiqbal.soundscape.uicompose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.effects.EqBand

@Composable
public fun EqualizerView(
    bands: List<EqBand>,
    onChange: (List<EqBand>) -> Unit,
    modifier: Modifier = Modifier,
    minGainDb: Float = -12f,
    maxGainDb: Float = 12f,
) {
    val state = remember(bands) { mutableStateListOf(*bands.toTypedArray()) }

    Row(
        modifier = modifier.fillMaxWidth().height(200.dp).padding(8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        state.forEachIndexed { index, band ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(48.dp),
            ) {
                Slider(
                    value = band.gainDb,
                    onValueChange = { newGain ->
                        state[index] = band.copy(gainDb = newGain.coerceIn(minGainDb, maxGainDb))
                        onChange(state.toList())
                    },
                    valueRange = minGainDb..maxGainDb,
                    modifier = Modifier.height(140.dp),
                )
                Text(formatHz(band.centerHz), style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                Text("${band.gainDb.toInt()} dB", style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun formatHz(hz: Float): String =
    if (hz >= 1_000f) "${(hz / 1_000f).toInt()}k" else "${hz.toInt()}"
