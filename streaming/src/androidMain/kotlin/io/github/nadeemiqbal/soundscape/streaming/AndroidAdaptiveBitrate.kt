package io.github.nadeemiqbal.soundscape.streaming

import androidx.media3.common.C
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ABR controller backed by ExoPlayer's `DefaultTrackSelector`. Consumers construct this
 * with an `ExoPlayer` already owned by `AndroidPlayer` (or build their own); calling
 * `setMaxBitrateBps` reconfigures the track selector; `selectVariant` overrides selection
 * with an explicit track-group + index pin.
 *
 * The audio-specific [AdaptiveTrack] view is computed by walking
 * `Tracks.getGroups()` and filtering to `C.TRACK_TYPE_AUDIO`. Track switch events come
 * from the `Player.Listener.onTracksChanged` callback.
 */
@OptIn(UnstableApi::class)
public class AndroidAdaptiveBitrateController(
    private val exo: ExoPlayer,
    private val trackSelector: DefaultTrackSelector,
) : AdaptiveBitrateController {

    private val _tracks = MutableStateFlow<List<AdaptiveTrack>>(emptyList())
    private val _switches = MutableSharedFlow<AdaptiveTrackSwitch>(extraBufferCapacity = 16)

    override val tracks: Flow<List<AdaptiveTrack>> = _tracks.asStateFlow()
    override val switches: Flow<AdaptiveTrackSwitch> = _switches.asSharedFlow()

    private val listener = object : androidx.media3.common.Player.Listener {
        override fun onTracksChanged(tracks: Tracks) {
            val mapped = mutableListOf<AdaptiveTrack>()
            tracks.groups.forEach { group ->
                if (group.type != C.TRACK_TYPE_AUDIO) return@forEach
                for (i in 0 until group.length) {
                    val format = group.getTrackFormat(i)
                    val track = AdaptiveTrack(
                        id = "${group.mediaTrackGroup.id}-$i",
                        bandwidthBps = format.bitrate.toLong().coerceAtLeast(0L),
                        codecs = format.codecs,
                        sampleRate = format.sampleRate.takeIf { it != androidx.media3.common.Format.NO_VALUE },
                        channels = format.channelCount.takeIf { it != androidx.media3.common.Format.NO_VALUE },
                        language = format.language,
                    )
                    mapped += track
                }
            }
            val previousActive = _tracks.value.firstOrNull { it.id == lastActiveId }
            _tracks.value = mapped
            val newActive = mapped.firstOrNull { isActive(tracks, it) }
            if (newActive != null && newActive.id != lastActiveId) {
                val reason = when {
                    previousActive == null -> SwitchReason.InitialSelection
                    newActive.bandwidthBps > (previousActive.bandwidthBps) -> SwitchReason.BandwidthIncreased
                    newActive.bandwidthBps < (previousActive.bandwidthBps) -> SwitchReason.BandwidthDecreased
                    else -> SwitchReason.ManualSelection
                }
                _switches.tryEmit(AdaptiveTrackSwitch(previousActive, newActive, reason))
                lastActiveId = newActive.id
            }
        }
    }
    private var lastActiveId: String? = null

    init {
        exo.addListener(listener)
    }

    private fun isActive(tracks: Tracks, t: AdaptiveTrack): Boolean {
        val (groupId, idx) = t.id.substringBeforeLast("-") to (t.id.substringAfterLast("-").toIntOrNull() ?: return false)
        return tracks.groups.any { g ->
            g.mediaTrackGroup.id == groupId && g.isTrackSelected(idx)
        }
    }

    override fun setMaxBitrateBps(bps: Long?) {
        val params = trackSelector.parameters.buildUpon()
        if (bps != null) {
            params.setMaxAudioBitrate(bps.toInt().coerceAtLeast(0))
        } else {
            params.setMaxAudioBitrate(Int.MAX_VALUE)
        }
        trackSelector.parameters = params.build()
    }

    override fun selectVariant(trackId: String?) {
        val params = trackSelector.parameters.buildUpon()
        if (trackId == null) {
            params.clearOverrides()
        } else {
            // The override is keyed on TrackGroup + within-group index. Decode from our id.
            val groupId = trackId.substringBeforeLast("-")
            val idx = trackId.substringAfterLast("-").toIntOrNull() ?: return
            exo.currentTracks.groups.firstOrNull { it.mediaTrackGroup.id == groupId }
                ?.let { group ->
                    params.setOverrideForType(
                        androidx.media3.common.TrackSelectionOverride(group.mediaTrackGroup, listOf(idx)),
                    )
                }
        }
        trackSelector.parameters = params.build()
    }

    override fun close() {
        exo.removeListener(listener)
    }
}
