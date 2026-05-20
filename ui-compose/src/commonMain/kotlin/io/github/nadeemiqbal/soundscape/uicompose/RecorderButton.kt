package io.github.nadeemiqbal.soundscape.uicompose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.soundscape.core.RecordingState
import io.github.nadeemiqbal.soundscape.recorder.Recorder
import io.github.nadeemiqbal.soundscape.recorder.RecordingConfig
import kotlinx.coroutines.launch

@Composable
public fun RecorderButton(
    recorder: Recorder,
    config: RecordingConfig,
    modifier: Modifier = Modifier,
) {
    val state by recorder.state.collectAsState()
    val scope = rememberCoroutineScope()
    val recording = state is RecordingState.Recording

    Box(
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            onClick = { scope.launch { if (recording) recorder.stop() else recorder.start(config) } },
            modifier = Modifier.size(56.dp),
        ) {
            Icon(
                imageVector = if (recording) Icons.Filled.Stop else Icons.Filled.Mic,
                contentDescription = if (recording) "Stop recording" else "Start recording",
                modifier = Modifier.size(40.dp),
            )
        }
    }
}
