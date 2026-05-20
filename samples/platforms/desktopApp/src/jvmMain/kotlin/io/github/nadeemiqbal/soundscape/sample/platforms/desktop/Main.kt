package io.github.nadeemiqbal.soundscape.sample.platforms.desktop

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.github.nadeemiqbal.soundscape.background.BackgroundController
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import io.github.nadeemiqbal.soundscape.uicompose.PlayerControls

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "soundscape (native desktop)") {
        MaterialTheme {
            val player = remember { SoundscapePlayer.create() }
            val bg = remember { BackgroundController.create().also { it.bind(player) } }
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Text(
                    "Desktop: MPRIS (Linux), SMTC (Windows), NowPlaying (macOS)",
                    style = MaterialTheme.typography.titleMedium,
                )
                PlayerControls(player = player)
            }
        }
    }
}
