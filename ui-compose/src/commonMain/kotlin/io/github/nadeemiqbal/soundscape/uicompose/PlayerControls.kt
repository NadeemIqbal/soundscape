package io.github.nadeemiqbal.soundscape.uicompose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.core.PlaybackState
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer

/**
 * Transport-control composable. Calls into [SoundscapePlayer] **synchronously** from each
 * IconButton's onClick so the WASM backend can invoke `HTMLAudioElement.play()` under the
 * browser's autoplay policy (it requires the call to happen inside a user-gesture event,
 * which would be lost if we dispatched via `scope.launch`).
 */
@Composable
public fun PlayerControls(
    player: SoundscapePlayer,
    modifier: Modifier = Modifier,
) {
    val state by player.state.collectAsState()
    val isPlaying = state is PlaybackState.Playing

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        IconButton(onClick = { player.skipToPrev() }) {
            Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(32.dp))
        }
        IconButton(onClick = { if (isPlaying) player.pause() else player.play() }) {
            Icon(
                if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                modifier = Modifier.size(48.dp),
            )
        }
        IconButton(onClick = { player.skipToNext() }) {
            Icon(Icons.Filled.SkipNext, contentDescription = "Next", modifier = Modifier.size(32.dp))
        }
    }
}
