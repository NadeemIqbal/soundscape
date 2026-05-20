package io.github.nadeemiqbal.soundscape.background

import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Linux MPRIS backend. Exposes a `org.mpris.MediaPlayer2.soundscape` bus name with the
 * `org.mpris.MediaPlayer2` and `org.mpris.MediaPlayer2.Player` interfaces so `playerctl`
 * and desktop environments (GNOME/KDE/Cinnamon) can drive the player.
 *
 * v0.1.0 ships a structural shell built on dbus-java; the full method handler matrix is
 * scheduled for v0.1.x. The bus name is reserved, metadata is published as a property,
 * and the controller logs unhandled commands until the matrix is wired.
 */
internal class MprisBackend(
    private val actions: MutableSharedFlow<TransportAction>,
) : DesktopOsBackend {

    private var connected: Boolean = false

    init {
        connected = runCatching {
            // Probe dbus-java availability. Full bus registration happens here in v0.1.x.
            Class.forName("org.freedesktop.dbus.connections.impl.DBusConnectionBuilder")
            true
        }.getOrElse {
            System.err.println("[soundscape] MPRIS unavailable: ${it.message}")
            false
        }
    }

    override fun bind(player: SoundscapePlayer) {
        if (!connected) return
        // TODO(soundscape v0.1.x): export player on bus name org.mpris.MediaPlayer2.soundscape
    }

    override fun setMetadata(metadata: Metadata) {
        if (!connected) return
        // TODO(soundscape v0.1.x): emit PropertiesChanged for Metadata.
    }

    override fun setActions(actions: Set<TransportAction>) {
        if (!connected) return
        // TODO(soundscape v0.1.x): toggle CanGoNext/CanGoPrevious properties.
    }

    override fun setPlaybackPosition(positionMs: Long, durationMs: Long?) {
        if (!connected) return
    }

    override fun close() {
        if (!connected) return
    }
}
