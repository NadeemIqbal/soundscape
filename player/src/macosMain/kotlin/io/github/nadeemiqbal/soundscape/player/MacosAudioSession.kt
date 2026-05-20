package io.github.nadeemiqbal.soundscape.player

// macOS native does not have AVAudioSession; audio routing is handled by Core Audio
// automatically. No-op actual.
internal actual fun configurePlaybackAudioSession() {}
