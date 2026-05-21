package io.github.nadeemiqbal.soundscape.player

/**
 * # iOS URL-stream effects via MTAudioProcessingTap
 *
 * Status: **design captured, not implemented in v0.3.**
 *
 * The Apple effects bridge in v0.2 only runs through AVAudioEngine, which means it only
 * works on `AudioSource.File`. URL streams use `AVQueuePlayer`, and `AVQueuePlayer` does
 * not expose its audio at the AVAudioUnit layer - there's no hook to insert an EQ or
 * reverb node mid-graph the way we can with AVAudioEngine. The only way to intercept
 * `AVQueuePlayer`'s audio buffers is `MTAudioProcessingTap`, a CoreAudio C API.
 *
 * ## Why this isn't shipped tonight
 *
 * MTAudioProcessingTap requires:
 *
 *   1. A Kotlin/Native cinterop bridge to MediaToolbox.framework. The current `:player`
 *      module's iosMain depends only on the auto-generated AVFoundation/AVFAudio klibs;
 *      we'd need to add a custom cinterop with a `.def` file under
 *      `player/src/iosMain/cinterop/MediaToolbox/MediaToolbox.def` that imports
 *      `<MediaToolbox/MTAudioProcessingTap.h>` and links `-framework MediaToolbox`.
 *
 *   2. Five C callbacks (init, finalize, prepare, unprepare, process) declared with
 *      strict thread-safety requirements - the process callback runs on a realtime audio
 *      thread and must not allocate, take locks, or call ObjC. Wiring these from
 *      Kotlin/Native requires either `staticCFunction` (with the limitation that closures
 *      can't capture state) or an external context pointer (the standard MTAPT pattern,
 *      where you pass a `clientInfo` pointer that the callbacks dereference).
 *
 *   3. AVMutableAudioMix + AVMutableAudioMixInputParameters wiring: each AVPlayerItem
 *      gets an audioMix with the tap installed as `MTAudioProcessingTapCreate`'d for the
 *      relevant input parameters. This needs to happen before AVPlayer plays the item -
 *      which means setQueue() / replaceCurrentItemWithPlayerItem() need to install the
 *      audio mix on every item if a chain is active, and tear it down when the chain
 *      clears.
 *
 *   4. Per-buffer processing: the process callback receives an `AudioBufferList`
 *      containing interleaved or planar Float32 samples. We'd reuse the
 *      `PureKotlinEffectsProcessor` to run the chain on the buffer, then write the
 *      processed samples back.
 *
 *      OR we could route the buffer through `AVAudioUnitEQ`/`AVAudioUnitReverb` nodes
 *      via `AUAudioUnit.renderBlock`, which avoids the pure-Kotlin DSP detour but adds
 *      another cinterop layer.
 *
 *   5. AVAudioSession.routeChangeNotification handling: when the route changes (e.g.
 *      headphones connected), the tap context needs to re-prepare with new format
 *      parameters. Skipping this leads to silent failures on route change.
 *
 * That's a real multi-day engineering project. I'd rather mark it deferred than ship a
 * cinterop bridge that compiles but only kind-of works on the simulator.
 *
 * ## Acceptable v0.3 alternative: download first, then play through AVAudioEngine
 *
 * Until the tap path lands, consumers who need iOS URL-stream effects can:
 *
 * ```kotlin
 * // 1. Download to a temp file.
 * val tempPath = NSTemporaryDirectory() + UUID.randomUUID().toString() + ".mp3"
 * NSURLSession.sharedSession.dataTaskWithURL(NSURL(string = url)) { data, _, _ ->
 *     data?.writeToFile(tempPath, atomically = true)
 *     // 2. Play through the soundscape AppleEffectsBridge (file source, effects work).
 *     player.setQueue(listOf(MediaItem(id = url, source = AudioSource.File(tempPath))))
 *     player.setEffectsChainHandle(chain)
 *     player.play()
 * }
 * ```
 *
 * This sacrifices true streaming (download must complete before playback starts) but
 * works today.
 *
 * ## Acceptance criteria for the v0.3.x point release that ships this for real
 *
 *   - `player/src/iosMain/cinterop/MediaToolbox/MediaToolbox.def` exists with the right
 *     framework + header imports.
 *   - `ApplePlayer.setEffectsChainHandle` automatically installs the audio tap on
 *     `_currentItem` when the source is `AudioSource.Url`, and tears it down when the
 *     chain is cleared.
 *   - Integration test: play a known SoundHelix stream URL, attach a 10 dB EQ boost at
 *     2 kHz, verify with `xcrun simctl io booted screenshot` plus an FFT recording from
 *     the simulator's loopback output that the 2 kHz energy is +10 dB vs. unattached.
 *   - Route-change handling: pop a headphone in/out during playback, verify no silence.
 *
 * Tracking issue: https://github.com/NadeemIqbal/soundscape/issues - file when v0.3
 * lands so the v0.3.x scope is concrete.
 */
internal object IosUrlStreamEffectsTapDesign
