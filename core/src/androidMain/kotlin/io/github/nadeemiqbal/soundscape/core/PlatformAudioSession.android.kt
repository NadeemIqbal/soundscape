package io.github.nadeemiqbal.soundscape.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

public actual class PlatformAudioSession actual constructor() {
    private val events = MutableSharedFlow<InterruptionEvent>(replay = 0, extraBufferCapacity = 16)

    public actual val currentRoute: AudioRoute
        get() = AudioRoute.Unknown

    public actual val interruptions: Flow<InterruptionEvent>
        get() = events.asSharedFlow()

    public actual fun activate(category: AudioSessionCategory) {
        // Android audio session is implicit via AudioFocusManager + AudioManager.
        // Real implementations live in :player/:recorder via Media3 + AudioFocusRequest.
    }

    public actual fun deactivate() {
        // No-op; teardown handled by AudioFocusManager.abandon().
    }
}

public actual class AudioFocusManager actual constructor() {
    private val events = MutableSharedFlow<InterruptionEvent>(replay = 0, extraBufferCapacity = 16)

    public actual fun request(): Boolean = true
    public actual fun abandon() {}

    public actual val focusEvents: Flow<InterruptionEvent>
        get() = events.asSharedFlow()
}
