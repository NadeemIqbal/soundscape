package io.github.nadeemiqbal.soundscape.player

import io.github.nadeemiqbal.soundscape.core.PlaybackState
import io.github.nadeemiqbal.soundscape.core.SoundscapeException

public sealed interface PlayerEvent {
    public data object Prepare : PlayerEvent
    public data object BufferReady : PlayerEvent
    public data object Play : PlayerEvent
    public data object Pause : PlayerEvent
    public data object Stop : PlayerEvent
    public data object Completed : PlayerEvent
    public data class Failed(val cause: SoundscapeException) : PlayerEvent
}

public object PlayerStateMachine {
    public fun transition(current: PlaybackState, event: PlayerEvent): PlaybackState =
        when (event) {
            PlayerEvent.Prepare -> if (current is PlaybackState.Idle) PlaybackState.Buffering else current
            PlayerEvent.BufferReady -> when (current) {
                PlaybackState.Buffering -> PlaybackState.Ready
                else -> current
            }
            PlayerEvent.Play -> when (current) {
                PlaybackState.Ready, PlaybackState.Paused, PlaybackState.Ended -> PlaybackState.Playing
                else -> current
            }
            PlayerEvent.Pause -> when (current) {
                PlaybackState.Playing -> PlaybackState.Paused
                else -> current
            }
            PlayerEvent.Stop -> PlaybackState.Idle
            PlayerEvent.Completed -> PlaybackState.Ended
            is PlayerEvent.Failed -> PlaybackState.Error(event.cause)
        }
}
