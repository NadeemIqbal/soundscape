# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.4.0] - 2026-05-29

> First feature release after 0.1.0. The 0.2.0 and 0.3.0 sections below were
> development SNAPSHOTs that were never published to Maven Central; all of their
> changes ship here in 0.4.0.

### Added
- **Adaptive-bitrate hooks** - new `AdaptiveBitrateController` SPI in `:streaming/commonMain` with platform actuals:
  - Android: `AndroidAdaptiveBitrateController` bound to ExoPlayer's `DefaultTrackSelector`. `setMaxBitrateBps` reconfigures the track-selector cap; `selectVariant` installs a `TrackSelectionOverride`; switches emit via `Player.Listener.onTracksChanged` with `BandwidthIncreased`/`BandwidthDecreased`/`InitialSelection`/`ManualSelection` reasons inferred from variant bitrate deltas.
  - Apple: `AppleAdaptiveBitrateController` sets `AVPlayerItem.preferredPeakBitRate`. Programmatic variant selection is no-op (iOS HLS engine picks internally; cap the bitrate just above the target instead).
  - Web: `WebAdaptiveBitrateController` drives `hls.js` via a `globalThis.soundscapeHlsInstance` hook (`hls.autoLevelCapping` for max, `hls.currentLevel` for pin). **UNTESTED** against hls.js v1.5.
