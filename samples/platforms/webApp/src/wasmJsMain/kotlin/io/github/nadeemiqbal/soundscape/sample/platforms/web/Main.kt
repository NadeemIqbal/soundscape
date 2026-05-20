package io.github.nadeemiqbal.soundscape.sample.platforms.web

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import io.github.nadeemiqbal.soundscape.background.BackgroundController
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import io.github.nadeemiqbal.soundscape.uicompose.PlayerControls
import kotlinx.browser.document

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport(document.body!!) {
        MaterialTheme {
            val player = remember { SoundscapePlayer.create() }
            val bg = remember { BackgroundController.create().also { it.bind(player) } }
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Text(
                    "Web: Web Audio API + navigator.mediaSession",
                    style = MaterialTheme.typography.titleMedium,
                )
                PlayerControls(player = player)
            }
        }
    }
}
