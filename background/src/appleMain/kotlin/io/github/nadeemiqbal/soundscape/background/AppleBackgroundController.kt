package io.github.nadeemiqbal.soundscape.background

import io.github.nadeemiqbal.soundscape.core.Metadata
import io.github.nadeemiqbal.soundscape.core.TransportAction
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import platform.Foundation.NSNumber
import platform.MediaPlayer.MPMediaItemPropertyAlbumTitle
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class AppleBackgroundController : BackgroundController {

    private val actions = MutableSharedFlow<TransportAction>(extraBufferCapacity = 8)
    override val transportActions: Flow<TransportAction> = actions.asSharedFlow()
    private val scope: CoroutineScope = MainScope()

    private var player: SoundscapePlayer? = null
    private var metadata: Metadata = Metadata.EMPTY
    private var actionSet: Set<TransportAction> = TransportAction.entries.toSet()

    init {
        val cmd = MPRemoteCommandCenter.sharedCommandCenter()
        cmd.playCommand.addTargetWithHandler { _ ->
            actions.tryEmit(TransportAction.Play); MPRemoteCommandHandlerStatusSuccess
        }
        cmd.pauseCommand.addTargetWithHandler { _ ->
            actions.tryEmit(TransportAction.Pause); MPRemoteCommandHandlerStatusSuccess
        }
        cmd.stopCommand.addTargetWithHandler { _ ->
            actions.tryEmit(TransportAction.Stop); MPRemoteCommandHandlerStatusSuccess
        }
        cmd.nextTrackCommand.addTargetWithHandler { _ ->
            actions.tryEmit(TransportAction.Next); MPRemoteCommandHandlerStatusSuccess
        }
        cmd.previousTrackCommand.addTargetWithHandler { _ ->
            actions.tryEmit(TransportAction.Previous); MPRemoteCommandHandlerStatusSuccess
        }
    }

    override fun bind(player: SoundscapePlayer) {
        this.player = player
    }

    override fun setMetadata(metadata: Metadata) {
        this.metadata = metadata
        pushNowPlaying()
    }

    override fun setActions(actions: Set<TransportAction>) {
        this.actionSet = actions
        val cmd = MPRemoteCommandCenter.sharedCommandCenter()
        cmd.playCommand.enabled = TransportAction.Play in actions
        cmd.pauseCommand.enabled = TransportAction.Pause in actions
        cmd.stopCommand.enabled = TransportAction.Stop in actions
        cmd.nextTrackCommand.enabled = TransportAction.Next in actions
        cmd.previousTrackCommand.enabled = TransportAction.Previous in actions
    }

    override fun setPlaybackPositionMs(positionMs: Long, durationMs: Long?) {
        val center = MPNowPlayingInfoCenter.defaultCenter()
        val existing: Map<Any?, *>? = center.nowPlayingInfo
        val info: MutableMap<Any?, Any> = mutableMapOf()
        existing?.forEach { (k, v) -> if (v != null) info[k] = v }
        info[MPNowPlayingInfoPropertyElapsedPlaybackTime] = NSNumber(double = positionMs / 1000.0)
        if (durationMs != null) {
            info[MPMediaItemPropertyPlaybackDuration] = NSNumber(double = durationMs / 1000.0)
        }
        center.nowPlayingInfo = info
    }

    override fun close() {
        scope.cancel()
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
    }

    private fun pushNowPlaying() {
        val center = MPNowPlayingInfoCenter.defaultCenter()
        val info: MutableMap<Any?, Any> = mutableMapOf()
        metadata.title?.let { info[MPMediaItemPropertyTitle] = it }
        metadata.artist?.let { info[MPMediaItemPropertyArtist] = it }
        metadata.album?.let { info[MPMediaItemPropertyAlbumTitle] = it }
        metadata.durationMs?.let {
            info[MPMediaItemPropertyPlaybackDuration] = NSNumber(double = it / 1000.0)
        }
        center.nowPlayingInfo = info
    }
}

internal actual fun createPlatformController(): BackgroundController = AppleBackgroundController()
