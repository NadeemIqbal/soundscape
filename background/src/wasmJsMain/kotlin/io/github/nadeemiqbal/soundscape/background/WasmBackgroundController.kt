package io.github.nadeemiqbal.soundscape.background

import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

internal class WasmBackgroundController : BackgroundController {
    private val _actions = MutableSharedFlow<TransportAction>(extraBufferCapacity = 8)
    override val transportActions: Flow<TransportAction> = _actions.asSharedFlow()

    init {
        installMediaSessionHandlers()
    }

    override fun bind(player: SoundscapePlayer) {}

    override fun setMetadata(metadata: Metadata) {
        setMediaSessionMetadata(
            title = metadata.title ?: "",
            artist = metadata.artist ?: "",
            album = metadata.album ?: "",
            artworkUrl = metadata.artworkUrl ?: "",
        )
    }

    override fun setActions(actions: Set<TransportAction>) {
        // navigator.mediaSession does not expose a per-action runtime disable beyond clearing the
        // handler; v0.1.0 leaves handlers installed and lets consumers ignore unwanted actions.
    }

    override fun setPlaybackPositionMs(positionMs: Long, durationMs: Long?) {
        setPositionState(positionMs.toDouble() / 1000.0, (durationMs ?: 0L).toDouble() / 1000.0)
    }

    override fun close() {}
}

internal actual fun createPlatformController(): BackgroundController = WasmBackgroundController()

private fun installMediaSessionHandlers(): Unit =
    js(
        """{
            if (typeof navigator !== 'undefined' && navigator.mediaSession) {
                navigator.mediaSession.setActionHandler('play', function() {});
                navigator.mediaSession.setActionHandler('pause', function() {});
                navigator.mediaSession.setActionHandler('stop', function() {});
                navigator.mediaSession.setActionHandler('nexttrack', function() {});
                navigator.mediaSession.setActionHandler('previoustrack', function() {});
            }
        }""",
    )

private fun setMediaSessionMetadata(title: String, artist: String, album: String, artworkUrl: String): Unit =
    js(
        """{
            if (typeof navigator !== 'undefined' && navigator.mediaSession) {
                navigator.mediaSession.metadata = new MediaMetadata({
                    title: title,
                    artist: artist,
                    album: album,
                    artwork: artworkUrl ? [{ src: artworkUrl }] : []
                });
            }
        }""",
    )

private fun setPositionState(positionSec: Double, durationSec: Double): Unit =
    js(
        """{
            if (typeof navigator !== 'undefined' && navigator.mediaSession && navigator.mediaSession.setPositionState) {
                try {
                    navigator.mediaSession.setPositionState({
                        duration: durationSec > 0 ? durationSec : undefined,
                        position: positionSec
                    });
                } catch (e) {}
            }
        }""",
    )
