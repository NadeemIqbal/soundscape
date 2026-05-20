package io.github.nadeemiqbal.soundscape.streaming

import io.github.nadeemiqbal.soundscape.core.AudioSource

public sealed interface StreamSource : AudioSource {
    public data class Hls(
        val manifestUrl: String,
        val headers: Map<String, String> = emptyMap(),
    ) : StreamSource

    public data class Dash(
        val manifestUrl: String,
        val headers: Map<String, String> = emptyMap(),
    ) : StreamSource

    public data class Progressive(
        val url: String,
        val headers: Map<String, String> = emptyMap(),
    ) : StreamSource
}

public data class HlsVariant(
    val url: String,
    val bandwidthBps: Int?,
    val codecs: String?,
    val resolutionWidth: Int?,
    val resolutionHeight: Int?,
)

public data class HlsManifest(
    val variants: List<HlsVariant>,
    val mediaSegments: List<HlsSegment>,
    val targetDurationSec: Float?,
    val totalDurationSec: Float?,
)

public data class HlsSegment(
    val url: String,
    val durationSec: Float,
    val sequenceNumber: Int,
)
