package io.github.nadeemiqbal.soundscape.background

import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import kotlinx.coroutines.flow.Flow

public interface BackgroundController : AutoCloseable {
    public val transportActions: Flow<TransportAction>

    public fun bind(player: SoundscapePlayer)
    public fun setMetadata(metadata: Metadata)
    public fun setActions(actions: Set<TransportAction>)
    public fun setPlaybackPositionMs(positionMs: Long, durationMs: Long?)

    public companion object {
        public fun create(): BackgroundController = createPlatformController()
    }
}

internal expect fun createPlatformController(): BackgroundController