- **Audio route controllers** in `:background` - new `RouteController` interface that observes available routes and presents the platform's native picker:
  - Apple (`AppleRouteController`): documents `AVRoutePickerView` UIKitView embed pattern. Programmatic selection is intentionally unsupported (Apple doesn't expose it). **UNTESTED** end-to-end.
  - Android (`AndroidRouteController`): **BLIND STUB** - returns the local speaker as the only route. Real integration needs `play-services-cast-framework` + a Cast App ID + `androidx.mediarouter`; v0.4.x point release will ship that wiring.
  - Web (`WebRouteController`): calls `HTMLMediaElement.remote.prompt()` for Chrome's Remote Playback API. **UNTESTED**.
  - Desktop (`DesktopRouteController`): documents that desktop OS sound settings own routing. Future v0.4.x: enumerate `javax.sound.sampled.AudioSystem.getMixerInfo()`.

### Deferred to v0.4.x point release
- Android Cast integration (needs Cast App ID + real Cast device).
- iOS `AVRoutePickerView` Compose host (UIKitView wiring) - documented but not shipped.
- Web Cast SDK integration (Chromecast Web Sender SDK).
- AAudio Android low-latency engine (carried over from v0.3 roadmap).

## [Unreleased] - v0.3.0-SNAPSHOT

### Added
- **Desktop crossfade** via dual `SourceDataLine` instances - the playback loop watches `_positionMs` against the current item's duration and, when remaining time enters the crossfade window, (a) ramps its own line down via `applyLinearVolumeToLine`, (b) fires a fire-and-forget overlay session for the next item that opens a fresh `SourceDataLine` and ramps itself up over the same window. The OS audio mixer handles summing the two lines.
- **Web crossfade** via dual `HTMLAudioElement` + Web Audio gain ramping - a watcher coroutine triggers `webCrossfadeKickoff` when remaining time hits the window, wraps the outgoing element in a `GainNode` with `linearRampToValueAtTime(0)`, creates a fresh `Audio` for the next track routed through its own `GainNode` ramping up to 1, and re-points the audio registry slot when the outgoing element ends so subsequent controls target the new track.
- **`soundscape-transcription-whisper`** - Desktop JVM module that implements the `Transcriber` SPI via `io.github.givimad:whisper-jni 1.7.1` (bundled native libs for macOS arm64/x86_64, Linux x86_64, Windows x86_64). Consumers point it at a GGUF model file downloaded from huggingface.co/ggerganov/whisper.cpp.
- **`soundscape-desktop-ffmpeg`** - Desktop JVM module that wraps JavaCV's `FFmpegFrameGrabber` (with bundled GPL FFmpeg natives via `org.bytedeco:ffmpeg-platform-gpl:6.1.1-1.5.10`) to decode AAC, ALAC, M4A, Opus, AC3, FLAC, MP3, etc. on Desktop where JavaSound's built-in SPIs do not cover them. Also provides `decodeToWhisperWav` for piping arbitrary inputs into the whisper transcriber. **LICENSE NOTICE**: pulls GPL-licensed FFmpeg binaries; commercial consumers must comply with the GPL or substitute their own LGPL FFmpeg build.
- **Linux MPRIS backend** - `MprisBackend` registers `org.mpris.MediaPlayer2.soundscape` on the D-Bus session bus and implements the full MPRIS 2 spec method matrix (Play / Pause / PlayPause / Next / Previous / Stop / Seek / SetPosition) plus the Properties interface (`PlaybackStatus`, `Metadata`, `CanGo*`, `Position`, etc.). **UNTESTED** - written against the MPRIS spec + dbus-java 5.x docs but not verified on a real Linux session bus; first-run bugs expected. See the commit log for the validation checklist.

### Deferred to v0.3.x point release (with reasons)
- **Apple crossfade** - needs the existing `AppleEffectsBridge` AVAudioEngine path to grow a second `AVAudioPlayerNode` and ramp two `AVAudioMixerNode` inputs via `DispatchSourceTimer`-driven gain automation. URL streams via AVQueuePlayer cannot crossfade at all without `MTAudioProcessingTap`.
- **Android crossfade** - the single ExoPlayer (currently owning the entire queue) needs to switch to single-item-at-a-time mode plus a dual-instance pattern with `Player.Listener` re-attachment after the gain-ramped overlap.
- **iOS URL-stream effects via `MTAudioProcessingTap`** - design doc shipped at `player/src/iosMain/.../IosUrlStreamEffectsTapDesign.kt` capturing the cinterop bridge, the five C callbacks with realtime-thread constraints, the `AVMutableAudioMix` installation path, and the v0.3.x acceptance criteria. Workaround for today: download-then-play through `AppleEffectsBridge`.
- **Windows SMTC + macOS NowPlaying-via-JVM** - still structural shells. SMTC needs a native WinRT-projection helper DLL; Mac NowPlaying-via-JVM needs JNA + ObjC-runtime bridging that's iterative to debug. The Apple-native macosArm64 target already has full coverage via `appleMain`.
- **AAudio low-latency Android engine** - design pending; needs a parallel player implementation that bypasses ExoPlayer for raw PCM use cases. Most consumers don't need it.

## [0.2.0-SNAPSHOT]

### Added
- **Effects offload on every backend** - `player.setEffectsChainHandle(chain)` now actually wires the EffectsChain into the platform audio path:
  - Android: `android.media.audiofx` with Equalizer (closest device band by Hz), PresetReverb, DynamicsProcessing.Limiter (API 28+), LoudnessEnhancer for gain.
  - Apple: `AVAudioEngine` + `AVAudioUnitEQ` + `AVAudioUnitReverb`. Active for AudioSource.File sources; URL streams continue through AVQueuePlayer without effects (MTAudioProcessingTap path scheduled for v0.3).
  - Web: Web Audio graph between MediaElementAudioSourceNode and AudioContext.destination - BiquadFilterNode peaking per EQ band, DynamicsCompressorNode, ConvolverNode with a generated impulse response when reverb is present, GainNode for the global gain.
  - Desktop: PureKotlinEffectsProcessor inserted in the JavaSound PCM read/write loop. PCM16LE bytes are converted to FloatArray, processed through the soundscape DSP chain (biquad EQ, Schroeder reverb, soft-knee compressor, gain), and written back to the SourceDataLine.
- **WASM recording via `MediaRecorder` + `getUserMedia`** - the captured audio lives in a Blob and is exposed as a `blob:` URL through `RecordingResult.outputPath`. Codec auto-negotiation prefers `audio/webm;codecs=opus` and falls back to `audio/webm`.
- `:player` now depends on `:effects` (implementation) so platform bridges can cast the effects handle.
- README + CHANGELOG honestly mark which platforms/features are deferred and why.

### Deferred to v0.3 (with reasons)
- **Crossfade across every backend** - Apple needs full AVAudioEngine adoption (the v0.2 bridge only handles single-file effects playback); Android needs overlapping ExoPlayer instances; Desktop needs overlapping SourceDataLines; Web needs AudioBufferSourceNode scheduling. Coordinating these so the public API behaves identically is a multi-day refactor.
- **iOS URL-stream effects via `MTAudioProcessingTap`** - the only iOS API that taps `AVQueuePlayer` audio at the AVAudioUnit layer. Needs CoreAudio C cinterop work.
- **Linux MPRIS / Windows SMTC / macOS NowPlaying-via-JVM** - need Linux / Windows hardware to test, plus iterative JNA debugging that isn't viable on a single Mac. The Apple-native `macosArm64`/`macosX64` targets already have full MPNowPlayingInfoCenter wired via the existing appleMain code.
- **`soundscape-transcription-whisper`** (whisper.cpp via whisper-jni) and **`soundscape-desktop-ffmpeg`** (AAC/ALAC decoding) - need native binary distribution and packaging, beyond a single overnight scope.

## [0.1.0] - 2026-05-20

Initial release.

### Added
- `:core` - `AudioFormat`, `AudioBuffer`, `AudioSource`, `Metadata`, `PlaybackState`, `RecordingState`, `SoundscapeException`, `AudioRoute`, `InterruptionEvent`, `PlatformAudioSession`, `AudioFocusManager`, `AndroidContextHolder`.
- `:player` - `SoundscapePlayer` with queue, transport state machine, position Flow. ExoPlayer (Android), AVQueuePlayer (Apple), JavaSound (Desktop), HTMLAudioElement (WASM).
- `:recorder` - `Recorder` with PCM/WAV across all targets, AAC/Opus where natively supported, live RMS level metering.
- `:effects` - `EffectsChain` builder and pure-Kotlin DSP. Biquad IIR equalizer, Schroeder reverb (5 presets), soft-knee compressor, gain, fade. No platform offload in v0.1 - that landed in v0.2.
- `:streaming` - `StreamSource` interface, `HlsPlaylistParser` (commonMain), ExoPlayer HLS/DASH on Android, AVFoundation HLS on Apple, hls.js on WASM.
- `:background` - `BackgroundController` with Android `MediaSession`, iOS/macOS `MPNowPlayingInfoCenter` + `MPRemoteCommandCenter`, structural shells for Linux MPRIS/Windows SMTC/macOS NowPlaying-via-JVM, `navigator.mediaSession` on WASM.
- `:transcription` - `Transcriber` SPI plus native actuals. `SpeechRecognizer` (Android), `SFSpeechRecognizer` (Apple), Web Speech API (WASM).
- `:ui-compose` - `Waveform`, `Scrubber`, `PlayerControls`, `EqualizerView`, `LevelMeter`, `RecorderButton`.
- `:bom` - Bill of Materials aligning every artifact at one version.
- Two sample app suites: `samples/unified/` (single Compose codebase across all targets, tabbed UI demoing every module) and `samples/platforms/` (native shells per platform).

### Known limitations
- Effects backends were no-op shims (fixed in v0.2).
- WASM recording was a structural stub (real implementation lands in v0.2).
- Desktop background controls (MPRIS, SMTC, Mac NowPlaying via JVM) ship structural shells.
- Desktop AAC/ALAC playback is documented as opt-in via a future `soundscape-desktop-ffmpeg` artifact.
- iOS DASH is unsupported; HLS is the recommended adaptive format on Apple.
- Web Speech API requires Chromium-based browsers and an online connection.
