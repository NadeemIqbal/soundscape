package io.github.nadeemiqbal.soundscape.sample.platforms.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.background.BackgroundController
import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction
import io.github.nadeemiqbal.soundscape.player.MediaItem
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import io.github.nadeemiqbal.soundscape.uicompose.PlayerControls

class NativeMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val player = remember { SoundscapePlayer.create() }
                val bg = remember { BackgroundController.create().also { it.bind(player) } }
                val events = remember { mutableStateListOf<TransportAction>() }
                val current by player.currentItem.collectAsState()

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
                                    album = "soundscape - Native Android demo",
                                    durationMs = 379_000L,
                                ),
                            ),
                        ),
                    )
                    bg.setMetadata(
                        Metadata(
                            title = "SoundHelix Song 1",
                            artist = "Thomas Rosenau",
                            album = "soundscape",
                        ),
                    )
                    bg.setActions(TransportAction.entries.toSet())
                }
                LaunchedEffect(bg) {
                    bg.transportActions.collect { action ->
                        events.add(0, action)
                        if (events.size > 8) events.removeRange(8, events.size)
                    }
                }

                Scaffold { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            "soundscape on native Android",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            "ExoPlayer-backed playback wired into a Media3 MediaSession so the " +
                                "OS lockscreen and notification-shade controls drive the same " +
                                "SoundscapePlayer. AudioFocus is requested on play; ducks if " +
                                "another app takes focus.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        current?.metadata?.title?.let {
                            Text(it, style = MaterialTheme.typography.titleMedium)
                        }
                        PlayerControls(player = player)
                        Text("Lockscreen / media-key events", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Lock the device and use the lockscreen controls, or pair a " +
                                "Bluetooth remote. The events appear below in real time.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (events.isEmpty()) {
                            Text("Waiting for OS events…", style = MaterialTheme.typography.bodySmall)
                        } else {
                            events.forEach { action ->
                                Card { Text(action.name, modifier = Modifier.padding(12.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
