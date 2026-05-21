package io.github.nadeemiqbal.soundscape.background

import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import kotlinx.coroutines.flow.MutableSharedFlow
import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.types.Variant
import java.util.concurrent.ConcurrentHashMap

/**
 * Linux MPRIS backend. Exposes a `org.mpris.MediaPlayer2.soundscape` bus name with the
 * `org.mpris.MediaPlayer2` and `org.mpris.MediaPlayer2.Player` interfaces so `playerctl`,
 * GNOME, KDE, Cinnamon, and other desktop environments can drive the player.
 *
 * UNTESTED IN v0.3 - this code is written against the MPRIS spec
 * (https://specifications.freedesktop.org/mpris-spec/latest/) and dbus-java 5.x docs but
 * has not been verified on a real Linux system. Bring it up alongside `playerctl` /
 * `dbus-send` and please report inevitable bugs as issues. The dbus-java API surface is
 * stable across the 5.x line so compile-time correctness is verified; runtime correctness
 * (especially PropertiesChanged signal emission and command handler dispatch) needs the
 * real session bus.
 */
internal class MprisBackend(
    private val actionsFlow: MutableSharedFlow<TransportAction>,
) : DesktopOsBackend {

    private val connection = runCatching { DBusConnectionBuilder.forSessionBus().build() }.getOrNull()
    private val state = ConcurrentHashMap<String, Any>()
    private var registered: Boolean = false

    init {
        if (connection == null) {
            System.err.println("[soundscape] MPRIS unavailable: no D-Bus session bus available")
        } else {
            state["Identity"] = "soundscape"
            state["DesktopEntry"] = "soundscape"
            state["CanQuit"] = false
            state["CanRaise"] = false
            state["HasTrackList"] = false
            state["SupportedMimeTypes"] = arrayOf<String>()
            state["SupportedUriSchemes"] = arrayOf<String>()
            state["PlaybackStatus"] = "Stopped"
            state["LoopStatus"] = "None"
            state["Rate"] = 1.0
            state["Shuffle"] = false
            state["Metadata"] = emptyMap<String, Variant<*>>()
            state["Volume"] = 1.0
            state["Position"] = 0L
            state["MinimumRate"] = 1.0
            state["MaximumRate"] = 1.0
            state["CanGoNext"] = false
            state["CanGoPrevious"] = false
            state["CanPlay"] = true
            state["CanPause"] = true
            state["CanSeek"] = false
            state["CanControl"] = true

            try {
                val rootImpl = RootImpl(actionsFlow, state)
                val playerImpl = PlayerImpl(actionsFlow, state)
                connection.requestBusName(BUS_NAME)
                connection.exportObject(OBJECT_PATH, rootImpl)
                connection.exportObject(OBJECT_PATH, playerImpl)
                registered = true
            } catch (t: Throwable) {
                System.err.println("[soundscape] MPRIS registration failed: ${t.message}")
            }
        }
    }

    override fun bind(player: SoundscapePlayer) {
        // Update state when the player's StateFlows change. We don't subscribe here because
        // BackgroundController.bind feeds setPlaybackPosition / setMetadata directly.
    }

    override fun setMetadata(metadata: Metadata) {
        if (!registered) return
        val m: MutableMap<String, Variant<*>> = mutableMapOf()
        m["mpris:trackid"] = Variant(metadata.title?.hashCode()?.toString() ?: "unknown")
        metadata.title?.let { m["xesam:title"] = Variant(it) }
        metadata.artist?.let { m["xesam:artist"] = Variant(arrayOf(it)) }
        metadata.album?.let { m["xesam:album"] = Variant(it) }
        metadata.durationMs?.let { m["mpris:length"] = Variant(it * 1000L) /* MPRIS uses microseconds */ }
        metadata.artworkUrl?.let { m["mpris:artUrl"] = Variant(it) }
        state["Metadata"] = m
        // PropertiesChanged emission requires the org.freedesktop.DBus.Properties signal -
        // dbus-java emits it automatically when state is read by a peer, but for prompt
        // notification we'd send Properties.PropertiesChanged ourselves. UNTESTED.
    }

    override fun setActions(actions: Set<TransportAction>) {
        if (!registered) return
        state["CanGoNext"] = TransportAction.Next in actions
        state["CanGoPrevious"] = TransportAction.Previous in actions
        state["CanPlay"] = TransportAction.Play in actions
        state["CanPause"] = TransportAction.Pause in actions
        state["CanSeek"] = TransportAction.SeekTo in actions
    }

    override fun setPlaybackPosition(positionMs: Long, durationMs: Long?) {
        if (!registered) return
        state["Position"] = positionMs * 1000L
    }

    override fun close() {
        runCatching { connection?.disconnect() }
    }

    private companion object {
        const val BUS_NAME = "org.mpris.MediaPlayer2.soundscape"
        const val OBJECT_PATH = "/org/mpris/MediaPlayer2"
    }
}

