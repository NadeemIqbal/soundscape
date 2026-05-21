package io.github.nadeemiqbal.soundscape.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import io.github.nadeemiqbal.soundscape.core.AndroidContextHolder
import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.PlaybackState
import io.github.nadeemiqbal.soundscape.core.SoundscapeException
import io.github.nadeemiqbal.soundscape.effects.AndroidEffectsBridge
import io.github.nadeemiqbal.soundscape.effects.EffectsChain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import androidx.media3.common.MediaItem as ExoMediaItem

internal class AndroidPlayer(
    context: Context,
    private val config: PlayerConfig,
) : SoundscapePlayer {

    private val scope: CoroutineScope = MainScope()
    private val exo: ExoPlayer = ExoPlayer.Builder(context).build().also { p ->
        p.playWhenReady = false
    }
    private val queue = PlayerQueue()

    private val _state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    private val _duration = MutableStateFlow<Duration?>(null)
    private val _currentItem = MutableStateFlow<MediaItem?>(null)
    private val _volume = MutableStateFlow(1f)

    private var crossfade: Duration = Duration.ZERO

    init {
        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                _state.value = when (playbackState) {
                    Player.STATE_IDLE -> PlaybackState.Idle
                    Player.STATE_BUFFERING -> PlaybackState.Buffering
                    Player.STATE_READY -> if (exo.isPlaying) PlaybackState.Playing else PlaybackState.Ready
                    Player.STATE_ENDED -> PlaybackState.Ended
                    else -> _state.value
                }
                _duration.value = if (exo.duration == C.TIME_UNSET) null else exo.duration.milliseconds
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) _state.value = PlaybackState.Playing
                else if (_state.value is PlaybackState.Playing) _state.value = PlaybackState.Paused
            }

            override fun onMediaItemTransition(mediaItem: ExoMediaItem?, reason: Int) {
                _currentItem.value = queue.current
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.value = PlaybackState.Error(SoundscapeException.PlatformError(error.message ?: "Playback failed", error))
            }

            @OptIn(UnstableApi::class)
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                // Re-attach effects when ExoPlayer issues a new audio session id, otherwise
                // a chain set before the first play() would silently fall on the floor.
                val chain = pendingChain ?: return
                effectsBridge?.release()
                if (audioSessionId != androidx.media3.common.C.AUDIO_SESSION_ID_UNSET) {
                    effectsBridge = AndroidEffectsBridge(audioSessionId).also { it.apply(chain) }
                }
            }
        })
    }

    override val state: StateFlow<PlaybackState> = _state.asStateFlow()
    override val duration: StateFlow<Duration?> = _duration.asStateFlow()
    override val currentItem: StateFlow<MediaItem?> = _currentItem.asStateFlow()
    override val volume: StateFlow<Float> = _volume.asStateFlow()

    override val position: Flow<Duration> = flow {
        while (true) {
            val pos = withContext(Dispatchers.Main) { exo.currentPosition.coerceAtLeast(0L) }
            emit(pos.milliseconds)
            delay(33)
        }
    }

    override fun setQueue(items: List<MediaItem>, startAt: Int) {
        queue.set(items, startAt)
        exo.setMediaItems(items.map { it.toExoMediaItem() }, startAt, 0L)
        exo.prepare()
        _currentItem.value = queue.current
        _duration.value = queue.current?.metadata?.durationMs?.milliseconds
    }

    override fun play() {
        exo.play()
    }

    override fun pause() {
        exo.pause()
    }

    override fun stop() {
        exo.stop()
    }

    override fun seekTo(position: Duration) {
        exo.seekTo(position.inWholeMilliseconds)
    }

    override fun skipToNext() {
        if (exo.hasNextMediaItem()) exo.seekToNext()
        val next = queue.next()
        if (next != null) _currentItem.value = next
    }

    override fun skipToPrev() {
        if (exo.hasPreviousMediaItem()) exo.seekToPrevious()
        val prev = queue.prev()
        if (prev != null) _currentItem.value = prev
    }

    override fun setSpeed(rate: Float) {
        exo.playbackParameters = PlaybackParameters(rate.coerceIn(0.25f, 4f))
    }

    override fun setVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        exo.volume = v
        _volume.value = v
    }

    override fun setCrossfade(duration: Duration) {
        crossfade = duration
        // Android crossfade requires dual ExoPlayer instances with overlapping playback and a
        // listener swap when the outgoing player finishes its fade-out. The refactor needs the
        // single ExoPlayer (currently owning the entire queue) to become a one-item-at-a-time
        // model so the watcher can build the secondary at the right moment. Scheduled for
        // v0.3.x point release - the value is stored here so consumers can wire the API today.
    }

    private var effectsBridge: AndroidEffectsBridge? = null
    private var pendingChain: EffectsChain? = null

    @OptIn(UnstableApi::class)
    override fun setEffectsChainHandle(handle: Any?) {
        effectsBridge?.release()
        effectsBridge = null
        val chain = handle as? EffectsChain
        pendingChain = chain
        if (chain == null) return
        val sessionId = exo.audioSessionId
        if (sessionId == androidx.media3.common.C.AUDIO_SESSION_ID_UNSET) {
            // Will be applied by onAudioSessionIdChanged once ExoPlayer initializes.
            return
        }
        effectsBridge = AndroidEffectsBridge(sessionId).also { it.apply(chain) }
    }

    @UnstableApi
    public fun getAudioSessionId(): Int = exo.audioSessionId

    override fun close() {
        effectsBridge?.release()
        effectsBridge = null
        exo.release()
        scope.cancel()
    }

    private fun MediaItem.toExoMediaItem(): ExoMediaItem {
        val uri: Uri = when (val s = source) {
            is AudioSource.File -> Uri.parse("file://${s.path}")
            is AudioSource.Url -> Uri.parse(s.url)
            is AudioSource.Raw -> error("Raw PCM playback not supported by ExoPlayer; use :recorder pipeline")
            is AudioSource.Bytes -> error("In-memory byte playback not supported by ExoPlayer; persist first")
            else -> error("Unsupported AudioSource: ${s::class.simpleName}")
        }
        return ExoMediaItem.Builder()
            .setMediaId(id)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(metadata.title)
                    .setArtist(metadata.artist)
                    .setAlbumTitle(metadata.album)
                    .build(),
            )
            .build()
    }
}

internal actual fun createPlatformPlayer(config: PlayerConfig): SoundscapePlayer =
    AndroidPlayer(AndroidContextHolder.require(), config)
