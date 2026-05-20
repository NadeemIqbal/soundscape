# Contributing to soundscape

Thanks for your interest in contributing.

## Reporting issues

- Use the GitHub issue tracker.
- Include the target platform (`androidTarget` / `iosArm64` / `jvm("desktop")` / `wasmJs`), Kotlin version, soundscape version, and a minimal reproducer.

## Setup

Requires JDK 17 and macOS for the full multiplatform test matrix (iOS + macOS native targets need Xcode). Linux and Windows can build everything except Apple targets.

```bash
./gradlew build
./gradlew allTests
```

## Coding conventions

- Public APIs in `commonMain` are `public`-marked explicitly (the explicit API mode applies).
- Coroutines + Flow only. No callbacks in public surfaces.
- `expect`/`actual` for everything platform-specific. Share via `appleMain` where iOS and macOS native logic is identical.
- One module per artifact; cross-module dependencies must be `api` (not `implementation`) when the type appears in a public signature.

## Adding a new effect

1. Add the `Effect.<Name>` data class in `:effects/commonMain/.../EffectsChain.kt`.
2. Wire it into `EffectsChain` as a builder method.
3. Implement the pure-Kotlin DSP in `:effects/commonMain` (a new file alongside `Biquad.kt`).
4. Add it to `PureKotlinEffectsProcessor` so Desktop / WASM custom-pipeline consumers get it.
5. Wire it to the platform-native chain (Android `audiofx`, Apple `AVAudioUnit*`, Web Audio nodes) in `:player` actuals.
6. Add a `commonTest` golden-array test.

## Releasing

Tag `v0.X.Y` on `main`. The `publish` workflow publishes all nine artifacts to Maven Central in lockstep.

## Code of conduct

Be kind. Assume good intent. Disagreements about technical direction are welcome. Personal attacks are not.
