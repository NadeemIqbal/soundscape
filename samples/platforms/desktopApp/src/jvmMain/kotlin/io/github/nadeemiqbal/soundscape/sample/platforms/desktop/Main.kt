package io.github.nadeemiqbal.soundscape.sample.platforms.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.github.nadeemiqbal.soundscape.background.BackgroundController
import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction
import io.github.nadeemiqbal.soundscape.player.MediaItem
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import io.github.nadeemiqbal.soundscape.uicompose.PlayerControls

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "soundscape (native desktop)") {
        MaterialTheme {
            val player = remember { SoundscapePlayer.create() }
            val bg = remember { BackgroundController.create().also { it.bind(player) } }
            val events = remember { mutableStateListOf<TransportAction>() }
            val current by player.currentItem.collectAsState()
            val os = System.getProperty("os.name").orEmpty()

            LaunchedEffect(player) {
                player.setQueue(
                    items = listOf(
                        MediaItem(
                            id = "demo",
                            source = AudioSource.Url(
                                "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                            ),
                            metadata = Metadata(
                                title = "SoundHelix Song 1",
                                artist = "Thomas Rosenau",
                                album = "soundscape - Native Desktop demo",
                                durationMs = 379_000L,
                            ),
                        ),
                    ),
                )
                bg.setMetadata(
                    Metadata(title = "SoundHelix Song 1", artist = "Thomas Rosenau", album = "soundscape"),
                )
                bg.setActions(TransportAction.entries.toSet())
            }
            LaunchedEffect(bg) {
                bg.transportActions.collect { action ->
                    events.add(0, action)
                    if (events.size > 8) events.removeRange(8, events.size)
                }
            }

            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("soundscape on Desktop JVM", style = MaterialTheme.typography.titleLarge)
                Text(
                    "JavaSound playback (JLayer + mp3spi for MP3, jflac for FLAC, concentus " +
                        "for Opus). System transport-controls integration depends on the OS:",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text("Detected OS: $os", style = MaterialTheme.typography.labelMedium)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Linux: MPRIS over D-Bus (dbus-java)", style = MaterialTheme.typography.bodySmall)
                        Text("Windows: SMTC via JNA (Windows 10 1903+)", style = MaterialTheme.typography.bodySmall)
                        Text("macOS: MPNowPlayingInfoCenter via JNA + ObjC bridge", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "v0.1.0 ships structural shells - full method dispatch lands in v0.1.x. " +
                                "Use the Apple-native macOS target for production NowPlaying coverage.",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                current?.metadata?.title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                PlayerControls(player = player)
                Text("Media-key / system events", style = MaterialTheme.typography.titleMedium)
                if (events.isEmpty()) {
                    Text("Press a media key or the system transport control.", style = MaterialTheme.typography.bodySmall)
                } else {
                    events.forEach { action -> Card { Text(action.name, modifier = Modifier.padding(12.dp)) } }
                }
            }
        }
    }
}
