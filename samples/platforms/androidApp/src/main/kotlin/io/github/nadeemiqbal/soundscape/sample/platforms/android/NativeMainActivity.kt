package io.github.nadeemiqbal.soundscape.sample.platforms.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.background.BackgroundController
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import io.github.nadeemiqbal.soundscape.uicompose.PlayerControls

class NativeMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val player = remember { SoundscapePlayer.create() }
                val background = remember { BackgroundController.create().also { it.bind(player) } }
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                ) {
                    Text(
                        "Native Android: MediaSession, AudioFocus, lockscreen controls",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    PlayerControls(player = player)
                }
            }
        }
    }
}
