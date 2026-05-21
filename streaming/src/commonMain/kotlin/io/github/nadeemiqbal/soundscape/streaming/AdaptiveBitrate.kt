package io.github.nadeemiqbal.soundscape.streaming

import kotlinx.coroutines.flow.Flow

/**
 * Hooks for observing and influencing adaptive-bitrate (ABR) selection during HLS/DASH
 * playback. Each backend wires this to its own ABR engine:
 *   - Android (ExoPlayer): `DefaultTrackSelector` + `Player.Listener.onTracksChanged`.
 *   - Apple (AVURLAsset): `AVPlayerItem.preferredPeakBitRate` for caps; selection events
 *     come via `AVPlayerItem.tracks` KVO.
 *   - Web (hls.js / dash.js): `hls.currentLevel`, `Hls.Events.LEVEL_SWITCHED`.
 *   - Desktop (pure-Kotlin HLS parser): `HlsManifest.variants` + a manual selector.
 *
 * The interface intentionally keeps the API minimal: ABR strategy lives in the backend's
 * ABR engine, and soundscape just exposes the knobs and the events.
 */
public interface AdaptiveBitrateController {
    /** Currently observed track selections. */
    public val tracks: Flow<List<AdaptiveTrack>>

    /** Events fired when the backend's ABR engine switches between variants. */
    public val switches: Flow<AdaptiveTrackSwitch>

    /** Caps the maximum bitrate the backend will pick. `null` removes the cap. */
    public fun setMaxBitrateBps(bps: Long?)

    /** Forces a specific variant. `null` returns control to the ABR engine. */
    public fun selectVariant(trackId: String?)

    /** Releases backend-side resources / listeners. */
    public fun close()
}

public data class AdaptiveTrack(
    val id: String,
    val bandwidthBps: Long,
    val codecs: String? = null,
    val sampleRate: Int? = null,
    val channels: Int? = null,
    val language: String? = null,
    val isAudio: Boolean = true,
)

public data class AdaptiveTrackSwitch(
    val from: AdaptiveTrack?,
    val to: AdaptiveTrack,
    val reason: SwitchReason,
)

public enum class SwitchReason {
    BandwidthIncreased,
    BandwidthDecreased,
    ManualSelection,
    InitialSelection,
    NetworkFallback,
}
