package io.github.nadeemiqbal.soundscape.streaming

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.preferredPeakBitRate

/**
 * Adaptive bitrate controller backed by `AVPlayerItem.preferredPeakBitRate`. iOS does the
 * actual variant selection inside the OS-managed HLS engine; we get to cap the upper
 * bandwidth bound and observe selection via the player item's `tracks` (out of scope for
 * v0.4 - listing variants would require KVO on `accessLog`).
 *
 * Variant-specific selection (`selectVariant`) is not exposed by AVPlayerItem - the iOS
 * HLS engine picks variants internally. Workaround: cap the bitrate just above the variant
 * you want and let the engine pick it.
 */
@OptIn(ExperimentalForeignApi::class)
public class AppleAdaptiveBitrateController(
    private val playerItem: AVPlayerItem,
) : AdaptiveBitrateController {

    private val _tracks = MutableStateFlow<List<AdaptiveTrack>>(emptyList())
    private val _switches = MutableSharedFlow<AdaptiveTrackSwitch>(extraBufferCapacity = 16)

    override val tracks: Flow<List<AdaptiveTrack>> = _tracks.asStateFlow()
    override val switches: Flow<AdaptiveTrackSwitch> = _switches.asSharedFlow()

    override fun setMaxBitrateBps(bps: Long?) {
        playerItem.preferredPeakBitRate = bps?.toDouble() ?: 0.0 // 0.0 = no cap
    }

    override fun selectVariant(trackId: String?) {
        // iOS HLS engine does not allow direct variant selection. Document and no-op.
        println(
            "[soundscape] AppleAdaptiveBitrateController.selectVariant is a no-op - iOS HLS " +
                "engine selects variants internally. Use setMaxBitrateBps to cap the upper " +
                "bound and let the engine pick within the cap.",
        )
    }

    override fun close() {
        playerItem.preferredPeakBitRate = 0.0
    }
}
