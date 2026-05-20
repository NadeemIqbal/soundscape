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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.background.BackgroundController
import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction

@Composable
public fun BackgroundScreen(background: BackgroundController) {
    var title by remember { mutableStateOf("SoundHelix Song 1") }
    var artist by remember { mutableStateOf("Thomas Rosenau") }
    var album by remember { mutableStateOf("SoundHelix Demo") }
    val events = remember { mutableStateListOf<TransportAction>() }

    LaunchedEffect(background) {
        background.transportActions.collect { action ->
            events.add(0, action)
            if (events.size > 12) events.removeRange(12, events.size)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Background / lockscreen", style = MaterialTheme.typography.titleLarge)
        Text(
            "Publishes metadata to the OS transport-controls surface. Android MediaSession + " +
                "notification, iOS/macOS MPNowPlayingInfoCenter, Linux MPRIS, Windows SMTC, " +
                "and `navigator.mediaSession` on WASM. Lockscreen / media-key / Bluetooth " +
                "remote events arrive on the `transportActions` Flow below.",
            style = MaterialTheme.typography.bodySmall,
        )

        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = album, onValueChange = { album = it }, label = { Text("Album") }, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                background.setMetadata(Metadata(title = title, artist = artist, album = album))
                background.setActions(TransportAction.entries.toSet())
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Push metadata + enable all transport actions") }

        Text("Transport events from the OS", style = MaterialTheme.typography.titleMedium)
        if (events.isEmpty()) {
            Text(
                "No events yet. Lock the screen and tap the play button on the lockscreen " +
                    "(Android/iOS), press a media key (Desktop), or use the system media " +
                    "control (Mac Control Center / Windows SMTC / Linux MPRIS).",
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            events.forEach { action ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(action.name, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
