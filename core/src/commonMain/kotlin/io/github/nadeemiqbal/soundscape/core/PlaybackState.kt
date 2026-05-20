package io.github.nadeemiqbal.soundscape.core

public sealed interface PlaybackState {
    public data object Idle : PlaybackState
    public data object Buffering : PlaybackState
    public data object Ready : PlaybackState
    public data object Playing : PlaybackState
    public data object Paused : PlaybackState
    public data object Ended : PlaybackState
    public data class Error(val cause: SoundscapeException) : PlaybackState
}

public sealed interface RecordingState {
    public data object Idle : RecordingState
    public data object Preparing : RecordingState
    public data object Recording : RecordingState
    public data object Paused : RecordingState
    public data object Stopped : RecordingState
    public data class Error(val cause: SoundscapeException) : RecordingState
}

public enum class TransportAction {
    Play, Pause, Stop, Next, Previous, SeekForward, SeekBackward, SeekTo,
}
