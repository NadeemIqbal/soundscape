package io.github.nadeemiqbal.soundscape.player

import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.core.PlaybackState
import io.github.nadeemiqbal.soundscape.core.SoundscapeException
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerStatusFailed
import platform.AVFoundation.AVPlayerStatusReadyToPlay
import platform.AVFoundation.AVPlayerStatusUnknown
import platform.AVFoundation.AVQueuePlayer
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.duration
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.rate
import platform.AVFoundation.replaceCurrentItemWithPlayerItem
import platform.AVFoundation.seekToTime
import platform.AVFoundation.status
import platform.AVFoundation.volume
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSURL
import platform.darwin.NSObject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalForeignApi::class)
internal class ApplePlayer(
    private val config: PlayerConfig,
) : SoundscapePlayer {

    private val scope: CoroutineScope = MainScope()
    private val player = AVQueuePlayer()
    private val queue = PlayerQueue()

    private val _state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    private val _duration = MutableStateFlow<Duration?>(null)
    private val _currentItem = MutableStateFlow<MediaItem?>(null)
    private val _volume = MutableStateFlow(1f)

    private var durationPollJob: Job? = null

    init {
        configurePlaybackAudioSession()
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = null,
            queue = null,
        ) { _ ->
            if (queue.hasNext) {
                queue.next()
                _currentItem.value = queue.current
            } else {
                _state.value = PlaybackState.Ended
            }
        }
        durationPollJob = scope.launch {
            while (true) {
                val item = player.currentItem
                if (item != null) {
                    val secs = CMTimeGetSeconds(item.duration())
                    _duration.value = if (secs.isFinite() && secs > 0.0) secs.seconds else null
                } else {
                    _duration.value = null
                }
                delay(500)
            }
        }
    }

    override val state: StateFlow<PlaybackState> = _state.asStateFlow()
    override val duration: StateFlow<Duration?> = _duration.asStateFlow()
    override val currentItem: StateFlow<MediaItem?> = _currentItem.asStateFlow()
    override val volume: StateFlow<Float> = _volume.asStateFlow()

    override val position: Flow<Duration> = flow {
        while (true) {
            val item = player.currentItem
            val pos = if (item != null) CMTimeGetSeconds(item.currentTime()).seconds else Duration.ZERO
            emit(pos)
            delay(33)
        }
    }

    override fun setQueue(items: List<MediaItem>, startAt: Int) {
        queue.set(items, startAt)
        val first = queue.current ?: return
        player.replaceCurrentItemWithPlayerItem(first.toAVItem())
        _currentItem.value = first
        _duration.value = first.metadata.durationMs?.milliseconds
        _state.value = if (player.status == AVPlayerStatusReadyToPlay) PlaybackState.Ready else PlaybackState.Buffering
    }

    override fun play() {
        player.play()
        _state.value = PlaybackState.Playing
    }

    override fun pause() {
        player.pause()
        _state.value = PlaybackState.Paused
    }

    override fun stop() {
        player.pause()
        player.replaceCurrentItemWithPlayerItem(null)
        _state.value = PlaybackState.Idle
    }

    override fun seekTo(position: Duration) {
        val target = CMTimeMakeWithSeconds(position.inWholeSeconds.toDouble(), 1_000)
        player.seekToTime(target)
    }

    override fun skipToNext() {
        val next = queue.next() ?: return
        player.replaceCurrentItemWithPlayerItem(next.toAVItem())
        _currentItem.value = next
    }

    override fun skipToPrev() {
        val prev = queue.prev() ?: return
        player.replaceCurrentItemWithPlayerItem(prev.toAVItem())
        _currentItem.value = prev
    }

    override fun setSpeed(rate: Float) {
        player.rate = rate.coerceIn(0.25f, 4f)
    }

    override fun setVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        player.volume = v
        _volume.value = v
    }

    override fun setCrossfade(duration: Duration) {
        // Handled by switching to AVAudioEngine + AVAudioPlayerNode in a future revision;
        // AVQueuePlayer doesn't natively crossfade.
    }

    override fun setEffectsChainHandle(handle: Any?) {
        // Effects routing requires AVAudioEngine path; left as a hook for :effects bridge.
    }

    override fun close() {
        player.pause()
        scope.cancel()
    }

    private fun MediaItem.toAVItem(): AVPlayerItem {
        val url = when (val s = source) {
            is AudioSource.File -> NSURL.fileURLWithPath(s.path)
            is AudioSource.Url -> NSURL(string = s.url)
            else -> error("Apple player currently supports File and Url sources only")
        }
        return AVPlayerItem(uRL = url)
    }
}

internal actual fun createPlatformPlayer(config: PlayerConfig): SoundscapePlayer =
    ApplePlayer(config)

internal expect fun configurePlaybackAudioSession()
