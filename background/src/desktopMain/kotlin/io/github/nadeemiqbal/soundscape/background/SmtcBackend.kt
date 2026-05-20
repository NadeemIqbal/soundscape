package io.github.nadeemiqbal.soundscape.background

import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Windows SMTC (SystemMediaTransportControls) backend via JNA + WinRT projection.
 *
 * Requires Windows 10 1903+. v0.1.0 ships the bridge scaffolding; full WinRT method
 * dispatch (CreateForCurrentView → Player → Display info) is wired in v0.1.x. Until then,
 * the backend logs and emits a clear capability warning.
 */
internal class SmtcBackend(
    private val actions: MutableSharedFlow<TransportAction>,
) : DesktopOsBackend {

    private val jnaAvailable: Boolean = runCatching {
        Class.forName("com.sun.jna.platform.win32.WinDef")
        true
    }.getOrElse { false }

    init {
        if (!jnaAvailable) System.err.println("[soundscape] SMTC unavailable: JNA platform not on classpath")
    }

    override fun bind(player: SoundscapePlayer) {
        // TODO(soundscape v0.1.x): SystemMediaTransportControls.GetForCurrentView via JNA WinRT
    }

    override fun setMetadata(metadata: Metadata) {
        // TODO(soundscape v0.1.x): DisplayUpdater.MusicProperties + Update()
    }

    override fun setActions(actions: Set<TransportAction>) {
        // TODO(soundscape v0.1.x): IsPlayEnabled/IsPauseEnabled/IsNextEnabled toggles
    }

    override fun setPlaybackPosition(positionMs: Long, durationMs: Long?) {
        // TODO(soundscape v0.1.x): UpdateTimelineProperties
    }

    override fun close() {}
}
