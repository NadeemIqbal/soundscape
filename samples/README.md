# Soundscape sample apps

Two flavors:

- `unified/` is a single Compose Multiplatform codebase that runs on Android, iOS, Desktop JVM, and Web. The composeApp module owns the shared UI, and the per-target launcher modules (`androidApp`, `desktopApp`, `webApp`) are thin shells. `iosApp/` is a standalone Xcode project that consumes the `SoundscapeUnifiedShared` framework.
- `platforms/` ships separate native-idiomatic shells per platform. Use these when you want to see how soundscape integrates into a hand-written native UI rather than a shared Compose codebase.

## Sample audio

The unified sample loads three demo MP3s from [SoundHelix](https://www.soundhelix.com), by Thomas Rosenau, licensed under CC-BY. These are the canonical demo audio files used across the audio-library ecosystem and stream over HTTPS from soundhelix.com.

Swap them for your own URLs (or local file paths) in [`SampleTracks.kt`](unified/composeApp/src/commonMain/kotlin/io/github/nadeemiqbal/soundscape/sample/unified/SampleTracks.kt) when you fork the sample.

## Run

```bash
# Desktop
./gradlew :samples:unified:desktopApp:run

# Web (serves on http://localhost:8080)
./gradlew :samples:unified:webApp:wasmJsBrowserDevelopmentRun

# Android (boot a simulator/device first)
./gradlew :samples:unified:androidApp:installDebug

# iOS (boot a simulator first)
cd samples/unified/iosApp
xcodebuild -project iosApp.xcodeproj -scheme iosApp \
    -configuration Debug -sdk iphonesimulator -derivedDataPath build \
    -destination "platform=iOS Simulator,name=iPhone 15 Pro Max" \
    CODE_SIGNING_ALLOWED=NO
xcrun simctl install booted build/Build/Products/Debug-iphonesimulator/SoundscapeSample.app
xcrun simctl launch booted io.github.nadeemiqbal.soundscape.sample.unified.ios
```