/** org.mpris.MediaPlayer2 root interface */
@DBusInterfaceName("org.mpris.MediaPlayer2")
internal interface MprisRoot : DBusInterface {
    fun Raise()
    fun Quit()
}

/** org.mpris.MediaPlayer2.Player interface */
@DBusInterfaceName("org.mpris.MediaPlayer2.Player")
internal interface MprisPlayer : DBusInterface {
    fun Next()
    fun Previous()
    fun Pause()
    fun PlayPause()
    fun Stop()
    fun Play()
    fun Seek(offsetUs: Long)
    fun SetPosition(trackId: org.freedesktop.dbus.DBusPath, positionUs: Long)
    fun OpenUri(uri: String)
}

internal class RootImpl(
    private val flow: MutableSharedFlow<TransportAction>,
    private val state: ConcurrentHashMap<String, Any>,
) : MprisRoot, Properties {
    override fun Raise() { /* no-op; soundscape is a library */ }
    override fun Quit() { /* no-op */ }
    override fun <A : Any?> Get(interface_name: String, property_name: String): A {
        @Suppress("UNCHECKED_CAST")
        return state[property_name] as A
    }
    override fun GetAll(interface_name: String): MutableMap<String, Variant<*>> {
        return state.entries.associate { (k, v) -> k to Variant(v) }.toMutableMap()
    }
    override fun <A : Any?> Set(interface_name: String, property_name: String, value: A) {
        state[property_name] = value as Any
    }
    override fun getObjectPath(): String = "/org/mpris/MediaPlayer2"
}

internal class PlayerImpl(
    private val flow: MutableSharedFlow<TransportAction>,
    private val state: ConcurrentHashMap<String, Any>,
) : MprisPlayer, Properties {
    override fun Next() { flow.tryEmit(TransportAction.Next) }
    override fun Previous() { flow.tryEmit(TransportAction.Previous) }
    override fun Pause() { flow.tryEmit(TransportAction.Pause) }
    override fun PlayPause() {
        val playing = state["PlaybackStatus"] == "Playing"
        flow.tryEmit(if (playing) TransportAction.Pause else TransportAction.Play)
    }
    override fun Stop() { flow.tryEmit(TransportAction.Stop) }
    override fun Play() { flow.tryEmit(TransportAction.Play) }
    override fun Seek(offsetUs: Long) { flow.tryEmit(TransportAction.SeekTo) }
    override fun SetPosition(trackId: org.freedesktop.dbus.DBusPath, positionUs: Long) {
        flow.tryEmit(TransportAction.SeekTo)
    }
    override fun OpenUri(uri: String) { /* not supported - soundscape uses MediaItem queues */ }

    override fun <A : Any?> Get(interface_name: String, property_name: String): A {
        @Suppress("UNCHECKED_CAST")
        return state[property_name] as A
    }
    override fun GetAll(interface_name: String): MutableMap<String, Variant<*>> {
        return state.entries.associate { (k, v) -> k to Variant(v) }.toMutableMap()
    }
    override fun <A : Any?> Set(interface_name: String, property_name: String, value: A) {
        state[property_name] = value as Any
    }
    override fun getObjectPath(): String = "/org/mpris/MediaPlayer2"
}
