package io.github.nadeemiqbal.soundscape.sample.unified.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.core.PlaybackState
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import io.github.nadeemiqbal.soundscape.sample.unified.SampleTracks
import io.github.nadeemiqbal.soundscape.uicompose.PlayerControls
import io.github.nadeemiqbal.soundscape.uicompose.Scrubber
import kotlin.time.Duration

@Composable
public fun PlayerScreen(player: SoundscapePlayer) {
    val position by player.position.collectAsState(initial = Duration.ZERO)
    val duration by player.duration.collectAsState()
    val current by player.currentItem.collectAsState()
    val state by player.state.collectAsState()
    val volume by player.volume.collectAsState()

    LaunchedEffect(player) {
        if (current == null) player.setQueue(SampleTracks.queue, startAt = 0)
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Playback", style = MaterialTheme.typography.titleLarge)
        Text(
            "Queue-driven playback. Click a track to jump to it. The play/skip/seek buttons " +
                "are synchronous so the WASM target's `HTMLAudioElement.play()` runs inside " +
                "the user-gesture window.",
            style = MaterialTheme.typography.bodySmall,
        )

        val now = current
        Text(now?.metadata?.title ?: "Loading queue…", style = MaterialTheme.typography.titleMedium)
        now?.metadata?.artist?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        StatusLine(state)

        PlayerControls(player = player)
        Scrubber(
            position = position,
            duration = duration,
            onSeek = { target -> player.seekTo(target) },
        )

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Volume", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(end = 8.dp))
            Slider(
                value = volume,
                onValueChange = { player.setVolume(it) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Speed", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(end = 8.dp))
            var speed by remember { mutableStateOf(1f) }
            Slider(
                value = speed,
                onValueChange = { newSpeed ->
                    speed = newSpeed.coerceIn(0.5f, 2f)
                    player.setSpeed(speed)
                },
                valueRange = 0.5f..2f,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("${(speed * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
        }

        Text("Queue", style = MaterialTheme.typography.titleMedium)
        SampleTracks.queue.forEach { item ->
            val active = item.id == now?.id
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        player.setQueue(
                            items = SampleTracks.queue,
                            startAt = SampleTracks.queue.indexOf(item),
                        )
                        player.play()
                    },
                colors = if (active) {
                    CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                } else {
                    CardDefaults.cardColors()
                },
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(item.metadata.title ?: item.id, style = MaterialTheme.typography.bodyLarge)
                    item.metadata.artist?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
internal fun StatusLine(state: PlaybackState) {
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
