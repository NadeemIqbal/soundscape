package io.github.nadeemiqbal.soundscape.player

import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.Metadata

public data class MediaItem(
    val id: String,
    val source: AudioSource,
    val metadata: Metadata = Metadata.EMPTY,
    val gaplessHint: Boolean = false,
)

public data class PlayerConfig(
    val handleAudioFocus: Boolean = true,
    val bufferTargetMs: Long = 5_000L,
    val pauseOnBecomeNoisy: Boolean = true,
    val preferLowLatency: Boolean = false,
)
