package io.github.nadeemiqbal.soundscape.core

import kotlinx.coroutines.flow.Flow

public enum class AudioSessionCategory {
    Playback,
    Record,
    PlayAndRecord,
    Ambient,
}

public expect class PlatformAudioSession() {
    public val currentRoute: AudioRoute
    public val interruptions: Flow<InterruptionEvent>
    public fun activate(category: AudioSessionCategory = AudioSessionCategory.Playback)
    public fun deactivate()
}

public expect class AudioFocusManager() {
    public fun request(): Boolean
    public fun abandon()
    public val focusEvents: Flow<InterruptionEvent>
}
