package io.github.nadeemiqbal.soundscape.sample.unified

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.core.PlaybackState
import io.github.nadeemiqbal.soundscape.effects.EffectsChain
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import io.github.nadeemiqbal.soundscape.uicompose.EqualizerView
import io.github.nadeemiqbal.soundscape.uicompose.PlayerControls
import io.github.nadeemiqbal.soundscape.uicompose.Scrubber
import kotlin.time.Duration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun SoundscapeSampleApp() {
    MaterialTheme {
        val player = remember { SoundscapePlayer.create() }
        val position by player.position.collectAsState(initial = Duration.ZERO)
        val duration by player.duration.collectAsState()
        val current by player.currentItem.collectAsState()
        val state by player.state.collectAsState()

        LaunchedEffect(player) {
            player.setQueue(SampleTracks.queue, startAt = 0)
        }

        Scaffold(
            topBar = { TopAppBar(title = { Text("soundscape sample") }) },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val now = current
                Text(
                    text = now?.metadata?.title ?: "Loading queue…",
                    style = MaterialTheme.typography.titleLarge,
                )
                now?.metadata?.artist?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
                StatusLine(state)
                PlayerControls(player = player)
                Scrubber(
                    position = position,
                    duration = duration,
                    onSeek = { target -> player.seekTo(target) },
                )

                Text("Queue", style = MaterialTheme.typography.titleMedium)
                SampleTracks.queue.forEach { item ->
                    val active = item.id == now?.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                // setQueue + play synchronously inside the click handler so
                                // WASM's autoplay policy accepts the play() call.
                                player.setQueue(
                                    items = SampleTracks.queue,
                                    startAt = SampleTracks.queue.indexOf(item),
                                )
                                player.play()
                            },
                        colors = if (active) {
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                            )
                        } else {
                            CardDefaults.cardColors()
                        },
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                item.metadata.title ?: item.id,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            item.metadata.artist?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                Text("Equalizer", style = MaterialTheme.typography.titleMedium)
                EqualizerView(
                    bands = EffectsChain.FlatEq10Band,
                    onChange = { /* wire to player.attachEffects in production sample */ },
                )
            }
        }
    }
}

@Composable
private fun StatusLine(state: PlaybackState) {
    val (label, color) = when (state) {
        PlaybackState.Idle -> "Idle" to MaterialTheme.colorScheme.onSurfaceVariant
        PlaybackState.Buffering -> "Buffering…" to MaterialTheme.colorScheme.onSurfaceVariant
        PlaybackState.Ready -> "Ready" to MaterialTheme.colorScheme.onSurfaceVariant
        PlaybackState.Playing -> "Playing" to MaterialTheme.colorScheme.primary
        PlaybackState.Paused -> "Paused" to MaterialTheme.colorScheme.onSurfaceVariant
        PlaybackState.Ended -> "Ended" to MaterialTheme.colorScheme.onSurfaceVariant
        is PlaybackState.Error -> "Error: ${state.cause.message}" to MaterialTheme.colorScheme.error
    }
    Text(label, color = color, style = MaterialTheme.typography.labelMedium)
}
