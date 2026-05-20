package io.github.nadeemiqbal.soundscape.background

import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Android background controller. Consumers should register `SoundscapeMediaSessionService`
 * in their manifest under `androidx.media3.session.MediaSessionService` to gain lockscreen
 * controls and notification. This controller forwards metadata + state into that service.
 */
internal class AndroidBackgroundController : BackgroundController {

    private val actions = MutableSharedFlow<TransportAction>(extraBufferCapacity = 8)
    override val transportActions: Flow<TransportAction> = actions.asSharedFlow()
    private val scope: CoroutineScope = MainScope()

    private var player: SoundscapePlayer? = null
    private var metadata: Metadata = Metadata.EMPTY
    private var actionSet: Set<TransportAction> = TransportAction.entries.toSet()

    override fun bind(player: SoundscapePlayer) {
        this.player = player
    }

    override fun setMetadata(metadata: Metadata) {
        this.metadata = metadata
        SoundscapeMediaSessionBridge.metadata = metadata
    }

    override fun setActions(actions: Set<TransportAction>) {
        actionSet = actions
        SoundscapeMediaSessionBridge.actions = actions
    }

    override fun setPlaybackPositionMs(positionMs: Long, durationMs: Long?) {
        SoundscapeMediaSessionBridge.positionMs = positionMs
        SoundscapeMediaSessionBridge.durationMs = durationMs
    }

    override fun close() {
        scope.cancel()
    }

    internal companion object {
        fun emit(action: TransportAction, controllers: MutableList<AndroidBackgroundController>) {
            controllers.forEach { it.actions.tryEmit(action) }
        }
    }
}

public object SoundscapeMediaSessionBridge {
    public var metadata: Metadata = Metadata.EMPTY
    public var actions: Set<TransportAction> = TransportAction.entries.toSet()
    public var positionMs: Long = 0
    public var durationMs: Long? = null
}

internal actual fun createPlatformController(): BackgroundController = AndroidBackgroundController()
