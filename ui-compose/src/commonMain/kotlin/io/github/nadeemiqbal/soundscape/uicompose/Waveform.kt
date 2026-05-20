package io.github.nadeemiqbal.soundscape.uicompose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.absoluteValue
import kotlin.math.max

@Composable
public fun Waveform(
    samples: FloatArray,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
    barColor: Color = MaterialTheme.colorScheme.primary,
    progress: Float? = null,
    progressColor: Color = MaterialTheme.colorScheme.secondary,
    bars: Int = 96,
) {
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        if (samples.isEmpty()) return@Canvas
        val effectiveBars = bars.coerceAtMost(samples.size)
        val bucket = max(1, samples.size / effectiveBars)
        val barWidth = size.width / effectiveBars
        val mid = size.height / 2f

        for (i in 0 until effectiveBars) {
            val start = i * bucket
            val end = minOf(start + bucket, samples.size)
            var peak = 0f
            for (j in start until end) {
                val v = samples[j].absoluteValue
                if (v > peak) peak = v
            }
            val barHeight = peak.coerceIn(0f, 1f) * size.height * 0.95f
            val x = i * barWidth + barWidth / 2f
            val playedFraction = progress?.let { i.toFloat() / effectiveBars < it } ?: false
            drawLine(
                color = if (playedFraction) progressColor else barColor,
                start = Offset(x, mid - barHeight / 2f),
                end = Offset(x, mid + barHeight / 2f),
                strokeWidth = barWidth * 0.55f,
                cap = StrokeCap.Round,
            )
        }
    }
}
