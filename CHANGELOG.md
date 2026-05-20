# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased] - v0.2.0-SNAPSHOT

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
