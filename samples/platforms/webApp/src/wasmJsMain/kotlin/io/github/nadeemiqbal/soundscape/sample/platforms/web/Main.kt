package io.github.nadeemiqbal.soundscape.sample.platforms.web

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
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import io.github.nadeemiqbal.soundscape.background.BackgroundController
import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction
import io.github.nadeemiqbal.soundscape.player.MediaItem
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import io.github.nadeemiqbal.soundscape.uicompose.PlayerControls
import kotlinx.browser.document

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport(document.body!!) {
        MaterialTheme {
            val player = remember { SoundscapePlayer.create() }
            val bg = remember { BackgroundController.create().also { it.bind(player) } }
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
                                album = "soundscape - Native Web demo",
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

            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("soundscape on Web", style = MaterialTheme.typography.titleLarge)
                Text(
                    "HTMLAudioElement-backed playback with metadata published via " +
                        "`navigator.mediaSession`. On supported browsers (Chrome, Edge, Safari " +
                        "on touch devices) the OS-level media notification and Bluetooth " +
                        "remote will display this metadata and route play/pause/skip events " +
                        "back into the player.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Browser autoplay policy: the play button below calls `audio.play()` " +
                                "synchronously inside the click handler so the browser permits " +
                                "playback. This is why every soundscape transport method is " +
                                "non-suspend.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                current?.metadata?.title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                PlayerControls(player = player)
            }
        }
    }
}
