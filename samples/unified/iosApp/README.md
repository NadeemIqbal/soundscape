# Soundscape unified iOS sample

A thin SwiftUI host that embeds the shared Compose UI from `:samples:unified:composeApp` via the `SoundscapeUnifiedShared` framework.

## Run from the command line

```bash
# 1. Boot a simulator (if none is booted)
xcrun simctl boot "iPhone 15 Pro Max"

# 2. Build and install on the booted simulator
cd samples/unified/iosApp
xcodebuild -project iosApp.xcodeproj -scheme iosApp \
    -configuration Debug -sdk iphonesimulator -derivedDataPath build \
    -destination "platform=iOS Simulator,name=iPhone 15 Pro Max" \
    CODE_SIGNING_ALLOWED=NO

xcrun simctl install booted build/Build/Products/Debug-iphonesimulator/Soundscape\ Sample.app
xcrun simctl launch booted io.github.nadeemiqbal.soundscape.sample.unified.ios
```

## Run from Xcode

1. Set your signing **Team** in `Configuration/Config.xcconfig` (`TEAM_ID=...`), or pick one in Xcode's *Signing & Capabilities* tab.
2. Open `iosApp.xcodeproj` in Xcode 16+.
3. Select an iOS Simulator and press **Run**.

The *Compile Kotlin Framework* build phase re-invokes Gradle on every build, so changes to the Kotlin/Compose code are picked up automatically. Entry point: `MainViewController()` in `composeApp/src/iosMain/.../MainViewController.kt`, surfaced to Swift as `MainViewControllerKt`.
