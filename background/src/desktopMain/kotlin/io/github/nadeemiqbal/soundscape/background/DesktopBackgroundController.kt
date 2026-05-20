package io.github.nadeemiqbal.soundscape.background

import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Locale

/**
 * Desktop background controller. Dispatches to the underlying OS:
 *   - Linux  → MPRIS via D-Bus
 *   - Windows → SMTC via JNA
 *   - macOS  → MPNowPlayingInfoCenter via JNA + ObjC bridge (best-effort; documented)
 *
 * If the platform-specific bridge cannot initialize (no D-Bus session, older Windows,
 * missing native libs), the controller degrades to a logging stub and emits a warning so
 * audio still plays but lockscreen/media-key integration is unavailable.
 */
internal class DesktopBackgroundController : BackgroundController {
    private val actions = MutableSharedFlow<TransportAction>(extraBufferCapacity = 8)
    override val transportActions: Flow<TransportAction> = actions.asSharedFlow()

    private val backend: DesktopOsBackend = detectBackend()

    private var player: SoundscapePlayer? = null

    override fun bind(player: SoundscapePlayer) {
        this.player = player
        backend.bind(player)
    }

    override fun setMetadata(metadata: Metadata) = backend.setMetadata(metadata)
    override fun setActions(actions: Set<TransportAction>) = backend.setActions(actions)
    override fun setPlaybackPositionMs(positionMs: Long, durationMs: Long?) =
        backend.setPlaybackPosition(positionMs, durationMs)

    override fun close() {
        backend.close()
    }

    private fun detectBackend(): DesktopOsBackend {
        val os = System.getProperty("os.name").orEmpty().lowercase(Locale.ROOT)
        return runCatching {
            when {
                "mac" in os || "darwin" in os -> MacNowPlayingBackend(actions)
                "windows" in os -> SmtcBackend(actions)
                "linux" in os || "nix" in os -> MprisBackend(actions)
                else -> NoopBackend("unsupported OS: $os")
            }
        }.getOrElse { t ->
            NoopBackend("backend init failed: ${t.message}")
        }
    }
}

internal interface DesktopOsBackend : AutoCloseable {
    fun bind(player: SoundscapePlayer)
    fun setMetadata(metadata: Metadata)
    fun setActions(actions: Set<TransportAction>)
    fun setPlaybackPosition(positionMs: Long, durationMs: Long?)
}

internal class NoopBackend(private val reason: String) : DesktopOsBackend {
    init { System.err.println("[soundscape] background controls disabled: $reason") }
    override fun bind(player: SoundscapePlayer) {}
    override fun setMetadata(metadata: Metadata) {}
    override fun setActions(actions: Set<TransportAction>) {}
    override fun setPlaybackPosition(positionMs: Long, durationMs: Long?) {}
    override fun close() {}
}

internal actual fun createPlatformController(): BackgroundController = DesktopBackgroundController()
