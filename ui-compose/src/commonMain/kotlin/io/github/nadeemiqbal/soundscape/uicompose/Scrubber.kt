package io.github.nadeemiqbal.soundscape.uicompose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Scrubber that follows the player's [position] when the user isn't dragging, and emits a
 * single [onSeek] when the drag is released. Calling onSeek on every onValueChange tick is a
 * common rookie trap, especially on Desktop where each seekTo restarts the underlying
 * decoder stream — the result is no audible playback while the user drags.
 */
@Composable
public fun Scrubber(
    position: Duration,
    duration: Duration?,
    onSeek: (Duration) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalMs = duration?.inWholeMilliseconds ?: 0L
    val posMs = position.inWholeMilliseconds.coerceIn(0L, totalMs.coerceAtLeast(0L))

    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    val sliderFraction = if (dragging) {
        dragFraction
    } else if (totalMs > 0L) {
        posMs.toFloat() / totalMs
    } else {
        0f
    }
    val displayMs = (sliderFraction.coerceIn(0f, 1f) * totalMs).toLong()

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Slider(
            value = sliderFraction,
            onValueChange = { newFraction ->
                dragging = true
                dragFraction = newFraction.coerceIn(0f, 1f)
            },
            onValueChangeFinished = {
                if (totalMs > 0L) {
                    onSeek((dragFraction * totalMs).toLong().milliseconds)
                }
                dragging = false
            },
            enabled = totalMs > 0L,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(displayMs))
            Text(formatMs(totalMs))
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = ms / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}
