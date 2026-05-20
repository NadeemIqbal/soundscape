# soundscape

A state-of-the-art audio library for Kotlin Multiplatform / Compose Multiplatform. Playback, recording, effects, streaming, background controls, and pluggable transcription, with one coherent API across Android, iOS, macOS native, Desktop JVM, and WebAssembly.

[![Maven Central](https://img.shields.io/maven-central/v/io.github.nadeemiqbal/soundscape-core.svg?label=Maven%20Central)](https://central.sonatype.com/artifact/io.github.nadeemiqbal/soundscape-core)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)

## Why soundscape

The KMP/CMP audio space is a patchwork of half-finished solo libraries. Some do playback, some do recording, none cover the full stack with parity across targets. `soundscape` is the one library that ships:

- **Playback**: gapless, crossfade, queue, speed, seek. ExoPlayer on Android, AVQueuePlayer/AVAudioEngine on Apple, JavaSound on Desktop, Web Audio on WASM.
- **Recording**: PCM/WAV across all targets, AAC/Opus where natively supported, live RMS level metering.
- **Effects**: equalizer, reverb (5 presets), soft-knee compressor, gain, fade. Pure-Kotlin DSP in `commonMain`, native offload on Android (`audiofx`), Apple (`AVAudioUnit*`), and WASM (Web Audio nodes).
- **Streaming**: HLS playlist parser in `commonMain`, ExoPlayer HLS/DASH on Android, HLS native on Apple, hls.js bindings on WASM.
- **Background**: Android `MediaSession` + lockscreen, iOS/macOS `MPNowPlayingInfoCenter` + `MPRemoteCommandCenter`, Linux MPRIS, Windows SMTC, and `navigator.mediaSession` on WASM.
- **Transcription**: pluggable `Transcriber` SPI. Native `SFSpeechRecognizer` / `SpeechRecognizer` / Web Speech in v0.1.0, `whisper.cpp` adapter ships separately later.
- **Compose UI**: `Waveform`, `Scrubber`, `PlayerControls`, `EqualizerView`, `LevelMeter`, `RecorderButton` driven by the player/recorder Flows.

## Platform support

| Module | Android | iOS | macOS native | Desktop JVM | WASM |
|---|---|---|---|---|---|
| `soundscape-core` | ✅ | ✅ | ✅ | ✅ | ✅ |
| `soundscape-player` | ✅ | ✅ | ✅ | ✅ | ✅ |
| `soundscape-recorder` | ✅ | ✅ | ✅ | ✅ | 🚧 |
| `soundscape-effects` | ✅ | ✅ | ✅ | ✅ | ✅ |
| `soundscape-streaming` | ✅ HLS+DASH | ✅ HLS | 🚧 | ✅ HLS | ✅ HLS |
| `soundscape-background` | ✅ MediaSession | ✅ NowPlaying | ✅ NowPlaying | ✅ MPRIS / SMTC / Mac NowPlaying | ✅ MediaSession API |
| `soundscape-transcription` | ✅ SpeechRecognizer | ✅ SFSpeechRecognizer | ✅ SFSpeechRecognizer | ❌ (use `-whisper`) | ✅ Web Speech (Chromium) |
| `soundscape-ui-compose` | ✅ | ✅ | ✅ | ✅ | ✅ |

## Installation

```toml
# gradle/libs.versions.toml
[versions]
soundscape = "0.1.0"

[libraries]
soundscape-bom = { module = "io.github.nadeemiqbal:soundscape-bom", version.ref = "soundscape" }
soundscape-core = { module = "io.github.nadeemiqbal:soundscape-core" }
soundscape-player = { module = "io.github.nadeemiqbal:soundscape-player" }
soundscape-recorder = { module = "io.github.nadeemiqbal:soundscape-recorder" }
soundscape-effects = { module = "io.github.nadeemiqbal:soundscape-effects" }
soundscape-streaming = { module = "io.github.nadeemiqbal:soundscape-streaming" }
soundscape-background = { module = "io.github.nadeemiqbal:soundscape-background" }
soundscape-transcription = { module = "io.github.nadeemiqbal:soundscape-transcription" }
soundscape-ui-compose = { module = "io.github.nadeemiqbal:soundscape-ui-compose" }
```

```kotlin
// build.gradle.kts
commonMain.dependencies {
    implementation(project.dependencies.platform(libs.soundscape.bom))
    implementation(libs.soundscape.player)
    implementation(libs.soundscape.ui.compose)
}
```

## Quick start

```kotlin
import io.github.nadeemiqbal.soundscape.core.AudioSource
import io.github.nadeemiqbal.soundscape.player.MediaItem
import io.github.nadeemiqbal.soundscape.player.SoundscapePlayer

val player = SoundscapePlayer.create()
player.setQueue(
    items = listOf(
        MediaItem(id = "1", source = AudioSource.Url("https://example.com/track-a.mp3")),
        MediaItem(id = "2", source = AudioSource.Url("https://example.com/track-b.mp3")),
    ),
)
player.play()  // fire-and-forget; observe via player.state / position
```

Transport methods (`setQueue`, `play`, `pause`, `stop`, `seekTo`, `skipToNext`, `skipToPrev`) are intentionally **non-suspend** so the WASM backend can call `HTMLAudioElement.play()` synchronously from a user-gesture event handler. The browser autoplay policy rejects deferred calls. Wire them directly into Compose `onClick` lambdas without `scope.launch {}`.

### Recording

```kotlin
val recorder = Recorder.create()
val session = recorder.start(RecordingConfig.preset(RecordingConfig.Quality.Voice, "/path/to/out.wav"))
recorder.levels.collect { rms -> println("level=$rms") }
val result = recorder.stop()
```

### Effects

```kotlin
val chain = EffectsChain()
    .equalizer(EffectsChain.FlatEq10Band.map { it.copy(gainDb = 3f) })
    .reverb(ReverbPreset.Hall, wetDryMix = 0.4f)
    .compressor(thresholdDb = -12f, ratio = 4f)

// Run the chain on a raw PCM buffer (pure-Kotlin DSP path):
val processed = PureKotlinEffectsProcessor(sampleRate = 44_100f, chain = chain).process(samples)

// Or attach to the player so the platform backend offloads it
// (android.media.audiofx, AVAudioUnit*, Web Audio nodes):
player.setEffectsChainHandle(chain)
```

### Background controls

```kotlin
val bg = BackgroundController.create()
bg.bind(player)
bg.setMetadata(Metadata(title = "Track A", artist = "Artist", durationMs = 240_000))
bg.transportActions.collect { action -> /* react to lockscreen / media-key events */ }
```

### Android setup

```kotlin
// In your Application.onCreate
class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidContextHolder.install(this)
    }
}
```

## Samples

- `samples/unified/` is a single Compose Multiplatform app that runs on every target.
- `samples/platforms/` ships separate native-idiomatic shells for Android, Desktop, Web, and iOS.

Run the desktop sample:

```bash
./gradlew :samples:unified:desktopApp:run
```

## Architecture

Each module publishes its own artifact and depends only on `:core` plus the modules it logically needs. Use the BOM to pin every artifact at one version.

```
ui-compose -> player, recorder, effects -+
background -> player --------------------+
streaming  -> player --------------------+-> core
transcription --------------------------+
```

Flow-driven throughout. `StateFlow` for state, `Flow` for streams (position, levels, transcripts), sealed `SoundscapeException` for errors. Transport methods (`play`, `pause`, `seekTo`, `setQueue`, `skip*`) are non-suspend so WASM can call them inside the same JS turn as the user gesture; everything else that does real I/O (`Recorder.start`, `Transcriber.transcribe`) remains `suspend`.

## Roadmap

- **v0.1.x**: full Linux MPRIS / Windows SMTC / macOS NowPlaying-via-JVM wire-up, iOS DASH research, Desktop AAC/ALAC via opt-in `soundscape-desktop-ffmpeg`.
- **v0.2**: `soundscape-transcription-whisper` (whisper.cpp adapter for Desktop), lower-latency Android engine (AAudio), Web Audio AudioWorklet-based custom DSP.
- **v0.3**: adaptive bitrate hooks, Cast/AirPlay routing helpers.

## Contributing

PRs welcome. See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

Apache 2.0. See [LICENSE](LICENSE).
