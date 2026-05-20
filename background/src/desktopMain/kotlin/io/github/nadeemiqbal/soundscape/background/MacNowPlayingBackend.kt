package io.github.nadeemiqbal.soundscape.background

import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * macOS NowPlaying backend (JVM target). Uses JNA + an Objective-C runtime bridge to talk
 * to `MPNowPlayingInfoCenter`. The KMP `appleMain` actual covers iOS/macOS native targets
 * directly; this backend is for users running the Desktop JVM build on macOS.
 *
 * v0.1.0: structural shell; full Objective-C dispatch via JNA arrives in v0.1.x.
 */
internal class MacNowPlayingBackend(
    private val actions: MutableSharedFlow<TransportAction>,
) : DesktopOsBackend {

    private val available: Boolean = runCatching {
        Class.forName("com.sun.jna.platform.mac.SystemB")
        true
    }.getOrElse { false }

    init {
        if (!available) {
            System.err.println(
                "[soundscape] macOS NowPlaying via JVM Desktop is best-effort. " +
                    "Native macOS targets (macosArm64) get full coverage via :soundscape-background's appleMain.",
            )
        }
    }

    override fun bind(player: SoundscapePlayer) {}
    override fun setMetadata(metadata: Metadata) {}
    override fun setActions(actions: Set<TransportAction>) {}
    override fun setPlaybackPosition(positionMs: Long, durationMs: Long?) {}
    override fun close() {}
}
