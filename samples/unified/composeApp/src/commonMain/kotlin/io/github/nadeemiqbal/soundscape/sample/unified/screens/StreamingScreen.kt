package io.github.nadeemiqbal.soundscape.sample.unified.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.player.MediaItem
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import io.github.nadeemiqbal.soundscape.streaming.StreamSource

private val PRESET_STREAMS = listOf(
    "https://stream.radioparadise.com/aac-128" to "Radio Paradise (HTTPS AAC)",
    "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8" to "HLS demo (Mux test stream)",
    "https://www.learningcontainer.com/wp-content/uploads/2020/02/Kalimba.mp3" to "Kalimba (HTTPS MP3)",
)

@Composable
public fun StreamingScreen(player: SoundscapePlayer) {
    var url by remember { mutableStateOf(PRESET_STREAMS.first().first) }
    val state by player.state.collectAsState()
    val current by player.currentItem.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Streaming", style = MaterialTheme.typography.titleLarge)
        Text(
            "Stream HTTP/HTTPS audio or HLS. ExoPlayer handles HLS+DASH on Android; AVURLAsset " +
                "handles HLS on Apple; the pure-Kotlin HlsPlaylistParser in commonMain " +
                "(StreamSource.Hls below) is used by the Desktop and WASM fallbacks.",
            style = MaterialTheme.typography.bodySmall,
        )

        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("Stream URL") },
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Presets", style = MaterialTheme.typography.labelMedium)
        PRESET_STREAMS.forEach { (presetUrl, label) ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                onClick = { url = presetUrl },
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                    Text(presetUrl, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    player.setQueue(
                        items = listOf(
                            MediaItem(
                                id = url,
                                source = StreamSource.Hls(manifestUrl = url),
                                metadata = Metadata(title = "HLS stream", artist = url),
                            ),
                        ),
                    )
                    player.play()
                },
                modifier = Modifier.weight(1f),
            ) { Text("Play as HLS") }
            Button(
                onClick = {
                    player.setQueue(
                        items = listOf(
                            MediaItem(
                                id = url,
                                source = AudioSource.Url(url),
                                metadata = Metadata(title = "Progressive stream", artist = url),
                            ),
                        ),
                    )
                    player.play()
                },
                modifier = Modifier.weight(1f),
            ) { Text("Play as progressive") }
        }

        StatusLine(state)
        current?.metadata?.title?.let {
            Text("Now: $it", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
