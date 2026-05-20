# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.1.0]

Initial release.

### Added
- `:core`: `AudioFormat`, `AudioBuffer`, `AudioSource`, `Metadata`, `PlaybackState`, `RecordingState`, `SoundscapeException`, `AudioRoute`, `InterruptionEvent`, `PlatformAudioSession`, `AudioFocusManager`, `AndroidContextHolder`.
- `:player`: `SoundscapePlayer` with queue, transport state machine, position Flow. ExoPlayer (Android), AVQueuePlayer (Apple), JavaSound (Desktop), Web Audio (WASM).
- `:recorder`: `Recorder` with PCM/WAV across all targets, AAC/Opus where natively supported, live RMS level metering.
- `:effects`: `EffectsChain` builder and pure-Kotlin DSP. Biquad IIR equalizer, Schroeder reverb (5 presets), soft-knee compressor, gain, fade.
- `:streaming`: `StreamSource` interface, `HlsPlaylistParser` (commonMain), ExoPlayer HLS/DASH on Android, AVFoundation HLS on Apple, hls.js on WASM.
- `:background`: `BackgroundController` with Android `MediaSession`, iOS/macOS `MPNowPlayingInfoCenter` + `MPRemoteCommandCenter`, Linux MPRIS, Windows SMTC, and `navigator.mediaSession` on WASM.
- `:transcription`: `Transcriber` SPI plus native actuals. `SpeechRecognizer` (Android), `SFSpeechRecognizer` (Apple), Web Speech API (WASM).
- `:ui-compose`: `Waveform`, `Scrubber`, `PlayerControls`, `EqualizerView`, `LevelMeter`, `RecorderButton`.
- `:bom`: Bill of Materials aligning every artifact at one version.
- Two sample app suites: `samples/unified/` (single Compose codebase across all targets) and `samples/platforms/` (native shells per platform).

### Known limitations
- Desktop background controls (MPRIS, SMTC, Mac NowPlaying via JVM) ship structural shells in v0.1.0. Full method dispatch lands in v0.1.x.
- Desktop AAC/ALAC playback is documented as opt-in via a future `soundscape-desktop-ffmpeg` artifact.
- iOS DASH is unsupported. HLS is the recommended adaptive format on Apple.
- Web Speech API requires Chromium-based browsers and an online connection.
- WASM recording is a structural stub. Full `MediaRecorder` wiring lands in v0.1.x.
