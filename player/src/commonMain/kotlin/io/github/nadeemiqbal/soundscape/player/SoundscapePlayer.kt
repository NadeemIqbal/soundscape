package io.github.nadeemiqbal.soundscape.player

import io.github.nadeemiqbal.soundscape.core.PlaybackState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Duration

public interface SoundscapePlayer : AutoCloseable {
    public val state: StateFlow<PlaybackState>
    public val position: Flow<Duration>
    public val duration: StateFlow<Duration?>
    public val currentItem: StateFlow<MediaItem?>
    public val volume: StateFlow<Float>

    /**
     * Transport methods (including [setQueue]) are fire-and-forget events, intentionally
     * non-suspending so the WASM backend can call `HTMLAudioElement.play()` synchronously
     * from a user-gesture event handler. The browser autoplay policy rejects deferred calls.
     * Observe progress via [state] and [position]. [setQueue] does NOT start playback,
     * call [play] separately.
     */
    public fun setQueue(items: List<MediaItem>, startAt: Int = 0)
    public fun play()
    public fun pause()
    public fun stop()
    public fun seekTo(position: Duration)
    public fun skipToNext()
    public fun skipToPrev()

    public fun setSpeed(rate: Float)
    public fun setVolume(volume: Float)
    public fun setCrossfade(duration: Duration)
    public fun setEffectsChainHandle(handle: Any?)

    public companion object {
        public fun create(config: PlayerConfig = PlayerConfig()): SoundscapePlayer =
            createPlatformPlayer(config)
    }
}

internal expect fun createPlatformPlayer(config: PlayerConfig): SoundscapePlayer
