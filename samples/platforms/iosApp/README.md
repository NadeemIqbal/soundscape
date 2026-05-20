# soundscape (native iOS sample)

This sample lives as a standalone Xcode project that consumes the iOS framework produced by the soundscape Gradle build.

## Build the framework

```bash
./gradlew :player:assembleSoundscapePlayerXCFramework :background:assembleSoundscapeBackgroundXCFramework
```

(Xcode project scaffolding for v0.1.0 ships in a follow-up. The Compose Multiplatform `samples/unified/iosApp` covers the same surface today.)
